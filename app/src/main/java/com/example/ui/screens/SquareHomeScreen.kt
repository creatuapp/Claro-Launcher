package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.FrequentContactEntity
import com.example.data.local.LauncherProfileEntity
import com.example.data.local.ProfileType
import com.example.data.local.TileType
import com.example.data.preferences.ContrastThemeMode
import com.example.data.preferences.TileStyleMode
import com.example.ui.components.AppIconImage
import com.example.ui.components.ContactAvatarCircle
import com.example.ui.theme.LocalContrastMode
import com.example.ui.viewmodel.LauncherUiState
import com.example.ui.viewmodel.ResolvedHomeTile
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SquareHomeScreen(
    uiState: LauncherUiState,
    isEditMode: Boolean,
    selectedTileId: String?,
    onSelectTile: (String?) -> Unit,
    onEnterEditModeWithTile: (String) -> Unit,
    onExitEditMode: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenContact: (FrequentContactEntity) -> Unit,
    onOpenFolder: (ResolvedHomeTile) -> Unit,
    onCycleProfile: () -> Unit,
    onOpenCare: () -> Unit,
    onOpenAllApps: () -> Unit,
    onMoveTileToSlot: (tileId: String, col: Int, row: Int) -> Unit,
    onNudgeTile: (tileId: String, dCol: Int, dRow: Int) -> Unit,
    onResizeTile: (tileId: String, colSpan: Int, rowSpan: Int) -> Unit,
    onMaximizeTile: (tileId: String) -> Unit,
    onToggleTileFrame: (tileId: String) -> Unit,
    onCustomizeTile: (ResolvedHomeTile) -> Unit,
    onDeleteTile: (String) -> Unit,
    onOpenAddItemSheet: () -> Unit,
    onOpenTemplatesDialog: () -> Unit,
    onOpenCanvasStyleDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val contrastMode = LocalContrastMode.current
    val isYellowMode = contrastMode == ContrastThemeMode.YELLOW_ON_BLACK

    val canvasColor = if (isYellowMode) {
        Color.Black
    } else {
        Color(settings.canvasBackgroundHex)
    }
    val onCanvasInk = remember(canvasColor, isYellowMode) {
        when {
            isYellowMode -> Color(0xFFFFE600)
            canvasColor.luminance() < 0.42f -> Color.White
            else -> Color(0xFF102033)
        }
    }

    val columns = settings.gridColumns.coerceIn(2, 4)
    val spacing = settings.tileSpacingDp.dp
    val cornerRadius = settings.tileCornerRadiusDp.dp
    val selectedTile = remember(uiState.activeHomeTiles, selectedTileId) {
        uiState.activeHomeTiles.firstOrNull { it.entity.id == selectedTileId }
    }

    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .testTag("square_home_canvas")
    ) {
        // Edit Mode Header Banner (only visible when diagramming/editing layout)
        AnimatedVisibility(visible = isEditMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dashboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editando plantilla · ${uiState.activeProfile?.name ?: ""}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (selectedTile != null) {
                                "Toca un recuadro vacío para mover \"${selectedTile.displayTitle}\" o usa los botones de abajo."
                            } else {
                                "Arrastra cualquier recuadro o tócalo para cambiar tamaño, color o posición."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onExitEditMode,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("finish_edit_layout_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Listo")
                    }
                }
            }
        }

        // Scrollable Square Tile Grid Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val density = LocalDensity.current
            val availableWidth = maxWidth
            val cellSize: Dp = ((availableWidth - spacing * (columns - 1)) / columns).coerceAtLeast(56.dp)
            val stepPx = with(density) { (cellSize + spacing).toPx() }

            val maxTileRow = uiState.activeHomeTiles.maxOfOrNull {
                it.entity.gridRow + it.entity.rowSpan
            } ?: 4
            val totalRows = (if (isEditMode) maxOf(maxTileRow + 2, 7) else maxOf(maxTileRow, 5))
            val totalCanvasHeight = cellSize * totalRows + spacing * (totalRows - 1) + 24.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalCanvasHeight)
            ) {
                // 1. Interactive Grid Slot Guides (visible in Edit Mode so user can tap ANY sector to move tile there!)
                if (isEditMode) {
                    for (r in 0 until totalRows) {
                        for (c in 0 until columns) {
                            val slotX = (cellSize + spacing) * c
                            val slotY = (cellSize + spacing) * r
                            Box(
                                modifier = Modifier
                                    .offset(x = slotX, y = slotY)
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(cornerRadius))
                                    .background(onCanvasInk.copy(alpha = 0.06f))
                                    .border(
                                        width = 1.dp,
                                        color = onCanvasInk.copy(alpha = if (selectedTile != null) 0.34f else 0.18f),
                                        shape = RoundedCornerShape(cornerRadius)
                                    )
                                    .clickable(enabled = selectedTile != null) {
                                        selectedTile?.let { tile ->
                                            onMoveTileToSlot(tile.entity.id, c, r)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedTile != null) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Mover aquí fila ${r + 1} columna ${c + 1}",
                                        tint = onCanvasInk.copy(alpha = 0.32f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Live Drop Target Preview Ghost when dragging
                val activeDragTile = draggingTileId?.let { id ->
                    uiState.activeHomeTiles.firstOrNull { it.entity.id == id }
                }
                if (activeDragTile != null) {
                    val colSpan = activeDragTile.entity.colSpan.coerceIn(1, columns)
                    val rowSpan = activeDragTile.entity.rowSpan
                    val targetCol = (activeDragTile.entity.gridCol + (dragOffsetX / stepPx).roundToInt())
                        .coerceIn(0, (columns - colSpan).coerceAtLeast(0))
                    val targetRow = (activeDragTile.entity.gridRow + (dragOffsetY / stepPx).roundToInt())
                        .coerceAtLeast(0)
                    val ghostW = cellSize * colSpan + spacing * (colSpan - 1)
                    val ghostH = cellSize * rowSpan + spacing * (rowSpan - 1)
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (cellSize + spacing) * targetCol,
                                y = (cellSize + spacing) * targetRow
                            )
                            .size(width = ghostW, height = ghostH)
                            .clip(RoundedCornerShape(cornerRadius))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            .border(
                                width = 3.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(cornerRadius)
                            )
                            .zIndex(2f)
                    )
                }

                // 3. Render Every Square Tile on the Grid
                uiState.activeHomeTiles.forEach { resolved ->
                    val entity = resolved.entity
                    val isDraggingThis = draggingTileId == entity.id
                    val isSelectedThis = isEditMode && selectedTileId == entity.id

                    val clampedColSpan = entity.colSpan.coerceIn(1, columns)
                    val clampedCol = entity.gridCol.coerceIn(0, (columns - clampedColSpan).coerceAtLeast(0))
                    val tileWidth = cellSize * clampedColSpan + spacing * (clampedColSpan - 1)
                    val tileHeight = cellSize * entity.rowSpan + spacing * (entity.rowSpan - 1)

                    val animatedX by animateDpAsState(
                        targetValue = (cellSize + spacing) * clampedCol,
                        animationSpec = spring(stiffness = 480f, dampingRatio = 0.85f),
                        label = "tileX_${entity.id}"
                    )
                    val animatedY by animateDpAsState(
                        targetValue = (cellSize + spacing) * entity.gridRow,
                        animationSpec = spring(stiffness = 480f, dampingRatio = 0.85f),
                        label = "tileY_${entity.id}"
                    )

                    val dragModifier = if (isEditMode) {
                        Modifier.pointerInput(entity.id, columns, stepPx, entity.gridCol, entity.gridRow, clampedColSpan) {
                            detectDragGestures(
                                onDragStart = {
                                    draggingTileId = entity.id
                                    onSelectTile(entity.id)
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    val targetCol = (entity.gridCol + (dragOffsetX / stepPx).roundToInt())
                                        .coerceIn(0, (columns - clampedColSpan).coerceAtLeast(0))
                                    val targetRow = (entity.gridRow + (dragOffsetY / stepPx).roundToInt())
                                        .coerceAtLeast(0)
                                    draggingTileId = null
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                    onMoveTileToSlot(entity.id, targetCol, targetRow)
                                },
                                onDragCancel = {
                                    draggingTileId = null
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                    dragOffsetY += dragAmount.y
                                }
                            )
                        }
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .offset(x = animatedX, y = animatedY)
                            .then(
                                if (isDraggingThis) {
                                    Modifier.offset {
                                        IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt())
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .size(width = tileWidth, height = tileHeight)
                            .zIndex(if (isDraggingThis) 10f else if (isSelectedThis) 5f else 1f)
                            .then(dragModifier)
                    ) {
                        SquareTileCard(
                            tile = resolved,
                            tileWidth = tileWidth,
                            tileHeight = tileHeight,
                            cornerRadius = cornerRadius,
                            tileStyleMode = settings.tileStyleMode,
                            globalIconScale = settings.globalIconScale,
                            onCanvasInk = onCanvasInk,
                            activeProfile = uiState.activeProfile,
                            autoScheduleEnabled = settings.autoScheduleEnabled,
                            batteryLevel = uiState.batteryLevel,
                            uninstallCount = uiState.uninstallRecommendations.size,
                            blockedToday = uiState.blockedSummary.blockedTodayCount,
                            totalInstalledApps = uiState.installedApps.size,
                            isEditMode = isEditMode,
                            isSelected = isSelectedThis,
                            isDragging = isDraggingThis,
                            onTap = {
                                if (isEditMode) {
                                    onSelectTile(if (isSelectedThis) null else entity.id)
                                } else {
                                    when (resolved.type) {
                                        TileType.APP -> resolved.app?.let { onLaunchApp(it.packageName) }
                                        TileType.CONTACT -> resolved.contact?.let(onOpenContact)
                                        TileType.FOLDER -> onOpenFolder(resolved)
                                        TileType.WIDGET_PROFILE -> onCycleProfile()
                                        TileType.WIDGET_CARE -> onOpenCare()
                                        TileType.WIDGET_ALL_APPS -> onOpenAllApps()
                                        TileType.WIDGET_CLOCK -> onCycleProfile()
                                    }
                                }
                            },
                            onLongPress = {
                                onEnterEditModeWithTile(entity.id)
                            }
                        )
                    }
                }
            }
        }

        // Floating Tile Quick-Inspector Bar when a tile is selected in Edit Mode
        AnimatedVisibility(visible = isEditMode && selectedTile != null) {
            selectedTile?.let { tile ->
                TileQuickInspectorBar(
                    tile = tile,
                    gridColumns = columns,
                    onNudge = { dc, dr -> onNudgeTile(tile.entity.id, dc, dr) },
                    onResize = { cs, rs -> onResizeTile(tile.entity.id, cs, rs) },
                    onMaximize = { onMaximizeTile(tile.entity.id) },
                    onToggleFrame = { onToggleTileFrame(tile.entity.id) },
                    onCustomize = { onCustomizeTile(tile) },
                    onDelete = {
                        onDeleteTile(tile.entity.id)
                        onSelectTile(null)
                    }
                )
            }
        }

        // Edit Mode Quick Actions Row (Add, Templates, Background & Style)
        AnimatedVisibility(visible = isEditMode && selectedTile == null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenAddItemSheet,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("edit_bar_add_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Añadir", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenTemplatesDialog,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("edit_bar_templates_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Dashboard, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Plantillas", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenCanvasStyleDialog,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("edit_bar_style_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Fondo", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SquareTileCard(
    tile: ResolvedHomeTile,
    tileWidth: Dp,
    tileHeight: Dp,
    cornerRadius: Dp,
    tileStyleMode: TileStyleMode,
    globalIconScale: Float,
    onCanvasInk: Color,
    activeProfile: LauncherProfileEntity?,
    autoScheduleEnabled: Boolean,
    batteryLevel: Int,
    uninstallCount: Int,
    blockedToday: Int,
    totalInstalledApps: Int,
    isEditMode: Boolean,
    isSelected: Boolean,
    isDragging: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val contrastMode = LocalContrastMode.current
    val isYellowMode = contrastMode == ContrastThemeMode.YELLOW_ON_BLACK
    val showFrame = tile.entity.showFrame
    val baseAccent = Color(tile.entity.tileColorHex ?: 0xFF0B57D0L)

    val tileBackground = when {
        !showFrame -> Color.Transparent
        isYellowMode -> Color(0xFF141414)
        tileStyleMode == TileStyleMode.CLEAN_BORDER -> baseAccent.copy(alpha = 0.22f)
        else -> baseAccent
    }

    val tileContentColor = when {
        !showFrame -> onCanvasInk
        isYellowMode -> Color(0xFFFFE600)
        tileStyleMode == TileStyleMode.CLEAN_BORDER -> onCanvasInk
        baseAccent.luminance() < 0.55f -> Color.White
        else -> Color(0xFF102033)
    }

    val tileBorder: BorderStroke? = when {
        isSelected -> BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        isYellowMode && showFrame -> BorderStroke(2.5.dp, Color(0xFFFFE600))
        isEditMode -> BorderStroke(1.5.dp, onCanvasInk.copy(alpha = 0.45f))
        showFrame && tileStyleMode == TileStyleMode.CLEAN_BORDER -> BorderStroke(2.dp, baseAccent)
        showFrame -> BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        else -> null
    }

    val effectiveScale = (tile.entity.iconScale * (globalIconScale / 1.15f)).coerceIn(0.75f, 1.55f)
    val minSide = min(tileWidth, tileHeight)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isDragging) Modifier.shadow(14.dp, shape) else Modifier)
            .clip(shape)
            .background(tileBackground)
            .then(if (tileBorder != null) Modifier.border(tileBorder, shape) else Modifier)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .testTag("square_tile_${tile.entity.id}")
    ) {
        when (tile.type) {
            TileType.APP -> {
                AppSquareTileContent(
                    tile = tile,
                    minSide = minSide,
                    isWide = tileWidth > tileHeight * 1.45f,
                    effectiveScale = effectiveScale,
                    contentColor = tileContentColor
                )
            }

            TileType.CONTACT -> {
                ContactSquareTileContent(
                    tile = tile,
                    minSide = minSide,
                    isWide = tileWidth > tileHeight * 1.45f,
                    effectiveScale = effectiveScale,
                    contentColor = tileContentColor
                )
            }

            TileType.FOLDER -> {
                FolderSquareTileContent(
                    tile = tile,
                    minSide = minSide,
                    isWide = tileWidth > tileHeight * 1.45f,
                    contentColor = tileContentColor
                )
            }

            TileType.WIDGET_CLOCK -> {
                ClockSquareWidgetContent(
                    tileHeight = tileHeight,
                    isCompact = tileWidth < 160.dp,
                    batteryLevel = batteryLevel,
                    contentColor = tileContentColor
                )
            }

            TileType.WIDGET_PROFILE -> {
                ProfileSquareWidgetContent(
                    activeProfile = activeProfile,
                    autoScheduleEnabled = autoScheduleEnabled,
                    isCompact = tileHeight < 105.dp,
                    contentColor = tileContentColor
                )
            }

            TileType.WIDGET_CARE -> {
                CareSquareWidgetContent(
                    uninstallCount = uninstallCount,
                    blockedToday = blockedToday,
                    isCompact = tileHeight < 105.dp,
                    contentColor = tileContentColor
                )
            }

            TileType.WIDGET_ALL_APPS -> {
                AllAppsSquareWidgetContent(
                    totalInstalledApps = totalInstalledApps,
                    minSide = minSide,
                    contentColor = tileContentColor
                )
            }
        }

        // Subtle Edit Mode Corner Resize Indicator
        if (isEditMode) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xCC000000),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar ${tile.displayTitle}",
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSquareTileContent(
    tile: ResolvedHomeTile,
    minSide: Dp,
    isWide: Boolean,
    effectiveScale: Float,
    contentColor: Color
) {
    val labelReserve = if (tile.entity.showLabel && !isWide) 28.dp else 8.dp
    val iconSize = ((minSide - labelReserve - 16.dp) * 0.72f * effectiveScale)
        .coerceIn(36.dp, (minSide - labelReserve).coerceAtLeast(42.dp))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                AppIconImage(
                    drawable = tile.app?.icon,
                    contentDescription = tile.displayTitle,
                    size = iconSize
                )
                if (tile.entity.showLabel) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = tile.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppIconImage(
                    drawable = tile.app?.icon,
                    contentDescription = tile.displayTitle,
                    size = iconSize
                )
                if (tile.entity.showLabel) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tile.displayTitle,
                        style = if (minSide >= 140.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (tile.isNotificationsBlocked) {
            Icon(
                imageVector = Icons.Filled.NotificationsOff,
                contentDescription = "Notificaciones silenciadas",
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun ContactSquareTileContent(
    tile: ResolvedHomeTile,
    minSide: Dp,
    isWide: Boolean,
    effectiveScale: Float,
    contentColor: Color
) {
    val contact = tile.contact ?: return
    val avatarSize = ((minSide - 24.dp) * 0.65f * effectiveScale).coerceIn(38.dp, 84.dp)

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatarCircle(
                name = contact.name,
                photoUri = contact.photoUri,
                accentColorHex = contact.avatarColorHex,
                size = avatarSize
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (tile.entity.showLabel) {
                    Text(
                        text = tile.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = contact.relationship.ifBlank { "Llamar" },
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = "Llamar a ${contact.name}",
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ContactAvatarCircle(
                name = contact.name,
                photoUri = contact.photoUri,
                accentColorHex = contact.avatarColorHex,
                size = avatarSize
            )
            if (tile.entity.showLabel) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tile.displayTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FolderSquareTileContent(
    tile: ResolvedHomeTile,
    minSide: Dp,
    isWide: Boolean,
    contentColor: Color
) {
    val previewApps = tile.folderApps.take(4)
    val miniIconSize = ((minSide - 46.dp) / 2.2f).coerceIn(20.dp, 46.dp)

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tile.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tile.folderApps.size} apps en esta carpeta",
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                previewApps.take(3).forEach { app ->
                    AppIconImage(drawable = app.icon, contentDescription = app.label, size = 34.dp)
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (previewApps.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = tile.displayTitle,
                        tint = contentColor,
                        modifier = Modifier.size(44.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        previewApps.getOrNull(0)?.let {
                            AppIconImage(drawable = it.icon, contentDescription = it.label, size = miniIconSize)
                        }
                        previewApps.getOrNull(1)?.let {
                            AppIconImage(drawable = it.icon, contentDescription = it.label, size = miniIconSize)
                        }
                    }
                    if (previewApps.size > 2) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            previewApps.getOrNull(2)?.let {
                                AppIconImage(drawable = it.icon, contentDescription = it.label, size = miniIconSize)
                            }
                            previewApps.getOrNull(3)?.let {
                                AppIconImage(drawable = it.icon, contentDescription = it.label, size = miniIconSize)
                            }
                        }
                    }
                }
            }
            if (tile.entity.showLabel) {
                Text(
                    text = tile.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ClockSquareWidgetContent(
    tileHeight: Dp,
    isCompact: Boolean,
    batteryLevel: Int,
    contentColor: Color
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val spanish = remember { Locale.forLanguageTag("es-ES") }
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", spanish).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, d MMM", spanish).format(Date(nowMillis))
            .replaceFirstChar { it.uppercase() }
    }

    val clockFontSize = when {
        tileHeight >= 150.dp && !isCompact -> 46.sp
        tileHeight >= 120.dp -> 36.sp
        else -> 28.sp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.BatteryStd,
                    contentDescription = "Batería",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$batteryLevel%",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
            }
        }
        Text(
            text = timeText,
            fontSize = clockFontSize,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileSquareWidgetContent(
    activeProfile: LauncherProfileEntity?,
    autoScheduleEnabled: Boolean,
    isCompact: Boolean,
    contentColor: Color
) {
    val isRest = activeProfile?.profileType == ProfileType.REST.name
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when (activeProfile?.profileType) {
                ProfileType.WORK.name -> Icons.Filled.Work
                ProfileType.REST.name -> Icons.Filled.Weekend
                else -> Icons.Filled.Star
            },
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(if (isCompact) 26.dp else 34.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activeProfile?.name ?: "Trabajo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (autoScheduleEnabled) "Auto · Toca para cambiar" else "Toca para cambiar",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CareSquareWidgetContent(
    uninstallCount: Int,
    blockedToday: Int,
    isCompact: Boolean,
    contentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (uninstallCount > 0) Icons.Filled.Speed else Icons.Filled.Security,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(if (isCompact) 26.dp else 34.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (uninstallCount > 0) "$uninstallCount apps sin uso" else "Teléfono liviano",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$blockedToday avisos silenciados",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AllAppsSquareWidgetContent(
    totalInstalledApps: Int,
    minSide: Dp,
    contentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Apps,
            contentDescription = "Todas las aplicaciones",
            tint = contentColor,
            modifier = Modifier.size((minSide * 0.4f).coerceIn(30.dp, 54.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Todas ($totalInstalledApps)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun TileQuickInspectorBar(
    tile: ResolvedHomeTile,
    gridColumns: Int,
    onNudge: (Int, Int) -> Unit,
    onResize: (Int, Int) -> Unit,
    onMaximize: () -> Unit,
    onToggleFrame: () -> Unit,
    onCustomize: () -> Unit,
    onDelete: () -> Unit
) {
    val entity = tile.entity
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tile_quick_inspector")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${tile.displayTitle} (${entity.colSpan}x${entity.rowSpan})",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // Directional move controls for precision without struggling with drag
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNudge(-1, 0) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mover a la izquierda")
                    }
                    IconButton(onClick = { onNudge(0, -1) }) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Mover arriba")
                    }
                    IconButton(onClick = { onNudge(0, 1) }) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Mover abajo")
                    }
                    IconButton(onClick = { onNudge(1, 0) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mover a la derecha")
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilledTonalButton(
                        onClick = onMaximize,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inspector_maximize_button")
                    ) {
                        Icon(Icons.Filled.OpenInFull, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Maximizar")
                    }
                }
                item {
                    val sizes = listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2)
                        .filter { it.first <= gridColumns }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sizes.forEach { (cs, rs) ->
                            val active = entity.colSpan == cs && entity.rowSpan == rs
                            Surface(
                                onClick = { onResize(cs, rs) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cs}x$rs",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = onToggleFrame,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inspector_toggle_frame_button")
                    ) {
                        Icon(
                            imageVector = if (entity.showFrame) Icons.Filled.CropFree else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (entity.showFrame) "Sin recuadro" else "Con recuadro")
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = onCustomize,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inspector_customize_button")
                    ) {
                        Icon(Icons.Filled.AspectRatio, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Estilo")
                    }
                }
                item {
                    FilledTonalIconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("inspector_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Quitar recuadro",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
