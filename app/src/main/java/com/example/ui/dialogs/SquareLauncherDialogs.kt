package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FrequentContactEntity
import com.example.data.local.TileType
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.SquareCanvasBackground
import com.example.data.preferences.TileStyleMode
import com.example.data.repository.InstalledAppInfo
import com.example.data.repository.LayoutTemplatePreset
import com.example.ui.components.AppIconImage
import com.example.ui.components.ContactAvatarCircle
import com.example.ui.theme.CuratedAccentPalette
import com.example.ui.viewmodel.ResolvedHomeTile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquareTileCustomizerDialog(
    tile: ResolvedHomeTile,
    gridColumns: Int,
    onDismiss: () -> Unit,
    onSave: (
        customLabel: String?,
        tileColorHex: Long?,
        showFrame: Boolean,
        showLabel: Boolean,
        iconScale: Float,
        colSpan: Int,
        rowSpan: Int
    ) -> Unit,
    onEditFolderContents: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val entity = tile.entity
    var customLabel by remember { mutableStateOf(entity.customLabel ?: tile.displayTitle) }
    var selectedColor by remember { mutableLongStateOf(entity.tileColorHex ?: CuratedAccentPalette.first().second) }
    var showFrame by remember { mutableStateOf(entity.showFrame) }
    var showLabel by remember { mutableStateOf(entity.showLabel) }
    var iconScale by remember { mutableFloatStateOf(entity.iconScale) }
    var colSpan by remember { mutableIntStateOf(entity.colSpan.coerceIn(1, gridColumns)) }
    var rowSpan by remember { mutableIntStateOf(entity.rowSpan.coerceIn(1, 3)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Personalizar recuadro",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Tamaño del recuadro (Ancho × Alto):",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(
                        "1×1" to (1 to 1),
                        "2×1" to (2 to 1),
                        "1×2" to (1 to 2),
                        "2×2" to (2 to 2),
                        "${gridColumns}×1" to (gridColumns to 1),
                        "Máximo (${gridColumns}×2)" to (gridColumns to 2)
                    ).distinctBy { it.second }.filter { it.second.first <= gridColumns }

                    options.forEach { (label, pair) ->
                        FilterChip(
                            selected = colSpan == pair.first && rowSpan == pair.second,
                            onClick = {
                                colSpan = pair.first
                                rowSpan = pair.second
                            },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Tamaño del icono dentro del recuadro: ${(iconScale * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = iconScale,
                        onValueChange = { iconScale = it },
                        valueRange = 0.75f..1.45f
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mostrar recuadro de fondo", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = showFrame, onCheckedChange = { showFrame = it })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mostrar nombre visible", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = showLabel, onCheckedChange = { showLabel = it })
                }

                Text("Color del recuadro:", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CuratedAccentPalette.forEach { (_, hex) ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.5.dp else 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }

                if (tile.type == TileType.FOLDER && onEditFolderContents != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onEditFolderContents()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Apps, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Elegir apps de esta carpeta")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Quitar de la pantalla")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = customLabel.trim()
                    val finalLabel = if (tile.type == TileType.APP && trimmed == tile.app?.label) {
                        null
                    } else {
                        trimmed.ifEmpty { null }
                    }
                    onSave(finalLabel, selectedColor, showFrame, showLabel, iconScale, colSpan, rowSpan)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun FolderOverlayDialog(
    folderTile: ResolvedHomeTile,
    onDismiss: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onEditApps: () -> Unit,
    onCustomizeFolder: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = folderTile.displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (folderTile.folderApps.isEmpty()) {
                    Text(
                        text = "Esta carpeta todavía está vacía. Toca \"Elegir apps\" para agrupar aquí tus aplicaciones.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(folderTile.folderApps, key = { it.packageName }) { app ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onLaunchApp(app.packageName)
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppIconImage(drawable = app.icon, contentDescription = app.label, size = 58.dp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onEditApps()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Elegir apps")
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onCustomizeFolder()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Editar")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cerrar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateFolderDialog(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: Long, packages: List<String>) -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(CuratedAccentPalette[4].second) }
    var query by remember { mutableStateOf("") }
    val selectedPackages = remember { mutableStateListOf<String>() }

    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter { it.label.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nueva carpeta de apps", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Nombre (ej. Salud, Banco, Ocio)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuratedAccentPalette.forEach { (_, hex) ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filtrar apps para la carpeta…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Surface(
                            onClick = {
                                if (checked) selectedPackages.remove(app.packageName)
                                else selectedPackages.add(app.packageName)
                            },
                            shape = MaterialTheme.shapes.small,
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconImage(drawable = app.icon, contentDescription = app.label, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(app.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (checked) selectedPackages.remove(app.packageName)
                                        else selectedPackages.add(app.packageName)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(folderName.ifBlank { "Carpeta" }, selectedColor, selectedPackages.toList())
                    onDismiss()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_create_folder_button")
            ) {
                Text("Crear carpeta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun AddToHomeDialog(
    contacts: List<FrequentContactEntity>,
    onDismiss: () -> Unit,
    onAddApps: () -> Unit,
    onAddFolder: () -> Unit,
    onAddNewContact: () -> Unit,
    onPinExistingContact: (FrequentContactEntity) -> Unit,
    onAddWidget: (TileType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Añadir a tu pantalla", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onAddApps()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("add_item_apps_button")
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Añadir o quitar aplicaciones", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onAddFolder()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("add_item_folder_button")
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Nueva carpeta de apps", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onAddNewContact()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("add_item_contact_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Botón de contacto directo", style = MaterialTheme.typography.titleMedium)
                }

                if (contacts.isNotEmpty()) {
                    Text(
                        text = "O fijar un contacto guardado:",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    contacts.take(4).forEach { contact ->
                        OutlinedButton(
                            onClick = {
                                onPinExistingContact(contact)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            ContactAvatarCircle(
                                name = contact.name,
                                photoUri = contact.photoUri,
                                accentColorHex = contact.avatarColorHex,
                                size = 30.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(contact.name, modifier = Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "Widgets de la grilla Square:",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp)
                )

                val widgets = listOf(
                    Triple(TileType.WIDGET_CLOCK, "Widget Reloj, Fecha y Batería", Icons.Filled.Schedule),
                    Triple(TileType.WIDGET_PROFILE, "Widget Cambio de Perfil", Icons.Filled.Widgets),
                    Triple(TileType.WIDGET_CARE, "Widget Silenciador y Velocidad", Icons.Filled.Security),
                    Triple(TileType.WIDGET_ALL_APPS, "Acceso a Todas las Apps", Icons.Filled.Apps)
                )
                widgets.forEach { (type, title, icon) ->
                    OutlinedButton(
                        onClick = {
                            onAddWidget(type)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Icon(icon, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(title, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun LayoutTemplatesDialog(
    onDismiss: () -> Unit,
    onApplyTemplate: (LayoutTemplatePreset) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Dashboard, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Plantillas de distribución", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Elige una plantilla base para el perfil activo. Luego puedes mover, agrandar o quitar cualquier recuadro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LayoutTemplatePreset.entries.forEach { preset ->
                    Surface(
                        onClick = {
                            onApplyTemplate(preset)
                            onDismiss()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("template_${preset.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(preset.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cerrar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanvasStyleDialog(
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onSelectBackground: (Long) -> Unit,
    onSelectColumns: (Int) -> Unit,
    onSelectCornerRadius: (Int) -> Unit,
    onSelectGlobalShowFrame: (Boolean) -> Unit,
    onSelectGlobalIconScale: (Float) -> Unit,
    onSelectTileStyle: (TileStyleMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Palette, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Fondo y estilo de grilla", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Color de fondo de pantalla:", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SquareCanvasBackground.entries.forEach { bg ->
                        val selected = settings.canvasBackgroundHex == bg.colorHex
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(bg.colorHex))
                                .border(
                                    width = if (selected) 3.5.dp else 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectBackground(bg.colorHex) }
                                .testTag("canvas_bg_${bg.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = bg.label,
                                    tint = if (bg.isDark) Color.White else Color.Black
                                )
                            }
                        }
                    }
                }

                Text("Columnas de la grilla:", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2 to "2 (Gigante)", 3 to "3 (Amplia)", 4 to "4 (Square)").forEach { (cols, label) ->
                        FilterChip(
                            selected = settings.gridColumns == cols,
                            onClick = { onSelectColumns(cols) },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Estilo de recuadros:", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TileStyleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.tileStyleMode == mode,
                            onClick = { onSelectTileStyle(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Recuadro en apps", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = settings.globalShowFrame,
                        onCheckedChange = onSelectGlobalShowFrame
                    )
                }

                Text("Esquinas de los recuadros:", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2 to "Cuadrado", 12 to "Suave", 22 to "Redondo").forEach { (radius, label) ->
                        FilterChip(
                            selected = settings.tileCornerRadiusDp == radius,
                            onClick = { onSelectCornerRadius(radius) },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.OpenInFull, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tamaño global de iconos: ${(settings.globalIconScale * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Slider(
                        value = settings.globalIconScale,
                        onValueChange = onSelectGlobalIconScale,
                        valueRange = 0.8f..1.45f
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Listo")
            }
        }
    )
}
