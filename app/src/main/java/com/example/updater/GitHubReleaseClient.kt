package com.example.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class GitHubReleaseInfo(
    val tagName: String,
    val versionCode: Int,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data object NoUpdatesAvailable : UpdateCheckResult
    data class UpToDate(val latestTag: String, val changelog: String) : UpdateCheckResult
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class Error(val reason: UpdateErrorReason) : UpdateCheckResult
}

enum class UpdateErrorReason {
    NO_INTERNET,
    RATE_LIMITED,
    DOWNLOAD_FAILED,
    INSTALL_FAILED,
    GENERIC
}

object GitHubReleaseClient {

    private val VALID_REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 5

    suspend fun checkLatestRelease(
        repo: String,
        installedVersionCode: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmedRepo = repo.trim()
        if (trimmedRepo.isEmpty()) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        if (!VALID_REPO_REGEX.matches(trimmedRepo)) {
            return@withContext UpdateCheckResult.Error(UpdateErrorReason.GENERIC)
        }

        val apiUrl = "https://api.github.com/repos/$trimmedRepo/releases/latest"
        var connection: HttpURLConnection? = null

        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Calculator-Android-Updater")
            }

            val statusCode = connection.responseCode
            when {
                statusCode == HttpURLConnection.HTTP_NOT_FOUND -> {
                    return@withContext UpdateCheckResult.NoUpdatesAvailable
                }
                statusCode == 429 ||
                    (statusCode == HttpURLConnection.HTTP_FORBIDDEN &&
                        connection.getHeaderField("X-RateLimit-Remaining") == "0") -> {
                    return@withContext UpdateCheckResult.Error(UpdateErrorReason.RATE_LIMITED)
                }
                statusCode !in 200..299 -> {
                    return@withContext UpdateCheckResult.Error(UpdateErrorReason.GENERIC)
                }
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)

            val tagName = json.optString("tag_name", "").trim()
            val remoteVersionCode = VersionParser.tagToVersionCode(tagName)
                ?: return@withContext UpdateCheckResult.NoUpdatesAvailable

            val releaseNotes = json.optString("body", "").trim()

            // Find the first valid .apk release asset hosted on GitHub over HTTPS
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkSize = -1L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && isTrustedHttpsUrl(downloadUrl)) {
                        apkUrl = downloadUrl
                        apkSize = asset.optLong("size", -1L)
                        break
                    }
                }
            }

            if (remoteVersionCode <= installedVersionCode) {
                return@withContext UpdateCheckResult.UpToDate(
                    latestTag = tagName,
                    changelog = releaseNotes
                )
            }

            val resolvedApkUrl = apkUrl ?: return@withContext UpdateCheckResult.NoUpdatesAvailable

            UpdateCheckResult.UpdateAvailable(
                GitHubReleaseInfo(
                    tagName = tagName,
                    versionCode = remoteVersionCode,
                    releaseNotes = releaseNotes,
                    apkDownloadUrl = resolvedApkUrl,
                    apkSizeBytes = apkSize
                )
            )
        } catch (_: UnknownHostException) {
            UpdateCheckResult.Error(UpdateErrorReason.NO_INTERNET)
        } catch (_: ConnectException) {
            UpdateCheckResult.Error(UpdateErrorReason.NO_INTERNET)
        } catch (_: SocketTimeoutException) {
            UpdateCheckResult.Error(UpdateErrorReason.NO_INTERNET)
        } catch (_: Exception) {
            UpdateCheckResult.Error(UpdateErrorReason.GENERIC)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        targetDir: File,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isTrustedHttpsUrl(downloadUrl)) {
            return@withContext Result.failure(SecurityException("Untrusted download URL"))
        }

        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        val tempFile = File(targetDir, "calculator-update.apk.tmp")
        val finalFile = File(targetDir, "calculator-update.apk")

        var connection: HttpURLConnection? = null
        try {
            connection = openSafeRedirectConnection(downloadUrl)
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                return@withContext Result.failure(IOException("HTTP $statusCode"))
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
            var downloaded = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        ensureActive()
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        onProgress(downloaded, totalBytes)
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                tempFile.delete()
                return@withContext Result.failure(IOException("Empty APK file"))
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            Result.success(finalFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openSafeRedirectConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!isTrustedHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "Calculator-Android-Updater")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects")
    }

    internal fun isTrustedHttpsUrl(urlString: String): Boolean {
        return try {
            val parsed = URL(urlString)
            if (!parsed.protocol.equals("https", ignoreCase = true)) return false
            val host = parsed.host.lowercase()
            ALLOWED_DOWNLOAD_HOSTS.any { allowed ->
                host == allowed || host.endsWith(".$allowed")
            }
        } catch (_: Exception) {
            false
        }
    }
}
