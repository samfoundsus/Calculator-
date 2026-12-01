package com.example.updater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface InstallEvent {
    data class PendingUserAction(val confirmIntent: Intent) : InstallEvent
    data object Success : InstallEvent
    data object Cancelled : InstallEvent
    data class Failure(val message: String?) : InstallEvent
}

object UpdateInstallEvents {
    private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<InstallEvent> = _events.asSharedFlow()

    fun emit(event: InstallEvent) {
        _events.tryEmit(event)
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    UpdateInstallEvents.emit(InstallEvent.PendingUserAction(confirmIntent))
                } else {
                    UpdateInstallEvents.emit(InstallEvent.Failure(statusMessage))
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                ApkInstallManager.cleanupCachedApks(context)
                UpdateInstallEvents.emit(InstallEvent.Success)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                UpdateInstallEvents.emit(InstallEvent.Cancelled)
            }
            else -> {
                UpdateInstallEvents.emit(InstallEvent.Failure(statusMessage))
            }
        }
    }
}
