package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppCategory
import com.example.data.repository.InstalledAppInfo
import com.example.ui.components.AccessibleBorderStroke
import com.example.ui.components.AppIconImage
import com.example.ui.components.FriendlyEmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun AllAppsScreen(
    uiState: LauncherUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelect: (AppCategory) -> Unit,
    onToggleLessFrequentOnly: (Boolean) -> Unit,
    onLaunchApp: (String) -> Unit,
    onTogglePinActiveProfile: (String) -> Unit,
    onTogglePinSpecificProfile: (String, String) -> Unit,
    onToggleNotificationBlock: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedAppForOptions by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSearchQueryChange(spoken)
            }
        }
    }

    val activePinnedSet = remember(uiState.activeHomeTiles) {
        uiState.activeHomeTiles.mapNotNull { it.app?.packageName }.toSet()
    }
    val allPinnedSet = remember(uiState.allHomeTiles, uiState.folderAppsMap) {
        buildSet {
            uiState.allHomeTiles.forEach { it.packageName?.let(::add) }
            uiState.folderAppsMap.values.flatten().forEach { add(it.packageName) }
        }
    }

    val filteredApps = remember(
        uiState.installedApps,
        uiState.searchQuery,
        uiState.selectedCategory,
        uiState.onlyLessFrequentFilter,
        allPinnedSet,
        uiState.usageRecords
    ) {
        uiState.installedApps.filter { app ->
            val matchesQuery = uiState.searchQuery.isBlank() ||
                app.label.contains(uiState.searchQuery, ignoreCase = true) ||
                app.category.label.contains(uiState.searchQuery, ignoreCase = true)

            val matchesCategory = uiState.selectedCategory == AppCategory.ALL ||
                app.category == uiState.selectedCategory

            val isLessFrequent = app.packageName !in allPinnedSet
            val matchesFrequency = !uiState.onlyLessFrequentFilter || isLessFrequent

            matchesQuery && matchesCategory && matchesFrequency
        }.sortedWith(
            compareByDescending<InstalledAppInfo> {
                if (uiState.onlyLessFrequentFilter) 0
                else uiState.usageRecords[it.packageName]?.launchCount ?: 0
            }.thenBy { it.label.lowercase() }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("all_apps_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "all_apps_header") {
            SectionHeaderRow(
                title = "Otras apps y categorías",
                icon = Icons.Filled.Apps
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Encuentra apps que usas con menos frecuencia, organízalas por categoría o fíjalas en tu perfil activo.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Buscar app por nombre…") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(26.dp))
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                            }
                        }
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Di el nombre de la aplicación")
                                }
                                runCatching { voiceSearchLauncher.launch(intent) }
                            },
                            modifier = Modifier.testTag("voice_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Buscar con la voz",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("all_apps_search_input")
            )
        }

        item(key = "frequency_and_categories") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !uiState.onlyLessFrequentFilter,
                        onClick = { onToggleLessFrequentOnly(false) },
                        label = { Text("Todas (${uiState.installedApps.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = uiState.onlyLessFrequentFilter,
                        onClick = { onToggleLessFrequentOnly(true) },
                        label = { Text("Menos frecuentes") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("less_frequent_filter_chip")
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppCategory.entries, key = { it.name }) { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { onCategorySelect(category) },
                            label = { Text(category.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (filteredApps.isEmpty()) {
            item(key = "empty_search") {
                FriendlyEmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = "No encontramos coincidencias",
                    description = "Prueba con otro nombre o selecciona la categoría \"Todas\".",
                    actionButton = {
                        OutlinedButton(
                            onClick = {
                                onSearchQueryChange("")
                                onCategorySelect(AppCategory.ALL)
                                onToggleLessFrequentOnly(false)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Mostrar todas las apps")
                        }
                    }
                )
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val isPinned = app.packageName in activePinnedSet
                val isBlocked = app.packageName in uiState.activeBlockedPackages
                val launches = uiState.usageRecords[app.packageName]?.launchCount ?: 0

                Surface(
                    onClick = { onLaunchApp(app.packageName) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = AccessibleBorderStroke(
                        focused = isPinned,
                        accentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_app_row_${app.packageName}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            drawable = app.icon,
                            contentDescription = app.label,
                            size = 58.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(app.category.label)
                                    if (launches > 0) {
                                        append(" · Abierta $launches ")
                                        append(if (launches == 1) "vez" else "veces")
                                    } else if (app.sizeMb >= 1.0) {
                                        append(" · %.0f MB".format(app.sizeMb))
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onTogglePinActiveProfile(app.packageName) },
                            modifier = Modifier.testTag("pin_app_${app.packageName}")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "Quitar de favoritos" else "Fijar en pantalla principal",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = { onToggleNotificationBlock(app.packageName, !isBlocked) },
                            modifier = Modifier.testTag("mute_app_${app.packageName}")
                        ) {
                            Icon(
                                imageVector = if (isBlocked) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive,
                                contentDescription = if (isBlocked) "Permitir notificaciones" else "Silenciar notificaciones",
                                tint = if (isBlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(onClick = { selectedAppForOptions = app }) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Más opciones de ${app.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    selectedAppForOptions?.let { app ->
        val isBlocked = app.packageName in uiState.activeBlockedPackages
        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(drawable = app.icon, contentDescription = app.label, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(app.label, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${app.category.label} · %.1f MB".format(app.sizeMb),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Asignar a tus perfiles:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    uiState.profiles.forEach { profile ->
                        val pinnedHere = uiState.allHomeTiles.any {
                            it.profileId == profile.id && it.packageName == app.packageName
                        }
                        OutlinedButton(
                            onClick = { onTogglePinSpecificProfile(profile.id, app.packageName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (pinnedHere) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (pinnedHere) "Quitar de ${profile.name}"
                                else "Añadir a ${profile.name}"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onToggleNotificationBlock(app.packageName, !isBlocked)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isBlocked) "Volver a permitir avisos"
                            else "Bloquear notificaciones"
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            selectedAppForOptions = null
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${app.packageName}")
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Detalles del sistema")
                    }

                    if (app.isUserApp) {
                        Button(
                            onClick = {
                                selectedAppForOptions = null
                                val uninstallIntent = Intent(
                                    Intent.ACTION_DELETE,
                                    Uri.parse("package:${app.packageName}")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                runCatching { context.startActivity(uninstallIntent) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Desinstalar app")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedAppForOptions = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}
