package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.DownloadProgressState
import com.example.ui.UpdaterStatusMessage
import com.example.ui.theme.AnimatedDialogContent
import com.example.updater.GitHubReleaseInfo
import com.example.updater.UpdateErrorReason

@Composable
fun UpdateAvailableDialog(
    release: GitHubReleaseInfo,
    downloadState: DownloadProgressState,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBusy = downloadState is DownloadProgressState.Downloading ||
        downloadState is DownloadProgressState.Installing

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            AnimatedDialogContent {
                Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(
                            R.string.update_dialog_version_transition,
                            BuildConfig.VERSION_NAME,
                            release.tagName
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = release.releaseNotes.ifBlank {
                            stringResource(R.string.update_dialog_no_notes)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when (downloadState) {
                    DownloadProgressState.Idle -> Unit
                    is DownloadProgressState.Downloading -> {
                        Spacer(modifier = Modifier.height(18.dp))
                        val progressFraction = if (downloadState.totalBytes > 0L) {
                            (downloadState.downloadedBytes.toFloat() / downloadState.totalBytes.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            null
                        }

                        if (progressFraction != null) {
                            val percent = (progressFraction * 100).toInt()
                            Text(
                                text = "${stringResource(R.string.update_dialog_downloading)} $percent%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_download_progress")
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.update_dialog_downloading),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_download_progress")
                            )
                        }
                    }
                    DownloadProgressState.Installing -> {
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.update_dialog_installing),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    is DownloadProgressState.Failed -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = updateErrorText(downloadState.reason),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadAndInstall,
                enabled = !isBusy,
                modifier = Modifier.testTag("update_download_button")
            ) {
                Text(
                    text = if (downloadState is DownloadProgressState.Failed) {
                        stringResource(R.string.update_action_retry)
                    } else {
                        stringResource(R.string.update_action_download)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_dismiss_button")
            ) {
                Text(
                    text = if (isBusy) {
                        stringResource(R.string.action_cancel)
                    } else {
                        stringResource(R.string.update_action_later)
                    }
                )
            }
        }
    )
}

@Composable
fun InstallPermissionExplanationDialog(
    onOpenPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.InstallMobile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_install_permission_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            AnimatedDialogContent {
                Text(
                    text = stringResource(R.string.update_install_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenPermissionSettings,
                modifier = Modifier.testTag("open_install_permission_button")
            ) {
                Text(stringResource(R.string.update_install_permission_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_install_permission_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun updaterStatusText(status: UpdaterStatusMessage): String = when (status) {
    UpdaterStatusMessage.NotConfigured -> stringResource(R.string.update_not_configured)
    UpdaterStatusMessage.NoUpdatesAvailable -> stringResource(R.string.update_none_available)
    UpdaterStatusMessage.UpToDate -> stringResource(R.string.update_up_to_date)
    is UpdaterStatusMessage.UpdateAvailable -> stringResource(R.string.update_available_badge, status.tagName)
    is UpdaterStatusMessage.Error -> updateErrorText(status.reason)
}

@Composable
fun updateErrorText(reason: UpdateErrorReason): String = when (reason) {
    UpdateErrorReason.NO_INTERNET -> stringResource(R.string.update_error_no_internet)
    UpdateErrorReason.RATE_LIMITED -> stringResource(R.string.update_error_rate_limit)
    UpdateErrorReason.DOWNLOAD_FAILED -> stringResource(R.string.update_error_download_failed)
    UpdateErrorReason.INSTALL_FAILED -> stringResource(R.string.update_error_install_failed)
    UpdateErrorReason.GENERIC -> stringResource(R.string.update_error_generic)
}
