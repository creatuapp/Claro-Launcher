package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppUsageRecordEntity
import com.example.data.local.FolderAppEntity
import com.example.data.local.FrequentContactEntity
import com.example.data.local.HomeTileEntity
import com.example.data.local.LauncherDatabase
import com.example.data.local.LauncherProfileEntity
import com.example.data.local.NotificationRuleEntity
import com.example.data.local.ProfileType
import com.example.data.local.TileType
import com.example.data.preferences.ContrastThemeMode
import com.example.data.preferences.IconSizePreset
import com.example.data.preferences.LauncherPreferencesRepository
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.TileStyleMode
import com.example.data.repository.AppCategory
import com.example.data.repository.InstalledAppInfo
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.LauncherRepository
import com.example.data.repository.LayoutTemplatePreset
import com.example.data.repository.SquareGridLayoutEngine
import com.example.data.repository.UninstallRecommendation
import com.example.service.BlockedNotificationSummary
import com.example.service.NotificationBlockerBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ResolvedHomeTile(
    val entity: HomeTileEntity,
    val type: TileType,
    val app: InstalledAppInfo? = null,
    val contact: FrequentContactEntity? = null,
    val folderApps: List<InstalledAppInfo> = emptyList(),
    val isNotificationsBlocked: Boolean = false
) {
    val displayTitle: String
        get() = entity.customLabel?.takeIf { it.isNotBlank() }
            ?: app?.label
            ?: contact?.name
            ?: when (type) {
                TileType.FOLDER -> "Carpeta"
                TileType.WIDGET_CLOCK -> "Reloj"
                TileType.WIDGET_PROFILE -> "Perfil"
                TileType.WIDGET_CARE -> "Cuidado"
                TileType.WIDGET_ALL_APPS -> "Todas las Apps"
                else -> ""
            }
}

data class LauncherUiState(
    val isLoadingApps: Boolean = true,
    val settings: LauncherSettings = LauncherSettings(),
    val profiles: List<LauncherProfileEntity> = emptyList(),
    val activeProfile: LauncherProfileEntity? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val activeHomeTiles: List<ResolvedHomeTile> = emptyList(),
    val allHomeTiles: List<HomeTileEntity> = emptyList(),
    val folderAppsMap: Map<String, List<InstalledAppInfo>> = emptyMap(),
    val contacts: List<FrequentContactEntity> = emptyList(),
    val notificationRules: Map<String, NotificationRuleEntity> = emptyMap(),
    val activeBlockedPackages: Set<String> = emptySet(),
    val blockedSummary: BlockedNotificationSummary = BlockedNotificationSummary(),
    val isNotificationAccessEnabled: Boolean = false,
    val hasUsageStatsPermission: Boolean = false,
    val uninstallRecommendations: List<UninstallRecommendation> = emptyList(),
    val usageRecords: Map<String, AppUsageRecordEntity> = emptyMap(),
    val batteryLevel: Int = 100,
    val searchQuery: String = "",
    val selectedCategory: AppCategory = AppCategory.ALL,
    val onlyLessFrequentFilter: Boolean = false,
    val statusMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LauncherDatabase.getInstance(application)
    private val repository = LauncherRepository(database.launcherDao())
    private val preferences = LauncherPreferencesRepository(application)
    private val installedAppsRepo = InstalledAppsRepository(application)

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
    private val _onlyLessFrequent = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _permissionsTick = MutableStateFlow(0)
    private val _batteryLevel = MutableStateFlow(readBatteryLevel())

    private val baseDataFlow = combine(
        preferences.settingsFlow,
        repository.profiles,
        repository.allHomeTiles,
        repository.allFolderApps,
        repository.contacts
    ) { settings, profiles, tiles, folderApps, contacts ->
        BaseDataBundle(settings, profiles, tiles, folderApps, contacts)
    }

    private val runtimeDataFlow = combine(
        _installedApps,
        _isLoadingApps,
        repository.notificationRules,
        repository.usageRecords,
        NotificationBlockerBridge.summary
    ) { apps, loading, rules, usage, blockedSummary ->
        RuntimeDataBundle(apps, loading, rules, usage, blockedSummary)
    }

    private val filterDataFlow = combine(
        _searchQuery,
        _selectedCategory,
        _onlyLessFrequent,
        _batteryLevel,
        combine(_statusMessage, _permissionsTick) { msg, tick -> msg to tick }
    ) { query, cat, lessFreq, battery, (msg, _) ->
        FilterDataBundle(query, cat, lessFreq, battery, msg)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        baseDataFlow,
        runtimeDataFlow,
        filterDataFlow
    ) { base, runtime, filter ->
        val ctx = getApplication<Application>()
        val settings = base.settings
        val profiles = base.profiles
        val activeProfile = profiles.firstOrNull { it.id == settings.activeProfileId }
            ?: profiles.firstOrNull()
        val activeId = activeProfile?.id ?: settings.activeProfileId

        val appsByPackage = runtime.installedApps.associateBy { it.packageName }
        val contactsById = base.contacts.associateBy { it.id }
        val rulesMap = runtime.rules.associateBy { it.packageName }
        val usageMap = runtime.usageRecords.associateBy { it.packageName }

        val folderAppsGrouped: Map<String, List<InstalledAppInfo>> = base.folderApps
            .groupBy { it.folderTileId }
            .mapValues { (_, entries) ->
                entries.sortedBy { it.displayOrder }
                    .mapNotNull { appsByPackage[it.packageName] }
            }

        val activeRawTiles = base.tiles
            .filter { it.profileId == activeId }
            .sortedWith(compareBy({ it.gridRow }, { it.gridCol }))

        val activePinnedPackageSet = buildSet {
            activeRawTiles.forEach { tile ->
                tile.packageName?.let { add(it) }
                if (tile.tileType == TileType.FOLDER.name) {
                    folderAppsGrouped[tile.id]?.forEach { add(it.packageName) }
                }
            }
        }

        val allPinnedPackageSet = buildSet {
            base.tiles.forEach { tile ->
                tile.packageName?.let { add(it) }
            }
            base.folderApps.forEach { add(it.packageName) }
        }

        val activeBlocked = computeBlockedPackages(
            installedApps = runtime.installedApps,
            activeProfile = activeProfile,
            activePinnedPackages = activePinnedPackageSet,
            rulesMap = rulesMap
        )
        NotificationBlockerBridge.syncActiveBlockedPackages(ctx, activeBlocked)

        val resolvedTiles = activeRawTiles.mapNotNull { tile ->
            val type = runCatching { TileType.valueOf(tile.tileType) }.getOrNull() ?: return@mapNotNull null
            when (type) {
                TileType.APP -> {
                    val app = tile.packageName?.let { appsByPackage[it] } ?: return@mapNotNull null
                    ResolvedHomeTile(
                        entity = tile,
                        type = type,
                        app = app,
                        isNotificationsBlocked = app.packageName in activeBlocked
                    )
                }
                TileType.CONTACT -> {
                    val contact = tile.contactId?.let { contactsById[it] } ?: return@mapNotNull null
                    ResolvedHomeTile(
                        entity = tile,
                        type = type,
                        contact = contact
                    )
                }
                TileType.FOLDER -> {
                    ResolvedHomeTile(
                        entity = tile,
                        type = type,
                        folderApps = folderAppsGrouped[tile.id].orEmpty()
                    )
                }
                else -> ResolvedHomeTile(entity = tile, type = type)
            }
        }

        val hasUsageAccess = installedAppsRepo.hasUsageStatsPermission()
        val localUsageSimple = runtime.usageRecords.associate {
            it.packageName to (it.launchCount to it.lastLaunchedAt)
        }
        val dismissedSet = runtime.usageRecords
            .filter { it.dismissedUninstallSuggestion }
            .map { it.packageName }
            .toSet()

        val recommendations = installedAppsRepo.buildUninstallRecommendations(
            apps = runtime.installedApps,
            allPinnedPackages = allPinnedPackageSet,
            localUsageMap = localUsageSimple,
            dismissedPackages = dismissedSet,
            hasSystemUsageAccess = hasUsageAccess
        )

        LauncherUiState(
            isLoadingApps = runtime.isLoadingApps,
            settings = settings,
            profiles = profiles,
            activeProfile = activeProfile,
            installedApps = runtime.installedApps,
            activeHomeTiles = resolvedTiles,
            allHomeTiles = base.tiles,
            folderAppsMap = folderAppsGrouped,
            contacts = base.contacts,
            notificationRules = rulesMap,
            activeBlockedPackages = activeBlocked,
            blockedSummary = runtime.blockedSummary,
            isNotificationAccessEnabled = NotificationBlockerBridge.isNotificationAccessEnabled(ctx),
            hasUsageStatsPermission = hasUsageAccess,
            uninstallRecommendations = recommendations,
            usageRecords = usageMap,
            batteryLevel = filter.batteryLevel,
            searchQuery = filter.searchQuery,
            selectedCategory = filter.selectedCategory,
            onlyLessFrequentFilter = filter.onlyLessFrequent,
            statusMessage = filter.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    init {
        refreshInstalledApps()
        startScheduleWatcher()
    }

    private fun startScheduleWatcher() {
        viewModelScope.launch {
            while (true) {
                evaluateAutoScheduleIfEnabled()
                _batteryLevel.value = readBatteryLevel()
                delay(60_000L)
            }
        }
    }

    fun onAppResumed() {
        NotificationBlockerBridge.refreshSummary(getApplication())
        _permissionsTick.value += 1
        _batteryLevel.value = readBatteryLevel()
        refreshInstalledApps()
        viewModelScope.launch { evaluateAutoScheduleIfEnabled() }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            if (_installedApps.value.isEmpty()) _isLoadingApps.value = true
            val apps = installedAppsRepo.loadInstalledApps()
            _installedApps.value = apps
            _isLoadingApps.value = false
            repository.ensureDefaultProfilesAndSquareGrids(apps)
            evaluateAutoScheduleIfEnabled()
        }
    }

    private suspend fun evaluateAutoScheduleIfEnabled() {
        val currentSettings = uiState.value.settings
        if (!currentSettings.autoScheduleEnabled) return
        val scheduledId = currentSettings.computeScheduledProfileId()
        if (scheduledId != currentSettings.activeProfileId) {
            preferences.setActiveProfile(scheduledId, disableAutoSchedule = false)
        }
    }

    private fun computeBlockedPackages(
        installedApps: List<InstalledAppInfo>,
        activeProfile: LauncherProfileEntity?,
        activePinnedPackages: Set<String>,
        rulesMap: Map<String, NotificationRuleEntity>
    ): Set<String> {
        val isWork = activeProfile?.profileType == ProfileType.WORK.name
        val isRest = activeProfile?.profileType == ProfileType.REST.name
        val autoMute = activeProfile?.autoMuteNonFavorites == true
        val blocked = HashSet<String>()

        for (app in installedApps) {
            val rule = rulesMap[app.packageName]
            val explicitlyBlocked = when {
                rule == null -> false
                rule.blockAlways -> true
                isWork && rule.blockInWork -> true
                isRest && rule.blockInRest -> true
                else -> false
            }
            val autoMuted = autoMute &&
                app.isUserApp &&
                app.packageName !in activePinnedPackages &&
                rule == null

            if (explicitlyBlocked || autoMuted) {
                blocked.add(app.packageName)
            }
        }
        return blocked
    }

    // --- Square Grid Layout Actions ---

    fun moveTileToSlot(tileId: String, targetCol: Int, targetRow: Int) {
        val state = uiState.value
        val activeEntities = state.activeHomeTiles.map { it.entity }
        val updated = SquareGridLayoutEngine.moveTileToPosition(
            tiles = activeEntities,
            tileId = tileId,
            targetCol = targetCol,
            targetRow = targetRow,
            gridColumns = state.settings.gridColumns
        )
        viewModelScope.launch { repository.updateTiles(updated) }
    }

    fun nudgeTile(tileId: String, deltaCol: Int, deltaRow: Int) {
        val state = uiState.value
        val tile = state.activeHomeTiles.firstOrNull { it.entity.id == tileId }?.entity ?: return
        moveTileToSlot(
            tileId = tileId,
            targetCol = tile.gridCol + deltaCol,
            targetRow = (tile.gridRow + deltaRow).coerceAtLeast(0)
        )
    }

    fun resizeTile(tileId: String, newColSpan: Int, newRowSpan: Int) {
        val state = uiState.value
        val activeEntities = state.activeHomeTiles.map { it.entity }
        val updated = SquareGridLayoutEngine.resizeTile(
            tiles = activeEntities,
            tileId = tileId,
            newColSpan = newColSpan,
            newRowSpan = newRowSpan,
            gridColumns = state.settings.gridColumns
        )
        viewModelScope.launch { repository.updateTiles(updated) }
    }

    fun maximizeTile(tileId: String) {
        val cols = uiState.value.settings.gridColumns
        resizeTile(tileId = tileId, newColSpan = cols, newRowSpan = 2)
        showStatus("Recuadro maximizado (${cols}x2)")
    }

    fun updateTileAppearance(
        tileId: String,
        customLabel: String?,
        tileColorHex: Long?,
        showFrame: Boolean,
        showLabel: Boolean,
        iconScale: Float,
        colSpan: Int,
        rowSpan: Int
    ) {
        val state = uiState.value
        val current = state.activeHomeTiles.firstOrNull { it.entity.id == tileId }?.entity ?: return
        val edited = current.copy(
            customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
            tileColorHex = tileColorHex,
            showFrame = showFrame,
            showLabel = showLabel,
            iconScale = iconScale.coerceIn(0.75f, 1.5f)
        )
        viewModelScope.launch {
            repository.updateTile(edited)
            if (colSpan != current.colSpan || rowSpan != current.rowSpan) {
                val activeEntities = state.activeHomeTiles.map {
                    if (it.entity.id == tileId) edited else it.entity
                }
                val resized = SquareGridLayoutEngine.resizeTile(
                    tiles = activeEntities,
                    tileId = tileId,
                    newColSpan = colSpan,
                    newRowSpan = rowSpan,
                    gridColumns = state.settings.gridColumns
                )
                repository.updateTiles(resized)
            }
            showStatus("Diseño del recuadro guardado")
        }
    }

    fun toggleTileFrame(tileId: String) {
        val tile = uiState.value.activeHomeTiles.firstOrNull { it.entity.id == tileId }?.entity ?: return
        viewModelScope.launch {
            repository.updateTile(tile.copy(showFrame = !tile.showFrame))
        }
    }

    fun deleteTile(tileId: String) {
        viewModelScope.launch {
            repository.deleteTile(tileId)
            showStatus("Elemento quitado de la pantalla")
        }
    }

    fun addAppTileToActiveProfile(packageName: String) {
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        viewModelScope.launch {
            val added = repository.toggleAppOnHomeProfile(
                profileId = activeId,
                packageName = packageName,
                gridColumns = state.settings.gridColumns,
                defaultShowFrame = state.settings.globalShowFrame,
                defaultIconScale = state.settings.globalIconScale
            )
            val label = state.installedApps.firstOrNull { it.packageName == packageName }?.label ?: "App"
            showStatus(if (added) "$label añadida a la pantalla" else "$label quitada de la pantalla")
        }
    }

    fun toggleAppOnProfile(profileId: String, packageName: String) {
        val state = uiState.value
        viewModelScope.launch {
            repository.toggleAppOnHomeProfile(
                profileId = profileId,
                packageName = packageName,
                gridColumns = state.settings.gridColumns,
                defaultShowFrame = state.settings.globalShowFrame,
                defaultIconScale = state.settings.globalIconScale
            )
        }
    }

    fun addFolderTile(name: String, colorHex: Long, initialPackages: List<String>) {
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        val span = if (state.settings.gridColumns >= 4) 2 else 1
        viewModelScope.launch {
            repository.addTileToProfile(
                profileId = activeId,
                tileType = TileType.FOLDER,
                gridColumns = state.settings.gridColumns,
                colSpan = span,
                rowSpan = span,
                customLabel = name.trim().ifEmpty { "Carpeta" },
                tileColorHex = colorHex,
                showFrame = true,
                iconScale = state.settings.globalIconScale,
                initialFolderPackages = initialPackages
            )
            showStatus("Carpeta \"${name.trim().ifEmpty { "Carpeta" }}\" añadida")
        }
    }

    fun toggleAppInFolder(folderTileId: String, packageName: String) {
        val currentlyIn = uiState.value.folderAppsMap[folderTileId]
            ?.any { it.packageName == packageName } == true
        viewModelScope.launch {
            repository.toggleAppInFolder(folderTileId, packageName, currentlyIn)
        }
    }

    fun addWidgetTile(widgetType: TileType) {
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        val cols = state.settings.gridColumns
        val (colSpan, rowSpan, colorHex, label) = when (widgetType) {
            TileType.WIDGET_CLOCK -> Quad(minOf(cols, 2), 2, 0xFF0B4F8AL, "Reloj")
            TileType.WIDGET_PROFILE -> Quad(minOf(cols, 2), 1, 0xFF0B57D0L, "Perfil")
            TileType.WIDGET_CARE -> Quad(minOf(cols, 2), 1, 0xFF0B6E47L, "Cuidado")
            TileType.WIDGET_ALL_APPS -> Quad(minOf(cols, 2), 1, 0xFF2B4C7EL, "Todas las Apps")
            else -> Quad(2, 1, 0xFF0B57D0L, "Widget")
        }
        viewModelScope.launch {
            repository.addTileToProfile(
                profileId = activeId,
                tileType = widgetType,
                gridColumns = cols,
                colSpan = colSpan,
                rowSpan = rowSpan,
                customLabel = label,
                tileColorHex = colorHex,
                showFrame = true,
                iconScale = state.settings.globalIconScale
            )
            showStatus("Widget $label añadido a tu plantilla")
        }
    }

    fun addContactTileToHome(contact: FrequentContactEntity) {
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        val colSpan = if (state.settings.gridColumns >= 4) 2 else 1
        viewModelScope.launch {
            repository.addTileToProfile(
                profileId = activeId,
                tileType = TileType.CONTACT,
                gridColumns = state.settings.gridColumns,
                colSpan = colSpan,
                rowSpan = 1,
                contactId = contact.id,
                customLabel = contact.name,
                tileColorHex = contact.avatarColorHex,
                showFrame = state.settings.globalShowFrame,
                iconScale = state.settings.globalIconScale
            )
            showStatus("Contacto ${contact.name} añadido a la pantalla")
        }
    }

    fun applyTemplatePreset(template: LayoutTemplatePreset) {
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        viewModelScope.launch {
            preferences.setGridColumns(template.recommendedColumns)
            preferences.setGlobalShowFrame(template.defaultShowFrame)
            preferences.setTileCornerRadiusDp(template.defaultCornerRadius)
            preferences.setGlobalIconScale(template.defaultIconScale)

            val (tiles, folderApps) = SquareGridLayoutEngine.buildTemplateLayout(
                profileId = activeId,
                template = template,
                installedApps = state.installedApps,
                contacts = state.contacts
            )
            repository.replaceProfileTiles(activeId, tiles, folderApps)
            showStatus("Plantilla \"${template.title}\" aplicada")
        }
    }

    fun setGridColumns(columns: Int) {
        val clamped = columns.coerceIn(2, 4)
        val state = uiState.value
        viewModelScope.launch {
            preferences.setGridColumns(clamped)
            // Reflow tiles cleanly across all profiles so nothing overflows horizontally
            val grouped = state.allHomeTiles.groupBy { it.profileId }
            grouped.values.forEach { profileTiles ->
                val reflowed = SquareGridLayoutEngine.reflowForColumnCount(profileTiles, clamped)
                repository.updateTiles(reflowed)
            }
        }
    }

    fun setCanvasBackgroundHex(hex: Long) {
        viewModelScope.launch { preferences.setCanvasBackgroundHex(hex) }
    }

    fun setTileCornerRadiusDp(radiusDp: Int) {
        viewModelScope.launch { preferences.setTileCornerRadiusDp(radiusDp) }
    }

    fun setGlobalShowFrame(showFrame: Boolean) {
        val state = uiState.value
        viewModelScope.launch {
            preferences.setGlobalShowFrame(showFrame)
            // Apply to all APP and CONTACT tiles in active profile for immediate visual feedback
            val updated = state.activeHomeTiles.map { it.entity }.map { tile ->
                if (tile.tileType == TileType.APP.name || tile.tileType == TileType.CONTACT.name) {
                    tile.copy(showFrame = showFrame)
                } else {
                    tile
                }
            }
            repository.updateTiles(updated)
        }
    }

    fun setGlobalIconScale(scale: Float) {
        viewModelScope.launch { preferences.setGlobalIconScale(scale) }
    }

    fun setTileSpacingDp(spacingDp: Int) {
        viewModelScope.launch { preferences.setTileSpacingDp(spacingDp) }
    }

    // --- App Launch, Profiles, Contacts, Notifications, Cleanup ---

    fun launchApp(packageName: String) {
        val launched = installedAppsRepo.launchApp(packageName)
        if (launched) {
            viewModelScope.launch { repository.recordAppLaunch(packageName) }
        } else {
            showStatus("No se pudo abrir la aplicación.")
        }
    }

    fun switchProfileManually(profileId: String) {
        viewModelScope.launch {
            val isScheduledMatch = uiState.value.settings.computeScheduledProfileId() == profileId
            preferences.setActiveProfile(profileId, disableAutoSchedule = !isScheduledMatch)
            val name = uiState.value.profiles.firstOrNull { it.id == profileId }?.name.orEmpty()
            if (name.isNotEmpty()) showStatus("Perfil activo: $name")
        }
    }

    fun cycleProfileQuickly() {
        val profiles = uiState.value.profiles
        if (profiles.size < 2) return
        val currentIdx = profiles.indexOfFirst { it.id == uiState.value.activeProfile?.id }
        val next = profiles[(currentIdx + 1) % profiles.size]
        switchProfileManually(next.id)
    }

    fun setAutoScheduleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoScheduleEnabled(enabled)
            if (enabled) {
                val scheduled = uiState.value.settings.computeScheduledProfileId()
                preferences.setActiveProfile(scheduled, disableAutoSchedule = false)
                showStatus("Cambio automático por horario activado")
            } else {
                showStatus("Cambio manual de perfil activado")
            }
        }
    }

    fun updateWorkSchedule(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        workDaysMask: Int
    ) {
        viewModelScope.launch {
            preferences.updateWorkSchedule(startHour, startMinute, endHour, endMinute, workDaysMask)
            if (uiState.value.settings.autoScheduleEnabled) {
                val updated = uiState.value.settings.copy(
                    workStartHour = startHour,
                    workStartMinute = startMinute,
                    workEndHour = endHour,
                    workEndMinute = endMinute,
                    workDaysMask = workDaysMask
                )
                preferences.setActiveProfile(updated.computeScheduledProfileId(), disableAutoSchedule = false)
            }
            showStatus("Horario guardado")
        }
    }

    fun createCustomProfile(name: String, subtitle: String, accentColorHex: Long, autoMuteNonFavorites: Boolean) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        viewModelScope.launch {
            val newId = "custom_${UUID.randomUUID().toString().take(8)}"
            val nextOrder = (state.profiles.maxOfOrNull { it.sortOrder } ?: 1) + 1
            repository.saveProfile(
                LauncherProfileEntity(
                    id = newId,
                    name = trimmed,
                    subtitle = subtitle.trim().ifEmpty { "Plantilla personalizada" },
                    profileType = ProfileType.CUSTOM.name,
                    autoMuteNonFavorites = autoMuteNonFavorites,
                    accentColorHex = accentColorHex,
                    sortOrder = nextOrder
                )
            )
            val (tiles, folderApps) = SquareGridLayoutEngine.buildTemplateLayout(
                profileId = newId,
                template = LayoutTemplatePreset.SQUARE_CLASSIC,
                installedApps = state.installedApps,
                contacts = state.contacts
            )
            repository.replaceProfileTiles(newId, tiles, folderApps)
            preferences.setActiveProfile(newId, disableAutoSchedule = true)
            showStatus("Perfil \"$trimmed\" creado con plantilla propia")
        }
    }

    fun toggleProfileAutoMute(profile: LauncherProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(autoMuteNonFavorites = !profile.autoMuteNonFavorites))
        }
    }

    fun deleteCustomProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteCustomProfile(profileId)
            if (uiState.value.settings.activeProfileId == profileId) {
                preferences.setActiveProfile(LauncherSettings.PROFILE_WORK_ID, disableAutoSchedule = false)
            }
            showStatus("Perfil eliminado")
        }
    }

    fun saveContact(
        id: Long = 0L,
        name: String,
        relationship: String,
        phoneNumber: String,
        avatarColorHex: Long,
        photoUri: String?,
        profileScope: String,
        isEmergency: Boolean,
        pinToActiveHome: Boolean = true
    ) {
        val cleanName = name.trim()
        val cleanPhone = phoneNumber.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return
        val state = uiState.value
        val activeId = state.activeProfile?.id ?: state.settings.activeProfileId
        viewModelScope.launch {
            val savedId = repository.saveContact(
                FrequentContactEntity(
                    id = id,
                    name = cleanName,
                    relationship = relationship.trim(),
                    phoneNumber = cleanPhone,
                    avatarColorHex = avatarColorHex,
                    photoUri = photoUri,
                    profileScope = profileScope,
                    isEmergency = isEmergency
                )
            )
            val contactId = if (id > 0L) id else savedId
            val alreadyOnHome = state.activeHomeTiles.any {
                it.type == TileType.CONTACT && it.entity.contactId == contactId
            }
            if (pinToActiveHome && !alreadyOnHome) {
                val colSpan = if (state.settings.gridColumns >= 4) 2 else 1
                repository.addTileToProfile(
                    profileId = activeId,
                    tileType = TileType.CONTACT,
                    gridColumns = state.settings.gridColumns,
                    colSpan = colSpan,
                    rowSpan = 1,
                    contactId = contactId,
                    customLabel = cleanName,
                    tileColorHex = avatarColorHex,
                    showFrame = state.settings.globalShowFrame,
                    iconScale = state.settings.globalIconScale
                )
            }
            showStatus("Contacto guardado en pantalla: $cleanName")
        }
    }

    fun deleteContact(contactId: Long) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
            showStatus("Contacto eliminado")
        }
    }

    fun toggleNotificationBlock(packageName: String, blockNow: Boolean) {
        val current = uiState.value.notificationRules[packageName]
            ?: NotificationRuleEntity(packageName = packageName)
        viewModelScope.launch {
            repository.upsertNotificationRule(
                current.copy(
                    blockAlways = blockNow,
                    blockInWork = blockNow,
                    blockInRest = blockNow
                )
            )
        }
    }

    fun muteAllNonFavoritesInActiveProfile() {
        val state = uiState.value
        val activePins = buildSet {
            state.activeHomeTiles.forEach { tile ->
                tile.app?.packageName?.let { add(it) }
                tile.folderApps.forEach { add(it.packageName) }
            }
        }
        val rules = state.installedApps
            .filter { it.isUserApp && it.packageName !in activePins }
            .map { app ->
                NotificationRuleEntity(
                    packageName = app.packageName,
                    blockInWork = true,
                    blockInRest = true,
                    blockAlways = true
                )
            }
        viewModelScope.launch {
            repository.upsertNotificationRules(rules)
            showStatus("Se silenciaron ${rules.size} apps no favoritas")
        }
    }

    fun dismissUninstallSuggestion(packageName: String) {
        viewModelScope.launch {
            repository.dismissUninstallSuggestion(packageName)
            showStatus("App marcada para mantener")
        }
    }

    fun restoreAllUninstallSuggestions() {
        viewModelScope.launch {
            repository.restoreDismissedSuggestions(uiState.value.usageRecords.values.toList())
            showStatus("Lista de sugerencias actualizada")
        }
    }

    fun setIconSizePreset(preset: IconSizePreset) {
        viewModelScope.launch { preferences.setIconSizePreset(preset) }
    }

    fun setContrastThemeMode(mode: ContrastThemeMode) {
        viewModelScope.launch { preferences.setContrastThemeMode(mode) }
    }

    fun setTileStyleMode(style: TileStyleMode) {
        viewModelScope.launch {
            preferences.setTileStyleMode(style)
            val showFrame = style != TileStyleMode.FRAMELESS
            setGlobalShowFrame(showFrame)
        }
    }

    fun setShowClockHeader(show: Boolean) {
        viewModelScope.launch { preferences.setShowClockHeader(show) }
    }

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setSelectedCategory(category: AppCategory) { _selectedCategory.value = category }
    fun setOnlyLessFrequentFilter(enabled: Boolean) { _onlyLessFrequent.value = enabled }
    fun clearStatusMessage() { _statusMessage.value = null }
    fun showStatus(message: String) { _statusMessage.value = message }

    private fun readBatteryLevel(): Int {
        val intent = getApplication<Application>().registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return 100
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return 100
        return (level * 100) / scale
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private data class BaseDataBundle(
        val settings: LauncherSettings,
        val profiles: List<LauncherProfileEntity>,
        val tiles: List<HomeTileEntity>,
        val folderApps: List<FolderAppEntity>,
        val contacts: List<FrequentContactEntity>
    )

    private data class RuntimeDataBundle(
        val installedApps: List<InstalledAppInfo>,
        val isLoadingApps: Boolean,
        val rules: List<NotificationRuleEntity>,
        val usageRecords: List<AppUsageRecordEntity>,
        val blockedSummary: BlockedNotificationSummary
    )

    private data class FilterDataBundle(
        val searchQuery: String,
        val selectedCategory: AppCategory,
        val onlyLessFrequent: Boolean,
        val batteryLevel: Int,
        val statusMessage: String?
    )
}
