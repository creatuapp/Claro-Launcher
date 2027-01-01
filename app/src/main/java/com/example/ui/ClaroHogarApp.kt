package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FrequentContactEntity
import com.example.data.local.LauncherProfileEntity
import com.example.data.local.TileType
import com.example.data.preferences.ContrastThemeMode
import com.example.ui.dialogs.AddToHomeDialog
import com.example.ui.dialogs.CanvasStyleDialog
import com.example.ui.dialogs.ContactActionDialog
import com.example.ui.dialogs.ContactEditorDialog
import com.example.ui.dialogs.CreateFolderDialog
import com.example.ui.dialogs.FolderOverlayDialog
import com.example.ui.dialogs.LayoutTemplatesDialog
import com.example.ui.dialogs.QuickFavoritePickerDialog
import com.example.ui.dialogs.SquareTileCustomizerDialog
import com.example.ui.screens.AllAppsScreen
import com.example.ui.screens.CareScreen
import com.example.ui.screens.ProfilesSettingsScreen
import com.example.ui.screens.SquareHomeScreen
import com.example.ui.theme.ClaroHogarTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.ResolvedHomeTile

enum class LauncherSurface {
    HOME_GRID,
    APP_DRAWER,
    CARE_CENTER,
    PROFILES_SETTINGS
}

@Composable
fun ClaroHogarApp(viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeSurface by rememberSaveable { mutableStateOf(LauncherSurface.HOME_GRID) }
    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var selectedTileId by rememberSaveable { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog & overlay states
    var showAddToHomeDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showCanvasStyleDialog by remember { mutableStateOf(false) }
    var showContactEditor by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<FrequentContactEntity?>(null) }
    var selectedContactForActions by remember { mutableStateOf<FrequentContactEntity?>(null) }
    var openFolderTileId by remember { mutableStateOf<String?>(null) }
    var editingFolderAppsTileId by remember { mutableStateOf<String?>(null) }
    var customizingTileId by remember { mutableStateOf<String?>(null) }
    var appPickerTargetProfile by remember { mutableStateOf<LauncherProfileEntity?>(null) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    // Back button closes Edit Mode or returns cleanly to Home Grid
    BackHandler(enabled = activeSurface != LauncherSurface.HOME_GRID || isEditMode) {
        if (activeSurface != LauncherSurface.HOME_GRID) {
            activeSurface = LauncherSurface.HOME_GRID
        } else if (selectedTileId != null) {
            selectedTileId = null
        } else {
            isEditMode = false
        }
    }

    val canvasColor = if (uiState.settings.contrastThemeMode == ContrastThemeMode.YELLOW_ON_BLACK) {
        Color.Black
    } else {
        Color(uiState.settings.canvasBackgroundHex)
    }

    ClaroHogarTheme(
        contrastMode = uiState.settings.contrastThemeMode,
        iconSizePreset = uiState.settings.iconSizePreset
    ) {
        Scaffold(
            containerColor = if (activeSurface == LauncherSurface.HOME_GRID) {
                canvasColor
            } else {
                MaterialTheme.colorScheme.background
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeSurface) {
                    LauncherSurface.HOME_GRID -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(canvasColor)
                                .statusBarsPadding()
                        ) {
                            SquareHomeScreen(
                                uiState = uiState,
                                isEditMode = isEditMode,
                                selectedTileId = selectedTileId,
                                onSelectTile = { selectedTileId = it },
                                onEnterEditModeWithTile = { id ->
                                    isEditMode = true
                                    selectedTileId = id
                                },
                                onExitEditMode = {
                                    isEditMode = false
                                    selectedTileId = null
                                },
                                onLaunchApp = viewModel::launchApp,
                                onOpenContact = { contact -> selectedContactForActions = contact },
                                onOpenFolder = { tile -> openFolderTileId = tile.entity.id },
                                onCycleProfile = viewModel::cycleProfileQuickly,
                                onOpenCare = { activeSurface = LauncherSurface.CARE_CENTER },
                                onOpenAllApps = { activeSurface = LauncherSurface.APP_DRAWER },
                                onMoveTileToSlot = viewModel::moveTileToSlot,
                                onNudgeTile = viewModel::nudgeTile,
                                onResizeTile = viewModel::resizeTile,
                                onMaximizeTile = viewModel::maximizeTile,
                                onToggleTileFrame = viewModel::toggleTileFrame,
                                onCustomizeTile = { tile -> customizingTileId = tile.entity.id },
                                onDeleteTile = viewModel::deleteTile,
                                onOpenAddItemSheet = { showAddToHomeDialog = true },
                                onOpenTemplatesDialog = { showTemplatesDialog = true },
                                onOpenCanvasStyleDialog = { showCanvasStyleDialog = true },
                                modifier = Modifier.weight(1f)
                            )

                            // Compact Floating Launcher Dock (hidden while a tile inspector is open)
                            if (!isEditMode) {
                                LauncherBottomDock(
                                    canvasColor = canvasColor,
                                    careBadgeCount = uiState.uninstallRecommendations.size,
                                    onOpenAllApps = { activeSurface = LauncherSurface.APP_DRAWER },
                                    onAddClick = { showAddToHomeDialog = true },
                                    onEditLayoutClick = {
                                        isEditMode = true
                                        selectedTileId = null
                                    },
                                    onOpenProfilesClick = { activeSurface = LauncherSurface.PROFILES_SETTINGS }
                                )
                            } else {
                                Spacer(modifier = Modifier.navigationBarsPadding())
                            }
                        }
                    }

                    LauncherSurface.APP_DRAWER -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            LauncherOverlayTopBar(
                                title = "Todas las aplicaciones",
                                onBack = { activeSurface = LauncherSurface.HOME_GRID }
                            )
                            AllAppsScreen(
                                uiState = uiState,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onCategorySelect = viewModel::setSelectedCategory,
                                onToggleLessFrequentOnly = viewModel::setOnlyLessFrequentFilter,
                                onLaunchApp = viewModel::launchApp,
                                onTogglePinActiveProfile = viewModel::addAppTileToActiveProfile,
                                onTogglePinSpecificProfile = viewModel::toggleAppOnProfile,
                                onToggleNotificationBlock = viewModel::toggleNotificationBlock,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    LauncherSurface.CARE_CENTER -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            LauncherOverlayTopBar(
                                title = "Cuidado y Velocidad",
                                onBack = { activeSurface = LauncherSurface.HOME_GRID }
                            )
                            CareScreen(
                                uiState = uiState,
                                onToggleNotificationBlock = viewModel::toggleNotificationBlock,
                                onMuteAllNonFavorites = viewModel::muteAllNonFavoritesInActiveProfile,
                                onDismissUninstall = viewModel::dismissUninstallSuggestion,
                                onRestoreSuggestions = viewModel::restoreAllUninstallSuggestions,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    LauncherSurface.PROFILES_SETTINGS -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            LauncherOverlayTopBar(
                                title = "Perfiles y Pantalla",
                                onBack = { activeSurface = LauncherSurface.HOME_GRID },
                                trailingAction = {
                                    FilledTonalButton(
                                        onClick = { activeSurface = LauncherSurface.CARE_CENTER },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("profiles_open_care_button")
                                    ) {
                                        Icon(Icons.Filled.Security, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cuidado")
                                    }
                                }
                            )
                            ProfilesSettingsScreen(
                                uiState = uiState,
                                onActivateProfile = viewModel::switchProfileManually,
                                onEditProfileApps = { profile -> appPickerTargetProfile = profile },
                                onToggleProfileAutoMute = viewModel::toggleProfileAutoMute,
                                onCreateProfile = viewModel::createCustomProfile,
                                onDeleteCustomProfile = viewModel::deleteCustomProfile,
                                onToggleAutoSchedule = viewModel::setAutoScheduleEnabled,
                                onUpdateWorkSchedule = viewModel::updateWorkSchedule,
                                onSelectIconSize = viewModel::setIconSizePreset,
                                onSelectContrastTheme = viewModel::setContrastThemeMode,
                                onSelectTileStyle = viewModel::setTileStyleMode,
                                onToggleShowClock = viewModel::setShowClockHeader,
                                onOpenTemplates = { showTemplatesDialog = true },
                                onOpenCanvasStyle = { showCanvasStyleDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // --- Dialogs & Overlays ---

        if (showAddToHomeDialog) {
            AddToHomeDialog(
                contacts = uiState.contacts,
                onDismiss = { showAddToHomeDialog = false },
                onAddApps = { appPickerTargetProfile = uiState.activeProfile },
                onAddFolder = { showCreateFolderDialog = true },
                onAddNewContact = {
                    editingContact = null
                    showContactEditor = true
                },
                onPinExistingContact = viewModel::addContactTileToHome,
                onAddWidget = viewModel::addWidgetTile
            )
        }

        if (showCreateFolderDialog) {
            CreateFolderDialog(
                installedApps = uiState.installedApps,
                onDismiss = { showCreateFolderDialog = false },
                onCreate = viewModel::addFolderTile
            )
        }

        if (showTemplatesDialog) {
            LayoutTemplatesDialog(
                onDismiss = { showTemplatesDialog = false },
                onApplyTemplate = viewModel::applyTemplatePreset
            )
        }

        if (showCanvasStyleDialog) {
            CanvasStyleDialog(
                settings = uiState.settings,
                onDismiss = { showCanvasStyleDialog = false },
                onSelectBackground = viewModel::setCanvasBackgroundHex,
                onSelectColumns = viewModel::setGridColumns,
                onSelectCornerRadius = viewModel::setTileCornerRadiusDp,
                onSelectGlobalShowFrame = viewModel::setGlobalShowFrame,
                onSelectGlobalIconScale = viewModel::setGlobalIconScale,
                onSelectTileStyle = viewModel::setTileStyleMode
            )
        }

        if (showContactEditor) {
            ContactEditorDialog(
                initialContact = editingContact,
                profiles = uiState.profiles,
                onDismiss = {
                    showContactEditor = false
                    editingContact = null
                },
                onSave = { id, name, rel, phone, color, photoUri, scope, emergency ->
                    viewModel.saveContact(
                        id = id,
                        name = name,
                        relationship = rel,
                        phoneNumber = phone,
                        avatarColorHex = color,
                        photoUri = photoUri,
                        profileScope = scope,
                        isEmergency = emergency,
                        pinToActiveHome = true
                    )
                }
            )
        }

        selectedContactForActions?.let { contact ->
            ContactActionDialog(
                contact = contact,
                onDismiss = { selectedContactForActions = null },
                onEdit = {
                    editingContact = contact
                    showContactEditor = true
                },
                onDelete = { viewModel.deleteContact(contact.id) }
            )
        }

        openFolderTileId?.let { folderId ->
            val folderTile = uiState.activeHomeTiles.firstOrNull { it.entity.id == folderId }
            if (folderTile != null) {
                FolderOverlayDialog(
                    folderTile = folderTile,
                    onDismiss = { openFolderTileId = null },
                    onLaunchApp = viewModel::launchApp,
                    onEditApps = { editingFolderAppsTileId = folderId },
                    onCustomizeFolder = { customizingTileId = folderId }
                )
            } else {
                openFolderTileId = null
            }
        }

        editingFolderAppsTileId?.let { folderId ->
            val folderTile = uiState.activeHomeTiles.firstOrNull { it.entity.id == folderId }
            if (folderTile != null) {
                val packagesInFolder = remember(folderTile.folderApps) {
                    folderTile.folderApps.map { it.packageName }.toSet()
                }
                QuickFavoritePickerDialog(
                    profileName = "Carpeta: ${folderTile.displayTitle}",
                    installedApps = uiState.installedApps,
                    pinnedPackages = packagesInFolder,
                    onTogglePackage = { pkg -> viewModel.toggleAppInFolder(folderId, pkg) },
                    onDismiss = { editingFolderAppsTileId = null }
                )
            } else {
                editingFolderAppsTileId = null
            }
        }

        customizingTileId?.let { tileId ->
            val tile: ResolvedHomeTile? = uiState.activeHomeTiles.firstOrNull { it.entity.id == tileId }
            if (tile != null) {
                SquareTileCustomizerDialog(
                    tile = tile,
                    gridColumns = uiState.settings.gridColumns,
                    onDismiss = { customizingTileId = null },
                    onSave = { label, color, showFrame, showLabel, iconScale, colSpan, rowSpan ->
                        viewModel.updateTileAppearance(
                            tileId = tileId,
                            customLabel = label,
                            tileColorHex = color,
                            showFrame = showFrame,
                            showLabel = showLabel,
                            iconScale = iconScale,
                            colSpan = colSpan,
                            rowSpan = rowSpan
                        )
                    },
                    onEditFolderContents = if (tile.type == TileType.FOLDER) {
                        { editingFolderAppsTileId = tileId }
                    } else null,
                    onDelete = {
                        viewModel.deleteTile(tileId)
                        if (selectedTileId == tileId) selectedTileId = null
                    }
                )
            } else {
                customizingTileId = null
            }
        }

        appPickerTargetProfile?.let { targetProfile ->
            val pinnedForTarget = remember(uiState.allHomeTiles, targetProfile.id) {
                uiState.allHomeTiles
                    .filter { it.profileId == targetProfile.id && it.tileType == TileType.APP.name }
                    .mapNotNull { it.packageName }
                    .toSet()
            }
            QuickFavoritePickerDialog(
                profileName = targetProfile.name,
                installedApps = uiState.installedApps,
                pinnedPackages = pinnedForTarget,
                onTogglePackage = { pkg -> viewModel.toggleAppOnProfile(targetProfile.id, pkg) },
                onDismiss = { appPickerTargetProfile = null }
            )
        }
    }
}

@Composable
private fun LauncherBottomDock(
    canvasColor: Color,
    careBadgeCount: Int,
    onOpenAllApps: () -> Unit,
    onAddClick: () -> Unit,
    onEditLayoutClick: () -> Unit,
    onOpenProfilesClick: () -> Unit
) {
    val isDarkCanvas = canvasColor.luminance() < 0.42f
    val dockSurface = if (isDarkCanvas) Color(0xD91A2433) else Color(0xEBFFFFFF)
    val dockInk = if (isDarkCanvas) Color.White else Color(0xFF102033)
    val dockBorder = if (isDarkCanvas) Color(0x55FFFFFF) else Color(0x44102033)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dockSurface,
            border = BorderStroke(1.5.dp, dockBorder),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("launcher_bottom_dock")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionButton(
                    icon = Icons.Filled.Apps,
                    label = "Apps",
                    contentColor = dockInk,
                    onClick = onOpenAllApps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dock_all_apps_button")
                )
                DockActionButton(
                    icon = Icons.Filled.Add,
                    label = "Añadir",
                    contentColor = dockInk,
                    onClick = onAddClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dock_add_button")
                )
                DockActionButton(
                    icon = Icons.Filled.DashboardCustomize,
                    label = "Plantilla",
                    contentColor = dockInk,
                    onClick = onEditLayoutClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dock_edit_layout_button")
                )
                DockActionButton(
                    icon = Icons.Filled.Tune,
                    label = "Perfiles",
                    contentColor = dockInk,
                    badgeCount = careBadgeCount,
                    onClick = onOpenProfilesClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dock_profiles_button")
                )
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge { Text(badgeCount.coerceAtMost(99).toString()) }
                    }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LauncherOverlayTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("overlay_back_home_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a la pantalla de inicio")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Inicio")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingAction()
            }
        }
    }
}
