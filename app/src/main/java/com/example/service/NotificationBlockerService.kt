package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BlockedNotificationSummary(
    val blockedTodayCount: Int = 0,
    val lastBlockedPackage: String? = null,
    val lastBlockedTime: Long = 0L,
    val perPackageCounts: Map<String, Int> = emptyMap()
)

object NotificationBlockerBridge {
    private const val PREFS_NAME = "clarohogar_blocker_runtime"
    private const val KEY_BLOCKED_PACKAGES = "active_blocked_packages"
    private const val KEY_BLOCKED_TODAY = "blocked_today_count"
    private const val KEY_LAST_DAY_KEY = "blocked_day_key"
    private const val KEY_LAST_BLOCKED_PKG = "last_blocked_pkg"
    private const val KEY_LAST_BLOCKED_TIME = "last_blocked_time"
    private const val KEY_PKG_COUNT_PREFIX = "pkg_cnt_"

    private val _summary = MutableStateFlow(BlockedNotificationSummary())
    val summary: StateFlow<BlockedNotificationSummary> = _summary.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun syncActiveBlockedPackages(context: Context, blockedPackages: Set<String>) {
        prefs(context).edit()
            .putStringSet(KEY_BLOCKED_PACKAGES, blockedPackages)
            .apply()
        refreshSummary(context)
    }

    fun isPackageBlockedNow(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return false
        val blocked = prefs(context).getStringSet(KEY_BLOCKED_PACKAGES, emptySet()) ?: emptySet()
        return blocked.contains(packageName)
    }

    fun recordBlockedNotification(context: Context, packageName: String) {
        val p = prefs(context)
        val today = todayKey()
        val storedDay = p.getString(KEY_LAST_DAY_KEY, "")
        val currentTodayCount = if (storedDay == today) p.getInt(KEY_BLOCKED_TODAY, 0) else 0
        val currentPkgCount = p.getInt("$KEY_PKG_COUNT_PREFIX$packageName", 0)

        p.edit()
            .putString(KEY_LAST_DAY_KEY, today)
            .putInt(KEY_BLOCKED_TODAY, currentTodayCount + 1)
            .putString(KEY_LAST_BLOCKED_PKG, packageName)
            .putLong(KEY_LAST_BLOCKED_TIME, System.currentTimeMillis())
            .putInt("$KEY_PKG_COUNT_PREFIX$packageName", currentPkgCount + 1)
            .apply()

        refreshSummary(context)
    }

    fun refreshSummary(context: Context) {
        val p = prefs(context)
        val today = todayKey()
        val storedDay = p.getString(KEY_LAST_DAY_KEY, "")
        val countToday = if (storedDay == today) p.getInt(KEY_BLOCKED_TODAY, 0) else 0
        val perPkg = mutableMapOf<String, Int>()
        p.all.forEach { (key, value) ->
            if (key.startsWith(KEY_PKG_COUNT_PREFIX) && value is Int) {
                perPkg[key.removePrefix(KEY_PKG_COUNT_PREFIX)] = value
            }
        }
        _summary.value = BlockedNotificationSummary(
            blockedTodayCount = countToday,
            lastBlockedPackage = p.getString(KEY_LAST_BLOCKED_PKG, null),
            lastBlockedTime = p.getLong(KEY_LAST_BLOCKED_TIME, 0L),
            perPackageCounts = perPkg
        )
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val flatName = ComponentName(context, NotificationBlockerService::class.java).flattenToString()
        val shortName = ComponentName(context, NotificationBlockerService::class.java).flattenToShortString()
        return enabledListeners.contains(flatName) || enabledListeners.contains(shortName)
    }
}

class NotificationBlockerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        dismissCurrentlyBlockedNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val pkg = notification.packageName ?: return
        if (NotificationBlockerBridge.isPackageBlockedNow(this, pkg)) {
            if (!notification.isOngoing) {
                runCatching { cancelNotification(notification.key) }
                NotificationBlockerBridge.recordBlockedNotification(this, pkg)
            }
        }
    }

    private fun dismissCurrentlyBlockedNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (!sbn.isOngoing && NotificationBlockerBridge.isPackageBlockedNow(this, pkg)) {
                runCatching { cancelNotification(sbn.key) }
            }
        }
    }
}
