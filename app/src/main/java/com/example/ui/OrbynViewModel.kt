package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccentKind
import com.example.data.ActivityCategory
import com.example.data.ActivityEntry
import com.example.data.ConsoleEntry
import com.example.data.DuplicateSet
import com.example.data.FileCategory
import com.example.data.OrbynConsoleEngine
import com.example.data.OrbynDataState
import com.example.data.OrbynDatabase
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.SortMode
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExplorerUiState(
    val volumeId: String = "vol_internal",
    val currentPath: String = "",
    val categoryFilter: FileCategory = FileCategory.ALL,
    val directoryFilter: String = "",
    val isGridMode: Boolean = false,
    val sortMode: SortMode = SortMode.MODIFIED,
    val showHidden: Boolean = false,
    val isSelectMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val rawEntries: List<OrbynItem> = emptyList(),
)

data class ClipboardState(
    val items: List<OrbynItem> = emptyList(),
    val isCut: Boolean = false,
) {
    val isNotEmpty: Boolean get() = items.isNotEmpty()
}

data class SearchUiState(
    val query: String = "",
    val activeFilter: FileCategory = FileCategory.ALL,
    val smartMatchEnabled: Boolean = true,
)

data class SearchResultBundle(
    val localMatches: List<OrbynItem> = emptyList(),
    val spaceMatches: List<OrbynSpace> = emptyList(),
    val mountedMatches: List<OrbynItem> = emptyList(),
    val elapsedMs: Long = 0L,
)

class OrbynViewModel(application: Application) : AndroidViewModel(application) {

    val db = OrbynDatabase(application)
    val fileEngine = OrbynFileEngine(application)
    private val consoleEngine = OrbynConsoleEngine(fileEngine)

    private val _isDarkTheme = MutableStateFlow(db.getPref(OrbynDatabase.PREF_DARK_THEME, "true") != "false")
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _data = MutableStateFlow(OrbynDataState())
    val data: StateFlow<OrbynDataState> = _data.asStateFlow()

    private val _explorer = MutableStateFlow(
        ExplorerUiState(showHidden = db.getPref(OrbynDatabase.PREF_SHOW_HIDDEN, "false") == "true"),
    )
    val explorer: StateFlow<ExplorerUiState> = _explorer.asStateFlow()

    private val _clipboard = MutableStateFlow(ClipboardState())
    val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _consoleEntries = MutableStateFlow<List<ConsoleEntry>>(
        listOf(
            ConsoleEntry(
                id = "boot_0",
                command = "system init",
                status = "OK",
                durationMs = 1L,
                summary = "ORBYN local command shell ready. Type 'help' or tap a quick command.",
                jsonOutput = """{ "mode": "direct_local", "mock_data": false, "hint": "volumes | ls | du | dup | mkdir <name>" }""",
                timestampLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
            ),
        ),
    )
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _activeSpaceId = MutableStateFlow<String?>(null)
    val activeSpaceId: StateFlow<String?> = _activeSpaceId.asStateFlow()

    private val _spacesQuery = MutableStateFlow("")
    val spacesQuery: StateFlow<String> = _spacesQuery.asStateFlow()

    private val _activityFilter = MutableStateFlow(ActivityCategory.ALL)
    val activityFilter: StateFlow<ActivityCategory> = _activityFilter.asStateFlow()

    private val _selectedGraphNodeId = MutableStateFlow<String?>(null)
    val selectedGraphNodeId: StateFlow<String?> = _selectedGraphNodeId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { fileEngine.ensureDefaultDirectories() }
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun activeVolume(): StorageVolumeInfo {
        val vols = _data.value.volumes
        return vols.firstOrNull { it.id == _explorer.value.volumeId }
            ?: vols.firstOrNull { it.kind == StorageVolumeKind.INTERNAL && !it.needsPermission }
            ?: vols.firstOrNull { it.kind == StorageVolumeKind.VAULT }
            ?: vols.firstOrNull()
            ?: StorageVolumeInfo(
                id = "vol_vault",
                label = "ORBYN Vault",
                kind = StorageVolumeKind.VAULT,
                rootPath = fileEngine.vaultRoot.absolutePath,
            )
    }

    /** Called on Activity resume or when SD card / USB media is mounted or ejected. */
    fun onSystemStorageChanged(reason: String? = null) {
        refreshAll(scanDuplicatesNow = false, showCompleteToast = false)
        if (!reason.isNullOrBlank()) {
            _toastMessage.value = reason
        }
    }

    fun refreshAll(scanDuplicatesNow: Boolean = false, showCompleteToast: Boolean = false) {
        viewModelScope.launch {
            _data.update { it.copy(isScanning = true) }
            val result = withContext(Dispatchers.IO) {
                val perms = fileEngine.checkPermissionStatus()
                val safFolders = db.loadMountedSaf()
                val volumes = fileEngine.detectVolumes(safFolders)
                val bookmarks = db.loadBookmarks()
                val indexedItems = fileEngine.scanBoundedIndex(volumes, bookmarks)
                val spaces = db.loadSpaces()
                val activities = db.loadActivities()
                val storage = fileEngine.computeStorageBreakdown(indexedItems, volumes)
                val dist = fileEngine.computeCategoryDistribution(indexedItems)
                val userName = db.getPref(OrbynDatabase.PREF_USER_NAME, "Aria")
                val duplicates = if (scanDuplicatesNow) fileEngine.scanDuplicates(indexedItems) else _data.value.duplicates
                if (scanDuplicatesNow) {
                    db.logActivity(
                        title = "Scanned storage & verified SHA-256",
                        detail = "${indexedItems.count { !it.isFolder }} indexed · ${duplicates.size} duplicate groups",
                        category = ActivityCategory.INDEX,
                    )
                }
                Triple(
                    OrbynDataState(
                        volumes = volumes,
                        permissionStatus = perms,
                        indexedItems = indexedItems,
                        safFolders = safFolders,
                        spaces = spaces,
                        activities = if (scanDuplicatesNow) db.loadActivities() else activities,
                        bookmarks = bookmarks,
                        duplicates = duplicates,
                        storage = storage,
                        isScanning = false,
                        lastIndexedMillis = System.currentTimeMillis(),
                        userName = userName,
                        categoryDistribution = dist,
                    ),
                    volumes,
                    bookmarks,
                )
            }
            val (newState, volumes, bookmarks) = result
            _data.value = newState

            if (_activeSpaceId.value == null || newState.spaces.none { it.id == _activeSpaceId.value }) {
                _activeSpaceId.value = newState.spaces.firstOrNull()?.id
            }
            if (_selectedGraphNodeId.value == null) {
                _selectedGraphNodeId.value = newState.spaces.firstOrNull()?.id
            }

            // Pick smart initial explorer volume (Internal if granted, else Vault)
            val currentExp = _explorer.value
            val matchedVol = volumes.firstOrNull { it.id == currentExp.volumeId }
                ?: volumes.firstOrNull { it.kind == StorageVolumeKind.INTERNAL && !it.needsPermission }
                ?: volumes.firstOrNull { it.kind == StorageVolumeKind.VAULT }
                ?: volumes.firstOrNull()

            if (matchedVol != null) {
                val targetPath = if (currentExp.volumeId == matchedVol.id && currentExp.currentPath.isNotBlank()) {
                    currentExp.currentPath
                } else {
                    matchedVol.rootPath
                }
                loadDirectoryInternal(matchedVol, targetPath, bookmarks)
            }

            if (showCompleteToast) {
                _toastMessage.value = "Indexed ${newState.indexedFileCount} files across ${volumes.size} volumes"
            }
        }
    }

    private suspend fun loadDirectoryInternal(
        volume: StorageVolumeInfo,
        path: String,
        bookmarks: Set<String> = _data.value.bookmarks,
    ) {
        _explorer.update { it.copy(volumeId = volume.id, currentPath = path, isLoading = true) }
        val entries = withContext(Dispatchers.IO) {
            if (volume.needsPermission) emptyList() else fileEngine.listDirectory(volume, path, bookmarks)
        }
        _explorer.update {
            it.copy(
                volumeId = volume.id,
                currentPath = path,
                rawEntries = entries,
                isLoading = false,
            )
        }
    }

    fun openVolume(volume: StorageVolumeInfo, initialCategory: FileCategory = FileCategory.ALL) {
        viewModelScope.launch {
            _explorer.update {
                it.copy(
                    categoryFilter = initialCategory,
                    directoryFilter = "",
                    isSelectMode = false,
                    selectedIds = emptySet(),
                )
            }
            loadDirectoryInternal(volume, volume.rootPath)
        }
    }

    fun navigateToPath(volume: StorageVolumeInfo, path: String) {
        viewModelScope.launch {
            _explorer.update {
                it.copy(
                    categoryFilter = FileCategory.ALL,
                    isSelectMode = false,
                    selectedIds = emptySet(),
                )
            }
            loadDirectoryInternal(volume, path)
        }
    }

    fun navigateUp(): Boolean {
        val exp = _explorer.value
        val vol = activeVolume()
        if (exp.currentPath == vol.rootPath || exp.currentPath.isBlank()) return false
        return if (vol.kind == StorageVolumeKind.SAF) {
            navigateToPath(vol, vol.rootPath)
            true
        } else {
            val parent = File(exp.currentPath).parent ?: return false
            if (parent.length < vol.rootPath.length) {
                navigateToPath(vol, vol.rootPath)
            } else {
                navigateToPath(vol, parent)
            }
            true
        }
    }

    fun openCategoryInExplorer(category: FileCategory) {
        val targetVol = _data.value.volumes.firstOrNull { it.kind == StorageVolumeKind.INTERNAL && !it.needsPermission }
            ?: _data.value.volumes.firstOrNull { it.kind == StorageVolumeKind.VAULT }
            ?: return
        _explorer.update {
            it.copy(
                volumeId = targetVol.id,
                currentPath = targetVol.rootPath,
                categoryFilter = category,
                directoryFilter = "",
                isSelectMode = false,
                selectedIds = emptySet(),
            )
        }
    }

    fun updateExplorerFilter(query: String) {
        _explorer.update { it.copy(directoryFilter = query) }
    }

    fun toggleGridMode() {
        _explorer.update { it.copy(isGridMode = !it.isGridMode) }
    }

    fun cycleSortMode() {
        _explorer.update {
            val next = when (it.sortMode) {
                SortMode.MODIFIED -> SortMode.NAME
                SortMode.NAME -> SortMode.SIZE
                SortMode.SIZE -> SortMode.MODIFIED
            }
            it.copy(sortMode = next)
        }
    }

    fun cycleExplorerTypeFilter() {
        _explorer.update {
            val values = FileCategory.entries
            val nextIdx = (values.indexOf(it.categoryFilter) + 1) % values.size
            it.copy(categoryFilter = values[nextIdx])
        }
    }

    fun setExplorerCategoryFilter(category: FileCategory) {
        _explorer.update { it.copy(categoryFilter = category) }
    }

    fun toggleShowHidden() {
        val next = !_explorer.value.showHidden
        db.setPref(OrbynDatabase.PREF_SHOW_HIDDEN, next.toString())
        _explorer.update { it.copy(showHidden = next) }
        _toastMessage.value = if (next) "Showing hidden dotfiles" else "Hiding dotfiles"
    }

    fun toggleSelectMode() {
        _explorer.update { it.copy(isSelectMode = !it.isSelectMode, selectedIds = emptySet()) }
    }

    fun toggleItemSelected(itemId: String) {
        _explorer.update {
            val next = if (itemId in it.selectedIds) it.selectedIds - itemId else it.selectedIds + itemId
            it.copy(selectedIds = next, isSelectMode = next.isNotEmpty() || it.isSelectMode)
        }
    }

    fun getFilteredExplorerItems(dataState: OrbynDataState, exp: ExplorerUiState): List<OrbynItem> {
        val source = if (exp.categoryFilter == FileCategory.ALL) {
            exp.rawEntries
        } else {
            dataState.indexedItems.filter { !it.isFolder && it.category == exp.categoryFilter }
        }
        val base = source.filter { item ->
            val hiddenOk = exp.showHidden || !item.isHidden
            val queryOk = exp.directoryFilter.isBlank() ||
                item.name.contains(exp.directoryFilter, ignoreCase = true)
            hiddenOk && queryOk
        }
        return base.sortedWith(
            compareByDescending<OrbynItem> { it.isFolder }.then(
                when (exp.sortMode) {
                    SortMode.MODIFIED -> compareByDescending { it.modifiedMillis }
                    SortMode.NAME -> compareBy { it.name.lowercase(Locale.US) }
                    SortMode.SIZE -> compareByDescending { it.sizeBytes }
                },
            ),
        )
    }

    // --- Real Multi-Volume Clipboard (Copy / Cut / Paste) ---

    fun setClipboardCopy(items: List<OrbynItem>) {
        _clipboard.value = ClipboardState(items = items, isCut = false)
        _toastMessage.value = "Copied ${items.size} item(s). Open destination folder & tap Paste."
    }

    fun setClipboardCut(items: List<OrbynItem>) {
        _clipboard.value = ClipboardState(items = items, isCut = true)
        _toastMessage.value = "Cut ${items.size} item(s). Open destination folder & tap Paste."
    }

    fun clearClipboard() {
        _clipboard.value = ClipboardState()
    }

    fun pasteClipboardHere() {
        val clip = _clipboard.value
        if (!clip.isNotEmpty) return
        val destVol = activeVolume()
        val destPath = _explorer.value.currentPath.ifBlank { destVol.rootPath }
        if (!destVol.isWritable) {
            _toastMessage.value = "${destVol.label} is read-only"
            return
        }
        viewModelScope.launch {
            runIo(
                action = {
                    clip.items.forEach { item ->
                        if (destVol.kind == StorageVolumeKind.SAF && destVol.safTreeUriString != null) {
                            val srcUri = fileEngine.getShareableUri(item)
                            if (srcUri != null && !item.isFolder) {
                                fileEngine.importUriIntoDestination(srcUri, destVol, destPath)
                                if (clip.isCut) fileEngine.deleteItem(item)
                            }
                        } else {
                            if (clip.isCut) {
                                val newPath = fileEngine.moveItemToPath(item, destPath)
                                db.migrateItemId(item.id, newPath)
                            } else {
                                fileEngine.copyItemToPath(item, destPath)
                            }
                        }
                    }
                    db.logActivity(
                        title = "${if (clip.isCut) "Moved" else "Copied"} ${clip.items.size} item(s)",
                        detail = "Destination: ${destVol.label} · $destPath",
                        category = ActivityCategory.EDITS,
                    )
                },
                successMsg = "${if (clip.isCut) "Moved" else "Copied"} ${clip.items.size} item(s) to ${destVol.label}",
                afterSuccess = {
                    if (clip.isCut) clearClipboard()
                    refreshAll()
                },
            )
        }
    }

    // --- Real File Operations ---

    fun createFolder(name: String) {
        val vol = activeVolume()
        val parent = _explorer.value.currentPath.ifBlank { vol.rootPath }
        runIo(
            action = {
                val created = fileEngine.createFolder(vol, parent, name)
                db.logActivity("Created folder '$name'", "${vol.label} · $parent", ActivityCategory.EDITS, relatedItemId = created)
            },
            successMsg = "Created folder '$name'",
        )
    }

    fun createTextFile(name: String, content: String) {
        val vol = activeVolume()
        val parent = _explorer.value.currentPath.ifBlank { vol.rootPath }
        runIo(
            action = {
                val created = fileEngine.createTextFile(vol, parent, name, content)
                db.logActivity("Created file '$name'", "${vol.label} · $parent", ActivityCategory.EDITS, relatedItemId = created)
            },
            successMsg = "Created '$name'",
        )
    }

    fun importUris(uris: List<Uri>, targetVolOverride: StorageVolumeInfo? = null, targetSubfolder: String? = null) {
        if (uris.isEmpty()) return
        val destVol = targetVolOverride ?: activeVolume().takeIf { it.isWritable }
            ?: _data.value.volumes.firstOrNull { it.kind == StorageVolumeKind.VAULT }
            ?: return
        val destPath = if (targetSubfolder != null && destVol.kind != StorageVolumeKind.SAF) {
            File(destVol.rootPath, targetSubfolder).apply { mkdirs() }.absolutePath
        } else {
            _explorer.value.currentPath.ifBlank { destVol.rootPath }
        }
        runIo(
            action = {
                var count = 0
                uris.forEach { uri ->
                    fileEngine.importUriIntoDestination(uri, destVol, destPath)
                    count++
                }
                db.logActivity("Imported $count file(s)", "To ${destVol.label} · $destPath", ActivityCategory.EDITS)
                count
            },
            successMsg = "Imported ${uris.size} file(s) to ${destVol.label}",
        )
    }

    fun saveFileText(item: OrbynItem, newText: String) {
        runIo(
            action = {
                fileEngine.saveTextContent(item, newText)
                db.logActivity("Saved ${item.name}", "${newText.toByteArray(Charsets.UTF_8).size} B written", ActivityCategory.EDITS, relatedItemId = item.id)
            },
            successMsg = "Saved ${item.name}",
        )
    }

    fun renameItem(item: OrbynItem, newName: String) {
        runIo(
            action = {
                val newId = fileEngine.renameItem(item, newName)
                db.migrateItemId(item.id, newId)
                db.logActivity("Renamed ${item.name} → $newName", item.sourceLabel, ActivityCategory.EDITS, relatedItemId = newId)
            },
            successMsg = "Renamed to $newName",
        )
    }

    fun copyItem(item: OrbynItem, destPath: String) {
        runIo(
            action = {
                val copied = fileEngine.copyItemToPath(item, destPath)
                db.logActivity("Copied ${item.name}", "To $destPath", ActivityCategory.EDITS, relatedItemId = copied.absolutePath)
            },
            successMsg = "Copied ${item.name}",
        )
    }

    fun moveItem(item: OrbynItem, destPath: String) {
        runIo(
            action = {
                val newId = fileEngine.moveItemToPath(item, destPath)
                db.migrateItemId(item.id, newId)
                db.logActivity("Moved ${item.name}", "To $destPath", ActivityCategory.EDITS, relatedItemId = newId)
            },
            successMsg = "Moved ${item.name}",
        )
    }

    fun deleteItems(ids: Set<String>) {
        if (ids.isEmpty()) return
        val targets = (_explorer.value.rawEntries + _data.value.indexedItems)
            .distinctBy { it.id }
            .filter { it.id in ids }
        if (targets.isEmpty()) return
        runIo(
            action = {
                targets.forEach { item ->
                    fileEngine.deleteItem(item)
                    db.deleteItemReferences(item.id)
                }
                db.logActivity(
                    title = if (targets.size == 1) "Deleted ${targets.first().name}" else "Deleted ${targets.size} items",
                    detail = targets.first().sourceLabel,
                    category = ActivityCategory.EDITS,
                )
            },
            successMsg = "Deleted ${targets.size} item(s)",
            afterSuccess = {
                _explorer.update { it.copy(selectedIds = emptySet(), isSelectMode = false) }
                refreshAll()
            },
        )
    }

    fun archiveItem(item: OrbynItem) {
        runIo(
            action = {
                val zip = fileEngine.createZipArchive(item)
                db.logActivity(
                    title = "Compressed ${item.name}",
                    detail = "${zip.name} (${OrbynFileEngine.formatFileSize(zip.length())})",
                    category = ActivityCategory.EDITS,
                    relatedItemId = zip.absolutePath,
                )
                zip.name
            },
            successMsg = "Created ZIP archive for ${item.name}",
        )
    }

    fun extractArchive(item: OrbynItem) {
        runIo(
            action = {
                val dir = fileEngine.extractZipArchive(item)
                db.logActivity("Extracted ${item.name}", dir.absolutePath, ActivityCategory.EDITS, relatedItemId = dir.absolutePath)
            },
            successMsg = "Extracted ${item.name}",
        )
    }

    fun scanDuplicates() {
        viewModelScope.launch {
            _data.update { it.copy(isScanning = true) }
            val sets = withContext(Dispatchers.IO) {
                val dup = fileEngine.scanDuplicates(_data.value.indexedItems)
                db.logActivity(
                    title = "SHA-256 duplicate scan complete",
                    detail = if (dup.isEmpty()) "Zero duplicate files found" else "${dup.size} duplicate group(s)",
                    category = ActivityCategory.INDEX,
                )
                dup
            }
            _data.update { it.copy(duplicates = sets, isScanning = false, activities = db.loadActivities()) }
            _toastMessage.value = if (sets.isEmpty()) "No duplicates found" else "Found ${sets.size} duplicate group(s)"
        }
    }

    fun removeDuplicateCopies(set: DuplicateSet) {
        val extras = set.items.drop(1)
        if (extras.isEmpty()) return
        runIo(
            action = {
                extras.forEach { fileEngine.deleteItem(it); db.deleteItemReferences(it.id) }
                db.logActivity(
                    title = "Cleaned ${extras.size} duplicate copy(s)",
                    detail = "Reclaimed ${OrbynFileEngine.formatFileSize(set.reclaimableBytes)}",
                    category = ActivityCategory.INDEX,
                )
            },
            successMsg = "Reclaimed ${OrbynFileEngine.formatFileSize(set.reclaimableBytes)}",
            afterSuccess = { refreshAll(scanDuplicatesNow = true) },
        )
    }

    fun toggleBookmark(item: OrbynItem) {
        viewModelScope.launch {
            val isNowBookmarked = withContext(Dispatchers.IO) { db.toggleBookmark(item.id) }
            _toastMessage.value = if (isNowBookmarked) "Bookmarked ${item.name}" else "Removed bookmark"
            refreshAll()
        }
    }

    fun recordItemOpened(item: OrbynItem) {
        viewModelScope.launch(Dispatchers.IO) {
            db.logActivity(
                title = "Opened ${item.name}",
                detail = "${item.sourceLabel} · ${item.sizeLabel}",
                category = ActivityCategory.EDITS,
                relatedItemId = item.id,
            )
        }
    }

    // --- Real Storage Command Console ---

    fun executeConsoleCommand(rawInput: String) {
        val vol = activeVolume()
        val path = _explorer.value.currentPath.ifBlank { vol.rootPath }
        val allVols = _data.value.volumes
        val indexed = _data.value.indexedItems
        val bookmarks = _data.value.bookmarks
        viewModelScope.launch {
            val exec = withContext(Dispatchers.IO) {
                consoleEngine.execute(rawInput, vol, path, allVols, indexed, bookmarks)
            }
            _consoleEntries.update { (it + exec.entry).takeLast(60) }
            if (exec.scannedDuplicates != null) {
                _data.update { it.copy(duplicates = exec.scannedDuplicates) }
            }
            if (exec.mutatedFilesystem) {
                db.logActivity(
                    title = "Console: ${exec.entry.command}",
                    detail = exec.entry.summary,
                    category = ActivityCategory.EDITS,
                )
                refreshAll()
            }
        }
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
    }

    // --- SAF Folder Mounting ---

    fun mountSafTree(treeUri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                val displayName = fileEngine.resolveSafTreeDisplayName(treeUri)
                db.addMountedSaf(treeUri.toString(), displayName)
                db.logActivity("Mounted SAF folder '$displayName'", treeUri.toString(), ActivityCategory.INDEX)
                displayName
            }
            refreshAll(showCompleteToast = false)
            _toastMessage.value = "Mounted '$name'"
        }
    }

    fun unmountSafTree(uriString: String, displayName: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.removeMountedSaf(uriString)
                db.logActivity("Unmounted '$displayName'", "Removed from ORBYN", ActivityCategory.INDEX)
            }
            refreshAll()
            _toastMessage.value = "Unmounted '$displayName'"
        }
    }

    // --- Spaces ---

    fun setActiveSpace(spaceId: String) { _activeSpaceId.value = spaceId }
    fun updateSpacesQuery(query: String) { _spacesQuery.value = query }

    fun createSpace(name: String, tags: List<String>, accent: AccentKind) {
        viewModelScope.launch {
            val newId = withContext(Dispatchers.IO) {
                val id = db.insertSpace(name, tags, accent)
                db.logActivity("Created Space '$name'", "${tags.size} tag(s)", ActivityCategory.SPACES, relatedSpaceId = id)
                id
            }
            _activeSpaceId.value = newId
            refreshAll()
            _toastMessage.value = "Created Space '$name'"
        }
    }

    fun deleteSpace(spaceId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.deleteSpace(spaceId)
                db.logActivity("Deleted Space", spaceId, ActivityCategory.SPACES)
            }
            if (_activeSpaceId.value == spaceId) _activeSpaceId.value = null
            refreshAll()
            _toastMessage.value = "Space deleted"
        }
    }

    fun linkItemToSpace(item: OrbynItem, spaceId: String) {
        viewModelScope.launch {
            val spaceName = withContext(Dispatchers.IO) {
                db.linkItemToSpace(spaceId, item.id)
                val name = _data.value.spaces.firstOrNull { it.id == spaceId }?.name ?: "Space"
                db.logActivity("Linked ${item.name} to $name", "Non-destructive link", ActivityCategory.SPACES, relatedItemId = item.id, relatedSpaceId = spaceId)
                name
            }
            refreshAll()
            _toastMessage.value = "Linked to $spaceName"
        }
    }

    fun unlinkItemFromSpace(itemId: String, spaceId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.unlinkItemFromSpace(spaceId, itemId)
                db.logActivity("Unlinked item from Space", "Original file untouched", ActivityCategory.SPACES, relatedSpaceId = spaceId)
            }
            refreshAll()
            _toastMessage.value = "Removed from Space"
        }
    }

    fun addSpaceNote(spaceId: String, title: String, content: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.insertNote(spaceId, title, content)
                db.logActivity("Added Space note '$title'", content.take(60), ActivityCategory.SPACES, relatedSpaceId = spaceId)
            }
            refreshAll()
            _toastMessage.value = "Saved note '$title'"
        }
    }

    fun deleteSpaceNote(noteId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteNote(noteId) }
            refreshAll()
            _toastMessage.value = "Deleted note"
        }
    }

    // --- Search ---

    fun updateSearchQuery(query: String) { _search.update { it.copy(query = query) } }
    fun updateSearchFilter(filter: FileCategory) { _search.update { it.copy(activeFilter = filter) } }
    fun toggleSemanticSearch() { _search.update { it.copy(smartMatchEnabled = !it.smartMatchEnabled) } }

    fun computeSearchResults(dataState: OrbynDataState, state: SearchUiState): SearchResultBundle {
        val startNs = System.nanoTime()
        val raw = state.query.trim().lowercase(Locale.US)
        val tokens = raw.split(" ").filter { it.isNotBlank() }

        val modifiedLastWeek = tokens.contains("modified:last-week")
        val typeFilterToken = tokens.firstOrNull { it.startsWith("type:") }?.removePrefix("type:")
        val sizeGtMb = tokens.firstOrNull { it.startsWith("size:>") && it.endsWith("mb") }
            ?.removePrefix("size:>")?.removeSuffix("mb")?.toLongOrNull()
        val textTerms = tokens.filterNot { it.startsWith("modified:") || it.startsWith("type:") || it.startsWith("size:") }

        val expandedTerms = if (state.smartMatchEnabled) {
            textTerms.flatMap { t ->
                when (t) {
                    "code", "kotlin" -> listOf(t, "kt", "java", "py", "json", "xml", "gradle")
                    "notes", "doc", "docs" -> listOf(t, "md", "txt", "pdf", "docx")
                    "photo", "photos", "img" -> listOf(t, "jpg", "jpeg", "png", "webp", "heic")
                    "music", "song" -> listOf(t, "mp3", "m4a", "wav", "flac")
                    "app", "installer" -> listOf(t, "apk")
                    "zip", "backup" -> listOf(t, "zip", "7z", "tar", "rar")
                    else -> listOf(t)
                }
            }.distinct()
        } else textTerms

        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000L

        val fileMatches = dataState.indexedItems.filter { item ->
            val catOk = state.activeFilter == FileCategory.ALL || item.category == state.activeFilter
            val weekOk = !modifiedLastWeek || item.modifiedMillis >= weekAgo
            val extOk = typeFilterToken == null || item.extension.equals(typeFilterToken, ignoreCase = true)
            val sizeOk = sizeGtMb == null || item.sizeBytes >= sizeGtMb * 1024L * 1024L
            val textOk = expandedTerms.isEmpty() || expandedTerms.any { term ->
                item.name.lowercase(Locale.US).contains(term) ||
                    item.extension.lowercase(Locale.US).contains(term) ||
                    item.searchSnippet.lowercase(Locale.US).contains(term) ||
                    item.parentPath.lowercase(Locale.US).contains(term) ||
                    item.sourceLabel.lowercase(Locale.US).contains(term)
            }
            catOk && weekOk && extOk && sizeOk && textOk
        }

        val spaceMatches = if (textTerms.isEmpty()) dataState.spaces else {
            dataState.spaces.filter { sp ->
                expandedTerms.any { t ->
                    sp.name.lowercase(Locale.US).contains(t) ||
                        sp.tags.any { it.lowercase(Locale.US).contains(t) } ||
                        sp.notes.any { it.title.lowercase(Locale.US).contains(t) || it.content.lowercase(Locale.US).contains(t) }
                }
            }
        }

        val elapsed = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return SearchResultBundle(
            localMatches = fileMatches.filter { it.volumeKind != StorageVolumeKind.SAF },
            spaceMatches = spaceMatches,
            mountedMatches = fileMatches.filter { it.volumeKind == StorageVolumeKind.SAF },
            elapsedMs = elapsed,
        )
    }

    // --- Graph, Timeline, Settings ---

    fun selectGraphNode(nodeId: String) { _selectedGraphNodeId.value = nodeId }
    fun setActivityFilter(cat: ActivityCategory) { _activityFilter.value = cat }

    fun clearActivities() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.clearActivities() }
            refreshAll()
            _toastMessage.value = "Timeline cleared"
        }
    }

    fun toggleTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        db.setPref(OrbynDatabase.PREF_DARK_THEME, next.toString())
    }

    fun updateUserName(name: String) {
        val clean = name.trim().ifBlank { "Aria" }
        db.setPref(OrbynDatabase.PREF_USER_NAME, clean)
        _data.update { it.copy(userName = clean) }
        _toastMessage.value = "Display name updated"
    }

    fun getMoveDestinationFolders(): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        _data.value.volumes.filter { it.isWritable && it.kind != StorageVolumeKind.SAF }.forEach { vol ->
            out.add("${vol.label} /" to vol.rootPath)
            runCatching {
                File(vol.rootPath).listFiles()
                    ?.filter { it.isDirectory && !it.name.startsWith(".") }
                    ?.sortedBy { it.name.lowercase(Locale.US) }
                    ?.take(12)
                    ?.forEach { sub ->
                        out.add("${vol.kind.shortLabel} / ${sub.name}" to sub.absolutePath)
                    }
            }
        }
        return out
    }

    fun findItemById(id: String): OrbynItem? {
        return _explorer.value.rawEntries.firstOrNull { it.id == id }
            ?: _data.value.indexedItems.firstOrNull { it.id == id }
    }

    private fun runIo(
        action: suspend () -> Any?,
        successMsg: String,
        afterSuccess: () -> Unit = { refreshAll() },
    ) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { action() } }
                .onSuccess {
                    _toastMessage.value = successMsg
                    afterSuccess()
                }
                .onFailure { err ->
                    _toastMessage.value = err.message ?: "Operation failed"
                }
        }
    }
}
