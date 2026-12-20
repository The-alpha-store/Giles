package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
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
 * Real filesystem, Storage Access Framework (SAF), ZIP archive,
 * SHA-256 checksum/duplicate scanner, and FileProvider engine for ORBYN.
 */
class OrbynFileEngine(private val context: Context) {

    val rootDir: File = File(context.filesDir, "orbyn_storage").apply {
        if (!exists()) mkdirs()
    }

    private val authority: String = "${context.packageName}.fileprovider"

    fun ensureDefaultDirectories() {
        val dirs = listOf("Documents", "Downloads", "Projects", "Images", "Audio", "Archives")
        val wasEmpty = rootDir.listFiles().isNullOrEmpty()
        dirs.forEach { name ->
            val f = File(rootDir, name)
            if (!f.exists()) f.mkdirs()
        }
        if (wasEmpty) {
            val readme = File(rootDir, "Documents/ORBYN_Guide.md")
            if (!readme.exists()) {
                readme.writeText(
                    """# ORBYN Local Workspace

This is a real file stored on your device inside:
${readme.absolutePath}

What works on real files:
- Create folders and create/edit text & code files
- Import any file, photo, PDF, or audio from your device
- Mount real external folders via Storage Access Framework (SD Card, Downloads, Drive)
- Copy, move, rename, delete, zip compress, and zip extract
- Inspect real PDFs, images, audio playback, code/text, video metadata, and SHA-256 checksums
- Scan for real byte-identical duplicate files using SHA-256
- Share or open with any installed Android app via FileProvider
""".trimIndent(),
                    Charsets.UTF_8,
                )
            }
        }
    }

    /** Safely resolves a relative ORBYN path inside rootDir, blocking path traversal. */
    fun resolveLocalFile(relativePath: String): File {
        val clean = relativePath.trimStart('/')
        val candidate = if (clean.isEmpty()) rootDir else File(rootDir, clean)
        val rootCanonical = rootDir.canonicalFile
        val targetCanonical = candidate.canonicalFile
        require(
            targetCanonical == rootCanonical ||
                targetCanonical.path.startsWith(rootCanonical.path + File.separator),
        ) { "Invalid path outside storage root" }
        return targetCanonical
    }

    fun relativePathOf(file: File): String {
        val rootCanonical = rootDir.canonicalPath
        val fileCanonical = file.canonicalPath
        if (fileCanonical == rootCanonical) return "/"
        return "/" + fileCanonical.removePrefix(rootCanonical).trimStart(File.separatorChar)
            .replace(File.separatorChar, '/')
    }

    fun getShareableUri(item: OrbynItem): Uri? {
        return when {
            item.absolutePath != null -> {
                val file = File(item.absolutePath)
                if (file.exists()) {
                    FileProvider.getUriForFile(context, authority, file)
                } else null
            }
            item.contentUriString != null -> Uri.parse(item.contentUriString)
            else -> null
        }
    }

    fun scanAllItems(
        bookmarks: Set<String>,
        safFolders: List<MountedSafFolder>,
    ): List<OrbynItem> {
        val results = mutableListOf<OrbynItem>()
        scanDirectoryRecursive(rootDir, bookmarks, results)
        safFolders.forEach { mounted ->
            runCatching { scanSafTree(mounted, bookmarks, results) }
        }
        return results
    }

    private fun scanDirectoryRecursive(
        dir: File,
        bookmarks: Set<String>,
        out: MutableList<OrbynItem>,
    ) {
        val children = dir.listFiles() ?: return
        val relParent = relativePathOf(dir)
        for (file in children) {
            val relPath = relativePathOf(file)
            val isDir = file.isDirectory
            val ext = if (isDir) "" else file.extension.uppercase(Locale.US)
            val mime = if (isDir) "inode/directory" else guessMimeType(file.name)
            val modified = file.lastModified()
            val snippet = if (!isDir && isTextLike(ext) && file.length() in 1..128_000L) {
                runCatching {
                    file.readText(Charsets.UTF_8).replace(Regex("\\s+"), " ").trim().take(180)
                }.getOrDefault("")
            } else {
                ""
            }
            val sizeBytes = if (isDir) 0L else file.length()
            val itemCount = if (isDir) (file.listFiles()?.size ?: 0) else 0

            out.add(
                OrbynItem(
                    id = relPath,
                    name = file.name,
                    volume = StorageVolume.INTERNAL,
                    parentPath = relParent,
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
                    category = classifyCategory(ext, mime, relParent),
                    isBookmarked = relPath in bookmarks,
                    itemCount = itemCount,
                    previewKind = classifyPreview(ext, mime),
                    searchSnippet = snippet,
                    accessLabel = "Read/Write",
                    isLocal = true,
                    sourceLabel = "Internal storage",
                    absolutePath = file.absolutePath,
                )
            )
            if (isDir) {
                scanDirectoryRecursive(file, bookmarks, out)
            }
        }
    }

    private fun scanSafTree(
        mounted: MountedSafFolder,
        bookmarks: Set<String>,
        out: MutableList<OrbynItem>,
    ) {
        val treeUri = Uri.parse(mounted.uriString)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val visited = mutableSetOf<String>()

        fun walk(parentDocId: String, depth: Int) {
            if (depth > 3 || !visited.add(parentDocId) || out.size > 2000) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val docId = c.getString(0) ?: continue
                    val name = c.getString(1) ?: "Untitled"
                    val mime = c.getString(2) ?: "application/octet-stream"
                    val size = if (c.isNull(3)) 0L else c.getLong(3)
                    val modified = if (c.isNull(4)) 0L else c.getLong(4)
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val uriStr = docUri.toString()
                    val ext = if (isDir) "" else name.substringAfterLast('.', "").uppercase(Locale.US)
                    val parentUriStr = if (parentDocId == rootDocId) mounted.uriString else {
                        DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId).toString()
                    }
                    out.add(
                        OrbynItem(
                            id = uriStr,
                            name = name,
                            volume = StorageVolume.MOUNTED,
                            parentPath = parentUriStr,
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
                            category = classifyCategory(ext, mime, mounted.displayName),
                            isBookmarked = uriStr in bookmarks,
                            itemCount = 0,
                            previewKind = classifyPreview(ext, mime),
                            searchSnippet = "",
                            accessLabel = "SAF Read/Write",
                            isLocal = false,
                            sourceLabel = mounted.displayName,
                            contentUriString = uriStr,
                            safTreeUriString = mounted.uriString,
                        )
                    )
                    if (isDir) {
                        walk(docId, depth + 1)
                    }
                }
            }
        }

        walk(rootDocId, 0)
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

    fun computeStorageBreakdown(items: List<OrbynItem>): StorageBreakdown {
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val total = stat?.totalBytes ?: 1L
        val free = stat?.availableBytes ?: 0L
        val used = (total - free).coerceAtLeast(0L)

        var media = 0L
        var docs = 0L
        var other = 0L
        items.filter { !it.isFolder && it.isLocal }.forEach { item ->
            when (item.category) {
                FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.AUDIO -> media += item.sizeBytes
                FileCategory.DOCUMENTS -> docs += item.sizeBytes
                else -> other += item.sizeBytes
            }
        }
        return StorageBreakdown(
            deviceUsedBytes = used,
            deviceTotalBytes = total,
            deviceFreeBytes = free,
            mediaBytes = media,
            docsBytes = docs,
            otherBytes = other,
            totalIndexedBytes = media + docs + other,
        )
    }

    // --- Real File Operations ---

    fun createFolder(parentRelPath: String, name: String): File {
        val cleanName = sanitizeName(name)
        val parent = resolveLocalFile(parentRelPath)
        val target = uniqueFile(parent, cleanName, isFolder = true)
        if (!target.mkdirs()) error("Could not create folder $cleanName")
        return target
    }

    fun createTextFile(parentRelPath: String, name: String, content: String): File {
        val cleanName = sanitizeName(name).let { if (it.contains('.')) it else "$it.md" }
        val parent = resolveLocalFile(parentRelPath)
        val target = uniqueFile(parent, cleanName, isFolder = false)
        target.writeText(content, Charsets.UTF_8)
        return target
    }

    fun saveTextContent(item: OrbynItem, newContent: String) {
        when {
            item.absolutePath != null -> {
                File(item.absolutePath).writeText(newContent, Charsets.UTF_8)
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

    fun importUriIntoLocal(sourceUri: Uri, targetRelParent: String): File {
        var displayName = "imported_file"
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
        val parent = resolveLocalFile(targetRelParent).apply { if (!exists()) mkdirs() }
        val safeName = sanitizeName(displayName)
        val dest = uniqueFile(parent, safeName, isFolder = false)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BufferedOutputStream(FileOutputStream(dest)).use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open selected file")
        return dest
    }

    fun renameItem(item: OrbynItem, newName: String): String {
        val clean = sanitizeName(newName)
        return when {
            item.absolutePath != null -> {
                val src = File(item.absolutePath)
                val dest = File(src.parentFile, clean)
                if (dest.exists()) error("$clean already exists")
                if (!src.renameTo(dest)) error("Rename failed")
                relativePathOf(dest)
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

    fun copyItem(item: OrbynItem, targetRelParent: String): File {
        val destDir = resolveLocalFile(targetRelParent).apply { if (!exists()) mkdirs() }
        if (item.absolutePath != null) {
            val src = File(item.absolutePath)
            val dest = uniqueFile(destDir, src.name, src.isDirectory)
            src.copyRecursively(dest, overwrite = false)
            return dest
        }
        if (item.contentUriString != null && !item.isFolder) {
            val dest = uniqueFile(destDir, sanitizeName(item.name), isFolder = false)
            context.contentResolver.openInputStream(Uri.parse(item.contentUriString))?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: error("Could not read SAF file")
            return dest
        }
        error("Copy is supported for local files/folders and SAF files")
    }

    fun moveLocalItem(item: OrbynItem, targetRelParent: String): String {
        val destDir = resolveLocalFile(targetRelParent).apply { if (!exists()) mkdirs() }
        if (item.absolutePath != null) {
            val src = File(item.absolutePath)
            val dest = uniqueFile(destDir, src.name, src.isDirectory)
            if (!src.renameTo(dest)) {
                src.copyRecursively(dest, overwrite = false)
                src.deleteRecursively()
            }
            return relativePathOf(dest)
        }
        val copied = copyItem(item, targetRelParent)
        deleteItem(item)
        return relativePathOf(copied)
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

    /** Creates a real .zip archive on disk compressing a file or directory recursively. */
    fun createZipArchive(item: OrbynItem): File {
        val src = if (item.absolutePath != null) File(item.absolutePath) else {
            copyItem(item, item.parentPath.takeIf { item.volume == StorageVolume.INTERNAL } ?: "/Archives")
        }
        val outDir = if (item.volume == StorageVolume.INTERNAL) src.parentFile ?: resolveLocalFile("/Archives") else resolveLocalFile("/Archives")
        if (!outDir.exists()) outDir.mkdirs()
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

    /** Lists real entries inside a .zip archive. */
    fun listZipEntries(item: OrbynItem): List<Pair<String, Long>> {
        val out = mutableListOf<Pair<String, Long>>()
        if (item.absolutePath != null) {
            ZipFile(File(item.absolutePath)).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements() && out.size < 100) {
                    val e = entries.nextElement()
                    out.add(e.name to e.size.coerceAtLeast(0L))
                }
            }
        } else if (item.contentUriString != null) {
            context.contentResolver.openInputStream(Uri.parse(item.contentUriString))?.use { stream ->
                ZipInputStream(BufferedInputStream(stream)).use { zis ->
                    var e = zis.nextEntry
                    while (e != null && out.size < 100) {
                        out.add(e.name to e.size.coerceAtLeast(0L))
                        e = zis.nextEntry
                    }
                }
            }
        }
        return out
    }

    /** Extracts a real .zip archive into a subfolder with Zip-Slip protection. */
    fun extractZipArchive(item: OrbynItem): File {
        val parentRel = if (item.volume == StorageVolume.INTERNAL) item.parentPath else "/Archives"
        val parentDir = resolveLocalFile(parentRel).apply { if (!exists()) mkdirs() }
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

    /** Computes a real SHA-256 hex digest of a file on disk or via SAF. */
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

    /** Scans real local files by size + SHA-256 digest to find genuine byte-identical duplicates. */
    fun scanDuplicates(items: List<OrbynItem>): List<DuplicateSet> {
        val candidates = items
            .filter { !it.isFolder && it.isLocal && it.sizeBytes > 0L }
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
                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            }
        }

        fun isTextLike(ext: String): Boolean = ext.uppercase(Locale.US) in setOf(
            "TXT", "MD", "KT", "KTS", "JAVA", "SQL", "JSON", "XML", "CSV", "LOG", "YAML", "YML", "PY", "JS", "TS", "HTML", "CSS", "SH", "GRADLE", "TOML",
        )

        fun classifyCategory(ext: String, mime: String, parentPath: String): FileCategory {
            val upper = ext.uppercase(Locale.US)
            return when {
                parentPath.contains("Downloads", ignoreCase = true) && mime != "image/jpeg" && mime != "image/png" -> FileCategory.DOWNLOADS
                mime.startsWith("image/") || upper in setOf("PNG", "JPG", "JPEG", "WEBP", "GIF", "BMP") -> FileCategory.IMAGES
                mime.startsWith("video/") || upper in setOf("MP4", "MKV", "MOV", "AVI", "WEBM") -> FileCategory.VIDEOS
                mime.startsWith("audio/") || upper in setOf("MP3", "WAV", "M4A", "OGG", "FLAC", "AAC") -> FileCategory.AUDIO
                upper in setOf("ZIP", "RAR", "7Z", "TAR", "GZ", "BAK") -> FileCategory.ARCHIVES
                else -> FileCategory.DOCUMENTS
            }
        }

        fun classifyPreview(ext: String, mime: String): PreviewKind {
            val upper = ext.uppercase(Locale.US)
            return when {
                upper == "PDF" || mime == "application/pdf" -> PreviewKind.PDF
                mime.startsWith("image/") || upper in setOf("PNG", "JPG", "JPEG", "WEBP", "GIF", "BMP") -> PreviewKind.IMAGE
                mime.startsWith("audio/") || upper in setOf("MP3", "WAV", "M4A", "OGG", "FLAC", "AAC") -> PreviewKind.AUDIO
                mime.startsWith("video/") || upper in setOf("MP4", "MKV", "MOV", "WEBM") -> PreviewKind.VIDEO
                upper == "ZIP" -> PreviewKind.ARCHIVE
                isTextLike(upper) || mime.startsWith("text/") -> PreviewKind.CODE
                else -> PreviewKind.NONE
            }
        }
    }
}
