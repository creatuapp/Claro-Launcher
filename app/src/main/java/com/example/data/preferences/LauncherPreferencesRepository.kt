package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "clarohogar_preferences"
)

enum class IconSizePreset(
    val label: String,
    val description: String,
    val columnsCompact: Int,
    val iconDp: Int,
    val labelSp: Float
) {
    LARGE("Grande", "Equilibrado", 4, 62, 17f),
    EXTRA_LARGE("Muy Grande", "Recomendado · Lectura clara", 4, 74, 19f),
    JUMBO("Máxima Visibilidad", "Texto e iconos gigantes", 2, 86, 23f)
}

enum class ContrastThemeMode(val label: String, val subtitle: String) {
    WARM_DAYLIGHT("Día Cálido", "Fondo crema suave sin reflejos"),
    HIGH_CONTRAST_DARK("Noche Nítida", "Fondo oscuro con mosaicos luminosos"),
    YELLOW_ON_BLACK("Alto Contraste Amarillo", "Máxima visibilidad para baja visión")
}

enum class TileStyleMode(val label: String) {
    COLOR_CODED("Recuadros con color (Square)"),
    CLEAN_BORDER("Bordes nítidos"),
    FRAMELESS("Sin recuadro (Icono libre)")
}

enum class SquareCanvasBackground(
    val label: String,
    val colorHex: Long,
    val isDark: Boolean
) {
    SLATE_NIGHT("Noche Pizarra", 0xFF0E1621, true),
    DEEP_COBALT("Azul Marino", 0xFF0B2545, true),
    PURE_BLACK("Negro Puro", 0xFF000000, true),
    FOREST_DARK("Verde Bosque", 0xFF0D261C, true),
    WARM_IVORY("Crema Cálido", 0xFFF5EFE6, false),
    SOFT_SAND("Arena Suave", 0xFFE8DFD1, false),
    WARM_GRAPHITE("Grafito", 0xFF232931, true),
    PLUM_NIGHT("Ciruela Oscuro", 0xFF22162B, true)
}

data class LauncherSettings(
    val activeProfileId: String = PROFILE_WORK_ID,
    val autoScheduleEnabled: Boolean = true,
    val workStartHour: Int = 8,
    val workStartMinute: Int = 0,
    val workEndHour: Int = 18,
    val workEndMinute: Int = 0,
    val workDaysMask: Int = DEFAULT_WORK_DAYS_MASK,
    val iconSizePreset: IconSizePreset = IconSizePreset.EXTRA_LARGE,
    val contrastThemeMode: ContrastThemeMode = ContrastThemeMode.HIGH_CONTRAST_DARK,
    val tileStyleMode: TileStyleMode = TileStyleMode.COLOR_CODED,
    val gridColumns: Int = 4,
    val canvasBackgroundHex: Long = SquareCanvasBackground.SLATE_NIGHT.colorHex,
    val tileCornerRadiusDp: Int = 12,
    val globalShowFrame: Boolean = true,
    val globalIconScale: Float = 1.15f,
    val tileSpacingDp: Int = 8,
    val showClockHeader: Boolean = true,
    val showSpeedBanner: Boolean = true
) {
    fun isWorkDay(calendarDayOfWeek: Int): Boolean {
        return (workDaysMask and (1 shl calendarDayOfWeek)) != 0
    }

    fun computeScheduledProfileId(calendar: Calendar = Calendar.getInstance()): String {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        if (!isWorkDay(dayOfWeek)) return PROFILE_REST_ID
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val startMinutes = workStartHour * 60 + workStartMinute
        val endMinutes = workEndHour * 60 + workEndMinute
        val inWorkHours = if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
        return if (inWorkHours) PROFILE_WORK_ID else PROFILE_REST_ID
    }

    companion object {
        const val PROFILE_WORK_ID = "work"
        const val PROFILE_REST_ID = "rest"

        val DEFAULT_WORK_DAYS_MASK: Int =
            (1 shl Calendar.MONDAY) or
                (1 shl Calendar.TUESDAY) or
                (1 shl Calendar.WEDNESDAY) or
                (1 shl Calendar.THURSDAY) or
                (1 shl Calendar.FRIDAY)
    }
}

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val AUTO_SCHEDULE_ENABLED = booleanPreferencesKey("auto_schedule_enabled")
        val WORK_START_HOUR = intPreferencesKey("work_start_hour")
        val WORK_START_MINUTE = intPreferencesKey("work_start_minute")
        val WORK_END_HOUR = intPreferencesKey("work_end_hour")
        val WORK_END_MINUTE = intPreferencesKey("work_end_minute")
        val WORK_DAYS_MASK = intPreferencesKey("work_days_mask")
        val ICON_SIZE_PRESET = stringPreferencesKey("icon_size_preset")
        val CONTRAST_THEME_MODE = stringPreferencesKey("contrast_theme_mode")
        val TILE_STYLE_MODE = stringPreferencesKey("tile_style_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val CANVAS_BG_HEX = longPreferencesKey("canvas_bg_hex")
        val TILE_CORNER_RADIUS = intPreferencesKey("tile_corner_radius")
        val GLOBAL_SHOW_FRAME = booleanPreferencesKey("global_show_frame")
        val GLOBAL_ICON_SCALE = floatPreferencesKey("global_icon_scale")
        val TILE_SPACING = intPreferencesKey("tile_spacing")
        val SHOW_CLOCK_HEADER = booleanPreferencesKey("show_clock_header")
        val SHOW_SPEED_BANNER = booleanPreferencesKey("show_speed_banner")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val sizePreset = prefs[Keys.ICON_SIZE_PRESET]?.let { name ->
            runCatching { IconSizePreset.valueOf(name) }.getOrNull()
        } ?: IconSizePreset.EXTRA_LARGE

        val contrastMode = prefs[Keys.CONTRAST_THEME_MODE]?.let { name ->
            runCatching { ContrastThemeMode.valueOf(name) }.getOrNull()
        } ?: ContrastThemeMode.HIGH_CONTRAST_DARK

        val tileStyle = prefs[Keys.TILE_STYLE_MODE]?.let { name ->
            runCatching { TileStyleMode.valueOf(name) }.getOrNull()
        } ?: TileStyleMode.COLOR_CODED

        LauncherSettings(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: LauncherSettings.PROFILE_WORK_ID,
            autoScheduleEnabled = prefs[Keys.AUTO_SCHEDULE_ENABLED] ?: true,
            workStartHour = prefs[Keys.WORK_START_HOUR] ?: 8,
            workStartMinute = prefs[Keys.WORK_START_MINUTE] ?: 0,
            workEndHour = prefs[Keys.WORK_END_HOUR] ?: 18,
            workEndMinute = prefs[Keys.WORK_END_MINUTE] ?: 0,
            workDaysMask = prefs[Keys.WORK_DAYS_MASK] ?: LauncherSettings.DEFAULT_WORK_DAYS_MASK,
            iconSizePreset = sizePreset,
            contrastThemeMode = contrastMode,
            tileStyleMode = tileStyle,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(2, 4),
            canvasBackgroundHex = prefs[Keys.CANVAS_BG_HEX] ?: SquareCanvasBackground.SLATE_NIGHT.colorHex,
            tileCornerRadiusDp = (prefs[Keys.TILE_CORNER_RADIUS] ?: 12).coerceIn(0, 28),
            globalShowFrame = prefs[Keys.GLOBAL_SHOW_FRAME] ?: true,
            globalIconScale = (prefs[Keys.GLOBAL_ICON_SCALE] ?: 1.15f).coerceIn(0.75f, 1.5f),
            tileSpacingDp = (prefs[Keys.TILE_SPACING] ?: 8).coerceIn(2, 16),
            showClockHeader = prefs[Keys.SHOW_CLOCK_HEADER] ?: true,
            showSpeedBanner = prefs[Keys.SHOW_SPEED_BANNER] ?: true
        )
    }

    suspend fun setActiveProfile(profileId: String, disableAutoSchedule: Boolean = false) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROFILE_ID] = profileId
            if (disableAutoSchedule) {
                prefs[Keys.AUTO_SCHEDULE_ENABLED] = false
            }
        }
    }

    suspend fun setAutoScheduleEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_SCHEDULE_ENABLED] = enabled
        }
    }

    suspend fun updateWorkSchedule(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        workDaysMask: Int
    ) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WORK_START_HOUR] = startHour.coerceIn(0, 23)
            prefs[Keys.WORK_START_MINUTE] = startMinute.coerceIn(0, 59)
            prefs[Keys.WORK_END_HOUR] = endHour.coerceIn(0, 23)
            prefs[Keys.WORK_END_MINUTE] = endMinute.coerceIn(0, 59)
            prefs[Keys.WORK_DAYS_MASK] = workDaysMask
        }
    }

    suspend fun setIconSizePreset(preset: IconSizePreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ICON_SIZE_PRESET] = preset.name
        }
    }

    suspend fun setContrastThemeMode(mode: ContrastThemeMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CONTRAST_THEME_MODE] = mode.name
            prefs[Keys.CANVAS_BG_HEX] = when (mode) {
                ContrastThemeMode.WARM_DAYLIGHT -> SquareCanvasBackground.WARM_IVORY.colorHex
                ContrastThemeMode.HIGH_CONTRAST_DARK -> SquareCanvasBackground.SLATE_NIGHT.colorHex
                ContrastThemeMode.YELLOW_ON_BLACK -> SquareCanvasBackground.PURE_BLACK.colorHex
            }
        }
    }

    suspend fun setTileStyleMode(style: TileStyleMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TILE_STYLE_MODE] = style.name
            prefs[Keys.GLOBAL_SHOW_FRAME] = style != TileStyleMode.FRAMELESS
        }
    }

    suspend fun setGridColumns(columns: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GRID_COLUMNS] = columns.coerceIn(2, 4)
        }
    }

    suspend fun setCanvasBackgroundHex(hex: Long) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CANVAS_BG_HEX] = hex
        }
    }

    suspend fun setTileCornerRadiusDp(radiusDp: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TILE_CORNER_RADIUS] = radiusDp.coerceIn(0, 28)
        }
    }

    suspend fun setGlobalShowFrame(showFrame: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_SHOW_FRAME] = showFrame
            if (!showFrame) {
                prefs[Keys.TILE_STYLE_MODE] = TileStyleMode.FRAMELESS.name
            } else if (prefs[Keys.TILE_STYLE_MODE] == TileStyleMode.FRAMELESS.name) {
                prefs[Keys.TILE_STYLE_MODE] = TileStyleMode.COLOR_CODED.name
            }
        }
    }

    suspend fun setGlobalIconScale(scale: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_ICON_SCALE] = scale.coerceIn(0.75f, 1.5f)
        }
    }

    suspend fun setTileSpacingDp(spacingDp: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TILE_SPACING] = spacingDp.coerceIn(2, 16)
        }
    }

    suspend fun setShowClockHeader(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_CLOCK_HEADER] = show
        }
    }
}
