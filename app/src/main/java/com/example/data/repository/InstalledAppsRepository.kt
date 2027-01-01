package com.example.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

enum class AppCategory(val label: String) {
    ALL("Todas"),
    COMMUNICATION("Comunicación"),
    HEALTH_FINANCE("Salud y Finanzas"),
    ENTERTAINMENT("Ocio y Noticias"),
    UTILITIES("Utilidades"),
    PHOTO_MEDIA("Fotos y Cámara"),
    OTHER("Otras")
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val category: AppCategory,
    val isUserApp: Boolean,
    val apkSizeBytes: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val systemLastTimeUsed: Long = 0L,
    val systemForegroundMinutes30d: Long = 0L
) {
    val sizeMb: Double
        get() = apkSizeBytes / (1024.0 * 1024.0)
}

data class UninstallRecommendation(
    val app: InstalledAppInfo,
    val reasonTitle: String,
    val reasonDetail: String,
    val priorityScore: Int
)

class InstalledAppsRepository(private val context: Context) {

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val usageMap = query30DayUsageStats()
        val seenPackages = HashSet<String>()
        val result = mutableListOf<InstalledAppInfo>()

        for (resolveInfo in resolved) {
            val pkgName = resolveInfo.activityInfo?.packageName ?: continue
            if (pkgName == context.packageName) continue
            if (!seenPackages.add(pkgName)) continue

            val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                .ifEmpty { pkgName }
            val icon = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()

            val appInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkgName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkgName, 0)
                }
            }.getOrNull()

            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkgName, 0)
                }
            }.getOrNull()

            val isSystemApp = appInfo != null &&
                ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)

            val apkBytes = appInfo?.sourceDir?.let { path ->
                runCatching { File(path).length() }.getOrDefault(0L)
            } ?: 0L

            val usage = usageMap[pkgName]
            val category = classifyApp(pkgName, label, appInfo)

            result.add(
                InstalledAppInfo(
                    packageName = pkgName,
                    label = label,
                    icon = icon,
                    category = category,
                    isUserApp = !isSystemApp,
                    apkSizeBytes = apkBytes,
                    firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                    lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                    systemLastTimeUsed = usage?.first ?: 0L,
                    systemForegroundMinutes30d = usage?.second ?: 0L
                )
            )
        }

        result.sortedBy { it.label.lowercase() }
    }

    private fun query30DayUsageStats(): Map<String, Pair<Long, Long>> {
        if (!hasUsageStatsPermission()) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - TimeUnit.DAYS.toMillis(30)
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, thirtyDaysAgo, now)
        }.getOrNull() ?: return emptyMap()

        val aggregated = mutableMapOf<String, Pair<Long, Long>>()
        for (stat in stats) {
            val pkg = stat.packageName ?: continue
            val prev = aggregated[pkg]
            val lastUsed = maxOf(prev?.first ?: 0L, stat.lastTimeUsed)
            val totalMin = (prev?.second ?: 0L) + TimeUnit.MILLISECONDS.toMinutes(stat.totalTimeInForeground)
            aggregated[pkg] = lastUsed to totalMin
        }
        return aggregated
    }

    private fun classifyApp(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo?
    ): AppCategory {
        val combined = "$packageName $label".lowercase()
        return when {
            combined.contains("whatsapp") || combined.contains("dialer") ||
                combined.contains("phone") || combined.contains("teléfono") ||
                combined.contains("contact") || combined.contains("messaging") ||
                combined.contains("mms") || combined.contains("telegram") ||
                combined.contains("mail") || combined.contains("gmail") ||
                combined.contains("meet") || combined.contains("zoom") ||
                combined.contains("mensajes") -> AppCategory.COMMUNICATION

            combined.contains("camera") || combined.contains("cámara") ||
                combined.contains("gallery") || combined.contains("galería") ||
                combined.contains("photos") || combined.contains("fotos") -> AppCategory.PHOTO_MEDIA

            combined.contains("bank") || combined.contains("banco") ||
                combined.contains("wallet") || combined.contains("pago") ||
                combined.contains("health") || combined.contains("salud") ||
                combined.contains("medic") || combined.contains("farmacia") ||
                combined.contains("fitness") -> AppCategory.HEALTH_FINANCE

            combined.contains("youtube") || combined.contains("music") ||
                combined.contains("spotify") || combined.contains("netflix") ||
                combined.contains("news") || combined.contains("noticias") ||
                combined.contains("radio") || combined.contains("game") ||
                combined.contains("juego") || combined.contains("video") ||
                combined.contains("tv") -> AppCategory.ENTERTAINMENT

            combined.contains("settings") || combined.contains("ajustes") ||
                combined.contains("clock") || combined.contains("reloj") ||
                combined.contains("calendar") || combined.contains("calendario") ||
                combined.contains("calc") || combined.contains("maps") ||
                combined.contains("mapa") || combined.contains("chrome") ||
                combined.contains("browser") || combined.contains("files") ||
                combined.contains("archivos") || combined.contains("weather") ||
                combined.contains("clima") || combined.contains("notes") ||
                combined.contains("notas") -> AppCategory.UTILITIES

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null -> {
                when (appInfo.category) {
                    ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
                    ApplicationInfo.CATEGORY_GAME,
                    ApplicationInfo.CATEGORY_AUDIO,
                    ApplicationInfo.CATEGORY_VIDEO,
                    ApplicationInfo.CATEGORY_NEWS -> AppCategory.ENTERTAINMENT
                    ApplicationInfo.CATEGORY_IMAGE -> AppCategory.PHOTO_MEDIA
                    ApplicationInfo.CATEGORY_PRODUCTIVITY,
                    ApplicationInfo.CATEGORY_MAPS -> AppCategory.UTILITIES
                    else -> AppCategory.OTHER
                }
            }

            else -> AppCategory.OTHER
        }
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun buildUninstallRecommendations(
        apps: List<InstalledAppInfo>,
        allPinnedPackages: Set<String>,
        localUsageMap: Map<String, Pair<Int, Long>>,
        dismissedPackages: Set<String>,
        hasSystemUsageAccess: Boolean
    ): List<UninstallRecommendation> {
        val now = System.currentTimeMillis()
        val days21 = TimeUnit.DAYS.toMillis(21)
        val recommendations = mutableListOf<UninstallRecommendation>()

        for (app in apps) {
            if (!app.isUserApp) continue
            if (app.packageName in dismissedPackages) continue
            if (app.packageName in allPinnedPackages) continue

            val localLaunchCount = localUsageMap[app.packageName]?.first ?: 0
            val localLastUsed = localUsageMap[app.packageName]?.second ?: 0L
            val lastUsed = maxOf(app.systemLastTimeUsed, localLastUsed)
            val sizeMb = app.sizeMb

            var score = 0
            var title = ""
            var detail = ""

            if (hasSystemUsageAccess) {
                if (lastUsed == 0L || (now - lastUsed) > days21) {
                    score += 65
                    title = "Sin usar en más de 3 semanas"
                    detail = if (sizeMb >= 1.0) {
                        "Ocupa %.1f MB y no figura en tus perfiles.".format(sizeMb)
                    } else {
                        "No se ha abierto recientemente y consume recursos en segundo plano."
                    }
                } else if (app.systemForegroundMinutes30d <= 2L && sizeMb >= 25.0) {
                    score += 45
                    title = "Poco uso y ocupa espacio"
                    detail = "Menos de 2 min este mes · %.1f MB.".format(sizeMb)
                }
            } else {
                // Without system Usage Access: combine launcher history, non-favorite status, and size
                if (localLaunchCount == 0 && sizeMb >= 30.0) {
                    score += 60
                    title = "App pesada sin abrir"
                    detail = "Ocupa %.1f MB y no está en ninguno de tus perfiles.".format(sizeMb)
                } else if (localLaunchCount == 0) {
                    score += 35
                    title = "No la usas desde ClaroHogar"
                    detail = if (sizeMb >= 1.0) {
                        "Ocupa %.1f MB · Puedes quitarla si ya no la necesitas.".format(sizeMb)
                    } else {
                        "No está marcada como favorita en Trabajo ni en Descanso."
                    }
                }
            }

            if (sizeMb >= 60.0) score += 20
            if (score > 0) {
                recommendations.add(
                    UninstallRecommendation(
                        app = app,
                        reasonTitle = title,
                        reasonDetail = detail,
                        priorityScore = score
                    )
                )
            }
        }

        return recommendations.sortedWith(
            compareByDescending<UninstallRecommendation> { it.priorityScore }
                .thenByDescending { it.app.apkSizeBytes }
        )
    }
}
