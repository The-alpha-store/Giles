package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ApkInstallEvent(
    val sessionId: Int,
    val status: Int,
    val message: String,
    val packageName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

/**
 * Receives real PackageInstaller commit callbacks for in-app APK installation.
 * Launches Android's confirmation sheet automatically on STATUS_PENDING_USER_ACTION
 * and exposes live install status to the Compose UI via [events].
 */
class ApkInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmIntent) }
                }
                _events.value = ApkInstallEvent(
                    sessionId = sessionId,
                    status = status,
                    message = "Waiting for user confirmation…",
                    packageName = pkg,
                )
            }

            PackageInstaller.STATUS_SUCCESS -> {
                _events.value = ApkInstallEvent(
                    sessionId = sessionId,
                    status = status,
                    message = "Installed successfully${if (!pkg.isNullOrBlank()) " ($pkg)" else ""}",
                    packageName = pkg,
                )
            }

            else -> {
                val friendly = when (status) {
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation cancelled by user"
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Installation blocked by device policy"
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Conflicts with an existing app signature"
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK is incompatible with this device"
                    PackageInstaller.STATUS_FAILURE_INVALID -> "Invalid or corrupted APK file"
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Not enough storage space"
                    else -> message.ifBlank { "Installation failed (code $status)" }
                }
                _events.value = ApkInstallEvent(
                    sessionId = sessionId,
                    status = status,
                    message = friendly,
                    packageName = pkg,
                )
            }
        }
    }

    companion object {
        private val _events = MutableStateFlow<ApkInstallEvent?>(null)
        val events: StateFlow<ApkInstallEvent?> = _events.asStateFlow()

        fun clearEvent() {
            _events.value = null
        }
    }
}
