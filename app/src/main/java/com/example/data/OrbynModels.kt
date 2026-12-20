package com.example.data

enum class StorageVolume(val label: String, val rootLabel: String) {
    INTERNAL("Internal", "Internal"),
    MOUNTED("Mounted (SAF)", "SAF"),
}

enum class FileCategory(val label: String) {
    ALL("All"),
    DOWNLOADS("Downloads"),
    DOCUMENTS("Documents"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    ARCHIVES("Archives"),
}

enum class PreviewKind(val label: String) {
    CODE("Code / Text"),
    PDF("PDF"),
    IMAGE("Image"),
    AUDIO("Audio"),
    VIDEO("Video"),
    ARCHIVE("Archive"),
    NONE("File"),
}

enum class SortMode(val label: String) {
    MODIFIED("Modified"),
    NAME("Name"),
    SIZE("Size"),
}

enum class AccentKind {
    VIOLET,
    COBALT,
    CYAN,
}

enum class ActivityCategory(val label: String) {
    ALL("All"),
    EDITS("Files"),
    SPACES("Spaces"),
    INDEX("Index"),
}

data class OrbynItem(
    val id: String,              // Relative path for INTERNAL (e.g. "/Documents/file.txt") or SAF content:// URI string
    val name: String,
    val volume: StorageVolume,
    val parentPath: String,      // For INTERNAL: "/Documents" or "/"; for SAF: treeUri or display path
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
    val accessLabel: String = "Read/Write",
    val isLocal: Boolean = true,
    val sourceLabel: String = "Internal storage",
    val absolutePath: String? = null,
    val contentUriString: String? = null,
    val safTreeUriString: String? = null,
) {
    val fullPath: String
        get() = if (volume == StorageVolume.INTERNAL) {
            if (parentPath == "/") "/$name" else "$parentPath/$name"
        } else {
            id
        }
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

data class StorageBreakdown(
    val deviceUsedBytes: Long = 0L,
    val deviceTotalBytes: Long = 1L,
    val deviceFreeBytes: Long = 0L,
    val mediaBytes: Long = 0L,
    val docsBytes: Long = 0L,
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
}

data class OrbynDataState(
    val items: List<OrbynItem> = emptyList(),
    val safFolders: List<MountedSafFolder> = emptyList(),
    val spaces: List<OrbynSpace> = emptyList(),
    val activities: List<ActivityEntry> = emptyList(),
    val bookmarks: Set<String> = emptySet(),
    val duplicates: List<DuplicateSet> = emptyList(),
    val storage: StorageBreakdown = StorageBreakdown(),
    val isScanning: Boolean = false,
    val lastIndexedMillis: Long = 0L,
    val userName: String = "Aria",
) {
    val indexedFileCount: Int get() = items.count { !it.isFolder }
    val totalDuplicateCount: Int get() = duplicates.sumOf { (it.items.size - 1).coerceAtLeast(0) }
    val totalReclaimableBytes: Long get() = duplicates.sumOf { it.reclaimableBytes }
}
