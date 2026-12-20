package com.example.data

enum class StorageVolumeKind(val shortLabel: String) {
    VAULT("Vault"),
    INTERNAL("Internal"),
    SD_CARD("SD Card"),
    USB("USB OTG"),
    SYSTEM_RO("System"),
    SAF("SAF"),
}

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val kind: StorageVolumeKind,
    val rootPath: String,               // Absolute path for filesystem volumes, or SAF tree URI string
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val isWritable: Boolean = true,
    val isRemovable: Boolean = false,
    val isMounted: Boolean = true,
    val needsPermission: Boolean = false,
    val safTreeUriString: String? = null,
    val description: String = "",
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedPercent: Int
        get() = if (totalBytes <= 0L) 0 else ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
}

enum class FileCategory(val label: String) {
    ALL("All"),
    DOWNLOADS("Downloads"),
    DOCUMENTS("Documents"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    ARCHIVES("Archives"),
    APKS("APKs"),
}

enum class PreviewKind(val label: String) {
    CODE("Code / Text"),
    PDF("PDF"),
    DOCUMENT("Document"),
    IMAGE("Image"),
    AUDIO("Audio"),
    VIDEO("Video"),
    ARCHIVE("Archive"),
    APK("APK Installer"),
    NONE("File"),
}

enum class SortMode(val label: String) {
    MODIFIED("Modified"),
    NAME("Name"),
    SIZE("Size"),
}

enum class AccentKind {
    EMERALD,
    VIOLET,
    COBALT,
    CYAN,
    AMBER,
}

enum class ActivityCategory(val label: String) {
    ALL("All"),
    EDITS("Files"),
    SPACES("Spaces"),
    INDEX("System"),
}

data class OrbynItem(
    val id: String,                     // Absolute path for filesystem volumes, or SAF document URI string
    val name: String,
    val volumeId: String,
    val volumeKind: StorageVolumeKind,
    val parentPath: String,             // Absolute dir path (FS) or parent doc/tree URI (SAF)
    val isFolder: Boolean,
    val isHidden: Boolean = false,
    val extension: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val sizeLabel: String = "0 B",
    val modifiedMillis: Long = 0L,
    val modifiedLabel: String = "",
    val modifiedDateFull: String = "",
    val createdDateFull: String = "",
    val category: FileCategory = FileCategory.DOCUMENTS,
    val isBookmarked: Boolean = false,
    val itemCount: Int = 0,
    val previewKind: PreviewKind = PreviewKind.NONE,
    val searchSnippet: String = "",
    val accessLabel: String = "r/w",
    val isWritable: Boolean = true,
    val isLocal: Boolean = true,
    val sourceLabel: String = "Internal storage",
    val absolutePath: String? = null,
    val contentUriString: String? = null,
    val safTreeUriString: String? = null,
) {
    val fullPath: String
        get() = absolutePath ?: contentUriString ?: id
}

data class SpaceNote(
    val id: String,
    val spaceId: String,
    val title: String,
    val content: String,
    val updatedAtMillis: Long,
    val updatedLabel: String,
)

data class OrbynSpace(
    val id: String,
    val name: String,
    val shortName: String,
    val accentKind: AccentKind,
    val iconKey: String,
    val tags: List<String>,
    val linkedItemIds: List<String>,
    val notes: List<SpaceNote>,
)

data class MountedSafFolder(
    val uriString: String,
    val displayName: String,
    val addedAtMillis: Long,
)

data class ActivityEntry(
    val id: String,
    val title: String,
    val detail: String,
    val timestampMillis: Long,
    val timestampLabel: String,
    val category: ActivityCategory,
    val relatedItemId: String? = null,
    val relatedSpaceId: String? = null,
)

data class DuplicateSet(
    val hash: String,
    val sizeBytes: Long,
    val items: List<OrbynItem>,
) {
    val reclaimableBytes: Long
        get() = if (items.size > 1) sizeBytes * (items.size - 1) else 0L
}

data class ZipEntryDetail(
    val name: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean,
)

data class StorageBreakdown(
    val deviceUsedBytes: Long = 0L,
    val deviceTotalBytes: Long = 1L,
    val deviceFreeBytes: Long = 0L,
    val sdUsedBytes: Long = 0L,
    val sdTotalBytes: Long = 0L,
    val sdFreeBytes: Long = 0L,
    val hasSdCard: Boolean = false,
    val mediaBytes: Long = 0L,
    val docsBytes: Long = 0L,
    val archiveBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val totalIndexedBytes: Long = 0L,
) {
    val deviceUsedGb: Float get() = deviceUsedBytes.toFloat() / (1024f * 1024f * 1024f)
    val deviceTotalGb: Float get() = deviceTotalBytes.toFloat() / (1024f * 1024f * 1024f)
    val deviceFreeGb: Float get() = deviceFreeBytes.toFloat() / (1024f * 1024f * 1024f)
    val usedPercent: Int
        get() = ((deviceUsedBytes.toDouble() / deviceTotalBytes.coerceAtLeast(1L).toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    val sdUsedPercent: Int
        get() = if (sdTotalBytes <= 0L) 0 else ((sdUsedBytes.toDouble() / sdTotalBytes.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
}

data class ConsoleEntry(
    val id: String,
    val command: String,
    val status: String,         // "OK", "ERR", "INFO"
    val durationMs: Long,
    val summary: String,
    val jsonOutput: String,
    val timestampLabel: String,
    val isError: Boolean = false,
)

data class StoragePermissionStatus(
    val hasAllFilesAccess: Boolean,
    val needsLegacyRuntimePermission: Boolean,
    val sdkInt: Int,
)

data class OrbynDataState(
    val volumes: List<StorageVolumeInfo> = emptyList(),
    val permissionStatus: StoragePermissionStatus = StoragePermissionStatus(
        hasAllFilesAccess = false,
        needsLegacyRuntimePermission = false,
        sdkInt = 36,
    ),
    val indexedItems: List<OrbynItem> = emptyList(),
    val safFolders: List<MountedSafFolder> = emptyList(),
    val spaces: List<OrbynSpace> = emptyList(),
    val activities: List<ActivityEntry> = emptyList(),
    val bookmarks: Set<String> = emptySet(),
    val duplicates: List<DuplicateSet> = emptyList(),
    val storage: StorageBreakdown = StorageBreakdown(),
    val isScanning: Boolean = false,
    val lastIndexedMillis: Long = 0L,
    val userName: String = "Aria",
    val categoryDistribution: List<Pair<String, Int>> = emptyList(),
) {
    val indexedFileCount: Int get() = indexedItems.count { !it.isFolder }
    val totalDuplicateCount: Int get() = duplicates.sumOf { (it.items.size - 1).coerceAtLeast(0) }
    val totalReclaimableBytes: Long get() = duplicates.sumOf { it.reclaimableBytes }
    val items: List<OrbynItem> get() = indexedItems
}
