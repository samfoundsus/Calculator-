package com.example.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object ApkInstallManager {

    fun getUpdatesDirectory(context: Context): File = File(context.cacheDir, "updates")

    fun canRequestPackageInstalls(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createInstallPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun cleanupCachedApks(context: Context) {
        val dir = getUpdatesDirectory(context)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * Installs [apkFile] through Android's [PackageInstaller] using a [FileProvider] content URI.
     */
    suspend fun installApkViaPackageInstaller(
        context: Context,
        apkFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return@withContext Result.failure(IOException("Update package not found"))
        }

        val packageInstaller = context.packageManager.packageInstaller
        var session: PackageInstaller.Session? = null
        var sessionId = -1

        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }

            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            context.contentResolver.openInputStream(apkUri)?.use { inputStream ->
                session.openWrite("calculator_update.apk", 0L, apkFile.length()).use { outputStream ->
                    inputStream.copyTo(outputStream, bufferSize = 16 * 1024)
                    session.fsync(outputStream)
                }
            } ?: throw IOException("Unable to read downloaded APK via FileProvider")

            val callbackIntent = Intent(context, UpdateInstallReceiver::class.java)
            val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingIntentFlags
            )

            session.commit(pendingIntent.intentSender)
            session.close()
            session = null

            Result.success(Unit)
        } catch (e: Exception) {
            try {
                session?.abandon()
                session?.close()
            } catch (_: Exception) {
                // Ignore cleanup error
            }
            if (sessionId != -1) {
                try {
                    packageInstaller.abandonSession(sessionId)
                } catch (_: Exception) {
                    // Ignore cleanup error
                }
            }
            Result.failure(e)
        }
    }
}
