package com.example.ui.screens.viewers

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Launch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ApkInstallReceiver
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynThumbnailCache
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

private data class ApkMetadata(
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val permissions: List<String>,
    val icon: Bitmap?,
    val stagedFile: File,
    val installedVersionName: String? = null,
    val installedVersionCode: Long? = null,
)

@Composable
fun ApkInstallerCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onOpenExternal: () -> Unit,
    onExtractArchive: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = OrbynThemeTokens.colors
    val scope = rememberCoroutineScope()

    var meta by remember(item.id, item.modifiedMillis) { mutableStateOf<ApkMetadata?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var parseError by remember(item.id) { mutableStateOf<String?>(null) }
    var canInstallUnknown by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.packageManager.canRequestPackageInstalls() else true,
        )
    }
    var showPermissions by remember { mutableStateOf(false) }
    var showArchiveInspector by remember { mutableStateOf(false) }
    var isInstalling by remember { mutableStateOf(false) }
    var copyProgress by remember { mutableFloatStateOf(0f) }

    val installEvent by ApkInstallReceiver.events.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallUnknown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.packageManager.canRequestPackageInstalls()
                } else true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ApkInstallReceiver.clearEvent()
        }
    }

    LaunchedEffect(installEvent?.timestamp) {
        val ev = installEvent ?: return@LaunchedEffect
        if (ev.status != PackageInstaller.STATUS_PENDING_USER_ACTION) {
            isInstalling = false
            onToast(ev.message)
        }
    }

    LaunchedEffect(item.id, item.modifiedMillis) {
        loading = true
        parseError = null
        ApkInstallReceiver.clearEvent()
        withContext(Dispatchers.IO) {
            runCatching {
                val apkFile = fileEngine.resolveReadableFile(item, "apk_stage")
                    ?: error("Cannot access APK file on this volume")
                val pm = context.packageManager
                val flags = PackageManager.GET_PERMISSIONS
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                } ?: error("Invalid or corrupted APK package")

                val appInfo = pkgInfo.applicationInfo
                var label = item.name.substringBeforeLast('.')
                var iconBmp: Bitmap? = null
                var minSdk = 0
                var targetSdk = 0
                if (appInfo != null) {
                    appInfo.sourceDir = apkFile.absolutePath
                    appInfo.publicSourceDir = apkFile.absolutePath
                    label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(label)
                    iconBmp = runCatching {
                        OrbynThumbnailCache.drawableToBitmap(appInfo.loadIcon(pm), 160)
                    }.getOrNull()
                    minSdk = appInfo.minSdkVersion
                    targetSdk = appInfo.targetSdkVersion
                }

                val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }

                val installedInfo = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkgInfo.packageName, PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkgInfo.packageName, 0)
                    }
                }.getOrNull()
                val installedCode = installedInfo?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode
                    else @Suppress("DEPRECATION") it.versionCode.toLong()
                }

                ApkMetadata(
                    appLabel = label,
                    packageName = pkgInfo.packageName,
                    versionName = pkgInfo.versionName ?: "1.0",
                    versionCode = vCode,
                    minSdk = minSdk,
                    targetSdk = targetSdk,
                    permissions = pkgInfo.requestedPermissions?.toList().orEmpty(),
                    icon = iconBmp,
                    stagedFile = apkFile,
                    installedVersionName = installedInfo?.versionName,
                    installedVersionCode = installedCode,
                )
            }.onSuccess { meta = it }
                .onFailure { parseError = it.message ?: "Unable to read APK" }
        }
        loading = false
    }

    fun requestUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching { context.startActivity(intent) }
                .onFailure { onToast("Open Settings → Apps → ORBYN → Install unknown apps") }
        }
    }

    fun startInAppInstall(apk: ApkMetadata) {
        if (!canInstallUnknown) {
            requestUnknownSourcesSettings()
            return
        }
        isInstalling = true
        copyProgress = 0f
        ApkInstallReceiver.clearEvent()
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val installer = context.packageManager.packageInstaller
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                        setAppPackageName(apk.packageName)
                        setSize(apk.stagedFile.length())
                    }
                    val sessionId = installer.createSession(params)
                    installer.openSession(sessionId).use { session ->
                        val total = apk.stagedFile.length().coerceAtLeast(1L)
                        var copied = 0L
                        session.openWrite("base.apk", 0, total).use { out ->
                            FileInputStream(apk.stagedFile).use { input ->
                                val buf = ByteArray(64 * 1024)
                                var read = input.read(buf)
                                while (read > 0) {
                                    out.write(buf, 0, read)
                                    copied += read
                                    copyProgress = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    read = input.read(buf)
                                }
                            }
                            session.fsync(out)
                        }
                        val receiverIntent = Intent(context, ApkInstallReceiver::class.java).apply {
                            action = "${context.packageName}.APK_INSTALL_RESULT"
                        }
                        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                        val pendingIntent = PendingIntent.getBroadcast(context, sessionId, receiverIntent, piFlags)
                        session.commit(pendingIntent.intentSender)
                    }
                }
            }.onFailure { err ->
                isInstalling = false
                onToast("Installer error: ${err.message ?: "unknown"}. Try System Installer.")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ext.glassSurface,
            border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "IN-APP APK INSTALLER",
                        style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = ext.emeraldPulse,
                    )
                    Surface(
                        shape = CircleShape,
                        color = ext.emeraldPulse.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.emeraldPulse.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = item.sizeLabel,
                            style = MonoSmallStyle.copy(fontSize = 9.5.sp),
                            color = ext.emeraldPulse,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                when {
                    loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 12.dp),
                        ) {
                            CircularProgressIndicator(color = ext.emeraldPulse, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text("Parsing Android package manifest…", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    parseError != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ext.dangerRed)
                                Text(parseError!!, style = MaterialTheme.typography.bodySmall, color = ext.dangerRed)
                            }
                            OutlinedButton(onClick = onOpenExternal) {
                                Text("Try System Installer")
                            }
                        }
                    }

                    meta != null -> {
                        val apk = meta!!
                        // App Icon + Title + Version
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.emeraldPulse.copy(alpha = 0.12f))
                                    .border(1.dp, ext.borderSubtle, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (apk.icon != null) {
                                    Image(
                                        bitmap = apk.icon.asImageBitmap(),
                                        contentDescription = apk.appLabel,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(48.dp),
                                    )
                                } else {
                                    Icon(Icons.Outlined.Android, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(34.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    apk.appLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    apk.packageName,
                                    style = MonoSmallStyle.copy(fontSize = 10.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val statusText = when {
                                    apk.installedVersionCode == null -> "v${apk.versionName} (${apk.versionCode}) · New install"
                                    apk.versionCode > apk.installedVersionCode -> "Update: ${apk.installedVersionName} → ${apk.versionName}"
                                    apk.versionCode == apk.installedVersionCode -> "v${apk.versionName} · Already installed"
                                    else -> "Downgrade: ${apk.installedVersionName} → ${apk.versionName}"
                                }
                                Text(
                                    statusText,
                                    style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (apk.installedVersionCode != null && apk.versionCode > apk.installedVersionCode) ext.cyanPulse else ext.emeraldPulse,
                                )
                            }
                        }

                        // SDK chips
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SdkBadge("minSDK ${apk.minSdk}", ext.cyanPulse)
                            SdkBadge("targetSDK ${apk.targetSdk}", ext.electricViolet)
                            SdkBadge("${apk.permissions.size} perms", ext.amberWarning)
                        }

                        // Permission Gate Warning
                        if (!canInstallUnknown) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.amberWarning.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ext.amberWarning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Outlined.Security, contentDescription = null, tint = ext.amberWarning, modifier = Modifier.size(20.dp))
                                    Text(
                                        "Allow ORBYN to install unknown apps to run the in-app installer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // Live Install Progress & Status
                        if (isInstalling) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { copyProgress },
                                    color = ext.emeraldPulse,
                                    trackColor = ext.borderSubtle,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                )
                                Text(
                                    if (copyProgress < 0.99f) "Staging APK session… ${(copyProgress * 100).toInt()}%" else "Waiting for Android confirmation…",
                                    style = MonoSmallStyle,
                                    color = ext.emeraldPulse,
                                )
                            }
                        } else if (installEvent != null) {
                            val ok = installEvent!!.status == PackageInstaller.STATUS_SUCCESS
                            val pending = installEvent!!.status == PackageInstaller.STATUS_PENDING_USER_ACTION
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = (if (ok) ext.emeraldPulse else if (pending) ext.cyanPulse else ext.dangerRed).copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        if (ok) Icons.Outlined.CheckCircle else if (pending) Icons.Outlined.SystemUpdate else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (ok) ext.emeraldPulse else if (pending) ext.cyanPulse else ext.dangerRed,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        installEvent!!.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        // Primary Install + Fallback Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { startInAppInstall(apk) },
                                enabled = !isInstalling,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canInstallUnknown) ext.emeraldPulse else ext.amberWarning,
                                    contentColor = Color(0xFF041D13),
                                ),
                                modifier = Modifier.weight(1f).testTag("apk_install_button"),
                                contentPadding = PaddingValues(vertical = 12.dp),
                            ) {
                                Icon(
                                    if (canInstallUnknown) Icons.Outlined.InstallMobile else Icons.Outlined.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        !canInstallUnknown -> "Allow & Install"
                                        apk.installedVersionCode != null && apk.versionCode > apk.installedVersionCode -> "Update App"
                                        apk.installedVersionCode != null -> "Reinstall"
                                        else -> "Install APK"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (apk.installedVersionCode != null) {
                                OutlinedButton(
                                    onClick = {
                                        val launch = context.packageManager.getLaunchIntentForPackage(apk.packageName)
                                        if (launch != null) context.startActivity(launch)
                                        else onToast("App has no launchable activity")
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Icon(Icons.Outlined.Launch, contentDescription = "Launch app", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Secondary Actions: Permissions & Inspect ZIP
                        HorizontalDivider(color = ext.borderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(onClick = { showPermissions = !showPermissions }) {
                                Text("Permissions (${apk.permissions.size})", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
                                Icon(
                                    if (showPermissions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            TextButton(onClick = { showArchiveInspector = !showArchiveInspector }) {
                                Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = ext.cyanPulse, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (showArchiveInspector) "Hide ZIP" else "Inspect ZIP", style = MonoSmallStyle, color = ext.cyanPulse)
                            }
                        }

                        if (showPermissions) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (apk.permissions.isEmpty()) {
                                    Text("No special permissions requested.", style = MonoSmallStyle, color = ext.emeraldPulse)
                                } else {
                                    apk.permissions.forEach { perm ->
                                        Text(
                                            "• ${perm.substringAfterLast('.')}",
                                            style = MonoSmallStyle.copy(fontSize = 10.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showArchiveInspector) {
            ArchiveViewerCard(
                item = item,
                fileEngine = fileEngine,
                onExtractAll = onExtractArchive,
                onToast = onToast,
            )
        }
    }
}

@Composable
private fun SdkBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Text(
            label,
            style = MonoSmallStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
