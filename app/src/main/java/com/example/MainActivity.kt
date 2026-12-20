package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.OrbynItem
import com.example.data.StorageVolume
import com.example.ui.OrbynViewModel
import com.example.ui.components.AssignToSpaceDialog
import com.example.ui.components.CreateActionBottomSheet
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.CreateSpaceDialog
import com.example.ui.components.CreateTextFileDialog
import com.example.ui.components.FileContextBottomSheet
import com.example.ui.components.ItemPropertiesDialog
import com.example.ui.components.MoveItemDialog
import com.example.ui.components.OrbynBottomNavBar
import com.example.ui.components.OrbynTab
import com.example.ui.components.OrbynTopBar
import com.example.ui.components.ProfileSettingsDialog
import com.example.ui.components.RenameItemDialog
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.FileDetailsScreen
import com.example.ui.screens.FileExplorerScreen
import com.example.ui.screens.GraphScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.UniversalSearchScreen
import com.example.ui.screens.WorkspacesScreen
import com.example.ui.theme.OrbynTheme
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private const val ROUTE_SEARCH = "search"
private const val ROUTE_DETAILS = "details/{itemId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: OrbynViewModel = viewModel()
            val isDark by vm.isDarkTheme.collectAsStateWithLifecycle()
            OrbynTheme(darkTheme = isDark) {
                OrbynAppShell(viewModel = vm, isDarkTheme = isDark)
            }
        }
    }
}

@Composable
private fun OrbynAppShell(
    viewModel: OrbynViewModel,
    isDarkTheme: Boolean,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val dataState by viewModel.data.collectAsStateWithLifecycle()
    val explorerState by viewModel.explorer.collectAsStateWithLifecycle()
    val searchState by viewModel.search.collectAsStateWithLifecycle()
    val activeSpaceId by viewModel.activeSpaceId.collectAsStateWithLifecycle()
    val spacesQuery by viewModel.spacesQuery.collectAsStateWithLifecycle()
    val activityFilter by viewModel.activityFilter.collectAsStateWithLifecycle()
    val selectedGraphNodeId by viewModel.selectedGraphNodeId.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            snackbarHostState.showSnackbar(toastMessage!!)
            viewModel.clearToast()
        }
    }

    // Real multi-file SAF Document Import (copies real bytes into active directory)
    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importUris(uris)
    }

    // Real zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importUris(uris, targetFolderOverride = "/Images")
    }

    // Real SAF Folder Mount (SD Card, Downloads, Drive, etc.)
    val mountFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            viewModel.mountSafTree(treeUri)
        }
    }

    fun shareItem(item: OrbynItem) {
        if (item.isFolder) {
            viewModel.showToast("Zip the folder first to share it")
            return
        }
        val uri = runCatching { viewModel.fileEngine.getShareableUri(item) }.getOrNull()
        if (uri == null) {
            viewModel.showToast("Cannot share this item")
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${item.name}"))
    }

    fun openExternal(item: OrbynItem) {
        if (item.isFolder) return
        val uri = runCatching { viewModel.fileEngine.getShareableUri(item) }.getOrNull()
        if (uri == null) {
            viewModel.showToast("File unavailable")
            return
        }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(viewIntent) }.onFailure {
            viewModel.showToast("No external app found for ${item.extension.ifBlank { "this file" }}")
        }
    }

    var contextSheetItem by remember { mutableStateOf<OrbynItem?>(null) }
    var renameTarget by remember { mutableStateOf<OrbynItem?>(null) }
    var moveTarget by remember { mutableStateOf<OrbynItem?>(null) }
    var assignSpaceTarget by remember { mutableStateOf<OrbynItem?>(null) }
    var propertiesTarget by remember { mutableStateOf<OrbynItem?>(null) }
    var propertiesSha256 by remember { mutableStateOf("Calculating…") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateTextFileDialog by remember { mutableStateOf(false) }
    var showCreateSpaceDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(propertiesTarget?.id) {
        val target = propertiesTarget
        if (target != null && !target.isFolder) {
            propertiesSha256 = "Calculating…"
            propertiesSha256 = withContext(Dispatchers.IO) {
                runCatching { viewModel.fileEngine.computeSha256(target) }.getOrDefault("Unavailable")
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: OrbynTab.HOME.route
    val showSharedTopBar = currentRoute != ROUTE_SEARCH && currentRoute != ROUTE_DETAILS
    val showBottomBar = currentRoute != ROUTE_SEARCH
    val currentTab = when (currentRoute) {
        OrbynTab.EXPLORE.route, ROUTE_DETAILS -> OrbynTab.EXPLORE
        OrbynTab.SPACES.route -> OrbynTab.SPACES
        OrbynTab.GRAPH.route -> OrbynTab.GRAPH
        OrbynTab.ACTIVITY.route -> OrbynTab.ACTIVITY
        else -> OrbynTab.HOME
    }

    fun navigateToTab(tab: OrbynTab) {
        navController.navigate(tab.route) {
            popUpTo(OrbynTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openItemDetails(item: OrbynItem) {
        viewModel.recordItemOpened(item)
        val encoded = Base64.encodeToString(
            item.id.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        navController.navigate("details/$encoded") { launchSingleTop = true }
    }

    val freeSpaceLabel = remember(dataState.storage.deviceFreeGb) {
        String.format(Locale.US, "%.1f GB free", dataState.storage.deviceFreeGb)
    }

    val userInitials = remember(dataState.userName) {
        dataState.userName.trim().split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "OR" }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(bottom = if (showBottomBar) 80.dp else 12.dp))
        },
        topBar = {
            if (showSharedTopBar) {
                OrbynTopBar(
                    userInitials = userInitials,
                    onOpenCommandSearch = {
                        if (!searchState.semanticEnabled) viewModel.toggleSemanticSearch()
                        navController.navigate(ROUTE_SEARCH)
                    },
                    onOpenProfileSettings = { showProfileDialog = true },
                    modifier = Modifier.statusBarsPadding(),
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                OrbynBottomNavBar(currentTab = currentTab, onSelectTab = ::navigateToTab)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .let { if (!showSharedTopBar) it.statusBarsPadding() else it },
        ) {
            NavHost(navController = navController, startDestination = OrbynTab.HOME.route) {
                composable(OrbynTab.HOME.route) {
                    HomeDashboardScreen(
                        dataState = dataState,
                        onOpenSearch = { navController.navigate(ROUTE_SEARCH) },
                        onOpenExplorerRoot = {
                            viewModel.navigateToPath(StorageVolume.INTERNAL, "/")
                            navigateToTab(OrbynTab.EXPLORE)
                        },
                        onOpenMountedFolder = {
                            viewModel.setExplorerVolume(StorageVolume.MOUNTED)
                            navigateToTab(OrbynTab.EXPLORE)
                        },
                        onMountSafFolder = { mountFolderLauncher.launch(null) },
                        onOpenCategory = { category ->
                            viewModel.openCategoryInExplorer(category)
                            navigateToTab(OrbynTab.EXPLORE)
                        },
                        onOpenSpaces = { navigateToTab(OrbynTab.SPACES) },
                        onOpenSpace = { spaceId ->
                            viewModel.setActiveSpace(spaceId)
                            navigateToTab(OrbynTab.SPACES)
                        },
                        onOpenFile = ::openItemDetails,
                        onFileMoreClick = { contextSheetItem = it },
                        onQuickCreateFolder = {
                            navigateToTab(OrbynTab.EXPLORE)
                            showCreateFolderDialog = true
                        },
                        onQuickPickPhotos = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onQuickImport = { importFilesLauncher.launch(arrayOf("*/*")) },
                        onQuickNewSpace = { showCreateSpaceDialog = true },
                        onScanDuplicates = { viewModel.scanDuplicates() },
                        onCleanDuplicateSet = { viewModel.removeDuplicateCopies(it) },
                    )
                }

                composable(OrbynTab.EXPLORE.route) {
                    val visibleItems = remember(dataState, explorerState) {
                        viewModel.getFilteredExplorerItems(dataState, explorerState)
                    }
                    FileExplorerScreen(
                        explorerState = explorerState,
                        items = visibleItems,
                        safFolders = dataState.safFolders,
                        freeSpaceLabel = freeSpaceLabel,
                        onSelectVolume = { viewModel.setExplorerVolume(it) },
                        onSelectSafMount = { viewModel.openSafMount(it.uriString, it.displayName) },
                        onMountSafFolder = { mountFolderLauncher.launch(null) },
                        onNavigatePath = { path -> viewModel.navigateToPath(explorerState.volume, path) },
                        onFilterChange = { viewModel.updateExplorerFilter(it) },
                        onToggleViewMode = { viewModel.toggleGridMode() },
                        onCycleSort = { viewModel.cycleSortMode() },
                        onCycleTypeFilter = { viewModel.cycleExplorerTypeFilter() },
                        onToggleHidden = { viewModel.toggleShowHidden() },
                        onToggleSelectMode = { viewModel.toggleSelectMode() },
                        onToggleItemSelected = { viewModel.toggleItemSelected(it) },
                        onDeleteSelected = { viewModel.deleteItems(explorerState.selectedIds) },
                        onOpenItem = { item ->
                            if (item.isFolder) {
                                viewModel.navigateToPath(item.volume, item.fullPath)
                            } else {
                                openItemDetails(item)
                            }
                        },
                        onMoreClick = { contextSheetItem = it },
                        onFabClick = { showCreateSheet = true },
                    )
                }

                composable(OrbynTab.SPACES.route) {
                    WorkspacesScreen(
                        spaces = dataState.spaces,
                        allItems = dataState.items,
                        activeSpaceId = activeSpaceId,
                        filterQuery = spacesQuery,
                        onFilterChange = { viewModel.updateSpacesQuery(it) },
                        onSelectSpace = { viewModel.setActiveSpace(it) },
                        onNewSpaceClick = { showCreateSpaceDialog = true },
                        onDeleteSpace = { viewModel.deleteSpace(it) },
                        onOpenFile = ::openItemDetails,
                        onUnlinkItemFromSpace = { itemId, spaceId -> viewModel.unlinkItemFromSpace(itemId, spaceId) },
                        onAddNote = { spaceId, title, content -> viewModel.addSpaceNote(spaceId, title, content) },
                        onDeleteNote = { viewModel.deleteSpaceNote(it) },
                    )
                }

                composable(OrbynTab.GRAPH.route) {
                    GraphScreen(
                        spaces = dataState.spaces,
                        items = dataState.items,
                        selectedNodeId = selectedGraphNodeId,
                        onSelectNode = { viewModel.selectGraphNode(it) },
                        onOpenSpace = { spaceId ->
                            viewModel.setActiveSpace(spaceId)
                            navigateToTab(OrbynTab.SPACES)
                        },
                        onOpenFile = { itemId ->
                            dataState.items.firstOrNull { it.id == itemId }?.let(::openItemDetails)
                        },
                    )
                }

                composable(OrbynTab.ACTIVITY.route) {
                    ActivityScreen(
                        activities = dataState.activities,
                        activeFilter = activityFilter,
                        onSelectFilter = { viewModel.setActivityFilter(it) },
                        onClearAll = { viewModel.clearActivities() },
                        onEntryClick = { entry ->
                            when {
                                entry.relatedItemId != null -> {
                                    val found = dataState.items.firstOrNull { it.id == entry.relatedItemId }
                                    if (found != null && !found.isFolder) {
                                        openItemDetails(found)
                                    } else if (found != null) {
                                        viewModel.navigateToPath(found.volume, found.fullPath)
                                        navigateToTab(OrbynTab.EXPLORE)
                                    }
                                }
                                entry.relatedSpaceId != null -> {
                                    viewModel.setActiveSpace(entry.relatedSpaceId)
                                    navigateToTab(OrbynTab.SPACES)
                                }
                            }
                        },
                    )
                }

                composable(ROUTE_SEARCH) {
                    val bundle = remember(dataState, searchState) {
                        viewModel.computeSearchResults(dataState, searchState)
                    }
                    UniversalSearchScreen(
                        searchState = searchState,
                        results = bundle,
                        onBack = { navController.popBackStack() },
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSelectFilter = { viewModel.updateSearchFilter(it) },
                        onToggleSemantic = { viewModel.toggleSemanticSearch() },
                        onOpenItem = { item ->
                            if (item.isFolder) {
                                viewModel.navigateToPath(item.volume, item.fullPath)
                                navigateToTab(OrbynTab.EXPLORE)
                            } else {
                                openItemDetails(item)
                            }
                        },
                        onOpenSpace = { spaceId ->
                            viewModel.setActiveSpace(spaceId)
                            navigateToTab(OrbynTab.SPACES)
                        },
                        onMountSafFolder = { mountFolderLauncher.launch(null) },
                    )
                }

                composable(
                    route = ROUTE_DETAILS,
                    arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
                ) { entry ->
                    val encodedId = entry.arguments?.getString("itemId").orEmpty()
                    val decodedId = runCatching {
                        String(Base64.decode(encodedId, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
                    }.getOrDefault(encodedId)
                    val item = dataState.items.firstOrNull { it.id == decodedId }
                    if (item != null) {
                        val connectedSpaces = remember(dataState.spaces, item.id) {
                            dataState.spaces.filter { item.id in it.linkedItemIds }
                        }
                        FileDetailsScreen(
                            item = item,
                            fileEngine = viewModel.fileEngine,
                            connectedSpaces = connectedSpaces,
                            onBack = { navController.popBackStack() },
                            onShare = { shareItem(item) },
                            onToggleBookmark = { viewModel.toggleBookmark(item) },
                            onOpenExternal = { openExternal(item) },
                            onMoveClick = { moveTarget = item },
                            onSpaceClick = { assignSpaceTarget = item },
                            onDeleteClick = {
                                viewModel.deleteItems(setOf(item.id))
                                navController.popBackStack()
                            },
                            onSaveText = { newText -> viewModel.saveFileText(item, newText) },
                            onExtractArchive = { viewModel.extractArchive(item) },
                            onOpenSpace = { spaceId ->
                                viewModel.setActiveSpace(spaceId)
                                navigateToTab(OrbynTab.SPACES)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateActionBottomSheet(
            onDismiss = { showCreateSheet = false },
            onNewFolder = {
                showCreateSheet = false
                showCreateFolderDialog = true
            },
            onNewTextFile = {
                showCreateSheet = false
                showCreateTextFileDialog = true
            },
            onImportFiles = {
                showCreateSheet = false
                importFilesLauncher.launch(arrayOf("*/*"))
            },
            onMountSafFolder = {
                showCreateSheet = false
                mountFolderLauncher.launch(null)
            },
        )
    }

    contextSheetItem?.let { item ->
        FileContextBottomSheet(
            item = item,
            onDismiss = { contextSheetItem = null },
            onCopy = {
                val dest = if (item.volume == StorageVolume.INTERNAL) item.parentPath else "/Downloads"
                viewModel.copyItem(item, dest)
                contextSheetItem = null
            },
            onMove = { moveTarget = item; contextSheetItem = null },
            onRename = { renameTarget = item; contextSheetItem = null },
            onShare = { shareItem(item); contextSheetItem = null },
            onAddSpace = { assignSpaceTarget = item; contextSheetItem = null },
            onArchiveOrExtract = {
                if (item.extension.equals("ZIP", ignoreCase = true)) {
                    viewModel.extractArchive(item)
                } else {
                    viewModel.archiveItem(item)
                }
                contextSheetItem = null
            },
            onProperties = { propertiesTarget = item; contextSheetItem = null },
            onDelete = { viewModel.deleteItems(setOf(item.id)); contextSheetItem = null },
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name -> viewModel.createFolder(name); showCreateFolderDialog = false },
        )
    }

    if (showCreateTextFileDialog) {
        CreateTextFileDialog(
            onDismiss = { showCreateTextFileDialog = false },
            onCreate = { name, content -> viewModel.createTextFile(name, content); showCreateTextFileDialog = false },
        )
    }

    if (showCreateSpaceDialog) {
        CreateSpaceDialog(
            onDismiss = { showCreateSpaceDialog = false },
            onCreate = { name, tags, accent ->
                viewModel.createSpace(name, tags, accent)
                showCreateSpaceDialog = false
                navigateToTab(OrbynTab.SPACES)
            },
        )
    }

    renameTarget?.let { item ->
        RenameItemDialog(
            currentName = item.name,
            onDismiss = { renameTarget = null },
            onRename = { newName -> viewModel.renameItem(item, newName); renameTarget = null },
        )
    }

    moveTarget?.let { item ->
        val destinations = remember(dataState.items) { viewModel.getLocalFoldersForMove(dataState) }
        MoveItemDialog(
            item = item,
            destinations = destinations,
            onDismiss = { moveTarget = null },
            onMove = { path -> viewModel.moveItem(item, path); moveTarget = null },
        )
    }

    assignSpaceTarget?.let { item ->
        AssignToSpaceDialog(
            item = item,
            spaces = dataState.spaces,
            onDismiss = { assignSpaceTarget = null },
            onSelectSpace = { spaceId -> viewModel.linkItemToSpace(item, spaceId) },
        )
    }

    propertiesTarget?.let { item ->
        ItemPropertiesDialog(
            item = item,
            sha256 = propertiesSha256,
            onDismiss = { propertiesTarget = null },
        )
    }

    if (showProfileDialog) {
        ProfileSettingsDialog(
            userName = dataState.userName,
            isDarkTheme = isDarkTheme,
            storage = dataState.storage,
            indexedCount = dataState.indexedFileCount,
            safFolders = dataState.safFolders,
            onUpdateUserName = { viewModel.updateUserName(it) },
            onToggleTheme = { viewModel.toggleTheme() },
            onMountSafFolder = { mountFolderLauncher.launch(null) },
            onUnmountSafFolder = { viewModel.unmountSafTree(it.uriString, it.displayName) },
            onReindexNow = { viewModel.refreshAll(scanDuplicatesNow = true, showCompleteToast = true) },
            onDismiss = { showProfileDialog = false },
        )
    }
}
