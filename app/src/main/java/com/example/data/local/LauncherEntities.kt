package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ProfileType {
    WORK,
    REST,
    CUSTOM
}

enum class TileType {
    APP,
    CONTACT,
    FOLDER,
    WIDGET_CLOCK,
    WIDGET_PROFILE,
    WIDGET_CARE,
    WIDGET_ALL_APPS
}

@Entity(tableName = "launcher_profiles")
data class LauncherProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val profileType: String = ProfileType.CUSTOM.name,
    val autoMuteNonFavorites: Boolean = false,
    val accentColorHex: Long = 0xFF0B57D0,
    val sortOrder: Int = 0
)

@Entity(tableName = "home_tiles")
data class HomeTileEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val tileType: String,
    val packageName: String? = null,
    val contactId: Long? = null,
    val customLabel: String? = null,
    val gridCol: Int = 0,
    val gridRow: Int = 0,
    val colSpan: Int = 2,
    val rowSpan: Int = 2,
    val tileColorHex: Long? = null,
    val showFrame: Boolean = true,
    val showLabel: Boolean = true,
    val iconScale: Float = 1.1f
)

@Entity(
    tableName = "folder_apps",
    primaryKeys = ["folderTileId", "packageName"]
)
data class FolderAppEntity(
    val folderTileId: String,
    val packageName: String,
    val displayOrder: Int = 0
)

@Entity(
    tableName = "profile_pinned_apps",
    primaryKeys = ["profileId", "packageName"]
)
data class ProfilePinnedAppEntity(
    val profileId: String,
    val packageName: String,
    val displayOrder: Int = 0,
    val customTileColorHex: Long? = null,
    val customLabel: String? = null
)

@Entity(tableName = "frequent_contacts")
data class FrequentContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relationship: String = "",
    val phoneNumber: String,
    val avatarColorHex: Long = 0xFF0D6E48,
    val photoUri: String? = null,
    val profileScope: String = "ALL",
    val isEmergency: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "notification_rules")
data class NotificationRuleEntity(
    @PrimaryKey val packageName: String,
    val blockInWork: Boolean = false,
    val blockInRest: Boolean = false,
    val blockAlways: Boolean = false
)

@Entity(tableName = "app_usage_records")
data class AppUsageRecordEntity(
    @PrimaryKey val packageName: String,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val dismissedUninstallSuggestion: Boolean = false
)
