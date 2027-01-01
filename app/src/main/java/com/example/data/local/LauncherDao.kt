package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    // Profiles
    @Query("SELECT * FROM launcher_profiles ORDER BY sortOrder ASC")
    fun observeProfiles(): Flow<List<LauncherProfileEntity>>

    @Query("SELECT * FROM launcher_profiles ORDER BY sortOrder ASC")
    suspend fun getProfilesOnce(): List<LauncherProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LauncherProfileEntity)

    @Query("DELETE FROM launcher_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)

    // Square Home Grid Tiles
    @Query("SELECT * FROM home_tiles ORDER BY gridRow ASC, gridCol ASC")
    fun observeAllHomeTiles(): Flow<List<HomeTileEntity>>

    @Query("SELECT * FROM home_tiles WHERE profileId = :profileId ORDER BY gridRow ASC, gridCol ASC")
    suspend fun getHomeTilesForProfileOnce(profileId: String): List<HomeTileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeTile(tile: HomeTileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeTiles(tiles: List<HomeTileEntity>)

    @Query("DELETE FROM home_tiles WHERE id = :tileId")
    suspend fun deleteHomeTile(tileId: String)

    @Query("DELETE FROM home_tiles WHERE profileId = :profileId")
    suspend fun deleteHomeTilesForProfile(profileId: String)

    @Query("DELETE FROM home_tiles WHERE packageName = :packageName")
    suspend fun deleteHomeTilesByPackage(packageName: String)

    @Query("DELETE FROM home_tiles WHERE contactId = :contactId")
    suspend fun deleteHomeTilesByContact(contactId: Long)

    // Folder Apps
    @Query("SELECT * FROM folder_apps ORDER BY displayOrder ASC")
    fun observeAllFolderApps(): Flow<List<FolderAppEntity>>

    @Query("SELECT * FROM folder_apps WHERE folderTileId = :folderTileId ORDER BY displayOrder ASC")
    suspend fun getFolderAppsOnce(folderTileId: String): List<FolderAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderApp(folderApp: FolderAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderApps(folderApps: List<FolderAppEntity>)

    @Query("DELETE FROM folder_apps WHERE folderTileId = :folderTileId AND packageName = :packageName")
    suspend fun removeFolderApp(folderTileId: String, packageName: String)

    @Query("DELETE FROM folder_apps WHERE folderTileId = :folderTileId")
    suspend fun deleteAllAppsInFolder(folderTileId: String)

    @Query("DELETE FROM folder_apps WHERE packageName = :packageName")
    suspend fun deleteFolderAppsByPackage(packageName: String)

    // Legacy Pinned apps (kept synced for compatibility)
    @Query("SELECT * FROM profile_pinned_apps ORDER BY displayOrder ASC")
    fun observeAllPinnedApps(): Flow<List<ProfilePinnedAppEntity>>

    @Query("SELECT * FROM profile_pinned_apps WHERE profileId = :profileId ORDER BY displayOrder ASC")
    suspend fun getPinnedAppsForProfileOnce(profileId: String): List<ProfilePinnedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPinnedApp(pinnedApp: ProfilePinnedAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPinnedApps(pinnedApps: List<ProfilePinnedAppEntity>)

    @Query("DELETE FROM profile_pinned_apps WHERE profileId = :profileId AND packageName = :packageName")
    suspend fun removePinnedApp(profileId: String, packageName: String)

    @Query("DELETE FROM profile_pinned_apps WHERE profileId = :profileId")
    suspend fun removeAllPinnedForProfile(profileId: String)

    @Query("DELETE FROM profile_pinned_apps WHERE packageName = :packageName")
    suspend fun removePackageFromAllProfiles(packageName: String)

    // Frequent contacts
    @Query("SELECT * FROM frequent_contacts ORDER BY isEmergency DESC, sortOrder ASC, id ASC")
    fun observeContacts(): Flow<List<FrequentContactEntity>>

    @Query("SELECT * FROM frequent_contacts ORDER BY isEmergency DESC, sortOrder ASC, id ASC")
    suspend fun getContactsOnce(): List<FrequentContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: FrequentContactEntity): Long

    @Update
    suspend fun updateContact(contact: FrequentContactEntity)

    @Query("DELETE FROM frequent_contacts WHERE id = :contactId")
    suspend fun deleteContact(contactId: Long)

    // Notification rules
    @Query("SELECT * FROM notification_rules")
    fun observeNotificationRules(): Flow<List<NotificationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationRule(rule: NotificationRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationRules(rules: List<NotificationRuleEntity>)

    @Query("DELETE FROM notification_rules WHERE packageName = :packageName")
    suspend fun deleteNotificationRule(packageName: String)

    // App usage records
    @Query("SELECT * FROM app_usage_records")
    fun observeUsageRecords(): Flow<List<AppUsageRecordEntity>>

    @Query("SELECT * FROM app_usage_records WHERE packageName = :packageName LIMIT 1")
    suspend fun getUsageRecordOnce(packageName: String): AppUsageRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsageRecord(record: AppUsageRecordEntity)
}
