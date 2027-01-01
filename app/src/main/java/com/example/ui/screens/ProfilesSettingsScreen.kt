package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.LauncherProfileEntity
import com.example.data.local.ProfileType
import com.example.data.preferences.ContrastThemeMode
import com.example.data.preferences.IconSizePreset
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.TileStyleMode
import com.example.ui.components.AccessibleBorderStroke
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CuratedAccentPalette
import com.example.ui.viewmodel.LauncherUiState
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesSettingsScreen(
    uiState: LauncherUiState,
    onActivateProfile: (String) -> Unit,
    onEditProfileApps: (LauncherProfileEntity) -> Unit,
    onToggleProfileAutoMute: (LauncherProfileEntity) -> Unit,
    onCreateProfile: (name: String, subtitle: String, accentHex: Long, autoMute: Boolean) -> Unit,
    onDeleteCustomProfile: (String) -> Unit,
    onToggleAutoSchedule: (Boolean) -> Unit,
    onUpdateWorkSchedule: (startHour: Int, startMinute: Int, endHour: Int, endMinute: Int, daysMask: Int) -> Unit,
    onSelectIconSize: (IconSizePreset) -> Unit,
    onSelectContrastTheme: (ContrastThemeMode) -> Unit,
    onSelectTileStyle: (TileStyleMode) -> Unit,
    onToggleShowClock: (Boolean) -> Unit,
    onOpenTemplates: () -> Unit = {},
    onOpenCanvasStyle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showNewProfileDialog by remember { mutableStateOf(false) }

    val settings = uiState.settings
    val activeProfileId = uiState.activeProfile?.id ?: settings.activeProfileId

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profiles_settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Profiles Section
        item(key = "profiles_section_header") {
            SectionHeaderRow(
                title = "Perfiles de horario",
                icon = Icons.Filled.Schedule,
                action = {
                    FilledTonalButton(
                        onClick = { showNewProfileDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_profile_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo")
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Guarda distintas apps y reglas de silencio para tu horario de trabajo y para tus momentos de descanso o fin de semana.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(uiState.profiles, key = { it.id }) { profile ->
            val isActive = profile.id == activeProfileId
            val appCount = uiState.allHomeTiles.count { it.profileId == profile.id }
            val isCustom = profile.id != LauncherSettings.PROFILE_WORK_ID &&
                profile.id != LauncherSettings.PROFILE_REST_ID

            ProfileCard(
                profile = profile,
                pinnedCount = appCount,
                isActive = isActive,
                isCustom = isCustom,
                onActivate = { onActivateProfile(profile.id) },
                onEditApps = { onEditProfileApps(profile) },
                onToggleAutoMute = { onToggleProfileAutoMute(profile) },
                onDelete = { onDeleteCustomProfile(profile.id) }
            )
        }

        // 2. Automatic Work / Rest Schedule
        item(key = "auto_schedule_card") {
            WorkRestScheduleCard(
                settings = settings,
                onToggleAutoSchedule = onToggleAutoSchedule,
                onUpdateWorkSchedule = onUpdateWorkSchedule
            )
        }

        // 2.5 Quick Square Grid Design Shortcuts
        item(key = "square_design_shortcuts") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = AccessibleBorderStroke(focused = true, accentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Plantilla y Grilla Square",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Cambia el color de fondo, columnas (2 a 4), recuadros con o sin borde y elige una plantilla prediseñada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenTemplates,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                        ) {
                            Text("Plantillas")
                        }
                        OutlinedButton(
                            onClick = onOpenCanvasStyle,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                        ) {
                            Text("Fondo y grilla")
                        }
                    }
                }
            }
        }

        // 3. Visual Accessibility Customization
        item(key = "visual_accessibility_header") {
            SectionHeaderRow(
                title = "Tamaño y visibilidad",
                icon = Icons.Filled.Visibility
            )
        }

        item(key = "icon_size_selector") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = AccessibleBorderStroke(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tamaño de iconos y texto",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconSizePreset.entries.forEach { preset ->
                        val selected = settings.iconSizePreset == preset
                        Surface(
                            onClick = { onSelectIconSize(preset) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = AccessibleBorderStroke(
                                focused = selected,
                                accentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("icon_size_${preset.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Seleccionado",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "contrast_theme_selector") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = AccessibleBorderStroke(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Contraste de colores",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    ContrastThemeMode.entries.forEach { mode ->
                        val selected = settings.contrastThemeMode == mode
                        val swatchBg = when (mode) {
                            ContrastThemeMode.WARM_DAYLIGHT -> Color(0xFFFAF7F2)
                            ContrastThemeMode.HIGH_CONTRAST_DARK -> Color(0xFF0B0F17)
                            ContrastThemeMode.YELLOW_ON_BLACK -> Color(0xFF000000)
                        }
                        val swatchFg = when (mode) {
                            ContrastThemeMode.WARM_DAYLIGHT -> Color(0xFF0B57D0)
                            ContrastThemeMode.HIGH_CONTRAST_DARK -> Color(0xFF66B2FF)
                            ContrastThemeMode.YELLOW_ON_BLACK -> Color(0xFFFFE600)
                        }

                        Surface(
                            onClick = { onSelectContrastTheme(mode) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = AccessibleBorderStroke(
                                focused = selected,
                                accentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contrast_mode_${mode.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatchBg)
                                        .border(2.5.dp, swatchFg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Aa",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = swatchFg
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Seleccionado",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Estilo de los botones de apps:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TileStyleMode.entries.forEach { style ->
                            FilterChip(
                                selected = settings.tileStyleMode == style,
                                onClick = { onSelectTileStyle(style) },
                                label = { Text(style.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mostrar reloj y fecha grandes en Inicio",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.showClockHeader,
                            onCheckedChange = onToggleShowClock
                        )
                    }
                }
            }
        }

        // 4. Default Home Launcher & System Accessibility
        item(key = "launcher_setup_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = AccessibleBorderStroke(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Usar como pantalla principal",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = "Puedes elegir ClaroHogar como tu aplicación de inicio predeterminada para que siempre aparezca al presionar el botón Inicio del teléfono.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("set_default_launcher_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Elegir ClaroHogar como inicio", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("open_accessibility_settings_button")
                    ) {
                        Icon(Icons.Filled.AccessibilityNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Accesibilidad del teléfono")
                    }
                }
            }
        }
    }

    if (showNewProfileDialog) {
        CreateProfileDialog(
            onDismiss = { showNewProfileDialog = false },
            onCreate = { name, subtitle, colorHex, autoMute ->
                onCreateProfile(name, subtitle, colorHex, autoMute)
                showNewProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: LauncherProfileEntity,
    pinnedCount: Int,
    isActive: Boolean,
    isCustom: Boolean,
    onActivate: () -> Unit,
    onEditApps: () -> Unit,
    onToggleAutoMute: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(profile.accentColorHex)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = AccessibleBorderStroke(focused = isActive, accentColor = accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_card_${profile.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (profile.profileType) {
                                ProfileType.WORK.name -> Icons.Filled.Work
                                ProfileType.REST.name -> Icons.Filled.Weekend
                                else -> Icons.Filled.Star
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${profile.subtitle} · $pinnedCount apps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isCustom) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Eliminar perfil ${profile.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Silenciar apps que no están en este perfil",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = profile.autoMuteNonFavorites,
                    onCheckedChange = { onToggleAutoMute() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditApps,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Elegir apps")
                }

                Button(
                    onClick = onActivate,
                    enabled = !isActive,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    if (isActive) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Activo")
                    } else {
                        Text("Usar ahora")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkRestScheduleCard(
    settings: LauncherSettings,
    onToggleAutoSchedule: (Boolean) -> Unit,
    onUpdateWorkSchedule: (Int, Int, Int, Int, Int) -> Unit
) {
    var startHour by remember(settings.workStartHour) { mutableIntStateOf(settings.workStartHour) }
    var endHour by remember(settings.workEndHour) { mutableIntStateOf(settings.workEndHour) }
    var daysMask by remember(settings.workDaysMask) { mutableIntStateOf(settings.workDaysMask) }

    val dayOptions = remember {
        listOf(
            Calendar.MONDAY to "Lun",
            Calendar.TUESDAY to "Mar",
            Calendar.WEDNESDAY to "Mié",
            Calendar.THURSDAY to "Jue",
            Calendar.FRIDAY to "Vie",
            Calendar.SATURDAY to "Sáb",
            Calendar.SUNDAY to "Dom"
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = AccessibleBorderStroke(
            focused = settings.autoScheduleEnabled,
            accentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cambio automático por horario",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Activa \"Trabajo\" en tus días laborales y \"Descanso y Finde\" fuera de horario y fines de semana.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = settings.autoScheduleEnabled,
                    onCheckedChange = onToggleAutoSchedule,
                    modifier = Modifier.testTag("auto_schedule_switch")
                )
            }

            if (settings.autoScheduleEnabled) {
                Text(
                    text = "Días de horario laboral:",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayOptions.forEach { (dayConst, label) ->
                        val selected = (daysMask and (1 shl dayConst)) != 0
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val nextMask = if (selected) {
                                    daysMask and (1 shl dayConst).inv()
                                } else {
                                    daysMask or (1 shl dayConst)
                                }
                                daysMask = nextMask
                                onUpdateWorkSchedule(startHour, 0, endHour, 0, nextMask)
                            },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HourStepperBox(
                        title = "Inicio trabajo",
                        hour = startHour,
                        onChange = { next ->
                            startHour = next
                            onUpdateWorkSchedule(next, 0, endHour, 0, daysMask)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    HourStepperBox(
                        title = "Fin trabajo",
                        hour = endHour,
                        onChange = { next ->
                            endHour = next
                            onUpdateWorkSchedule(startHour, 0, next, 0, daysMask)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HourStepperBox(
    title: String,
    hour: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { onChange((hour + 23) % 24) }
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Disminuir hora")
                }
                Text(
                    text = "%02d:00".format(hour),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(
                    onClick = { onChange((hour + 1) % 24) }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Aumentar hora")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, subtitle: String, accentHex: Long, autoMute: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(CuratedAccentPalette[3].second) }
    var autoMute by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tune, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Crear nuevo perfil", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Viaje, Noche, Familia)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_profile_name_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Descripción breve (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Silenciar apps no favoritas", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = autoMute, onCheckedChange = { autoMute = it })
                }
                Text("Color del perfil:", style = MaterialTheme.typography.titleSmall)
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, subtitle, selectedColor, autoMute) },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_create_profile_button")
            ) {
                Text("Crear perfil")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}
