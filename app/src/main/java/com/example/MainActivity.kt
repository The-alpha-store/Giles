package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.OrbynItem
import com.example.ui.OrbynViewModel
import com.example.ui.components.AssignToSpaceDialog
import com.example.ui.components.CreateActionBottomSheet
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.CreateSpaceDialog
import com.example.ui.components.CreateTextFileDialog
import com.example.ui.components.FileContextBottomSheet
import com.example.ui.components.ItemPropertiesDialog
import com.example.ui.components.MoveItemDialog
import com.example.ui.components.OrbynAmbientBackground
import com.example.ui.components.OrbynBottomNavBar
import com.example.ui.components.OrbynNavigationRail
import com.example.ui.components.OrbynTab
import com.example.ui.components.OrbynTopBar
import com.example.ui.components.ProfileSettingsDialog
import com.example.ui.components.RenameItemDialog
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.FileDetailsScreen
import com.example.ui.screens.FileExplorerScreen
import com.example.ui.screens.GraphScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.UniversalSearchScreen
import com.example.ui.screens.VolumesScreen
import com.example.ui.screens.WorkspacesScreen
import com.example.ui.theme.OrbynTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val ROUTE_SEARCH = "search"
private const val ROUTE_CONSOLE = "console"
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val dataState by viewModel.data.collectAsStateWithLifecycle()
    val explorerState by viewModel.explorer.collectAsStateWithLifecycle()
    val clipboard by viewModel.clipboard.collectAsStateWithLifecycle()
    val searchState by viewModel.search.collectAsStateWithLifecycle()
    val consoleEntries by viewModel.consoleEntries.collectAsStateWithLifecycle()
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

    // Re-check storage permissions & hardware volumes whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onSystemStorageChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Hot-plug SD Card / USB OTG mount & eject receiver
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addDataScheme("file")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val msg = when (intent?.action) {
                    Intent.ACTION_MEDIA_MOUNTED -> "Storage volume mounted"
                    Intent.ACTION_MEDIA_REMOVED, Intent.ACTION_MEDIA_EJECT -> "Storage volume ejected"
                    else -> "Storage state updated"
                }
                viewModel.onSystemStorageChanged(msg)
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Legacy runtime storage permission launcher (Android 8–10)
    val legacyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.all { it }
        viewModel.onSystemStorageChanged(if (granted) "Storage access granted" else "Storage permission denied")
    }

    fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val specific = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            runCatching { context.startActivity(specific) }
                .onFailure {
                    runCatching { context.startActivity(fallback) }
                        .onFailure { viewModel.showToast("Open Android Settings → Apps → ORBYN → All files access") }
                }
        } else {
            val perms = buildList {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
            legacyPermLauncher.launch(perms)
        }
    }

    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importUris(uris)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importUris(uris, targetSubfolder = "Images")
    }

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
            viewModel.showToast("Compress the folder to .zip first to share it")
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
            viewModel.showToast("No app found to open ${item.extension.ifBlank { "this file" }}")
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
    val showTopBar = currentRoute != ROUTE_SEARCH && currentRoute != ROUTE_CONSOLE && currentRoute != ROUTE_DETAILS
    val showBottomBar = currentRoute != ROUTE_SEARCH && currentRoute != ROUTE_CONSOLE
    val currentTab = when (currentRoute) {
        OrbynTab.FILES.route, ROUTE_DETAILS -> OrbynTab.FILES
        OrbynTab.GRAPH.route -> OrbynTab.GRAPH
        OrbynTab.VOLUMES.route -> OrbynTab.VOLUMES
        OrbynTab.SPACES.route -> OrbynTab.SPACES
        OrbynTab.TIMELINE.route -> OrbynTab.TIMELINE
        else -> OrbynTab.HOME
    }

    fun navigateToRoute(route: String) {
        navController.navigate(route) {
            if (route in setOf(OrbynTab.HOME.route, OrbynTab.FILES.route, OrbynTab.GRAPH.route, OrbynTab.VOLUMES.route, OrbynTab.SPACES.route, OrbynTab.TIMELINE.route)) {
                popUpTo(OrbynTab.HOME.route) { saveState = true }
                restoreState = true
            }
            launchSingleTop = true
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

    val userInitials = remember(dataState.userName) {
        dataState.userName.trim().split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "OR" }
    }
    val activeVolume = remember(dataState.volumes, explorerState.volumeId) { viewModel.activeVolume() }

    OrbynAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    OrbynNavigationRail(
                        currentRoute = currentRoute,
                        onNavigate = ::navigateToRoute,
                        onOpenSettings = { showProfileDialog = true },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (!isExpanded && showBottomBar) 94.dp else 16.dp),
                        )
                    },
                    topBar = {
                        if (showTopBar) {
                            OrbynTopBar(
                                userInitials = userInitials,
                                hasActivePermissionWarning = !dataState.permissionStatus.hasAllFilesAccess,
                                onQuickCreate = { showCreateSheet = true },
                                onOpenTimeline = { navigateToRoute(OrbynTab.TIMELINE.route) },
                                onOpenProfileSettings = { showProfileDialog = true },
                                modifier = Modifier.statusBarsPadding(),
                            )
                        }
                    },
                    bottomBar = {
                        if (!isExpanded && showBottomBar) {
                            OrbynBottomNavBar(
                                currentTab = currentTab,
                                onSelectTab = { navigateToRoute(it.route) },
                                onOpenConsole = { navigateToRoute(ROUTE_CONSOLE) },
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .let { if (!showTopBar) it.statusBarsPadding() else it },
                    ) {
                        NavHost(navController = navController, startDestination = OrbynTab.HOME.route) {
                            composable(OrbynTab.HOME.route) {
                                HomeDashboardScreen(
                                    dataState = dataState,
                                    onOpenSearch = { navigateToRoute(ROUTE_SEARCH) },
                                    onOpenVolume = { vol ->
                                        viewModel.openVolume(vol)
                                        navigateToRoute(OrbynTab.FILES.route)
                                    },
                                    onOpenVolumesHub = { navigateToRoute(OrbynTab.VOLUMES.route) },
                                    onOpenSpaces = { navigateToRoute(OrbynTab.SPACES.route) },
                                    onOpenSpace = { spId ->
                                        viewModel.setActiveSpace(spId)
                                        navigateToRoute(OrbynTab.SPACES.route)
                                    },
                                    onOpenTimeline = { navigateToRoute(OrbynTab.TIMELINE.route) },
                                    onOpenConsole = { navigateToRoute(ROUTE_CONSOLE) },
                                    onOpenCategory = { cat ->
                                        viewModel.openCategoryInExplorer(cat)
                                        navigateToRoute(OrbynTab.FILES.route)
                                    },
                                    onOpenFile = ::openItemDetails,
                                    onFileMoreClick = { contextSheetItem = it },
                                    onGrantAllFilesAccess = ::requestAllFilesAccess,
                                    onMountSafFolder = { mountFolderLauncher.launch(null) },
                                    onQuickCreateFolder = {
                                        navigateToRoute(OrbynTab.FILES.route)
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

                            composable(OrbynTab.FILES.route) {
                                val visibleItems = remember(dataState, explorerState) {
                                    viewModel.getFilteredExplorerItems(dataState, explorerState)
                                }
                                FileExplorerScreen(
                                    explorerState = explorerState,
                                    activeVolume = activeVolume,
                                    volumes = dataState.volumes,
                                    items = visibleItems,
                                    clipboard = clipboard,
                                    onSelectVolume = { viewModel.openVolume(it) },
                                    onNavigatePath = { path -> viewModel.navigateToPath(activeVolume, path) },
                                    onNavigateUp = { viewModel.navigateUp() },
                                    onFilterChange = { viewModel.updateExplorerFilter(it) },
                                    onToggleViewMode = { viewModel.toggleGridMode() },
                                    onCycleSort = { viewModel.cycleSortMode() },
                                    onCycleTypeFilter = { viewModel.cycleExplorerTypeFilter() },
                                    onToggleHidden = { viewModel.toggleShowHidden() },
                                    onToggleSelectMode = { viewModel.toggleSelectMode() },
                                    onToggleItemSelected = { viewModel.toggleItemSelected(it) },
                                    onDeleteSelected = { viewModel.deleteItems(explorerState.selectedIds) },
                                    onCopySelected = {
                                        val list = visibleItems.filter { it.id in explorerState.selectedIds }
                                        if (list.isNotEmpty()) viewModel.setClipboardCopy(list)
                                    },
                                    onCutSelected = {
                                        val list = visibleItems.filter { it.id in explorerState.selectedIds }
                                        if (list.isNotEmpty()) viewModel.setClipboardCut(list)
                                    },
                                    onPasteHere = { viewModel.pasteClipboardHere() },
                                    onClearClipboard = { viewModel.clearClipboard() },
                                    onGrantAllFilesAccess = ::requestAllFilesAccess,
                                    onMountSafFolder = { mountFolderLauncher.launch(null) },
                                    onOpenItem = { item ->
                                        if (item.isFolder) {
                                            val vol = dataState.volumes.firstOrNull { it.id == item.volumeId } ?: activeVolume
                                            viewModel.navigateToPath(vol, item.fullPath)
                                        } else {
                                            openItemDetails(item)
                                        }
                                    },
                                    onMoreClick = { contextSheetItem = it },
                                    onFabClick = { showCreateSheet = true },
                                )
                            }

                            composable(OrbynTab.VOLUMES.route) {
                                VolumesScreen(
                                    volumes = dataState.volumes,
                                    permissionStatus = dataState.permissionStatus,
                                    onOpenVolume = { vol ->
                                        viewModel.openVolume(vol)
                                        navigateToRoute(OrbynTab.FILES.route)
                                    },
                                    onGrantAllFilesAccess = ::requestAllFilesAccess,
                                    onMountSafFolder = { mountFolderLauncher.launch(null) },
                                    onUnmountSaf = { uri, name -> viewModel.unmountSafTree(uri, name) },
                                    onRefreshVolumes = { viewModel.onSystemStorageChanged("Volumes refreshed") },
                                )
                            }

                            composable(OrbynTab.SPACES.route) {
                                WorkspacesScreen(
                                    spaces = dataState.spaces,
                                    allItems = dataState.indexedItems,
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
                                    dataState = dataState,
                                    selectedNodeId = selectedGraphNodeId,
                                    onSelectNode = { viewModel.selectGraphNode(it) },
                                    onOpenSearch = { navigateToRoute(ROUTE_SEARCH) },
                                    onOpenSettings = { showProfileDialog = true },
                                    onOpenVolume = { vol ->
                                        viewModel.openVolume(vol)
                                        navigateToRoute(OrbynTab.FILES.route)
                                    },
                                    onOpenSpace = { spaceId ->
                                        viewModel.setActiveSpace(spaceId)
                                        navigateToRoute(OrbynTab.SPACES.route)
                                    },
                                    onOpenSpacesHub = { navigateToRoute(OrbynTab.SPACES.route) },
                                    onOpenFile = { itemId ->
                                        viewModel.findItemById(itemId)?.let(::openItemDetails)
                                    },
                                    onOpenConsole = { navigateToRoute(ROUTE_CONSOLE) },
                                    onMountSafFolder = { mountFolderLauncher.launch(null) },
                                    onGrantAllFilesAccess = ::requestAllFilesAccess,
                                    onReindexAndScan = { viewModel.refreshAll(scanDuplicatesNow = true, showCompleteToast = true) },
                                    onScanDuplicates = { viewModel.scanDuplicates() },
                                    onCreateNewSpace = { showCreateSpaceDialog = true },
                                    onQuickCreateAction = { showCreateSheet = true },
                                    onShareReport = {
                                        val report = buildString {
                                            appendLine("{")
                                            appendLine("""  "app": "ORBYN",""")
                                            appendLine("""  "all_files_access": ${dataState.permissionStatus.hasAllFilesAccess},""")
                                            appendLine("""  "volumes": ${dataState.volumes.size},""")
                                            appendLine("""  "indexed_files": ${dataState.indexedFileCount},""")
                                            appendLine("""  "duplicate_groups": ${dataState.duplicates.size},""")
                                            appendLine("""  "device_free": "${com.example.data.OrbynFileEngine.formatFileSize(dataState.storage.deviceFreeBytes)}"""")
                                            append("}")
                                        }
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "ORBYN Storage Report")
                                            putExtra(Intent.EXTRA_TEXT, report)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share storage report"))
                                    },
                                )
                            }

                            composable(OrbynTab.TIMELINE.route) {
                                ActivityScreen(
                                    activities = dataState.activities,
                                    activeFilter = activityFilter,
                                    onSelectFilter = { viewModel.setActivityFilter(it) },
                                    onClearAll = { viewModel.clearActivities() },
                                    onEntryClick = { entry ->
                                        when {
                                            entry.relatedItemId != null -> {
                                                val found = viewModel.findItemById(entry.relatedItemId)
                                                if (found != null && !found.isFolder) {
                                                    openItemDetails(found)
                                                } else if (found != null) {
                                                    val vol = dataState.volumes.firstOrNull { it.id == found.volumeId } ?: activeVolume
                                                    viewModel.navigateToPath(vol, found.fullPath)
                                                    navigateToRoute(OrbynTab.FILES.route)
                                                }
                                            }
                                            entry.relatedSpaceId != null -> {
                                                viewModel.setActiveSpace(entry.relatedSpaceId)
                                                navigateToRoute(OrbynTab.SPACES.route)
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
                                            val vol = dataState.volumes.firstOrNull { it.id == item.volumeId } ?: activeVolume
                                            viewModel.navigateToPath(vol, item.fullPath)
                                            navigateToRoute(OrbynTab.FILES.route)
                                        } else {
                                            openItemDetails(item)
                                        }
                                    },
                                    onOpenSpace = { spaceId ->
                                        viewModel.setActiveSpace(spaceId)
                                        navigateToRoute(OrbynTab.SPACES.route)
                                    },
                                    onMountSafFolder = { mountFolderLauncher.launch(null) },
                                )
                            }

                            composable(ROUTE_CONSOLE) {
                                ConsoleScreen(
                                    activeVolume = activeVolume,
                                    currentPath = explorerState.currentPath.ifBlank { activeVolume.rootPath },
                                    entries = consoleEntries,
                                    onBack = { navController.popBackStack() },
                                    onExecute = { viewModel.executeConsoleCommand(it) },
                                    onClear = { viewModel.clearConsole() },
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
                                val item = remember(decodedId, dataState.indexedItems, explorerState.rawEntries) {
                                    viewModel.findItemById(decodedId)
                                }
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
                                            navigateToRoute(OrbynTab.SPACES.route)
                                        },
                                        onToast = { viewModel.showToast(it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateActionBottomSheet(
            activeVolumeLabel = activeVolume.label,
            isWritable = activeVolume.isWritable,
            onDismiss = { showCreateSheet = false },
            onNewFolder = { showCreateSheet = false; showCreateFolderDialog = true },
            onNewTextFile = { showCreateSheet = false; showCreateTextFileDialog = true },
            onImportFiles = { showCreateSheet = false; importFilesLauncher.launch(arrayOf("*/*")) },
            onMountSafFolder = { showCreateSheet = false; mountFolderLauncher.launch(null) },
            onOpenConsole = { showCreateSheet = false; navigateToRoute(ROUTE_CONSOLE) },
        )
    }

    contextSheetItem?.let { item ->
        FileContextBottomSheet(
            item = item,
            onDismiss = { contextSheetItem = null },
            onCopy = { viewModel.setClipboardCopy(listOf(item)); contextSheetItem = null },
            onCut = { viewModel.setClipboardCut(listOf(item)); contextSheetItem = null },
            onMove = { moveTarget = item; contextSheetItem = null },
            onRename = { renameTarget = item; contextSheetItem = null },
            onShare = { shareItem(item); contextSheetItem = null },
            onAddSpace = { assignSpaceTarget = item; contextSheetItem = null },
            onArchiveOrExtract = {
                if (item.extension.equals("ZIP", ignoreCase = true)) viewModel.extractArchive(item) else viewModel.archiveItem(item)
                contextSheetItem = null
            },
            onProperties = { propertiesTarget = item; contextSheetItem = null },
            onDelete = { viewModel.deleteItems(setOf(item.id)); contextSheetItem = null },
            onOpenOrInstall = {
                openItemDetails(item)
                contextSheetItem = null
            },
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
                navigateToRoute(OrbynTab.SPACES.route)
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
        val destinations = remember(dataState.volumes) { viewModel.getMoveDestinationFolders() }
        MoveItemDialog(
            item = item,
            destinations = destinations,
            onDismiss = { moveTarget = null },
            onMove = { destPath -> viewModel.moveItem(item, destPath); moveTarget = null },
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
            hasAllFilesAccess = dataState.permissionStatus.hasAllFilesAccess,
            storage = dataState.storage,
            indexedCount = dataState.indexedFileCount,
            safFolders = dataState.safFolders,
            onUpdateUserName = { viewModel.updateUserName(it) },
            onToggleTheme = { viewModel.toggleTheme() },
            onGrantAllFilesAccess = ::requestAllFilesAccess,
            onMountSafFolder = { mountFolderLauncher.launch(null) },
            onUnmountSafFolder = { viewModel.unmountSafTree(it.uriString, it.displayName) },
            onReindexNow = { viewModel.refreshAll(scanDuplicatesNow = true, showCompleteToast = true) },
            onDismiss = { showProfileDialog = false },
        )
    }
}
