package com.example.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateRelease(
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val releaseNotes: String = ""
)

sealed interface UpdateCheckOutcome {
    data object Disabled : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data class Available(val release: UpdateRelease) : UpdateCheckOutcome
    data object Failed : UpdateCheckOutcome
}

/**
 * Lightweight GitHub Releases update checker using java.net only.
 * Runs off the main thread with 10s connect/read timeouts and fails quietly on network errors.
 */
object UpdateChecker {

    private const val TIMEOUT_MS = 10_000
    private val SEMVER_REGEX = Regex("^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$")

    suspend fun check(repo: String, currentVersionName: String): UpdateCheckOutcome {
        val cleanRepo = repo.trim().trim('/')
        if (cleanRepo.isEmpty() || !cleanRepo.contains('/')) {
            return UpdateCheckOutcome.Disabled
        }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Android-App-UpdateChecker")
                }

                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckOutcome.Failed
                }

                val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                val json = JSONObject(body)
                val tagName = json.optString("tag_name").trim()
                val releaseNotes = json.optString("body").trim()
                if (tagName.isEmpty()) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val remoteVersion = tagName.removePrefix("v").removePrefix("V")
                if (!isRemoteNewer(remoteVersion, currentVersionName)) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        val downloadUrl = asset.optString("browser_download_url")
                        if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                            apkUrl = downloadUrl
                            break
                        }
                    }
                }
                if (apkUrl.isBlank()) {
                    apkUrl = json.optString("html_url").trim()
                }
                if (apkUrl.isBlank()) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                UpdateCheckOutcome.Available(
                    UpdateRelease(
                        versionName = remoteVersion,
                        tagName = tagName,
                        apkUrl = apkUrl,
                        releaseNotes = releaseNotes
                    )
                )
            } catch (_: Throwable) {
                UpdateCheckOutcome.Failed
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Throwable) {
                }
            }
        }
    }

    /**
     * Compares semantic major.minor.patch versions strictly.
     */
    fun isRemoteNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseSemver(remoteVersion) ?: return false
        val currentParts = parseSemver(currentVersion) ?: return false
        for (i in 0 until 3) {
            if (remoteParts[i] != currentParts[i]) {
                return remoteParts[i] > currentParts[i]
            }
        }
        return false
    }

    private fun parseSemver(raw: String): IntArray? {
        val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        return intArrayOf(major, minor, patch)
    }
}
