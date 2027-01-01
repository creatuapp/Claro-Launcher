package com.example.data.repository

import com.example.data.local.FolderAppEntity
import com.example.data.local.FrequentContactEntity
import com.example.data.local.HomeTileEntity
import com.example.data.local.TileType
import com.example.data.preferences.LauncherSettings
import java.util.UUID

enum class LayoutTemplatePreset(
    val title: String,
    val description: String,
    val recommendedColumns: Int,
    val defaultShowFrame: Boolean,
    val defaultCornerRadius: Int,
    val defaultIconScale: Float
) {
    SQUARE_CLASSIC(
        title = "Mosaico Square Clásico",
        description = "4 columnas estilo Square Launcher con reloj 2x2, widgets, apps grandes y carpeta.",
        recommendedColumns = 4,
        defaultShowFrame = true,
        defaultCornerRadius = 10,
        defaultIconScale = 1.15f
    ),
    MAX_VISIBILITY(
        title = "Recuadros Maximizados",
        description = "2 columnas enormes con iconos al máximo para baja visión.",
        recommendedColumns = 2,
        defaultShowFrame = true,
        defaultCornerRadius = 16,
        defaultIconScale = 1.35f
    ),
    FRAMELESS_OPEN(
        title = "Iconos Libres (Sin Recuadro)",
        description = "3 columnas limpias con iconos flotantes sin recuadro sobre el fondo.",
        recommendedColumns = 3,
        defaultShowFrame = false,
        defaultCornerRadius = 16,
        defaultIconScale = 1.25f
    ),
    WIDE_HERO_MOSAIC(
        title = "Reloj Panorámico + Mosaico",
        description = "4 columnas con reloj ancho 4x2 arriba, contactos grandes y apps organizadas.",
        recommendedColumns = 4,
        defaultShowFrame = true,
        defaultCornerRadius = 6,
        defaultIconScale = 1.15f
    )
}

object SquareGridLayoutEngine {

    private val tilePalette = listOf(
        0xFF0B57D0L, // Cobalt
        0xFF0B6E47L, // Emerald
        0xFFB84D00L, // Terracotta
        0xFF0B5F75L, // Petrol Teal
        0xFF6B2D8FL, // Deep Plum
        0xFF9E2A2BL, // Deep Crimson
        0xFF2B4C7EL, // Steel Blue
        0xFF3E6B48L  // Moss Green
    )

    fun overlaps(a: HomeTileEntity, b: HomeTileEntity): Boolean {
        if (a.id == b.id) return false
        val aRight = a.gridCol + a.colSpan
        val aBottom = a.gridRow + a.rowSpan
        val bRight = b.gridCol + b.colSpan
        val bBottom = b.gridRow + b.rowSpan
        return a.gridCol < bRight && aRight > b.gridCol &&
            a.gridRow < bBottom && aBottom > b.gridRow
    }

    fun isSlotFree(
        tiles: List<HomeTileEntity>,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        gridColumns: Int,
        ignoreTileId: String? = null
    ): Boolean {
        if (col < 0 || row < 0 || col + colSpan > gridColumns) return false
        val probe = HomeTileEntity(
            id = "__probe__",
            profileId = "",
            tileType = TileType.APP.name,
            gridCol = col,
            gridRow = row,
            colSpan = colSpan,
            rowSpan = rowSpan
        )
        return tiles.none { it.id != ignoreTileId && overlaps(probe, it) }
    }

    fun findFirstFreeSlot(
        tiles: List<HomeTileEntity>,
        colSpan: Int,
        rowSpan: Int,
        gridColumns: Int,
        ignoreTileId: String? = null,
        startRow: Int = 0
    ): Pair<Int, Int> {
        val clampedColSpan = colSpan.coerceIn(1, gridColumns)
        var row = startRow.coerceAtLeast(0)
        while (row < 100) {
            for (col in 0..(gridColumns - clampedColSpan)) {
                if (isSlotFree(tiles, col, row, clampedColSpan, rowSpan, gridColumns, ignoreTileId)) {
                    return col to row
                }
            }
            row++
        }
        return 0 to row
    }

    fun moveTileToPosition(
        tiles: List<HomeTileEntity>,
        tileId: String,
        targetCol: Int,
        targetRow: Int,
        gridColumns: Int
    ): List<HomeTileEntity> {
        val moving = tiles.firstOrNull { it.id == tileId } ?: return tiles
        val clampedColSpan = moving.colSpan.coerceIn(1, gridColumns)
        val clampedCol = targetCol.coerceIn(0, (gridColumns - clampedColSpan).coerceAtLeast(0))
        val clampedRow = targetRow.coerceAtLeast(0)

        val placed = moving.copy(
            gridCol = clampedCol,
            gridRow = clampedRow,
            colSpan = clampedColSpan
        )

        val others = tiles.filter { it.id != tileId }
        val collisions = others.filter { overlaps(placed, it) }

        // Clean 1-to-1 swap when dropping directly onto a single tile that fits in the old spot
        if (collisions.size == 1) {
            val victim = collisions.first()
            val victimClampedCol = moving.gridCol.coerceIn(0, (gridColumns - victim.colSpan).coerceAtLeast(0))
            val swappedVictim = victim.copy(gridCol = victimClampedCol, gridRow = moving.gridRow)
            val rest = others.filter { it.id != victim.id }
            if (!overlaps(placed, swappedVictim) && rest.none { overlaps(swappedVictim, it) }) {
                return (rest + placed + swappedVictim).sortedWith(compareBy({ it.gridRow }, { it.gridCol }))
            }
        }

        // Otherwise keep placed tile at exact target sector and gently relocate colliding tiles
        val result = mutableListOf(placed)
        val stable = others.filter { !overlaps(placed, it) }
        result.addAll(stable)

        for (displaced in collisions.sortedWith(compareBy({ it.gridRow }, { it.gridCol }))) {
            val (freeCol, freeRow) = findFirstFreeSlot(
                tiles = result,
                colSpan = displaced.colSpan.coerceIn(1, gridColumns),
                rowSpan = displaced.rowSpan,
                gridColumns = gridColumns,
                startRow = displaced.gridRow
            )
            result.add(
                displaced.copy(
                    gridCol = freeCol,
                    gridRow = freeRow,
                    colSpan = displaced.colSpan.coerceIn(1, gridColumns)
                )
            )
        }

        return result.sortedWith(compareBy({ it.gridRow }, { it.gridCol }))
    }

    fun resizeTile(
        tiles: List<HomeTileEntity>,
        tileId: String,
        newColSpan: Int,
        newRowSpan: Int,
        gridColumns: Int
    ): List<HomeTileEntity> {
        val target = tiles.firstOrNull { it.id == tileId } ?: return tiles
        val clampedColSpan = newColSpan.coerceIn(1, gridColumns)
        val clampedRowSpan = newRowSpan.coerceIn(1, 3)
        val clampedCol = target.gridCol.coerceIn(0, (gridColumns - clampedColSpan).coerceAtLeast(0))

        val resized = target.copy(
            gridCol = clampedCol,
            colSpan = clampedColSpan,
            rowSpan = clampedRowSpan
        )

        val result = mutableListOf(resized)
        val others = tiles.filter { it.id != tileId }
        val nonColliding = others.filter { !overlaps(resized, it) }
        val colliding = others.filter { overlaps(resized, it) }
        result.addAll(nonColliding)

        for (displaced in colliding.sortedWith(compareBy({ it.gridRow }, { it.gridCol }))) {
            val (freeCol, freeRow) = findFirstFreeSlot(
                tiles = result,
                colSpan = displaced.colSpan.coerceIn(1, gridColumns),
                rowSpan = displaced.rowSpan,
                gridColumns = gridColumns,
                startRow = resized.gridRow
            )
            result.add(
                displaced.copy(
                    gridCol = freeCol,
                    gridRow = freeRow,
                    colSpan = displaced.colSpan.coerceIn(1, gridColumns)
                )
            )
        }

        return result.sortedWith(compareBy({ it.gridRow }, { it.gridCol }))
    }

    fun reflowForColumnCount(tiles: List<HomeTileEntity>, newColumns: Int): List<HomeTileEntity> {
        val placed = mutableListOf<HomeTileEntity>()
        val sorted = tiles.sortedWith(compareBy({ it.gridRow }, { it.gridCol }))
        for (tile in sorted) {
            val span = tile.colSpan.coerceIn(1, newColumns)
            val preferredCol = tile.gridCol.coerceIn(0, (newColumns - span).coerceAtLeast(0))
            val preferredRow = tile.gridRow.coerceAtLeast(0)
            val finalPos = if (isSlotFree(placed, preferredCol, preferredRow, span, tile.rowSpan, newColumns)) {
                preferredCol to preferredRow
            } else {
                findFirstFreeSlot(placed, span, tile.rowSpan, newColumns)
            }
            placed.add(
                tile.copy(
                    gridCol = finalPos.first,
                    gridRow = finalPos.second,
                    colSpan = span
                )
            )
        }
        return placed
    }

    fun buildTemplateLayout(
        profileId: String,
        template: LayoutTemplatePreset,
        installedApps: List<InstalledAppInfo>,
        contacts: List<FrequentContactEntity>
    ): Pair<List<HomeTileEntity>, List<FolderAppEntity>> {
        val isRest = profileId == LauncherSettings.PROFILE_REST_ID
        val preferredCategories = if (isRest) {
            listOf(
                AppCategory.PHOTO_MEDIA,
                AppCategory.ENTERTAINMENT,
                AppCategory.COMMUNICATION,
                AppCategory.UTILITIES
            )
        } else {
            listOf(
                AppCategory.COMMUNICATION,
                AppCategory.UTILITIES,
                AppCategory.HEALTH_FINANCE,
                AppCategory.PHOTO_MEDIA
            )
        }

        val prioritizedApps = mutableListOf<InstalledAppInfo>()
        for (cat in preferredCategories) {
            installedApps.filter { it.category == cat }.forEach { app ->
                if (prioritizedApps.none { it.packageName == app.packageName }) {
                    prioritizedApps.add(app)
                }
            }
        }
        installedApps.forEach { app ->
            if (prioritizedApps.none { it.packageName == app.packageName }) {
                prioritizedApps.add(app)
            }
        }

        val tiles = mutableListOf<HomeTileEntity>()
        val folderApps = mutableListOf<FolderAppEntity>()
        val showFrame = template.defaultShowFrame
        val iconScale = template.defaultIconScale
        val primaryApps = prioritizedApps.take(6)
        val secondaryApps = prioritizedApps.drop(6).take(6)
        val folderId = "folder_${profileId}_${UUID.randomUUID().toString().take(6)}"

        when (template) {
            LayoutTemplatePreset.SQUARE_CLASSIC -> {
                // Row 0..1: 2x2 Clock + (2x1 Profile stacked over 2x1 Care)
                tiles.add(
                    HomeTileEntity(
                        id = "clock_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CLOCK.name,
                        customLabel = "Reloj",
                        gridCol = 0,
                        gridRow = 0,
                        colSpan = 2,
                        rowSpan = 2,
                        tileColorHex = if (isRest) 0xFF9C3D00L else 0xFF0B4F8AL,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "profile_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_PROFILE.name,
                        customLabel = "Perfil",
                        gridCol = 2,
                        gridRow = 0,
                        colSpan = 2,
                        rowSpan = 1,
                        tileColorHex = if (isRest) 0xFFB84D00L else 0xFF0B57D0L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "care_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CARE.name,
                        customLabel = "Cuidado",
                        gridCol = 2,
                        gridRow = 1,
                        colSpan = 2,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B6E47L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )

                // Contacts as 2x1 quick tiles if available
                var nextRow = 2
                contacts.take(2).forEachIndexed { idx, contact ->
                    tiles.add(
                        HomeTileEntity(
                            id = "contact_${profileId}_${contact.id}",
                            profileId = profileId,
                            tileType = TileType.CONTACT.name,
                            contactId = contact.id,
                            customLabel = contact.name,
                            gridCol = (idx % 2) * 2,
                            gridRow = nextRow,
                            colSpan = 2,
                            rowSpan = 1,
                            tileColorHex = contact.avatarColorHex,
                            showFrame = showFrame,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                if (contacts.isNotEmpty()) nextRow++

                // Big 2x2 hero favorite apps
                primaryApps.take(2).forEachIndexed { idx, app ->
                    tiles.add(
                        HomeTileEntity(
                            id = "app_${profileId}_${app.packageName}",
                            profileId = profileId,
                            tileType = TileType.APP.name,
                            packageName = app.packageName,
                            gridCol = idx * 2,
                            gridRow = nextRow,
                            colSpan = 2,
                            rowSpan = 2,
                            tileColorHex = tilePalette[idx % tilePalette.size],
                            showFrame = showFrame,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                nextRow += 2

                // Medium 2x1 + 1x1 mosaic apps
                primaryApps.drop(2).take(4).forEachIndexed { idx, app ->
                    val col = (idx % 2) * 2
                    val row = nextRow + (idx / 2)
                    tiles.add(
                        HomeTileEntity(
                            id = "app_${profileId}_${app.packageName}",
                            profileId = profileId,
                            tileType = TileType.APP.name,
                            packageName = app.packageName,
                            gridCol = col,
                            gridRow = row,
                            colSpan = 2,
                            rowSpan = 1,
                            tileColorHex = tilePalette[(idx + 2) % tilePalette.size],
                            showFrame = showFrame,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                nextRow += 2

                // Built-in Folder tile for less-frequent apps + All Apps tile
                if (secondaryApps.isNotEmpty()) {
                    tiles.add(
                        HomeTileEntity(
                            id = folderId,
                            profileId = profileId,
                            tileType = TileType.FOLDER.name,
                            customLabel = if (isRest) "Ocio y Otras" else "Más Herramientas",
                            gridCol = 0,
                            gridRow = nextRow,
                            colSpan = 2,
                            rowSpan = 2,
                            tileColorHex = 0xFF334155L,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                    secondaryApps.forEachIndexed { idx, app ->
                        folderApps.add(FolderAppEntity(folderId, app.packageName, idx))
                    }
                    tiles.add(
                        HomeTileEntity(
                            id = "allapps_${profileId}",
                            profileId = profileId,
                            tileType = TileType.WIDGET_ALL_APPS.name,
                            customLabel = "Todas las Apps",
                            gridCol = 2,
                            gridRow = nextRow,
                            colSpan = 2,
                            rowSpan = 2,
                            tileColorHex = 0xFF2B4C7EL,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
            }

            LayoutTemplatePreset.MAX_VISIBILITY -> {
                // 2-column giant layout
                tiles.add(
                    HomeTileEntity(
                        id = "clock_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CLOCK.name,
                        gridCol = 0,
                        gridRow = 0,
                        colSpan = 2,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B4F8AL,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "profile_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_PROFILE.name,
                        gridCol = 0,
                        gridRow = 1,
                        colSpan = 1,
                        rowSpan = 1,
                        tileColorHex = if (isRest) 0xFFB84D00L else 0xFF0B57D0L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "care_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CARE.name,
                        gridCol = 1,
                        gridRow = 1,
                        colSpan = 1,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B6E47L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                var row = 2
                contacts.take(2).forEachIndexed { idx, contact ->
                    tiles.add(
                        HomeTileEntity(
                            id = "contact_${profileId}_${contact.id}",
                            profileId = profileId,
                            tileType = TileType.CONTACT.name,
                            contactId = contact.id,
                            customLabel = contact.name,
                            gridCol = idx % 2,
                            gridRow = row,
                            colSpan = 1,
                            rowSpan = 1,
                            tileColorHex = contact.avatarColorHex,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                if (contacts.isNotEmpty()) row++

                primaryApps.forEachIndexed { idx, app ->
                    tiles.add(
                        HomeTileEntity(
                            id = "app_${profileId}_${app.packageName}",
                            profileId = profileId,
                            tileType = TileType.APP.name,
                            packageName = app.packageName,
                            gridCol = idx % 2,
                            gridRow = row + (idx / 2),
                            colSpan = 1,
                            rowSpan = 1,
                            tileColorHex = tilePalette[idx % tilePalette.size],
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                val afterAppsRow = row + (primaryApps.size + 1) / 2
                if (secondaryApps.isNotEmpty()) {
                    tiles.add(
                        HomeTileEntity(
                            id = folderId,
                            profileId = profileId,
                            tileType = TileType.FOLDER.name,
                            customLabel = "Otras Apps",
                            gridCol = 0,
                            gridRow = afterAppsRow,
                            colSpan = 2,
                            rowSpan = 1,
                            tileColorHex = 0xFF334155L,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                    secondaryApps.forEachIndexed { idx, app ->
                        folderApps.add(FolderAppEntity(folderId, app.packageName, idx))
                    }
                }
            }

            LayoutTemplatePreset.FRAMELESS_OPEN -> {
                // 3-column frameless open launcher
                tiles.add(
                    HomeTileEntity(
                        id = "clock_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CLOCK.name,
                        gridCol = 0,
                        gridRow = 0,
                        colSpan = 3,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B4F8AL,
                        showFrame = false,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                primaryApps.forEachIndexed { idx, app ->
                    tiles.add(
                        HomeTileEntity(
                            id = "app_${profileId}_${app.packageName}",
                            profileId = profileId,
                            tileType = TileType.APP.name,
                            packageName = app.packageName,
                            gridCol = idx % 3,
                            gridRow = 1 + (idx / 3),
                            colSpan = 1,
                            rowSpan = 1,
                            tileColorHex = tilePalette[idx % tilePalette.size],
                            showFrame = false,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                val nextRow = 1 + (primaryApps.size + 2) / 3
                if (secondaryApps.isNotEmpty()) {
                    tiles.add(
                        HomeTileEntity(
                            id = folderId,
                            profileId = profileId,
                            tileType = TileType.FOLDER.name,
                            customLabel = "Carpeta",
                            gridCol = 0,
                            gridRow = nextRow,
                            colSpan = 1,
                            rowSpan = 1,
                            tileColorHex = 0xFF334155L,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                    secondaryApps.forEachIndexed { idx, app ->
                        folderApps.add(FolderAppEntity(folderId, app.packageName, idx))
                    }
                }
                tiles.add(
                    HomeTileEntity(
                        id = "profile_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_PROFILE.name,
                        gridCol = 1,
                        gridRow = nextRow,
                        colSpan = 1,
                        rowSpan = 1,
                        tileColorHex = if (isRest) 0xFFB84D00L else 0xFF0B57D0L,
                        showFrame = false,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "care_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CARE.name,
                        gridCol = 2,
                        gridRow = nextRow,
                        colSpan = 1,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B6E47L,
                        showFrame = false,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
            }

            LayoutTemplatePreset.WIDE_HERO_MOSAIC -> {
                // 4-column panoramic clock + tiles
                tiles.add(
                    HomeTileEntity(
                        id = "clock_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CLOCK.name,
                        gridCol = 0,
                        gridRow = 0,
                        colSpan = 4,
                        rowSpan = 2,
                        tileColorHex = if (isRest) 0xFF9C3D00L else 0xFF0B4F8AL,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "profile_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_PROFILE.name,
                        gridCol = 0,
                        gridRow = 2,
                        colSpan = 2,
                        rowSpan = 1,
                        tileColorHex = if (isRest) 0xFFB84D00L else 0xFF0B57D0L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                tiles.add(
                    HomeTileEntity(
                        id = "care_${profileId}",
                        profileId = profileId,
                        tileType = TileType.WIDGET_CARE.name,
                        gridCol = 2,
                        gridRow = 2,
                        colSpan = 2,
                        rowSpan = 1,
                        tileColorHex = 0xFF0B6E47L,
                        showFrame = true,
                        showLabel = true,
                        iconScale = iconScale
                    )
                )
                primaryApps.take(4).forEachIndexed { idx, app ->
                    tiles.add(
                        HomeTileEntity(
                            id = "app_${profileId}_${app.packageName}",
                            profileId = profileId,
                            tileType = TileType.APP.name,
                            packageName = app.packageName,
                            gridCol = (idx % 2) * 2,
                            gridRow = 3 + (idx / 2) * 2,
                            colSpan = 2,
                            rowSpan = 2,
                            tileColorHex = tilePalette[idx % tilePalette.size],
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                }
                if (secondaryApps.isNotEmpty()) {
                    tiles.add(
                        HomeTileEntity(
                            id = folderId,
                            profileId = profileId,
                            tileType = TileType.FOLDER.name,
                            customLabel = "Otras Apps",
                            gridCol = 0,
                            gridRow = 7,
                            colSpan = 4,
                            rowSpan = 1,
                            tileColorHex = 0xFF334155L,
                            showFrame = true,
                            showLabel = true,
                            iconScale = iconScale
                        )
                    )
                    secondaryApps.forEachIndexed { idx, app ->
                        folderApps.add(FolderAppEntity(folderId, app.packageName, idx))
                    }
                }
            }
        }

        return tiles to folderApps
    }
}
