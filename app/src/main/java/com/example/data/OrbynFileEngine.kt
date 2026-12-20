package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Full-device Android filesystem engine supporting:
 * - Real Device Internal Storage (/storage/emulated/0) when granted
 * - Real Removable SD Cards & USB OTG drives via StorageManager + reflection fallback
 * - App-Private Vault (always R/W without permissions)
 * - Read-only OS System inspection (/system) where readable on non-rooted phones
 * - Persistable Storage Access Framework (SAF) mounted trees (including SD cards)
 * - Real ZIP compress/extract (Zip-Slip protected), SHA-256, duplicate scan & FileProvider URIs
 */
class OrbynFileEngine(private val context: Context) {

    val vaultRoot: File = File(context.filesDir, "orbyn_storage").apply {
        if (!exists()) mkdirs()
    }

    private val authority: String = "${context.packageName}.fileprovider"

    fun checkPermissionStatus(): StoragePermissionStatus {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            StoragePermissionStatus(
                hasAllFilesAccess = Environment.isExternalStorageManager(),
                needsLegacyRuntimePermission = false,
                sdkInt = Build.VERSION.SDK_INT,
            )
        } else {
            val readOk = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            val writeOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            StoragePermissionStatus(
                hasAllFilesAccess = readOk && writeOk,
                needsLegacyRuntimePermission = !(readOk && writeOk),
                sdkInt = Build.VERSION.SDK_INT,
            )
        }
    }

    fun ensureDefaultDirectories() {
        val dirs = listOf("Documents", "Downloads", "Projects", "Images", "Audio", "Archives")
        val wasEmpty = vaultRoot.listFiles().isNullOrEmpty()
        dirs.forEach { name ->
            val f = File(vaultRoot, name)
            if (!f.exists()) f.mkdirs()
        }
        if (wasEmpty) {
            val readme = File(vaultRoot, "Documents/ORBYN_Guide.md")
            if (!readme.exists()) {
                readme.writeText(
                    """# ORBYN Storage OS

Real Android multi-volume file manager & workspace engine.

Supported real volumes:
- Internal Storage (/storage/emulated/0) — direct read/write once All Files Access is granted
- Removable SD Card & USB OTG — auto-detected via Android StorageManager (or mounted via SAF)
- App-Private Vault — always writable offline with zero permissions
- System Inspector (/system) — read-only browsing where OS security allows
- SAF Mounted Trees — persistable folder access across any document provider

Try opening the center Console orb and typing:
  volumes
  ls
  du
  mkdir Demo
  touch notes.md Hello from ORBYN
  dup
""".trimIndent(),
                    Charsets.UTF_8,
                )
            }
        }
    }

    /** Detects all real available storage volumes on this device right now. */
    fun detectVolumes(safFolders: List<MountedSafFolder>): List<StorageVolumeInfo> {
        val perms = checkPermissionStatus()
        val volumes = mutableListOf<StorageVolumeInfo>()
        val seenPaths = mutableSetOf<String>()

        // 1. Primary Internal Shared Storage (/storage/emulated/0)
        val primaryDir = Environment.getExternalStorageDirectory()
        val primaryPath = runCatching { primaryDir.canonicalPath }.getOrDefault(primaryDir.absolutePath)
        seenPaths.add(primaryPath)
        val primaryStat = safeStat(primaryPath)
        val primaryCanWrite = perms.hasAllFilesAccess && runCatching { primaryDir.canRead() }.getOrDefault(false)
        volumes.add(
            StorageVolumeInfo(
                id = "vol_internal",
                label = "Internal Storage",
                kind = StorageVolumeKind.INTERNAL,
                rootPath = primaryPath,
                totalBytes = primaryStat.first,
                freeBytes = primaryStat.second,
                isWritable = primaryCanWrite,
                isRemovable = false,
                isMounted = Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED,
                needsPermission = !perms.hasAllFilesAccess,
                description = if (perms.hasAllFilesAccess) "Direct R/W · $primaryPath" else "Grant All Files Access to browse & modify",
            ),
        )

        // 2. Removable SD Cards & USB OTG via StorageManager
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        sm?.storageVolumes?.forEachIndexed { idx, sv ->
            if (sv.isPrimary) return@forEachIndexed
            val mounted = sv.state == Environment.MEDIA_MOUNTED || sv.state == Environment.MEDIA_MOUNTED_READ_ONLY
            if (!mounted) return@forEachIndexed

            val dir: File? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                sv.directory
            } else {
                // Best-effort extraction from getExternalFilesDirs on API 26-29
                extractLegacyRootForVolume(sv.uuid)
            }
            val resolvedPath = dir?.let { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }
                ?: return@forEachIndexed
            if (!seenPaths.add(resolvedPath)) return@forEachIndexed

            val stat = safeStat(resolvedPath)
            val rawLabel = sv.getDescription(context)?.takeIf { it.isNotBlank() } ?: "SD Card ${idx}"
            val isUsb = rawLabel.contains("usb", ignoreCase = true) || rawLabel.contains("otg", ignoreCase = true)
            val directWritable = perms.hasAllFilesAccess && sv.state == Environment.MEDIA_MOUNTED && dir.canWrite()
            val readable = dir.canRead()

            volumes.add(
                StorageVolumeInfo(
                    id = "vol_ext_${sv.uuid ?: idx}",
                    label = rawLabel,
                    kind = if (isUsb) StorageVolumeKind.USB else StorageVolumeKind.SD_CARD,
                    rootPath = resolvedPath,
                    totalBytes = stat.first,
                    freeBytes = stat.second,
                    isWritable = directWritable,
                    isRemovable = sv.isRemovable,
                    isMounted = true,
                    needsPermission = !perms.hasAllFilesAccess && !readable,
                    description = when {
                        directWritable -> "Direct R/W · $resolvedPath"
                        readable -> "Read-only · Mount via SAF to write"
                        else -> "Grant All Files Access or mount via SAF"
                    },
                ),
            )
        }

        // Also check context.getExternalFilesDirs(null) in case OEM hides a removable card from sv.directory
        context.getExternalFilesDirs(null)?.forEachIndexed { idx, appExtDir ->
            if (appExtDir == null) return@forEachIndexed
            val marker = "${File.separator}Android${File.separator}data"
            val rootPath = appExtDir.absolutePath.substringBefore(marker)
            if (rootPath.isBlank() || rootPath == appExtDir.absolutePath) return@forEachIndexed
            val canonical = runCatching { File(rootPath).canonicalPath }.getOrDefault(rootPath)
            if (!seenPaths.add(canonical)) return@forEachIndexed
            val rootFile = File(canonical)
            if (!rootFile.exists()) return@forEachIndexed
            val stat = safeStat(canonical)
            val directWritable = perms.hasAllFilesAccess && rootFile.canWrite()
            volumes.add(
                StorageVolumeInfo(
                    id = "vol_ext_dir_$idx",
                    label = "External SD #$idx",
                    kind = StorageVolumeKind.SD_CARD,
                    rootPath = canonical,
                    totalBytes = stat.first,
                    freeBytes = stat.second,
                    isWritable = directWritable,
                    isRemovable = true,
                    isMounted = true,
                    needsPermission = !perms.hasAllFilesAccess && !rootFile.canRead(),
                    description = if (directWritable) "Direct R/W · $canonical" else "Mount via SAF or grant All Files Access",
                ),
            )
        }

        // 3. App-Private Vault (always available, always R/W)
        val vaultStat = safeStat(vaultRoot.absolutePath)
        volumes.add(
            StorageVolumeInfo(
                id = "vol_vault",
                label = "ORBYN Vault",
                kind = StorageVolumeKind.VAULT,
                rootPath = vaultRoot.canonicalPath,
                totalBytes = vaultStat.first,
                freeBytes = vaultStat.second,
                isWritable = true,
                isRemovable = false,
                isMounted = true,
                needsPermission = false,
                description = "App-private encrypted sandbox · Always R/W",
            ),
        )

        // 4. Mounted SAF Folders (SD Cards, USB, Downloads, Drive, OEM folders)
        safFolders.forEach { saf ->
            volumes.add(
                StorageVolumeInfo(
                    id = "vol_saf_${saf.uriString.hashCode()}",
                    label = saf.displayName,
                    kind = StorageVolumeKind.SAF,
                    rootPath = saf.uriString,
                    totalBytes = 0L,
                    freeBytes = 0L,
                    isWritable = true,
                    isRemovable = false,
                    isMounted = true,
                    needsPermission = false,
                    safTreeUriString = saf.uriString,
                    description = "Persistable SAF tree · Read/Write",
                ),
            )
        }

        // 5. Read-only System Inspector (/system)
        val sysDir = File("/system")
        if (sysDir.exists() && sysDir.canRead()) {
            val sysStat = safeStat("/system")
            volumes.add(
                StorageVolumeInfo(
                    id = "vol_system",
                    label = "System (RO)",
                    kind = StorageVolumeKind.SYSTEM_RO,
                    rootPath = sysDir.canonicalPath,
                    totalBytes = sysStat.first,
                    freeBytes = sysStat.second,
                    isWritable = false,
                    isRemovable = false,
                    isMounted = true,
                    needsPermission = false,
                    description = "Android OS partition · Read-only on non-rooted devices",
                ),
            )
        }

        return volumes
    }

    private fun extractLegacyRootForVolume(uuid: String?): File? {
        if (uuid.isNullOrBlank()) return null
        val candidate = File("/storage/$uuid")
        return if (candidate.exists()) candidate else null
    }

    private fun safeStat(path: String): Pair<Long, Long> {
        return runCatching {
            val stat = StatFs(path)
            stat.totalBytes.coerceAtLeast(0L) to stat.availableBytes.coerceAtLeast(0L)
        }.getOrDefault(0L to 0L)
    }

    fun getShareableUri(item: OrbynItem): Uri? {
        return when {
            item.absolutePath != null -> {
                val file = File(item.absolutePath)
                if (file.exists()) {
                    runCatching { FileProvider.getUriForFile(context, authority, file) }.getOrNull()
                } else null
            }
            item.contentUriString != null -> Uri.parse(item.contentUriString)
            else -> null
        }
    }

    /** Instant, non-blocking single-directory listing for exploring any volume including huge SD cards. */
    fun listDirectory(
        volume: StorageVolumeInfo,
        currentPath: String,
        bookmarks: Set<String>,
    ): List<OrbynItem> {
        return if (volume.kind == StorageVolumeKind.SAF && volume.safTreeUriString != null) {
            listSafDirectory(volume, currentPath, bookmarks)
        } else {
            val targetDir = File(currentPath).takeIf { it.exists() && it.isDirectory }
                ?: File(volume.rootPath)
            val children = runCatching { targetDir.listFiles() }.getOrNull() ?: return emptyList()
            children.map { file -> fileToOrbynItem(file, volume, bookmarks, computeSnippet = false) }
        }
    }

    private fun listSafDirectory(
        volume: StorageVolumeInfo,
        currentPath: String,
        bookmarks: Set<String>,
    ): List<OrbynItem> {
        val treeUri = Uri.parse(volume.safTreeUriString!!)
        val parentDocId = runCatching {
            if (currentPath == volume.safTreeUriString) {
                DocumentsContract.getTreeDocumentId(treeUri)
            } else {
                DocumentsContract.getDocumentId(Uri.parse(currentPath))
            }
        }.getOrElse { DocumentsContract.getTreeDocumentId(treeUri) }

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_FLAGS,
        )
        val out = mutableListOf<OrbynItem>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val docId = c.getString(0) ?: continue
                    val name = c.getString(1) ?: "Untitled"
                    val mime = c.getString(2) ?: "application/octet-stream"
                    val size = if (c.isNull(3)) 0L else c.getLong(3)
                    val modified = if (c.isNull(4)) 0L else c.getLong(4)
                    val flags = if (c.isNull(5)) 0 else c.getInt(5)
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val uriStr = docUri.toString()
                    val ext = if (isDir) "" else name.substringAfterLast('.', "").uppercase(Locale.US)
                    val writable = (flags and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0 ||
                        (flags and DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE) != 0

                    out.add(
                        OrbynItem(
                            id = uriStr,
                            name = name,
                            volumeId = volume.id,
                            volumeKind = StorageVolumeKind.SAF,
                            parentPath = currentPath,
                            isFolder = isDir,
                            isHidden = name.startsWith("."),
                            extension = ext,
                            mimeType = mime,
                            sizeBytes = if (isDir) 0L else size,
                            sizeLabel = if (isDir) "Folder" else formatFileSize(size),
                            modifiedMillis = modified,
                            modifiedLabel = formatRelativeTime(modified),
                            modifiedDateFull = formatFullDate(modified),
                            createdDateFull = formatFullDate(modified),
                            category = classifyCategory(ext, mime, volume.label),
                            isBookmarked = uriStr in bookmarks,
                            itemCount = 0,
                            previewKind = classifyPreview(ext, mime),
                            accessLabel = if (writable) "r/w" else "r/-",
                            isWritable = writable,
                            isLocal = false,
                            sourceLabel = volume.label,
                            contentUriString = uriStr,
                            safTreeUriString = volume.safTreeUriString,
                        ),
                    )
                }
            }
        }
        return out
    }

    /** Bounded smart index across Vault, Internal (if permitted), SD cards (if permitted), and SAF trees. */
    fun scanBoundedIndex(
        volumes: List<StorageVolumeInfo>,
        bookmarks: Set<String>,
        maxItemsTotal: Int = 1500,
    ): List<OrbynItem> {
        val results = mutableListOf<OrbynItem>()
        val seenIds = mutableSetOf<String>()

        fun addUnique(item: OrbynItem) {
            if (seenIds.add(item.id)) results.add(item)
        }

        // Always index Vault completely first
        volumes.filter { it.kind == StorageVolumeKind.VAULT }.forEach { vol ->
            walkFilesystemBounded(
                dir = File(vol.rootPath),
                volume = vol,
                bookmarks = bookmarks,
                maxDepth = 5,
                maxItems = 500,
                currentDepth = 0,
                onItem = ::addUnique,
                currentCount = { results.size },
            )
        }

        // Index Internal & removable SD cards smartly (skip huge OS cache dirs)
        volumes.filter {
            (it.kind == StorageVolumeKind.INTERNAL || it.kind == StorageVolumeKind.SD_CARD || it.kind == StorageVolumeKind.USB) &&
                !it.needsPermission
        }.forEach { vol ->
            val root = File(vol.rootPath)
            if (root.exists() && root.canRead()) {
                val cap = (maxItemsTotal - results.size).coerceAtLeast(0)
                if (cap > 0) {
                    walkFilesystemBounded(
                        dir = root,
                        volume = vol,
                        bookmarks = bookmarks,
                        maxDepth = 3,
                        maxItems = results.size + 450,
                        currentDepth = 0,
                        onItem = ::addUnique,
                        currentCount = { results.size },
                    )
                }
            }
        }

        // Shallow index SAF mounted folders
        volumes.filter { it.kind == StorageVolumeKind.SAF && it.safTreeUriString != null }.forEach { vol ->
            walkSafBounded(
                volume = vol,
                bookmarks = bookmarks,
                maxDepth = 2,
                maxItems = maxItemsTotal,
                onItem = ::addUnique,
                currentCount = { results.size },
            )
        }

        return results
    }

    private fun walkFilesystemBounded(
        dir: File,
        volume: StorageVolumeInfo,
        bookmarks: Set<String>,
        maxDepth: Int,
        maxItems: Int,
        currentDepth: Int,
        onItem: (OrbynItem) -> Unit,
        currentCount: () -> Int,
    ) {
        if (currentDepth > maxDepth || currentCount() >= maxItems) return
        val name = dir.name
        if (currentDepth > 0 && name in SKIP_INDEX_DIRS) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (file in children) {
            if (currentCount() >= maxItems) return
            val item = fileToOrbynItem(
                file = file,
                volume = volume,
                bookmarks = bookmarks,
                computeSnippet = volume.kind == StorageVolumeKind.VAULT,
            )
            onItem(item)
            if (file.isDirectory && !file.name.startsWith(".")) {
                walkFilesystemBounded(file, volume, bookmarks, maxDepth, maxItems, currentDepth + 1, onItem, currentCount)
            }
        }
    }

    private fun walkSafBounded(
        volume: StorageVolumeInfo,
        bookmarks: Set<String>,
        maxDepth: Int,
        maxItems: Int,
        onItem: (OrbynItem) -> Unit,
        currentCount: () -> Int,
    ) {
        val treeUri = Uri.parse(volume.safTreeUriString ?: return)
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val visited = mutableSetOf<String>()

        fun walk(docUriStr: String, depth: Int) {
            if (depth > maxDepth || currentCount() >= maxItems || !visited.add(docUriStr)) return
            val entries = listSafDirectory(volume, docUriStr, bookmarks)
            for (item in entries) {
                if (currentCount() >= maxItems) return
                onItem(item)
                if (item.isFolder && item.contentUriString != null) {
                    walk(item.contentUriString, depth + 1)
                }
            }
        }
        walk(volume.safTreeUriString, 0)
    }

    private fun fileToOrbynItem(
        file: File,
        volume: StorageVolumeInfo,
        bookmarks: Set<String>,
        computeSnippet: Boolean,
    ): OrbynItem {
        val isDir = file.isDirectory
        val ext = if (isDir) "" else file.extension.uppercase(Locale.US)
        val mime = if (isDir) "inode/directory" else guessMimeType(file.name)
        val modified = file.lastModified()
        val canRead = runCatching { file.canRead() }.getOrDefault(false)
        val canWrite = volume.isWritable && runCatching { file.canWrite() }.getOrDefault(false)
        val perm = when {
            canRead && canWrite -> "r/w"
            canRead -> "r/-"
            else -> "-/-"
        }
        val sizeBytes = if (isDir) 0L else runCatching { file.length() }.getOrDefault(0L)
        val itemCount = if (isDir) (runCatching { file.list()?.size }.getOrNull() ?: 0) else 0
        val snippet = if (computeSnippet && !isDir && isTextLike(ext) && sizeBytes in 1..64_000L) {
            runCatching {
                file.readText(Charsets.UTF_8).replace(Regex("\\s+"), " ").trim().take(180)
            }.getOrDefault("")
        } else {
            ""
        }
        val absPath = file.absolutePath
        return OrbynItem(
            id = absPath,
            name = file.name,
            volumeId = volume.id,
            volumeKind = volume.kind,
            parentPath = file.parent ?: volume.rootPath,
            isFolder = isDir,
            isHidden = file.name.startsWith("."),
            extension = ext,
            mimeType = mime,
            sizeBytes = sizeBytes,
            sizeLabel = if (isDir) "$itemCount items" else formatFileSize(sizeBytes),
            modifiedMillis = modified,
            modifiedLabel = formatRelativeTime(modified),
            modifiedDateFull = formatFullDate(modified),
            createdDateFull = formatFullDate(modified),
            category = classifyCategory(ext, mime, file.parent ?: ""),
            isBookmarked = absPath in bookmarks,
            itemCount = itemCount,
            previewKind = classifyPreview(ext, mime),
            searchSnippet = snippet,
            accessLabel = perm,
            isWritable = canWrite,
            isLocal = true,
            sourceLabel = volume.label,
            absolutePath = absPath,
        )
    }

    fun resolveSafTreeDisplayName(treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Mounted Folder" }
            ?: "Mounted Folder"
    }

    fun computeStorageBreakdown(
        items: List<OrbynItem>,
        volumes: List<StorageVolumeInfo>,
    ): StorageBreakdown {
        val internalVol = volumes.firstOrNull { it.kind == StorageVolumeKind.INTERNAL }
        val sdVol = volumes.firstOrNull { it.kind == StorageVolumeKind.SD_CARD || it.kind == StorageVolumeKind.USB }
        val fallbackStat = safeStat(Environment.getDataDirectory().path)

        val total = internalVol?.totalBytes?.takeIf { it > 0L } ?: fallbackStat.first.coerceAtLeast(1L)
        val free = internalVol?.freeBytes ?: fallbackStat.second
        val used = (total - free).coerceAtLeast(0L)

        var media = 0L
        var docs = 0L
        var archives = 0L
        var other = 0L
        items.filter { !it.isFolder }.forEach { item ->
            when (item.category) {
                FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.AUDIO -> media += item.sizeBytes
                FileCategory.DOCUMENTS -> docs += item.sizeBytes
                FileCategory.ARCHIVES -> archives += item.sizeBytes
                else -> other += item.sizeBytes
            }
        }
        return StorageBreakdown(
            deviceUsedBytes = used,
            deviceTotalBytes = total,
            deviceFreeBytes = free,
            sdUsedBytes = sdVol?.usedBytes ?: 0L,
            sdTotalBytes = sdVol?.totalBytes ?: 0L,
            sdFreeBytes = sdVol?.freeBytes ?: 0L,
            hasSdCard = sdVol != null,
            mediaBytes = media,
            docsBytes = docs,
            archiveBytes = archives,
            otherBytes = other,
            totalIndexedBytes = media + docs + archives + other,
        )
    }

    /** Real category distribution counts for the dot-matrix chart. */
    fun computeCategoryDistribution(items: List<OrbynItem>): List<Pair<String, Int>> {
        val files = items.filter { !it.isFolder }
        return listOf(
            "Img" to files.count { it.category == FileCategory.IMAGES },
            "Vid" to files.count { it.category == FileCategory.VIDEOS },
            "Aud" to files.count { it.category == FileCategory.AUDIO },
            "Doc" to files.count { it.category == FileCategory.DOCUMENTS },
            "Dl" to files.count { it.category == FileCategory.DOWNLOADS },
            "Zip" to files.count { it.category == FileCategory.ARCHIVES },
            "Apk" to files.count { it.category == FileCategory.APKS },
        )
    }

    // --- Real Multi-Volume CRUD ---

    fun createFolder(volume: StorageVolumeInfo, parentPath: String, name: String): String {
        val cleanName = sanitizeName(name)
        if (volume.kind == StorageVolumeKind.SAF && volume.safTreeUriString != null) {
            val treeUri = Uri.parse(volume.safTreeUriString)
            val parentUri = resolveSafParentUri(treeUri, parentPath)
            val created = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                cleanName,
            ) ?: error("SAF provider refused folder creation")
            return created.toString()
        }
        require(volume.isWritable) { "${volume.label} is read-only. Grant permission or mount via SAF." }
        val parent = File(parentPath).apply { if (!exists()) mkdirs() }
        val target = uniqueFile(parent, cleanName, isFolder = true)
        if (!target.mkdirs()) error("Permission denied creating '$cleanName' on ${volume.label}")
        return target.absolutePath
    }

    fun createTextFile(volume: StorageVolumeInfo, parentPath: String, name: String, content: String): String {
        val cleanName = sanitizeName(name).let { if (it.contains('.')) it else "$it.md" }
        if (volume.kind == StorageVolumeKind.SAF && volume.safTreeUriString != null) {
            val treeUri = Uri.parse(volume.safTreeUriString)
            val parentUri = resolveSafParentUri(treeUri, parentPath)
            val mime = guessMimeType(cleanName)
            val created = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                mime,
                cleanName,
            ) ?: error("SAF provider refused file creation")
            context.contentResolver.openOutputStream(created, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            return created.toString()
        }
        require(volume.isWritable) { "${volume.label} is read-only." }
        val parent = File(parentPath).apply { if (!exists()) mkdirs() }
        val target = uniqueFile(parent, cleanName, isFolder = false)
        target.writeText(content, Charsets.UTF_8)
        return target.absolutePath
    }

    fun saveTextContent(item: OrbynItem, newContent: String) {
        when {
            item.absolutePath != null -> {
                val f = File(item.absolutePath)
                if (!f.canWrite() && !item.isWritable) error("File is read-only")
                f.writeText(newContent, Charsets.UTF_8)
            }
            item.contentUriString != null -> {
                val uri = Uri.parse(item.contentUriString)
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(newContent.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot write to document")
            }
        }
    }

    fun readTextContent(item: OrbynItem, maxBytes: Int = 128_000): String {
        val stream = when {
            item.absolutePath != null -> FileInputStream(File(item.absolutePath))
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        } ?: return ""
        return stream.use { input ->
            val buf = ByteArray(maxBytes)
            val read = input.read(buf)
            if (read <= 0) "" else String(buf, 0, read, Charsets.UTF_8)
        }
    }

    fun importUriIntoDestination(
        sourceUri: Uri,
        volume: StorageVolumeInfo,
        targetParentPath: String,
    ): String {
        var displayName = "imported_file"
        var mimeType = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"
        context.contentResolver.query(
            sourceUri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { c ->
            if (c.moveToFirst()) {
                displayName = c.getString(0)?.takeIf { it.isNotBlank() } ?: displayName
            }
        }
        val safeName = sanitizeName(displayName)

        if (volume.kind == StorageVolumeKind.SAF && volume.safTreeUriString != null) {
            val treeUri = Uri.parse(volume.safTreeUriString)
            val parentUri = resolveSafParentUri(treeUri, targetParentPath)
            val created = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                mimeType,
                safeName,
            ) ?: error("SAF provider refused import")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                context.contentResolver.openOutputStream(created)?.use { output ->
                    input.copyTo(output)
                }
            }
            return created.toString()
        }

        val parentDir = if (volume.isWritable) File(targetParentPath) else File(vaultRoot, "Downloads")
        parentDir.mkdirs()
        val dest = uniqueFile(parentDir, safeName, isFolder = false)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BufferedOutputStream(FileOutputStream(dest)).use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open selected file")
        return dest.absolutePath
    }

    fun renameItem(item: OrbynItem, newName: String): String {
        val clean = sanitizeName(newName)
        return when {
            item.absolutePath != null -> {
                val src = File(item.absolutePath)
                val dest = File(src.parentFile, clean)
                if (dest.exists()) error("$clean already exists")
                if (!src.renameTo(dest)) error("Rename failed (check volume permissions)")
                dest.absolutePath
            }
            item.contentUriString != null -> {
                val renamed = DocumentsContract.renameDocument(
                    context.contentResolver,
                    Uri.parse(item.contentUriString),
                    clean,
                ) ?: error("Provider refused rename")
                renamed.toString()
            }
            else -> error("Unsupported item")
        }
    }

    /** Real copy supporting cross-volume transfer (Internal <-> SD Card <-> Vault <-> SAF). */
    fun copyItemToPath(item: OrbynItem, destDirPath: String): File {
        val destDir = File(destDirPath).apply { if (!exists()) mkdirs() }
        if (item.absolutePath != null) {
            val src = File(item.absolutePath)
            val dest = uniqueFile(destDir, src.name, src.isDirectory)
            if (src.isDirectory) {
                if (dest.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
                    error("Cannot copy a folder into itself")
                }
                src.copyRecursively(dest, overwrite = false)
            } else {
                src.copyTo(dest, overwrite = false)
            }
            return dest
        }
        if (item.contentUriString != null && !item.isFolder) {
            val dest = uniqueFile(destDir, sanitizeName(item.name), isFolder = false)
            context.contentResolver.openInputStream(Uri.parse(item.contentUriString))?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: error("Could not read SAF file")
            return dest
        }
        error("Copy is supported for filesystem files/folders and SAF files")
    }

    /** Real move supporting cross-volume transfer (atomic rename on same volume, copy+delete cross-volume). */
    fun moveItemToPath(item: OrbynItem, destDirPath: String): String {
        val destDir = File(destDirPath).apply { if (!exists()) mkdirs() }
        if (item.absolutePath != null) {
            val src = File(item.absolutePath)
            val dest = uniqueFile(destDir, src.name, src.isDirectory)
            if (src.isDirectory && dest.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
                error("Cannot move a folder into itself")
            }
            if (!src.renameTo(dest)) {
                if (src.isDirectory) src.copyRecursively(dest, overwrite = false) else src.copyTo(dest, overwrite = false)
                src.deleteRecursively()
            }
            return dest.absolutePath
        }
        val copied = copyItemToPath(item, destDirPath)
        deleteItem(item)
        return copied.absolutePath
    }

    fun deleteItem(item: OrbynItem) {
        when {
            item.absolutePath != null -> {
                val f = File(item.absolutePath)
                if (f.exists() && !f.deleteRecursively()) error("Failed to delete ${item.name}")
            }
            item.contentUriString != null -> {
                val ok = DocumentsContract.deleteDocument(
                    context.contentResolver,
                    Uri.parse(item.contentUriString),
                )
                if (!ok) error("Provider refused delete")
            }
        }
    }

    fun createZipArchive(item: OrbynItem): File {
        val fallbackDir = File(vaultRoot, "Archives").apply { mkdirs() }
        val src = if (item.absolutePath != null) {
            File(item.absolutePath)
        } else {
            copyItemToPath(item, fallbackDir.absolutePath)
        }
        val outDir = if (src.parentFile?.canWrite() == true && item.isWritable) {
            src.parentFile!!
        } else {
            fallbackDir
        }
        val zipBase = src.nameWithoutExtension.ifBlank { src.name }
        val zipFile = uniqueFile(outDir, "$zipBase.zip", isFolder = false)

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            fun addEntry(file: File, entryName: String) {
                if (file.isDirectory) {
                    val children = file.listFiles().orEmpty()
                    if (children.isEmpty()) {
                        zos.putNextEntry(ZipEntry("$entryName/"))
                        zos.closeEntry()
                    } else {
                        children.forEach { child -> addEntry(child, "$entryName/${child.name}") }
                    }
                } else {
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            addEntry(src, src.name)
        }
        return zipFile
    }

    fun listZipEntries(item: OrbynItem): List<Pair<String, Long>> {
        return listZipEntriesDetailed(item).map { it.name to it.sizeBytes }
    }

    fun listZipEntriesDetailed(item: OrbynItem, maxEntries: Int = 500): List<ZipEntryDetail> {
        val out = mutableListOf<ZipEntryDetail>()
        if (item.absolutePath != null) {
            ZipFile(File(item.absolutePath)).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements() && out.size < maxEntries) {
                    val e = entries.nextElement()
                    out.add(
                        ZipEntryDetail(
                            name = e.name,
                            sizeBytes = e.size.coerceAtLeast(0L),
                            compressedBytes = e.compressedSize.coerceAtLeast(0L),
                            isDirectory = e.isDirectory,
                        ),
                    )
                }
            }
        } else if (item.contentUriString != null) {
            context.contentResolver.openInputStream(Uri.parse(item.contentUriString))?.use { stream ->
                ZipInputStream(BufferedInputStream(stream)).use { zis ->
                    var e = zis.nextEntry
                    while (e != null && out.size < maxEntries) {
                        out.add(
                            ZipEntryDetail(
                                name = e.name,
                                sizeBytes = e.size.coerceAtLeast(0L),
                                compressedBytes = e.compressedSize.coerceAtLeast(0L),
                                isDirectory = e.isDirectory,
                            ),
                        )
                        e = zis.nextEntry
                    }
                }
            }
        }
        return out
    }

    fun readZipEntryBytes(item: OrbynItem, entryName: String, maxBytes: Int = 256_000): ByteArray? {
        if (item.absolutePath != null) {
            ZipFile(File(item.absolutePath)).use { zf ->
                val entry = zf.getEntry(entryName) ?: return null
                zf.getInputStream(entry).use { input ->
                    return input.readNBytesCompat(maxBytes)
                }
            }
        } else if (item.contentUriString != null) {
            context.contentResolver.openInputStream(Uri.parse(item.contentUriString))?.use { stream ->
                ZipInputStream(BufferedInputStream(stream)).use { zis ->
                    var e = zis.nextEntry
                    while (e != null) {
                        if (e.name == entryName) return zis.readNBytesCompat(maxBytes)
                        e = zis.nextEntry
                    }
                }
            }
        }
        return null
    }

    fun extractSingleZipEntry(item: OrbynItem, entryName: String): File {
        val fallbackDir = File(vaultRoot, "Archives/${item.name.substringBeforeLast('.').ifBlank { "extracted" }}").apply { mkdirs() }
        val parentDir = if (item.absolutePath != null && item.isWritable) {
            File(item.parentPath, item.name.substringBeforeLast('.').ifBlank { "extracted" }).apply { mkdirs() }
                .takeIf { it.canWrite() } ?: fallbackDir
        } else {
            fallbackDir
        }
        val cleanLeaf = sanitizeName(entryName.substringAfterLast('/').ifBlank { "entry" })
        val outFile = uniqueFile(parentDir, cleanLeaf, isFolder = false)
        val rawStream = when {
            item.absolutePath != null -> FileInputStream(File(item.absolutePath))
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        } ?: error("Cannot open archive")

        rawStream.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var e = zis.nextEntry
                while (e != null) {
                    if (e.name == entryName && !e.isDirectory) {
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                        return outFile
                    }
                    e = zis.nextEntry
                }
            }
        }
        error("Entry not found inside archive")
    }

    private fun java.io.InputStream.readNBytesCompat(maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = this.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    fun extractZipArchive(item: OrbynItem): File {
        val fallbackDir = File(vaultRoot, "Archives").apply { mkdirs() }
        val parentDir = if (item.absolutePath != null && item.isWritable) {
            File(item.parentPath).takeIf { it.canWrite() } ?: fallbackDir
        } else {
            fallbackDir
        }
        val targetDir = uniqueFile(parentDir, item.name.substringBeforeLast('.').ifBlank { "extracted" }, isFolder = true)
        targetDir.mkdirs()
        val canonicalTarget = targetDir.canonicalPath

        val rawStream = when {
            item.absolutePath != null -> FileInputStream(File(item.absolutePath))
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        } ?: error("Cannot open archive")

        rawStream.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(targetDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalTarget + File.separator) &&
                        outFile.canonicalPath != canonicalTarget
                    ) {
                        error("Blocked unsafe ZIP entry path: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return targetDir
    }

    fun computeSha256(item: OrbynItem): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = when {
            item.absolutePath != null -> FileInputStream(File(item.absolutePath))
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        } ?: return "Unavailable"
        stream.use { input ->
            val buf = ByteArray(16 * 1024)
            var n = input.read(buf)
            while (n > 0) {
                digest.update(buf, 0, n)
                n = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun scanDuplicates(items: List<OrbynItem>): List<DuplicateSet> {
        val candidates = items
            .filter { !it.isFolder && it.isLocal && it.isWritable && it.sizeBytes in 1L..200_000_000L }
            .groupBy { it.sizeBytes }
            .filter { it.value.size > 1 }

        val byHash = mutableMapOf<String, MutableList<OrbynItem>>()
        candidates.values.forEach { sameSizeList ->
            sameSizeList.forEach { item ->
                val hash = runCatching { computeSha256(item) }.getOrNull() ?: return@forEach
                byHash.getOrPut(hash) { mutableListOf() }.add(item)
            }
        }
        return byHash
            .filter { it.value.size > 1 }
            .map { (hash, dupItems) ->
                DuplicateSet(
                    hash = hash,
                    sizeBytes = dupItems.first().sizeBytes,
                    items = dupItems.sortedBy { it.modifiedMillis },
                )
            }
            .sortedByDescending { it.reclaimableBytes }
    }

    private fun resolveSafParentUri(treeUri: Uri, parentPath: String): Uri {
        val docId = runCatching {
            if (parentPath == treeUri.toString()) {
                DocumentsContract.getTreeDocumentId(treeUri)
            } else {
                DocumentsContract.getDocumentId(Uri.parse(parentPath))
            }
        }.getOrElse { DocumentsContract.getTreeDocumentId(treeUri) }
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    }

    private fun uniqueFile(parent: File, desiredName: String, isFolder: Boolean): File {
        var candidate = File(parent, desiredName)
        if (!candidate.exists()) return candidate
        val base = if (isFolder || !desiredName.contains('.')) desiredName else desiredName.substringBeforeLast('.')
        val ext = if (isFolder || !desiredName.contains('.')) "" else ".${desiredName.substringAfterLast('.')}"
        var idx = 1
        while (candidate.exists()) {
            candidate = File(parent, "${base}_$idx$ext")
            idx++
        }
        return candidate
    }

    private fun sanitizeName(raw: String): String {
        return raw.trim()
            .replace('/', '_')
            .replace('\\', '_')
            .replace('\u0000', '_')
            .ifBlank { "Untitled" }
    }

    companion object {
        private val SKIP_INDEX_DIRS = setOf("data", "obb", ".thumbnails", ".cache", "cache")

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
                bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
                else -> "$bytes B"
            }
        }

        fun formatRelativeTime(millis: Long): String {
            if (millis <= 0L) return "—"
            val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
            val minutes = diff / 60_000L
            val hours = diff / 3_600_000L
            val days = diff / 86_400_000L
            return when {
                minutes < 1 -> "Just now"
                minutes < 60 -> "${minutes}m ago"
                hours < 24 -> "${hours}h ago"
                days == 1L -> "Yesterday"
                days < 7 -> "${days}d ago"
                else -> SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
            }
        }

        fun formatFullDate(millis: Long): String {
            if (millis <= 0L) return "Unknown"
            return SimpleDateFormat("MMM d, yyyy · hh:mm a", Locale.US).format(Date(millis))
        }

        fun guessMimeType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            return when (ext) {
                "kt", "kts" -> "text/x-kotlin"
                "sql" -> "application/sql"
                "md" -> "text/markdown"
                "json" -> "application/json"
                "xml" -> "application/xml"
                "csv" -> "text/csv"
                "apk" -> "application/vnd.android.package-archive"
                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            }
        }

        fun isTextLike(ext: String): Boolean = ext.uppercase(Locale.US) in setOf(
            "TXT", "MD", "MARKDOWN", "KT", "KTS", "JAVA", "SQL", "JSON", "JSONL", "XML", "CSV", "TSV", "LOG",
            "YAML", "YML", "PY", "JS", "JSX", "TS", "TSX", "HTML", "HTM", "CSS", "SCSS", "SH", "BASH",
            "GRADLE", "TOML", "CONF", "CFG", "INI", "ENV", "PROPS", "PROPERTIES", "C", "CPP", "CC", "H", "HPP",
            "GO", "RS", "RB", "PHP", "SWIFT", "DART", "VUE", "TEX", "SRT", "VTT", "SVG", "DIFF", "PATCH", "GITIGNORE",
            "LICENSE", "MAKEFILE", "DOCKERFILE", "NFO",
        )

        fun isOfficeDocument(ext: String): Boolean = ext.uppercase(Locale.US) in setOf(
            "DOCX", "XLSX", "PPTX", "ODT", "ODS", "ODP", "EPUB", "RTF",
        )

        fun isArchiveLike(ext: String): Boolean = ext.uppercase(Locale.US) in setOf(
            "ZIP", "JAR", "CBZ",
        )

        fun classifyCategory(ext: String, mime: String, parentPath: String): FileCategory {
            val upper = ext.uppercase(Locale.US)
            return when {
                upper == "APK" || upper == "XAPK" || mime == "application/vnd.android.package-archive" -> FileCategory.APKS
                parentPath.contains("Download", ignoreCase = true) && !mime.startsWith("image/") && !mime.startsWith("video/") -> FileCategory.DOWNLOADS
                mime.startsWith("image/") || upper in setOf("PNG", "JPG", "JPEG", "WEBP", "GIF", "BMP", "HEIC", "HEIF") -> FileCategory.IMAGES
                mime.startsWith("video/") || upper in setOf("MP4", "MKV", "MOV", "AVI", "WEBM", "3GP", "M4V", "FLV") -> FileCategory.VIDEOS
                mime.startsWith("audio/") || upper in setOf("MP3", "WAV", "M4A", "OGG", "FLAC", "AAC", "OPUS", "WMA", "AMR") -> FileCategory.AUDIO
                upper in setOf("ZIP", "RAR", "7Z", "TAR", "GZ", "BAK", "JAR", "CBZ") -> FileCategory.ARCHIVES
                else -> FileCategory.DOCUMENTS
            }
        }

        fun classifyPreview(ext: String, mime: String): PreviewKind {
            val upper = ext.uppercase(Locale.US)
            return when {
                upper == "APK" || mime == "application/vnd.android.package-archive" -> PreviewKind.APK
                upper == "PDF" || mime == "application/pdf" -> PreviewKind.PDF
                isOfficeDocument(upper) -> PreviewKind.DOCUMENT
                mime.startsWith("image/") || upper in setOf("PNG", "JPG", "JPEG", "WEBP", "GIF", "BMP", "HEIC", "HEIF") -> PreviewKind.IMAGE
                mime.startsWith("audio/") || upper in setOf("MP3", "WAV", "M4A", "OGG", "FLAC", "AAC", "OPUS", "AMR") -> PreviewKind.AUDIO
                mime.startsWith("video/") || upper in setOf("MP4", "MKV", "MOV", "WEBM", "AVI", "3GP", "M4V") -> PreviewKind.VIDEO
                isArchiveLike(upper) -> PreviewKind.ARCHIVE
                isTextLike(upper) || mime.startsWith("text/") || mime == "application/json" || mime == "application/xml" -> PreviewKind.CODE
                else -> PreviewKind.NONE
            }
        }
    }

    /** Stages a SAF content URI into cacheDir so native File APIs (PackageManager, ZipFile, etc.) can inspect it. */
    fun resolveReadableFile(item: OrbynItem, cacheSubdir: String = "viewer_stage"): File? {
        if (item.absolutePath != null) {
            val f = File(item.absolutePath)
            if (f.exists() && f.canRead()) return f
        }
        val uriStr = item.contentUriString ?: return null
        return runCatching {
            val dir = File(context.cacheDir, cacheSubdir).apply { mkdirs() }
            val safeName = sanitizeName(item.name)
            val staged = File(dir, "${item.id.hashCode()}_$safeName")
            if (!staged.exists() || staged.length() != item.sizeBytes) {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { input ->
                    BufferedOutputStream(FileOutputStream(staged)).use { output -> input.copyTo(output) }
                } ?: return null
            }
            staged
        }.getOrNull()
    }
}
