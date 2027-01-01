package com.example.data.repository

import com.example.data.local.AppUsageRecordEntity
import com.example.data.local.FolderAppEntity
import com.example.data.local.FrequentContactEntity
import com.example.data.local.HomeTileEntity
import com.example.data.local.LauncherDao
import com.example.data.local.LauncherProfileEntity
import com.example.data.local.NotificationRuleEntity
import com.example.data.local.ProfilePinnedAppEntity
import com.example.data.local.ProfileType
import com.example.data.local.TileType
import com.example.data.preferences.LauncherSettings
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LauncherRepository(private val dao: LauncherDao) {

    val profiles: Flow<List<LauncherProfileEntity>> = dao.observeProfiles()
    val allHomeTiles: Flow<List<HomeTileEntity>> = dao.observeAllHomeTiles()
    val allFolderApps: Flow<List<FolderAppEntity>> = dao.observeAllFolderApps()
    val allPinnedApps: Flow<List<ProfilePinnedAppEntity>> = dao.observeAllPinnedApps()
    val contacts: Flow<List<FrequentContactEntity>> = dao.observeContacts()
    val notificationRules: Flow<List<NotificationRuleEntity>> = dao.observeNotificationRules()
    val usageRecords: Flow<List<AppUsageRecordEntity>> = dao.observeUsageRecords()

    suspend fun ensureDefaultProfilesAndSquareGrids(installedApps: List<InstalledAppInfo>) {
        val existingProfiles = dao.getProfilesOnce()
        if (existingProfiles.isEmpty()) {
            dao.upsertProfile(
                LauncherProfileEntity(
                    id = LauncherSettings.PROFILE_WORK_ID,
                    name = "Horario de Trabajo",
                    subtitle = "Lunes a Viernes · Plantilla laboral",
                    profileType = ProfileType.WORK.name,
                    autoMuteNonFavorites = true,
                    accentColorHex = 0xFF0B57D0,
                    sortOrder = 0
                )
            )
            dao.upsertProfile(
                LauncherProfileEntity(
                    id = LauncherSettings.PROFILE_REST_ID,
                    name = "Descanso y Finde",
                    subtitle = "Tardes y fin de semana · Familia y ocio",
                    profileType = ProfileType.REST.name,
                    autoMuteNonFavorites = true,
                    accentColorHex = 0xFFC25E00,
                    sortOrder = 1
                )
            )
        }

        if (installedApps.isNotEmpty()) {
            val contactsList = dao.getContactsOnce()
            val workTiles = dao.getHomeTilesForProfileOnce(LauncherSettings.PROFILE_WORK_ID)
            if (workTiles.isEmpty()) {
                val (tiles, folderApps) = SquareGridLayoutEngine.buildTemplateLayout(
                    profileId = LauncherSettings.PROFILE_WORK_ID,
                    template = LayoutTemplatePreset.SQUARE_CLASSIC,
                    installedApps = installedApps,
                    contacts = contactsList
                )
                dao.upsertHomeTiles(tiles)
                if (folderApps.isNotEmpty()) dao.upsertFolderApps(folderApps)
            }

            val restTiles = dao.getHomeTilesForProfileOnce(LauncherSettings.PROFILE_REST_ID)
            if (restTiles.isEmpty()) {
                val (tiles, folderApps) = SquareGridLayoutEngine.buildTemplateLayout(
                    profileId = LauncherSettings.PROFILE_REST_ID,
                    template = LayoutTemplatePreset.WIDE_HERO_MOSAIC,
                    installedApps = installedApps,
                    contacts = contactsList
                )
                dao.upsertHomeTiles(tiles)
                if (folderApps.isNotEmpty()) dao.upsertFolderApps(folderApps)
            }
        }
    }

    suspend fun saveProfile(profile: LauncherProfileEntity) = dao.upsertProfile(profile)

    suspend fun deleteCustomProfile(profileId: String) {
        if (profileId == LauncherSettings.PROFILE_WORK_ID ||
            profileId == LauncherSettings.PROFILE_REST_ID
        ) return
        val tiles = dao.getHomeTilesForProfileOnce(profileId)
        tiles.filter { it.tileType == TileType.FOLDER.name }.forEach {
            dao.deleteAllAppsInFolder(it.id)
        }
        dao.deleteHomeTilesForProfile(profileId)
        dao.removeAllPinnedForProfile(profileId)
        dao.deleteProfile(profileId)
    }

    // Square Grid Tile Mutations
    suspend fun replaceProfileTiles(
        profileId: String,
        newTiles: List<HomeTileEntity>,
        newFolderApps: List<FolderAppEntity>? = null
    ) {
        if (newFolderApps != null) {
            val oldTiles = dao.getHomeTilesForProfileOnce(profileId)
            oldTiles.filter { it.tileType == TileType.FOLDER.name }.forEach {
                dao.deleteAllAppsInFolder(it.id)
            }
            dao.deleteHomeTilesForProfile(profileId)
            dao.upsertHomeTiles(newTiles)
            if (newFolderApps.isNotEmpty()) {
                dao.upsertFolderApps(newFolderApps)
            }
        } else {
            dao.upsertHomeTiles(newTiles)
        }
    }

    suspend fun addTileToProfile(
        profileId: String,
        tileType: TileType,
        gridColumns: Int,
        colSpan: Int,
        rowSpan: Int,
        packageName: String? = null,
        contactId: Long? = null,
        customLabel: String? = null,
        tileColorHex: Long? = null,
        showFrame: Boolean = true,
        iconScale: Float = 1.15f,
        initialFolderPackages: List<String> = emptyList()
    ): HomeTileEntity {
        val current = dao.getHomeTilesForProfileOnce(profileId)
        val clampedSpan = colSpan.coerceIn(1, gridColumns)
        val (freeCol, freeRow) = SquareGridLayoutEngine.findFirstFreeSlot(
            tiles = current,
            colSpan = clampedSpan,
            rowSpan = rowSpan,
            gridColumns = gridColumns
        )
        val id = "${tileType.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
        val tile = HomeTileEntity(
            id = id,
            profileId = profileId,
            tileType = tileType.name,
            packageName = packageName,
            contactId = contactId,
            customLabel = customLabel,
            gridCol = freeCol,
            gridRow = freeRow,
            colSpan = clampedSpan,
            rowSpan = rowSpan,
            tileColorHex = tileColorHex,
            showFrame = showFrame,
            showLabel = true,
            iconScale = iconScale
        )
        dao.upsertHomeTile(tile)
        if (tileType == TileType.FOLDER && initialFolderPackages.isNotEmpty()) {
            dao.upsertFolderApps(
                initialFolderPackages.mapIndexed { idx, pkg ->
                    FolderAppEntity(folderTileId = id, packageName = pkg, displayOrder = idx)
                }
            )
        }
        return tile
    }

    suspend fun updateTile(tile: HomeTileEntity) = dao.upsertHomeTile(tile)

    suspend fun updateTiles(tiles: List<HomeTileEntity>) = dao.upsertHomeTiles(tiles)

    suspend fun deleteTile(tileId: String) {
        dao.deleteAllAppsInFolder(tileId)
        dao.deleteHomeTile(tileId)
    }

    suspend fun toggleAppInFolder(folderTileId: String, packageName: String, currentlyInFolder: Boolean) {
        if (currentlyInFolder) {
            dao.removeFolderApp(folderTileId, packageName)
        } else {
            val existing = dao.getFolderAppsOnce(folderTileId)
            val nextOrder = (existing.maxOfOrNull { it.displayOrder } ?: -1) + 1
            dao.upsertFolderApp(
                FolderAppEntity(
                    folderTileId = folderTileId,
                    packageName = packageName,
                    displayOrder = nextOrder
                )
            )
        }
    }

    suspend fun toggleAppOnHomeProfile(
        profileId: String,
        packageName: String,
        gridColumns: Int,
        defaultShowFrame: Boolean,
        defaultIconScale: Float
    ): Boolean {
        val current = dao.getHomeTilesForProfileOnce(profileId)
        val existingTile = current.firstOrNull {
            it.tileType == TileType.APP.name && it.packageName == packageName
        }
        return if (existingTile != null) {
            dao.deleteHomeTile(existingTile.id)
            false
        } else {
            val defaultSpan = if (gridColumns >= 4) 2 else 1
            addTileToProfile(
                profileId = profileId,
                tileType = TileType.APP,
                gridColumns = gridColumns,
                colSpan = defaultSpan,
                rowSpan = defaultSpan.coerceAtMost(2),
                packageName = packageName,
                tileColorHex = pickColorForPackage(packageName),
                showFrame = defaultShowFrame,
                iconScale = defaultIconScale
            )
            true
        }
    }

    private fun pickColorForPackage(packageName: String): Long {
        val palette = listOf(
            0xFF0B57D0L, 0xFF0B6E47L, 0xFFB84D00L, 0xFF0B5F75L,
            0xFF6B2D8FL, 0xFF9E2A2BL, 0xFF2B4C7EL, 0xFF3E6B48L
        )
        return palette[kotlin.math.abs(packageName.hashCode()) % palette.size]
    }

    // Contacts
    suspend fun saveContact(contact: FrequentContactEntity): Long = dao.upsertContact(contact)

    suspend fun deleteContact(contactId: Long) {
        dao.deleteHomeTilesByContact(contactId)
        dao.deleteContact(contactId)
    }

    // Notification rules
    suspend fun upsertNotificationRule(rule: NotificationRuleEntity) =
        dao.upsertNotificationRule(rule)

    suspend fun upsertNotificationRules(rules: List<NotificationRuleEntity>) =
        dao.upsertNotificationRules(rules)

    // Usage tracking
    suspend fun recordAppLaunch(packageName: String) {
        val current = dao.getUsageRecordOnce(packageName)
        dao.upsertUsageRecord(
            AppUsageRecordEntity(
                packageName = packageName,
                launchCount = (current?.launchCount ?: 0) + 1,
                lastLaunchedAt = System.currentTimeMillis(),
                dismissedUninstallSuggestion = current?.dismissedUninstallSuggestion ?: false
            )
        )
    }

    suspend fun dismissUninstallSuggestion(packageName: String) {
        val current = dao.getUsageRecordOnce(packageName)
        dao.upsertUsageRecord(
            AppUsageRecordEntity(
                packageName = packageName,
                launchCount = current?.launchCount ?: 0,
                lastLaunchedAt = current?.lastLaunchedAt ?: 0L,
                dismissedUninstallSuggestion = true
            )
        )
    }

    suspend fun restoreDismissedSuggestions(records: List<AppUsageRecordEntity>) {
        records.filter { it.dismissedUninstallSuggestion }.forEach { record ->
            dao.upsertUsageRecord(record.copy(dismissedUninstallSuggestion = false))
        }
    }

    suspend fun cleanupUninstalledPackage(packageName: String) {
        dao.deleteHomeTilesByPackage(packageName)
        dao.deleteFolderAppsByPackage(packageName)
        dao.removePackageFromAllProfiles(packageName)
        dao.deleteNotificationRule(packageName)
    }
}
