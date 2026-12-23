package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.NoteWithDetails
import com.example.notifications.ReminderChannel
import com.example.ui.components.QuickNoteBottomSheet
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PrivateVaultGateScreen
import com.example.ui.screens.PrivateVaultPinSetupDialog
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemCollectionScreen
import com.example.ui.screens.SystemCollectionType
import com.example.ui.theme.LocalSainygicColors
import com.example.ui.theme.SainygicTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.NoteEditorViewModel
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val EDITOR = "editor/{noteId}"
    const val FOLDER_DETAIL = "folder_detail/{folderId}"
    const val SYSTEM_COLLECTION = "system_collection/{type}"
    const val PRIVATE_VAULT = "private_vault"
    const val ADMIN_PANEL = "admin_panel"

    fun editor(noteId: String) = "editor/$noteId"
    fun folderDetail(folderId: String) = "folder_detail/$folderId"
    fun systemCollection(type: SystemCollectionType) = "system_collection/${type.name}"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkNoteId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkNoteId = intent?.getStringExtra(ReminderChannel.EXTRA_NOTE_ID)

        val app = application as SainygicApp
        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app, app.container)
            )
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()
            val pinGateChecked by mainViewModel.pinGateChecked.collectAsStateWithLifecycle()

            SainygicTheme(
                isLightTheme = settings.isLightTheme,
                fontSizeOption = settings.fontSizeOption
            ) {
                if (!pinGateChecked) {
                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                } else if (isLocked) {
                    PinLockScreen(
                        onVerifyPin = { pin -> mainViewModel.verifyPin(pin) },
                        onUnlocked = { mainViewModel.unlock() }
                    )
                } else {
                    SainygicMainShell(
                        app = app,
                        mainViewModel = mainViewModel,
                        initialDeepLinkNoteId = pendingDeepLinkNoteId,
                        onConsumedDeepLink = { pendingDeepLinkNoteId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingDeepLinkNoteId = intent.getStringExtra(ReminderChannel.EXTRA_NOTE_ID)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SainygicMainShell(
    app: SainygicApp,
    mainViewModel: MainViewModel,
    initialDeepLinkNoteId: String?,
    onConsumedDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val extended = LocalSainygicColors.current

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val isVaultUnlocked by mainViewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val folders by mainViewModel.folders.collectAsStateWithLifecycle()
    val activeNotes by mainViewModel.activeNotes.collectAsStateWithLifecycle()
    val quickNotes by mainViewModel.quickNotes.collectAsStateWithLifecycle()
    val privateNotes by mainViewModel.privateNotes.collectAsStateWithLifecycle()
    val favoriteNotes by mainViewModel.favoriteNotes.collectAsStateWithLifecycle()
    val archivedNotes by mainViewModel.archivedNotes.collectAsStateWithLifecycle()
    val trashedNotes by mainViewModel.trashedNotes.collectAsStateWithLifecycle()
    val selectedHomeFolderId by mainViewModel.selectedHomeFolderId.collectAsStateWithLifecycle()
    val quickNotesCount by mainViewModel.quickNotesCount.collectAsStateWithLifecycle()
    val privateNotesCount by mainViewModel.privateNotesCount.collectAsStateWithLifecycle()
    val favoriteCount by mainViewModel.favoriteCount.collectAsStateWithLifecycle()
    val archiveCount by mainViewModel.archiveCount.collectAsStateWithLifecycle()
    val trashCount by mainViewModel.trashCount.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by mainViewModel.searchFilter.collectAsStateWithLifecycle()
    val searchDateFilter by mainViewModel.searchDateFilter.collectAsStateWithLifecycle()
    val searchFolderId by mainViewModel.searchFolderId.collectAsStateWithLifecycle()
    val searchResults by mainViewModel.searchResults.collectAsStateWithLifecycle()
    val storageStats by mainViewModel.storageStats.collectAsStateWithLifecycle()

    var showFabMenu by remember { mutableStateOf(false) }
    var showQuickNoteSheet by remember { mutableStateOf(false) }
    var pendingVaultPinCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) {
        mainViewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(initialDeepLinkNoteId) {
        if (!initialDeepLinkNoteId.isNullOrBlank()) {
            navController.navigate(Routes.editor(initialDeepLinkNoteId))
            onConsumedDeepLink()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Auto-lock Private Vault when navigating away to main tabs / folder views
    LaunchedEffect(currentRoute) {
        if (currentRoute != null &&
            currentRoute != Routes.PRIVATE_VAULT &&
            currentRoute != Routes.EDITOR &&
            isVaultUnlocked
        ) {
            mainViewModel.lockVault()
        }
    }

    fun handleMakePrivateAction(item: NoteWithDetails) {
        if (!item.note.isPrivate && !settings.isVaultPinConfigured) {
            pendingVaultPinCallback = { mainViewModel.togglePrivate(item) }
        } else {
            mainViewModel.togglePrivate(item)
        }
    }

    val bottomTabs = remember {
        listOf(
            BottomTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab(Routes.FOLDERS, "Folders", Icons.Filled.Folder, Icons.Outlined.Folder),
            BottomTab(Routes.SEARCH, "Search", Icons.Filled.Search, Icons.Filled.Search),
            BottomTab(Routes.SETTINGS, "Settings", Icons.Filled.Tune, Icons.Filled.Tune)
        )
    }

    val isMainTab = currentRoute in setOf(Routes.HOME, Routes.FOLDERS, Routes.SEARCH, Routes.SETTINGS)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (currentRoute == Routes.HOME) {
                Box {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    scope.launch {
                                        val newId = mainViewModel.createNoteAndGetId(selectedHomeFolderId)
                                        navController.navigate(Routes.editor(newId))
                                    }
                                },
                                onLongClick = { showFabMenu = true }
                            )
                            .testTag("home_add_note_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Filled.Add, contentDescription = "Create note (long press for options)")
                        }
                    }

                    DropdownMenu(
                        expanded = showFabMenu,
                        onDismissRequest = { showFabMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("New Full Note") },
                            leadingIcon = {
                                Icon(Icons.Filled.NoteAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showFabMenu = false
                                scope.launch {
                                    val newId = mainViewModel.createNoteAndGetId(selectedHomeFolderId)
                                    navController.navigate(Routes.editor(newId))
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Quick Note Sheet") },
                            leadingIcon = {
                                Icon(Icons.Filled.ElectricBolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showFabMenu = false
                                showQuickNoteSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("New Private Note") },
                            leadingIcon = {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showFabMenu = false
                                if (isVaultUnlocked) {
                                    scope.launch {
                                        val newId = mainViewModel.createNoteAndGetId(isPrivate = true)
                                        navController.navigate(Routes.editor(newId))
                                    }
                                } else {
                                    navController.navigate(Routes.PRIVATE_VAULT)
                                }
                            }
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (isMainTab) {
                Column {
                    HorizontalDivider(color = extended.border)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    unselectedIconColor = extended.mutedText,
                                    unselectedTextColor = extended.mutedText
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    HomeScreen(
                        activeNotes = activeNotes,
                        folders = folders,
                        selectedFolderId = selectedHomeFolderId,
                        isGridLayout = settings.isHomeGrid,
                        isPinEnabled = settings.isPinEnabled,
                        isVaultUnlocked = isVaultUnlocked,
                        quickNotesCount = quickNotesCount,
                        privateNotesCount = privateNotesCount,
                        archiveCount = archiveCount,
                        trashCount = trashCount,
                        onSelectFolder = { mainViewModel.selectHomeFolder(it) },
                        onToggleLayout = { mainViewModel.toggleHomeLayout() },
                        onCreateInlineQuickNote = { text, asChecklist ->
                            mainViewModel.createQuickNote(text, asChecklist)
                        },
                        onEmitMessage = { mainViewModel.emitMessage(it) },
                        onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onTogglePin = { mainViewModel.togglePin(it) },
                        onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                        onTogglePrivate = { handleMakePrivateAction(it) },
                        onMoveToFolder = { id, fid -> mainViewModel.moveNoteToFolder(id, fid) },
                        onToggleArchive = { mainViewModel.toggleArchive(it) },
                        onMoveToTrash = { mainViewModel.moveNoteToTrash(it) },
                        onOpenPrivateVault = { navController.navigate(Routes.PRIVATE_VAULT) },
                        onOpenArchive = {
                            navController.navigate(Routes.systemCollection(SystemCollectionType.ARCHIVE))
                        },
                        onOpenTrash = {
                            navController.navigate(Routes.systemCollection(SystemCollectionType.TRASH))
                        },
                        onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                        onLockApp = { mainViewModel.lockNow() }
                    )
                }
            }

            composable(Routes.FOLDERS) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    FoldersScreen(
                        folders = folders,
                        quickNotesCount = quickNotesCount,
                        privateNotesCount = privateNotesCount,
                        favoriteCount = favoriteCount,
                        archiveCount = archiveCount,
                        trashCount = trashCount,
                        onOpenFolder = { fid -> navController.navigate(Routes.folderDetail(fid)) },
                        onCreateFolder = { name, color, icon ->
                            mainViewModel.createFolder(name, color, icon)
                        },
                        onUpdateFolder = { id, name, color, icon ->
                            mainViewModel.updateFolder(id, name, color, icon)
                        },
                        onDeleteFolder = { id, moveNotesToTrash ->
                            mainViewModel.deleteFolder(id, moveNotesToTrash)
                        },
                        onOpenPrivateVault = { navController.navigate(Routes.PRIVATE_VAULT) },
                        onOpenSystemCollection = { type ->
                            navController.navigate(Routes.systemCollection(type))
                        }
                    )
                }
            }

            composable(Routes.SEARCH) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    SearchScreen(
                        query = searchQuery,
                        activeFilter = searchFilter,
                        dateFilter = searchDateFilter,
                        selectedFolderId = searchFolderId,
                        folders = folders,
                        recentSearches = settings.recentSearches,
                        results = searchResults,
                        onQueryChange = { mainViewModel.updateSearchQuery(it) },
                        onCommitSearch = { mainViewModel.commitSearchToHistory(it) },
                        onClearHistory = { mainViewModel.clearSearchHistory() },
                        onFilterChange = { mainViewModel.setSearchFilter(it) },
                        onDateFilterChange = { mainViewModel.setSearchDateFilter(it) },
                        onFolderFilterChange = { mainViewModel.setSearchFolderFilter(it) },
                        onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onTogglePin = { mainViewModel.togglePin(it) },
                        onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                        onTogglePrivate = { handleMakePrivateAction(it) },
                        onMoveToFolder = { id, fid -> mainViewModel.moveNoteToFolder(id, fid) },
                        onToggleArchive = { mainViewModel.toggleArchive(it) },
                        onMoveToTrash = { mainViewModel.moveNoteToTrash(it) }
                    )
                }
            }

            composable(Routes.SETTINGS) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    SettingsScreen(
                        settings = settings,
                        storageStats = storageStats,
                        onRefreshStats = { mainViewModel.refreshStorageStats() },
                        onToggleLightTheme = { mainViewModel.setLightTheme(it) },
                        onSelectFontSize = { mainViewModel.setFontSize(it) },
                        onVerifyCurrentPin = { pin -> mainViewModel.verifyPin(pin) },
                        onSetPin = { pin -> mainViewModel.setPin(pin) },
                        onDisablePin = { mainViewModel.disablePin() },
                        onVerifyCurrentVaultPin = { pin -> mainViewModel.verifyVaultPin(pin) },
                        onSetVaultPin = { pin, q, a -> mainViewModel.setVaultPin(pin, q, a) },
                        onLockAppNow = { mainViewModel.lockNow() },
                        onExportJsonBackup = { mainViewModel.exportFullBackup(it) },
                        onRestoreJsonBackup = { mainViewModel.restoreBackupFromUri(it) },
                        onExportBulkTxt = { mainViewModel.exportBulkTxt(it) },
                        onExportBulkPdf = { mainViewModel.exportBulkPdf(it) },
                        onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) }
                    )
                }
            }

            composable(Routes.ADMIN_PANEL) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    AdminPanelScreen(
                        settings = settings,
                        storageStats = storageStats,
                        activeNotes = activeNotes,
                        quickNotes = quickNotes,
                        archivedNotes = archivedNotes,
                        trashedNotes = trashedNotes,
                        folders = folders,
                        onBack = { navController.popBackStack() },
                        onRefreshStats = { mainViewModel.refreshStorageStats() },
                        onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onTogglePin = { mainViewModel.togglePin(it) },
                        onToggleArchive = { mainViewModel.toggleArchive(it) },
                        onMoveToTrash = { mainViewModel.moveNoteToTrash(it) },
                        onRestoreFromTrash = { mainViewModel.restoreNoteFromTrash(it) },
                        onPermanentlyDelete = { mainViewModel.permanentlyDeleteNote(it) },
                        onEmptyTrash = { mainViewModel.emptyTrash() },
                        onCreateFolder = { name, color, icon -> mainViewModel.createFolder(name, color, icon) },
                        onToggleLightTheme = { mainViewModel.setLightTheme(it) },
                        onVerifyCurrentPin = { pin -> mainViewModel.verifyPin(pin) },
                        onSetPin = { pin -> mainViewModel.setPin(pin) },
                        onDisablePin = { mainViewModel.disablePin() },
                        onVerifyCurrentVaultPin = { pin -> mainViewModel.verifyVaultPin(pin) },
                        onSetVaultPin = { pin, q, a -> mainViewModel.setVaultPin(pin, q, a) },
                        onOpenPrivateVault = { navController.navigate(Routes.PRIVATE_VAULT) },
                        onLockAppNow = { mainViewModel.lockNow() },
                        onClearSearchHistory = {
                            mainViewModel.clearSearchHistory()
                            mainViewModel.emitMessage("Search history cleared")
                        },
                        onExportJsonBackup = { mainViewModel.exportFullBackup(it) },
                        onRestoreJsonBackup = { mainViewModel.restoreBackupFromUri(it) },
                        onExportBulkTxt = { mainViewModel.exportBulkTxt(it) },
                        onExportBulkPdf = { mainViewModel.exportBulkPdf(it) },
                        onClearAllData = { mainViewModel.clearAllAppData() }
                    )
                }
            }

            composable(Routes.PRIVATE_VAULT) {
                if (!settings.isVaultPinConfigured) {
                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        PrivateVaultPinSetupDialog(
                            isChangeMode = false,
                            onVerifyCurrentVaultPin = { false },
                            onSaveVaultPin = { pin, q, a ->
                                mainViewModel.setVaultPin(pin, q, a)
                                mainViewModel.unlockVault()
                            },
                            onDismiss = { navController.popBackStack() }
                        )
                    }
                } else if (!isVaultUnlocked) {
                    PrivateVaultGateScreen(
                        recoveryQuestion = settings.vaultSecurityQuestion,
                        onVerifyPin = { pin -> mainViewModel.verifyVaultPin(pin) },
                        onVerifyRecovery = { ans -> mainViewModel.verifyVaultRecoveryAnswer(ans) },
                        onResetPinViaRecovery = { newPin ->
                            mainViewModel.setVaultPin(newPin, null, null)
                        },
                        onUnlocked = { mainViewModel.unlockVault() },
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        PrivateVaultScreen(
                            notes = privateNotes,
                            onBack = {
                                mainViewModel.lockVault()
                                navController.popBackStack()
                            },
                            onLockNow = { mainViewModel.lockVault() },
                            onCreatePrivateNote = {
                                scope.launch {
                                    val newId = mainViewModel.createNoteAndGetId(isPrivate = true)
                                    navController.navigate(Routes.editor(newId))
                                }
                            },
                            onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                            onTogglePin = { mainViewModel.togglePin(it) },
                            onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                            onUnlockPrivateNote = { mainViewModel.togglePrivate(it) },
                            onMoveToTrash = { mainViewModel.moveNoteToTrash(it) }
                        )
                    }
                }
            }

            composable(
                route = Routes.EDITOR,
                arguments = listOf(navArgument("noteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getString("noteId") ?: return@composable
                val editorViewModel: NoteEditorViewModel = viewModel(
                    key = "editor_$noteId",
                    factory = NoteEditorViewModel.Factory(app, app.container, noteId)
                )
                NoteEditorScreen(
                    viewModel = editorViewModel,
                    isVaultPinConfigured = settings.isVaultPinConfigured,
                    onRequireVaultPinSetup = { callback ->
                        pendingVaultPinCallback = callback
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.FOLDER_DETAIL,
                arguments = listOf(navArgument("folderId") { type = NavType.StringType })
            ) { backStackEntry ->
                val folderId = backStackEntry.arguments?.getString("folderId") ?: return@composable
                val folderNotes by mainViewModel.observeFolderNotes(folderId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val folder = folders.firstOrNull { it.folder.id == folderId }?.folder

                FolderDetailScreen(
                    folder = folder,
                    notes = folderNotes,
                    allFolders = folders.map { it.folder },
                    onBack = { navController.popBackStack() },
                    onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                    onCreateNoteInFolder = {
                        scope.launch {
                            val newId = mainViewModel.createNoteAndGetId(folderId)
                            navController.navigate(Routes.editor(newId))
                        }
                    },
                    onUpdateFolder = { name, colorHex, icon ->
                        mainViewModel.updateFolder(folderId, name, colorHex, icon)
                    },
                    onTogglePin = { mainViewModel.togglePin(it) },
                    onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                    onTogglePrivate = { handleMakePrivateAction(it) },
                    onMoveToFolder = { id, fid -> mainViewModel.moveNoteToFolder(id, fid) },
                    onToggleArchive = { mainViewModel.toggleArchive(it) },
                    onMoveToTrash = { mainViewModel.moveNoteToTrash(it) }
                )
            }

            composable(
                route = Routes.SYSTEM_COLLECTION,
                arguments = listOf(navArgument("type") { type = NavType.StringType })
            ) { backStackEntry ->
                val typeStr = backStackEntry.arguments?.getString("type") ?: SystemCollectionType.FAVORITES.name
                val type = runCatching { SystemCollectionType.valueOf(typeStr) }
                    .getOrDefault(SystemCollectionType.FAVORITES)
                val list = when (type) {
                    SystemCollectionType.QUICK_NOTES -> quickNotes
                    SystemCollectionType.FAVORITES -> favoriteNotes
                    SystemCollectionType.ARCHIVE -> archivedNotes
                    SystemCollectionType.TRASH -> trashedNotes
                }
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    SystemCollectionScreen(
                        type = type,
                        notes = list,
                        allFolders = folders.map { it.folder },
                        onBack = { navController.popBackStack() },
                        onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onTogglePin = { mainViewModel.togglePin(it) },
                        onToggleFavorite = { mainViewModel.toggleFavorite(it) },
                        onTogglePrivate = { handleMakePrivateAction(it) },
                        onMoveToFolder = { id, fid -> mainViewModel.moveNoteToFolder(id, fid) },
                        onToggleArchive = { mainViewModel.toggleArchive(it) },
                        onMoveToTrash = { mainViewModel.moveNoteToTrash(it) },
                        onRestoreFromTrash = { mainViewModel.restoreNoteFromTrash(it) },
                        onPermanentlyDelete = { mainViewModel.permanentlyDeleteNote(it) },
                        onEmptyTrash = { mainViewModel.emptyTrash() }
                    )
                }
            }
        }
    }

    if (showQuickNoteSheet) {
        QuickNoteBottomSheet(
            onSaveQuickNote = { text, asChecklist ->
                mainViewModel.createQuickNote(text, asChecklist)
            },
            onEmitMessage = { mainViewModel.emitMessage(it) },
            onDismiss = { showQuickNoteSheet = false }
        )
    }

    pendingVaultPinCallback?.let { onConfigured ->
        PrivateVaultPinSetupDialog(
            isChangeMode = false,
            onVerifyCurrentVaultPin = { false },
            onSaveVaultPin = { pin, q, a ->
                mainViewModel.setVaultPin(pin, q, a)
                onConfigured()
            },
            onDismiss = { pendingVaultPinCallback = null }
        )
    }
}
