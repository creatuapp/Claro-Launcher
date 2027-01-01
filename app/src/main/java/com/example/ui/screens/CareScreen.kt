package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AccessibleBorderStroke
import com.example.ui.components.AppIconImage
import com.example.ui.components.FriendlyEmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun CareScreen(
    uiState: LauncherUiState,
    onToggleNotificationBlock: (String, Boolean) -> Unit,
    onMuteAllNonFavorites: () -> Unit,
    onDismissUninstall: (String) -> Unit,
    onRestoreSuggestions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Notificaciones, 1 = Acelerar

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        SectionHeaderRow(
            title = "Cuidado del teléfono",
            icon = Icons.Filled.Security
        )
        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
        ) {
            SegmentedButton(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                modifier = Modifier.testTag("care_tab_notifications")
            ) {
                Text("Notificaciones", style = MaterialTheme.typography.titleSmall)
            }
            SegmentedButton(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Filled.Speed, contentDescription = null) },
                modifier = Modifier.testTag("care_tab_cleanup")
            ) {
                Text(
                    "Acelerar (${uiState.uninstallRecommendations.size})",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedSection == 0) {
            NotificationBlockerSection(
                uiState = uiState,
                onToggleNotificationBlock = onToggleNotificationBlock,
                onMuteAllNonFavorites = onMuteAllNonFavorites
            )
        } else {
            SpeedAndUninstallSection(
                uiState = uiState,
                onDismissUninstall = onDismissUninstall,
                onRestoreSuggestions = onRestoreSuggestions
            )
        }
    }
}

@Composable
private fun NotificationBlockerSection(
    uiState: LauncherUiState,
    onToggleNotificationBlock: (String, Boolean) -> Unit,
    onMuteAllNonFavorites: () -> Unit
) {
    val context = LocalContext.current
    val activePinnedSet = remember(uiState.activeHomeTiles) {
        buildSet {
            uiState.activeHomeTiles.forEach { tile ->
                tile.app?.packageName?.let(::add)
                tile.folderApps.forEach { add(it.packageName) }
            }
        }
    }

    val sortedApps = remember(uiState.installedApps, uiState.activeBlockedPackages, activePinnedSet) {
        uiState.installedApps.sortedWith(
            compareByDescending<com.example.data.repository.InstalledAppInfo> {
                it.packageName in uiState.activeBlockedPackages
            }.thenBy {
                it.packageName in activePinnedSet
            }.thenBy { it.label.lowercase() }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "notif_status_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (uiState.isNotificationAccessEnabled) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                border = AccessibleBorderStroke(
                    focused = true,
                    accentColor = if (uiState.isNotificationAccessEnabled) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.isNotificationAccessEnabled) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (uiState.isNotificationAccessEnabled) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (uiState.isNotificationAccessEnabled) {
                                "Silenciador activo · ${uiState.blockedSummary.blockedTodayCount} bloqueadas hoy"
                            } else {
                                "Falta activar el permiso de bloqueo"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = if (uiState.isNotificationAccessEnabled) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.isNotificationAccessEnabled) {
                            "Actualmente hay ${uiState.activeBlockedPackages.size} apps silenciadas en el perfil ${uiState.activeProfile?.name ?: ""}."
                        } else {
                            "Para silenciar notificaciones molestas de apps que no usas, activa \"Silenciador ClaroHogar\" en los ajustes del sistema."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (uiState.isNotificationAccessEnabled) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (!uiState.isNotificationAccessEnabled) {
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("enable_notification_listener_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Activar bloqueo en Ajustes", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onMuteAllNonFavorites,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("mute_all_non_favorites_button")
                        ) {
                            Icon(Icons.Filled.NotificationsOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Silenciar todas las apps no favoritas", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        if (!uiState.isNotificationAccessEnabled) {
            item(key = "quick_mute_action") {
                OutlinedButton(
                    onClick = onMuteAllNonFavorites,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Filled.NotificationsOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Preseleccionar apps no favoritas para bloquear")
                }
            }
        }

        item(key = "notif_list_label") {
            Text(
                text = "Elige qué apps deseas silenciar:",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(sortedApps, key = { it.packageName }) { app ->
            val isBlocked = app.packageName in uiState.activeBlockedPackages
            val blockedCount = uiState.blockedSummary.perPackageCounts[app.packageName] ?: 0
            val isFavorite = app.packageName in activePinnedSet

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = AccessibleBorderStroke(
                    focused = isBlocked,
                    accentColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconImage(drawable = app.icon, contentDescription = app.label, size = 50.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isBlocked && blockedCount > 0 -> "Silenciada · $blockedCount avisos bloqueados"
                                isBlocked -> "Notificaciones bloqueadas"
                                isFavorite -> "App favorita · Avisos permitidos"
                                else -> "Avisos permitidos"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isBlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isBlocked,
                        onCheckedChange = { block -> onToggleNotificationBlock(app.packageName, block) },
                        modifier = Modifier.testTag("block_switch_${app.packageName}")
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedAndUninstallSection(
    uiState: LauncherUiState,
    onDismissUninstall: (String) -> Unit,
    onRestoreSuggestions: () -> Unit
) {
    val context = LocalContext.current
    val totalReclaimableMb = remember(uiState.uninstallRecommendations) {
        uiState.uninstallRecommendations.sumOf { it.app.sizeMb }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "speed_summary_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = AccessibleBorderStroke(
                    focused = true,
                    accentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (uiState.uninstallRecommendations.isEmpty()) {
                                "Tu teléfono está limpio y liviano"
                            } else {
                                "${uiState.uninstallRecommendations.size} apps sugeridas · %.0f MB".format(totalReclaimableMb)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.hasUsageStatsPermission) {
                            "Análisis completo activado: revisamos apps instaladas sin uso en las últimas 3 semanas para liberar memoria."
                        } else {
                            "Mostramos apps descargadas que no están en tus perfiles. Puedes activar el Acceso de Uso para detectar automáticamente apps sin abrir en semanas."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (!uiState.hasUsageStatsPermission) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("grant_usage_access_button")
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Activar análisis de uso en Ajustes")
                        }
                    }
                }
            }
        }

        if (uiState.uninstallRecommendations.isEmpty()) {
            item(key = "no_recommendations") {
                FriendlyEmptyStateCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "¡Excelente estado!",
                    description = "No encontramos aplicaciones descargadas innecesarias para desinstalar en este momento.",
                    actionButton = {
                        OutlinedButton(
                            onClick = onRestoreSuggestions,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Revisar sugerencias ignoradas")
                        }
                    }
                )
            }
        } else {
            items(uiState.uninstallRecommendations, key = { it.app.packageName }) { rec ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = AccessibleBorderStroke(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uninstall_card_${rec.app.packageName}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconImage(
                                drawable = rec.app.icon,
                                contentDescription = rec.app.label,
                                size = 56.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.app.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = rec.reasonTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = rec.reasonDetail,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDismissUninstall(rec.app.packageName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                            ) {
                                Text("Mantener")
                            }
                            Button(
                                onClick = {
                                    val uninstallIntent = Intent(
                                        Intent.ACTION_DELETE,
                                        Uri.parse("package:${rec.app.packageName}")
                                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                    runCatching { context.startActivity(uninstallIntent) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 52.dp)
                                    .testTag("uninstall_button_${rec.app.packageName}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Desinstalar")
                            }
                        }
                    }
                }
            }
        }
    }
}
