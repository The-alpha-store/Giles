package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccentKind
import com.example.data.ActivityCategory
import com.example.data.DuplicateSet
import com.example.data.FileCategory
import com.example.data.OrbynDataState
import com.example.data.OrbynDatabase
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.data.OrbynSpace
import com.example.data.SortMode
import com.example.data.StorageVolume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class SearchUiState(
    val query: String = "",
    val activeFilter: String = "All",
    val semanticEnabled: Boolean = true,
)

data class SearchResultBundle(
    val localItems: List<OrbynItem> = emptyList(),
    val spaces: List<OrbynSpace> = emptyList(),
    val safItems: List<OrbynItem> = emptyList(),
    val elapsedMs: Long = 0L,
)

data class ExplorerUiState(
    val volume: StorageVolume = StorageVolume.INTERNAL,
    val currentPath: String = "/",
    val safTreeUri: String? = null,
    val safDisplayName: String = "Mounted",
    val filterQuery: String = "",
    val sortMode: SortMode = SortMode.MODIFIED,
    val sortAscending: Boolean = false,
    val categoryFilter: FileCategory = FileCategory.ALL,
    val showHidden: Boolean = false,
    val isGridMode: Boolean = false,
    val isSelectMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
)

class OrbynViewModel(application: Application) : AndroidViewModel(application) {

    val fileEngine = OrbynFileEngine(application)
    private val db = OrbynDatabase(application)

    private val _data = MutableStateFlow(OrbynDataState(isScanning = true))
    val data: StateFlow<OrbynDataState> = _data.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(db.getPref(OrbynDatabase.PREF_DARK_THEME, "true") == "true")
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _explorer = MutableStateFlow(
        ExplorerUiState(showHidden = db.getPref(OrbynDatabase.PREF_SHOW_HIDDEN, "false") == "true")
    )
    val explorer: StateFlow<ExplorerUiState> = _explorer.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _activeSpaceId = MutableStateFlow("")
    val activeSpaceId: StateFlow<String> = _activeSpaceId.asStateFlow()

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
            withContext(Dispatchers.IO) {
                fileEngine.ensureDefaultDirectories()
            }
            refreshAll(scanDuplicatesNow = true)
        }
    }

    fun refreshAll(scanDuplicatesNow: Boolean = false, showCompleteToast: Boolean = false) {
        viewModelScope.launch {
            _data.update { it.copy(isScanning = true) }
            val loaded = withContext(Dispatchers.IO) {
                val bookmarks = db.loadBookmarks()
                val safFolders = db.loadMountedSaf()
                val items = fileEngine.scanAllItems(bookmarks, safFolders)
                val spaces = db.loadSpaces()
                val activities = db.loadActivities()
                val storage = fileEngine.computeStorageBreakdown(items)
                val userName = db.getPref(OrbynDatabase.PREF_USER_NAME, "Aria")
                val duplicates = if (scanDuplicatesNow) {
                    fileEngine.scanDuplicates(items)
                } else {
                    _data.value.duplicates
                }
                OrbynDataState(
                    items = items,
                    safFolders = safFolders,
                    spaces = spaces,
                    activities = activities,
                    bookmarks = bookmarks,
                    duplicates = duplicates,
                    storage = storage,
                    isScanning = false,
                    lastIndexedMillis = System.currentTimeMillis(),
                    userName = userName,
                )
            }
            _data.value = loaded
            if (_activeSpaceId.value.isEmpty() || loaded.spaces.none { it.id == _activeSpaceId.value }) {
                _activeSpaceId.value = loaded.spaces.firstOrNull()?.id.orEmpty()
            }
            if (_selectedGraphNodeId.value == null) {
                _selectedGraphNodeId.value = loaded.spaces.firstOrNull()?.id
            }
            // Keep mounted volume pointing to a real SAF mount if present
            if (_explorer.value.volume == StorageVolume.MOUNTED) {
                val stillExists = loaded.safFolders.any { it.uriString == _explorer.value.safTreeUri }
                if (!stillExists) {
                    val first = loaded.safFolders.firstOrNull()
                    _explorer.update {
                        it.copy(
                            safTreeUri = first?.uriString,
                            safDisplayName = first?.displayName ?: "Mounted",
                            currentPath = first?.uriString ?: "/",
                        )
                    }
                }
            }
            if (showCompleteToast) {
                _toastMessage.value = "Indexed ${loaded.indexedFileCount} files"
            }
        }
    }

    fun scanDuplicates() {
        viewModelScope.launch {
            _data.update { it.copy(isScanning = true) }
            val dups = withContext(Dispatchers.IO) {
                val result = fileEngine.scanDuplicates(_data.value.items)
                db.logActivity(
                    title = "Duplicate scan complete",
                    detail = if (result.isEmpty()) {
                        "No byte-identical files found"
                    } else {
                        "${result.sumOf { it.items.size - 1 }} duplicate copies detected"
                    },
                    category = ActivityCategory.INDEX,
                )
                result
            }
            _data.update { it.copy(duplicates = dups, isScanning = false, activities = withContext(Dispatchers.IO) { db.loadActivities() }) }
            _toastMessage.value = if (dups.isEmpty()) "No duplicate files found" else "Found ${dups.sumOf { it.items.size - 1 }} duplicates"
        }
    }

    fun removeDuplicateCopies(duplicateSet: DuplicateSet) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val toDelete = duplicateSet.items.drop(1) // Keep oldest original
                    toDelete.forEach { fileEngine.deleteItem(it); db.deleteItemReferences(it.id) }
                    db.logActivity(
                        title = "Cleaned ${toDelete.size} duplicate copies",
                        detail = "Kept ${duplicateSet.items.first().name} · reclaimed ${OrbynFileEngine.formatFileSize(duplicateSet.reclaimableBytes)}",
                        category = ActivityCategory.INDEX,
                    )
                }
            }.onSuccess {
                _toastMessage.value = "Reclaimed ${OrbynFileEngine.formatFileSize(duplicateSet.reclaimableBytes)}"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Cleanup failed"
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun toggleTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        viewModelScope.launch(Dispatchers.IO) {
            db.setPref(OrbynDatabase.PREF_DARK_THEME, next.toString())
        }
    }

    fun updateUserName(name: String) {
        val clean = name.trim().ifBlank { return }
        viewModelScope.launch(Dispatchers.IO) {
            db.setPref(OrbynDatabase.PREF_USER_NAME, clean)
        }
        _data.update { it.copy(userName = clean) }
        _toastMessage.value = "Updated profile name"
    }

    fun setExplorerVolume(volume: StorageVolume) {
        val firstMount = _data.value.safFolders.firstOrNull()
        _explorer.update {
            if (volume == StorageVolume.INTERNAL) {
                it.copy(
                    volume = StorageVolume.INTERNAL,
                    currentPath = "/",
                    categoryFilter = FileCategory.ALL,
                    selectedIds = emptySet(),
                    isSelectMode = false,
                )
            } else {
                it.copy(
                    volume = StorageVolume.MOUNTED,
                    safTreeUri = firstMount?.uriString,
                    safDisplayName = firstMount?.displayName ?: "Mounted",
                    currentPath = firstMount?.uriString ?: "/",
                    categoryFilter = FileCategory.ALL,
                    selectedIds = emptySet(),
                    isSelectMode = false,
                )
            }
        }
    }

    fun openSafMount(uriString: String, displayName: String) {
        _explorer.update {
            it.copy(
                volume = StorageVolume.MOUNTED,
                safTreeUri = uriString,
                safDisplayName = displayName,
                currentPath = uriString,
                categoryFilter = FileCategory.ALL,
                selectedIds = emptySet(),
                isSelectMode = false,
            )
        }
    }

    fun mountSafTree(treeUri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                val label = fileEngine.resolveSafTreeDisplayName(treeUri)
                db.addMountedSaf(treeUri.toString(), label)
                db.logActivity(
                    title = "Mounted folder $label",
                    detail = "Scoped SAF read/write access enabled",
                    category = ActivityCategory.INDEX,
                )
                label
            }
            _toastMessage.value = "Mounted $name"
            openSafMount(treeUri.toString(), name)
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun unmountSafTree(uriString: String, displayName: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.removeMountedSaf(uriString)
                db.logActivity(
                    title = "Unmounted $displayName",
                    detail = "Removed from ORBYN index (files untouched)",
                    category = ActivityCategory.INDEX,
                )
            }
            _toastMessage.value = "Unmounted $displayName"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun navigateToPath(volume: StorageVolume, path: String) {
        _explorer.update {
            it.copy(
                volume = volume,
                currentPath = path.ifBlank { "/" },
                categoryFilter = FileCategory.ALL,
                selectedIds = emptySet(),
                isSelectMode = false,
            )
        }
    }

    fun openCategoryInExplorer(category: FileCategory) {
        _explorer.update {
            it.copy(
                volume = StorageVolume.INTERNAL,
                currentPath = "/",
                categoryFilter = category,
                filterQuery = "",
                selectedIds = emptySet(),
                isSelectMode = false,
            )
        }
    }

    fun updateExplorerFilter(query: String) {
        _explorer.update { it.copy(filterQuery = query) }
    }

    fun cycleSortMode() {
        _explorer.update { state ->
            when {
                !state.sortAscending && state.sortMode == SortMode.MODIFIED -> state.copy(sortMode = SortMode.NAME, sortAscending = true)
                state.sortMode == SortMode.NAME -> state.copy(sortMode = SortMode.SIZE, sortAscending = false)
                else -> state.copy(sortMode = SortMode.MODIFIED, sortAscending = false)
            }
        }
    }

    fun cycleExplorerTypeFilter() {
        val values = FileCategory.entries
        _explorer.update { state ->
            val nextIdx = (values.indexOf(state.categoryFilter) + 1) % values.size
            state.copy(categoryFilter = values[nextIdx])
        }
    }

    fun toggleShowHidden() {
        val next = !_explorer.value.showHidden
        _explorer.update { it.copy(showHidden = next) }
        viewModelScope.launch(Dispatchers.IO) {
            db.setPref(OrbynDatabase.PREF_SHOW_HIDDEN, next.toString())
        }
    }

    fun toggleGridMode() {
        _explorer.update { it.copy(isGridMode = !it.isGridMode) }
    }

    fun toggleSelectMode() {
        _explorer.update {
            val next = !it.isSelectMode
            it.copy(isSelectMode = next, selectedIds = if (next) it.selectedIds else emptySet())
        }
    }

    fun toggleItemSelected(id: String) {
        _explorer.update { state ->
            val updated = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(selectedIds = updated)
        }
    }

    fun updateSearchQuery(query: String) {
        _search.update { it.copy(query = query) }
    }

    fun updateSearchFilter(filter: String) {
        _search.update { it.copy(activeFilter = filter) }
    }

    fun toggleSemanticSearch() {
        _search.update { it.copy(semanticEnabled = !it.semanticEnabled) }
    }

    fun setActiveSpace(spaceId: String) {
        _activeSpaceId.value = spaceId
    }

    fun updateSpacesQuery(query: String) {
        _spacesQuery.value = query
    }

    fun setActivityFilter(filter: ActivityCategory) {
        _activityFilter.value = filter
    }

    fun clearActivities() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.clearActivities() }
            refreshAll(scanDuplicatesNow = false)
            _toastMessage.value = "Cleared activity log"
        }
    }

    fun selectGraphNode(nodeId: String?) {
        _selectedGraphNodeId.value = nodeId
    }

    // --- Real Filesystem CRUD ---

    fun createFolder(name: String) {
        val exp = _explorer.value
        val parentRel = if (exp.volume == StorageVolume.INTERNAL) exp.currentPath else "/"
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val f = fileEngine.createFolder(parentRel, name)
                    db.logActivity(
                        title = "Created folder ${f.name}",
                        detail = parentRel,
                        category = ActivityCategory.EDITS,
                        relatedItemId = fileEngine.relativePathOf(f),
                    )
                    f.name
                }
            }.onSuccess { createdName ->
                _toastMessage.value = "Created folder $createdName"
                refreshAll(scanDuplicatesNow = false)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to create folder"
            }
        }
    }

    fun createTextFile(name: String, content: String, targetParent: String? = null) {
        val exp = _explorer.value
        val parentRel = targetParent ?: if (exp.volume == StorageVolume.INTERNAL) exp.currentPath else "/Documents"
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val f = fileEngine.createTextFile(parentRel, name, content)
                    db.logActivity(
                        title = "Created ${f.name}",
                        detail = "$parentRel · ${OrbynFileEngine.formatFileSize(f.length())}",
                        category = ActivityCategory.EDITS,
                        relatedItemId = fileEngine.relativePathOf(f),
                    )
                    f.name
                }
            }.onSuccess { createdName ->
                _toastMessage.value = "Saved $createdName"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to create file"
            }
        }
    }

    fun saveFileText(item: OrbynItem, newText: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    fileEngine.saveTextContent(item, newText)
                    db.logActivity(
                        title = "Edited ${item.name}",
                        detail = "${item.parentPath} · ${newText.toByteArray().size} B",
                        category = ActivityCategory.EDITS,
                        relatedItemId = item.id,
                    )
                }
            }.onSuccess {
                _toastMessage.value = "Saved ${item.name}"
                onDone()
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to save file"
            }
        }
    }

    fun importUris(uris: List<Uri>, targetFolderOverride: String? = null) {
        if (uris.isEmpty()) return
        val exp = _explorer.value
        val destRel = targetFolderOverride ?: if (exp.volume == StorageVolume.INTERNAL) exp.currentPath else "/Downloads"
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val importedNames = uris.map { uri ->
                        val file = fileEngine.importUriIntoLocal(uri, destRel)
                        db.logActivity(
                            title = "Imported ${file.name}",
                            detail = "${OrbynFileEngine.formatFileSize(file.length())} → $destRel",
                            category = ActivityCategory.INDEX,
                            relatedItemId = fileEngine.relativePathOf(file),
                        )
                        file.name
                    }
                    importedNames
                }
            }.onSuccess { names ->
                _toastMessage.value = if (names.size == 1) "Imported ${names.first()}" else "Imported ${names.size} files"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Import failed"
            }
        }
    }

    fun renameItem(item: OrbynItem, newName: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val newId = fileEngine.renameItem(item, newName)
                    db.migrateItemId(item.id, newId)
                    db.logActivity(
                        title = "Renamed ${item.name} → $newName",
                        detail = item.parentPath,
                        category = ActivityCategory.EDITS,
                        relatedItemId = newId,
                    )
                    newId
                }
            }.onSuccess {
                _toastMessage.value = "Renamed to $newName"
                refreshAll(scanDuplicatesNow = false)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Rename failed"
            }
        }
    }

    fun copyItem(item: OrbynItem, targetRelPath: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val copied = fileEngine.copyItem(item, targetRelPath)
                    db.logActivity(
                        title = "Copied ${item.name}",
                        detail = "Destination: $targetRelPath",
                        category = ActivityCategory.EDITS,
                        relatedItemId = fileEngine.relativePathOf(copied),
                    )
                    copied.name
                }
            }.onSuccess { name ->
                _toastMessage.value = "Copied $name"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Copy failed"
            }
        }
    }

    fun moveItem(item: OrbynItem, targetRelPath: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val newId = fileEngine.moveLocalItem(item, targetRelPath)
                    db.migrateItemId(item.id, newId)
                    db.logActivity(
                        title = "Moved ${item.name}",
                        detail = "Destination: $targetRelPath",
                        category = ActivityCategory.EDITS,
                        relatedItemId = newId,
                    )
                    newId
                }
            }.onSuccess {
                _toastMessage.value = "Moved to $targetRelPath"
                refreshAll(scanDuplicatesNow = false)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Move failed"
            }
        }
    }

    fun archiveItem(item: OrbynItem) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val zip = fileEngine.createZipArchive(item)
                    db.logActivity(
                        title = "Compressed ${item.name}",
                        detail = "Created ${zip.name} (${OrbynFileEngine.formatFileSize(zip.length())})",
                        category = ActivityCategory.EDITS,
                        relatedItemId = fileEngine.relativePathOf(zip),
                    )
                    zip.name
                }
            }.onSuccess { zipName ->
                _toastMessage.value = "Created $zipName"
                refreshAll(scanDuplicatesNow = false)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Archive failed"
            }
        }
    }

    fun extractArchive(item: OrbynItem) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val dir = fileEngine.extractZipArchive(item)
                    db.logActivity(
                        title = "Extracted ${item.name}",
                        detail = "Into ${dir.name}/",
                        category = ActivityCategory.EDITS,
                        relatedItemId = fileEngine.relativePathOf(dir),
                    )
                    dir.name
                }
            }.onSuccess { dirName ->
                _toastMessage.value = "Extracted to $dirName/"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Extraction failed"
            }
        }
    }

    fun deleteItems(ids: Set<String>) {
        if (ids.isEmpty()) return
        val targets = _data.value.items.filter { it.id in ids }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    targets.forEach { item ->
                        fileEngine.deleteItem(item)
                        db.deleteItemReferences(item.id)
                    }
                    db.logActivity(
                        title = if (targets.size == 1) "Deleted ${targets.first().name}" else "Deleted ${targets.size} items",
                        detail = targets.joinToString(", ") { it.name },
                        category = ActivityCategory.EDITS,
                    )
                }
            }.onSuccess {
                _explorer.update { it.copy(selectedIds = emptySet(), isSelectMode = false) }
                _toastMessage.value = if (targets.size == 1) "Deleted ${targets.first().name}" else "Deleted ${targets.size} items"
                refreshAll(scanDuplicatesNow = true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Delete failed"
            }
        }
    }

    // --- Real SQLite Spaces / Bookmarks / Notes ---

    fun toggleBookmark(item: OrbynItem) {
        viewModelScope.launch {
            val isNowBookmarked = withContext(Dispatchers.IO) {
                val res = db.toggleBookmark(item.id)
                db.logActivity(
                    title = if (res) "Bookmarked ${item.name}" else "Removed bookmark",
                    detail = item.parentPath,
                    category = ActivityCategory.EDITS,
                    relatedItemId = item.id,
                )
                res
            }
            _toastMessage.value = if (isNowBookmarked) "Bookmarked ${item.name}" else "Bookmark removed"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun createSpace(name: String, rawTags: String, accent: AccentKind) {
        val clean = name.trim().ifBlank { return }
        val tags = rawTags.split(",").map { it.trim().lowercase(Locale.US).replace(" ", "-") }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            val newId = withContext(Dispatchers.IO) {
                val id = db.insertSpace(clean, if (tags.isEmpty()) listOf("workspace") else tags, accent)
                db.logActivity(
                    title = "Created Space $clean",
                    detail = tags.joinToString(" · ").ifBlank { "Workspace" },
                    category = ActivityCategory.SPACES,
                    relatedSpaceId = id,
                )
                id
            }
            _activeSpaceId.value = newId
            _toastMessage.value = "Created Space $clean"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun deleteSpace(space: OrbynSpace) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.deleteSpace(space.id)
                db.logActivity(
                    title = "Deleted Space ${space.name}",
                    detail = "Linked files preserved on disk",
                    category = ActivityCategory.SPACES,
                )
            }
            _toastMessage.value = "Deleted Space ${space.name}"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun linkItemToSpace(item: OrbynItem, spaceId: String) {
        viewModelScope.launch {
            val spaceName = _data.value.spaces.firstOrNull { it.id == spaceId }?.name ?: "Space"
            withContext(Dispatchers.IO) {
                db.linkItemToSpace(spaceId, item.id)
                db.logActivity(
                    title = "Linked ${item.name} to $spaceName",
                    detail = "Original kept in ${item.sourceLabel}",
                    category = ActivityCategory.SPACES,
                    relatedItemId = item.id,
                    relatedSpaceId = spaceId,
                )
            }
            _toastMessage.value = "Linked to $spaceName"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun unlinkItemFromSpace(itemId: String, spaceId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.unlinkItemFromSpace(spaceId, itemId)
                db.logActivity(
                    title = "Unlinked item from Space",
                    detail = "Original file untouched on disk",
                    category = ActivityCategory.SPACES,
                    relatedSpaceId = spaceId,
                )
            }
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun addSpaceNote(spaceId: String, title: String, content: String) {
        val cleanTitle = title.trim().ifBlank { return }
        val normalized = if (cleanTitle.endsWith(".md")) cleanTitle else "$cleanTitle.md"
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.insertNote(spaceId, normalized, content.trim())
                db.logActivity(
                    title = "Saved note $normalized",
                    detail = _data.value.spaces.firstOrNull { it.id == spaceId }?.name ?: "Space",
                    category = ActivityCategory.SPACES,
                    relatedSpaceId = spaceId,
                )
            }
            _toastMessage.value = "Saved $normalized"
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun deleteSpaceNote(noteId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteNote(noteId) }
            refreshAll(scanDuplicatesNow = false)
        }
    }

    fun recordItemOpened(item: OrbynItem) {
        viewModelScope.launch(Dispatchers.IO) {
            db.logActivity(
                title = "Opened ${item.name}",
                detail = "${item.sizeLabel} · ${item.sourceLabel}",
                category = ActivityCategory.EDITS,
                relatedItemId = item.id,
            )
            val acts = db.loadActivities()
            _data.update { it.copy(activities = acts) }
        }
    }

    // --- Real Queries & Sorting ---

    fun getLocalFoldersForMove(dataState: OrbynDataState): List<String> {
        val base = listOf("/", "/Documents", "/Downloads", "/Projects", "/Images", "/Audio", "/Archives")
        val discovered = dataState.items
            .filter { it.isFolder && it.volume == StorageVolume.INTERNAL }
            .map { it.id }
        return (base + discovered).distinct().sorted()
    }

    fun getFilteredExplorerItems(dataState: OrbynDataState, exp: ExplorerUiState): List<OrbynItem> {
        val base = dataState.items.filter { item ->
            if (!exp.showHidden && item.isHidden) return@filter false
            if (exp.categoryFilter != FileCategory.ALL) {
                !item.isFolder && item.category == exp.categoryFilter
            } else {
                item.volume == exp.volume && item.parentPath == exp.currentPath
            }
        }
        val q = exp.filterQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) base else base.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.extension.lowercase(Locale.US).contains(q) ||
                it.searchSnippet.lowercase(Locale.US).contains(q)
        }
        val folders = filtered.filter { it.isFolder }.sortedBy { it.name.lowercase(Locale.US) }
        val files = when (exp.sortMode) {
            SortMode.MODIFIED -> filtered.filterNot { it.isFolder }.let {
                if (exp.sortAscending) it.sortedBy { f -> f.modifiedMillis } else it.sortedByDescending { f -> f.modifiedMillis }
            }
            SortMode.NAME -> filtered.filterNot { it.isFolder }.let {
                if (exp.sortAscending) it.sortedBy { f -> f.name.lowercase(Locale.US) } else it.sortedByDescending { f -> f.name.lowercase(Locale.US) }
            }
            SortMode.SIZE -> filtered.filterNot { it.isFolder }.let {
                if (exp.sortAscending) it.sortedBy { f -> f.sizeBytes } else it.sortedByDescending { f -> f.sizeBytes }
            }
        }
        return folders + files
    }

    fun computeSearchResults(dataState: OrbynDataState, searchState: SearchUiState): SearchResultBundle {
        val startNs = System.nanoTime()
        val raw = searchState.query.trim().lowercase(Locale.US)
        val tokens = raw.split(" ").filter { it.isNotBlank() }

        var requiredType: String? = null
        var minSizeBytes: Long? = null
        var maxDaysOld: Int? = null
        val terms = mutableListOf<String>()

        for (tok in tokens) {
            when {
                tok.startsWith("type:") -> requiredType = tok.removePrefix("type:")
                tok == "modified:today" -> maxDaysOld = 1
                tok == "modified:last-week" -> maxDaysOld = 7
                tok.startsWith("size:>1mb") -> minSizeBytes = 1024L * 1024L
                else -> terms.add(tok)
            }
        }

        val expandedTerms = if (searchState.semanticEnabled) {
            val out = terms.toMutableList()
            if (terms.contains("android")) out += listOf("kotlin", "compose", "gradle", "xml", "apk")
            if (terms.contains("doc") || terms.contains("docs")) out += listOf("pdf", "md", "txt", "docx")
            if (terms.contains("image") || terms.contains("photo")) out += listOf("png", "jpg", "jpeg", "webp")
            out.distinct()
        } else {
            terms
        }

        val now = System.currentTimeMillis()
        fun matchesItem(item: OrbynItem): Boolean {
            if (requiredType != null && !item.extension.equals(requiredType, ignoreCase = true)) return false
            if (minSizeBytes != null && item.sizeBytes < minSizeBytes) return false
            if (maxDaysOld != null && (now - item.modifiedMillis) > maxDaysOld * 86_400_000L) return false
            val chipOk = when (searchState.activeFilter) {
                "Files" -> !item.isFolder
                "Folders" -> item.isFolder
                "Documents" -> !item.isFolder && item.category == FileCategory.DOCUMENTS
                "Images" -> !item.isFolder && item.category == FileCategory.IMAGES
                "Spaces" -> false
                else -> true
            }
            if (!chipOk) return false
            if (expandedTerms.isEmpty()) return true
            val hay = "${item.name} ${item.parentPath} ${item.extension} ${item.searchSnippet} ${item.sourceLabel}".lowercase(Locale.US)
            return expandedTerms.any { hay.contains(it) }
        }

        fun matchesSpace(space: OrbynSpace): Boolean {
            if (searchState.activeFilter != "All" && searchState.activeFilter != "Spaces") return false
            if (requiredType != null || minSizeBytes != null || maxDaysOld != null) return false
            if (expandedTerms.isEmpty()) return true
            val hay = "${space.name} ${space.tags.joinToString(" ")} ${space.notes.joinToString(" ") { it.title + " " + it.content }}".lowercase(Locale.US)
            return expandedTerms.any { hay.contains(it) }
        }

        val local = dataState.items.filter { it.isLocal && matchesItem(it) }
        val saf = dataState.items.filter { !it.isLocal && matchesItem(it) }
        val spaces = dataState.spaces.filter { matchesSpace(it) }
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return SearchResultBundle(localItems = local, spaces = spaces, safItems = saf, elapsedMs = elapsedMs)
    }
}
