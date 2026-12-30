package com.example.core.games

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isDetectedGame: Boolean,
    val isSystemApp: Boolean,
    val versionName: String = "",
    val versionCode: Long = 0L,
    val installPath: String = "",
    val targetSdk: Int = 0,
    val minSdk: Int = 0,
    val isEnabled: Boolean = true
)

/**
 * Discovers installed launchable apps & Android-categorized games using `<queries>`
 * without requesting broad QUERY_ALL_PACKAGES permission.
 */
class InstalledGamesManager(private val context: Context) {

    private val iconCache = LruCache<String, Drawable>(120)

    fun clearTransientCaches() {
        iconCache.evictAll()
    }

    suspend fun loadLaunchableApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val knownGameKeywords = DEFAULT_GAME_KEYWORDS

        resolveInfos
            .mapNotNull { info ->
                val ai = info.activityInfo?.applicationInfo ?: return@mapNotNull null
                val pkg = ai.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                buildAppItem(pm, ai, knownGameKeywords)
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<InstalledAppItem> { it.isDetectedGame }.thenBy { it.appName.lowercase() })
    }

    /**
     * Loads all apps visible to the app (installed, system, and disabled) for the App Manager tab.
     */
    suspend fun loadAllAppsForManager(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val knownGameKeywords = DEFAULT_GAME_KEYWORDS
        val merged = linkedMapOf<String, ApplicationInfo>()

        // 1. All installed packages visible to this app (including disabled)
        runCatching {
            val flags = PackageManager.MATCH_DISABLED_COMPONENTS
            val pkgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
            pkgs.forEach { pi ->
                val ai = pi.applicationInfo ?: return@forEach
                if (ai.packageName != context.packageName) {
                    merged[ai.packageName] = ai
                }
            }
        }

        // 2. Supplement with launchable activities
        runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
            infos.forEach { ri ->
                val ai = ri.activityInfo?.applicationInfo ?: return@forEach
                if (ai.packageName != context.packageName) {
                    merged.putIfAbsent(ai.packageName, ai)
                }
            }
        }

        merged.values
            .mapNotNull { ai -> buildAppItem(pm, ai, knownGameKeywords) }
            .sortedWith(compareByDescending<InstalledAppItem> { it.isDetectedGame }.thenBy { it.appName.lowercase() })
    }

    private fun buildAppItem(
        pm: PackageManager,
        ai: ApplicationInfo,
        knownGameKeywords: List<String>
    ): InstalledAppItem? {
        val pkg = ai.packageName ?: return null
        val isCategoryGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ai.category == ApplicationInfo.CATEGORY_GAME
        } else {
            @Suppress("DEPRECATION")
            (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        }
        val isKeywordGame = knownGameKeywords.any { pkg.lowercase().contains(it) }
        val isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val label = try {
            pm.getApplicationLabel(ai).toString().ifBlank { pkg }
        } catch (_: Throwable) {
            pkg
        }
        val icon = iconCache.get(pkg) ?: try {
            pm.getApplicationIcon(ai)?.also { iconCache.put(pkg, it) }
        } catch (_: Throwable) {
            null
        }
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
        }.getOrNull()
        val vName = pkgInfo?.versionName.orEmpty()
        val vCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
            else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else 0L
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) ai.minSdkVersion else 0

        return InstalledAppItem(
            packageName = pkg,
            appName = label,
            icon = icon,
            isDetectedGame = isCategoryGame || isKeywordGame,
            isSystemApp = isSystem,
            versionName = vName,
            versionCode = vCode,
            installPath = ai.sourceDir.orEmpty(),
            targetSdk = ai.targetSdkVersion,
            minSdk = minSdk,
            isEnabled = ai.enabled
        )
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openAppInfoSettings(packageName: String): Boolean {
        return try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun hasUsageStatsPermission(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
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
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    fun detectForegroundPackage(): String? {
        if (!hasUsageStatsPermission()) return null
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val begin = end - 2 * 60 * 60 * 1000L // last 2 hours so long gaming sessions still match!
            val events = usm.queryEvents(begin, end)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTime = 0L
            val resumedEventType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == resumedEventType && event.timeStamp >= latestTime) {
                    val pkg = event.packageName
                    if (!pkg.isNullOrBlank() && pkg != "android" && !pkg.startsWith("com.android.systemui")) {
                        latestPkg = pkg
                        latestTime = event.timeStamp
                    }
                }
            }
            latestPkg ?: run {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 86_400_000L, end)
                stats?.filter { it.packageName != "android" && !it.packageName.startsWith("com.android.systemui") }
                    ?.maxByOrNull { it.lastTimeUsed }
                    ?.packageName
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun getRecentBackgroundCandidates(protectedPackages: Set<String>): List<String> {
        if (!hasUsageStatsPermission()) return emptyList()
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val begin = end - 2 * 60 * 60 * 1000L // last 2 hours
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, end)
                ?: return emptyList()
            val fg = detectForegroundPackage()
            stats
                .sortedByDescending { it.lastTimeUsed }
                .map { it.packageName }
                .distinct()
                .filter { pkg ->
                    pkg != context.packageName &&
                        pkg != fg &&
                        pkg !in protectedPackages &&
                        !isCriticalSystemPackage(pkg)
                }
                .take(15)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun getDynamicCriticalPackages(targetGamePackage: String? = null): Set<String> {
        val set = mutableSetOf(context.packageName, "moe.shizuku.privileged.api")
        if (!targetGamePackage.isNullOrBlank()) set += targetGamePackage
        // Default home launcher
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, 0)
            }
            resolved?.activityInfo?.packageName?.let { if (it != "android") set += it }
        }
        // Active keyboard / IME
        runCatching {
            val ime = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
            )
            ime?.substringBefore("/")?.takeIf { it.isNotBlank() }?.let { set += it }
        }
        return set
    }

    fun isCriticalSystemPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower == "android" ||
            lower == context.packageName.lowercase() ||
            lower.startsWith("com.android.systemui") ||
            lower.startsWith("com.android.settings") ||
            lower.startsWith("com.android.phone") ||
            lower.startsWith("com.android.server.telecom") ||
            lower.startsWith("com.android.providers") ||
            lower.startsWith("com.android.wifi") ||
            lower.startsWith("com.android.networkstack") ||
            lower.startsWith("com.android.bluetooth") ||
            lower.startsWith("com.android.launcher") ||
            lower == "com.google.android.apps.nexuslauncher" ||
            lower == "com.sec.android.app.launcher" ||
            lower == "com.miui.home" ||
            lower == "com.oppo.launcher" ||
            lower == "com.vivo.launcher" ||
            lower.startsWith("com.transsion.launcher") ||
            lower.startsWith("com.transsion.hilauncher") ||
            lower.startsWith("com.transsion.itel.launcher") ||
            lower.startsWith("com.transsion.gamespace") ||
            lower.startsWith("com.transsion.xarena") ||
            lower.startsWith("com.transsion.gamemode") ||
            lower.startsWith("com.transsion.gameassistant") ||
            lower.startsWith("com.transsion.gameboost") ||
            lower.startsWith("com.transsion.gaming") ||
            lower == "com.google.android.gms" ||
            lower == "com.google.android.gsf" ||
            lower == "com.google.android.webview" ||
            lower.startsWith("com.google.android.trichromelibrary") ||
            lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("honeyboard") ||
            lower.contains("swiftkey") ||
            lower.startsWith("moe.shizuku")
    }

    companion object {
        val DEFAULT_GAME_KEYWORDS = listOf(
            "game", "pubg", "genshin", "mobilelegends", "mlbb", "moonton", "freefire",
            "codm", "callofduty", "warzone", "minecraft", "roblox", "valorant", "riotgames",
            "fortnite", "epicgames", "honkai", "starrail", "zenless", "zzz", "hoyoverse",
            "mihoyo", "efootball", "fifa", "fc24", "fc25", "asphalt", "brawl", "clash",
            "supercell", "arena", "legend", "wildrift", "apex", "deltaforce", "farlight",
            "wuthering", "mingchao", "kurogame", "silverpalace", "nte", "hotta", "punishing",
            "pgr", "snowbreak", "strinova", "nikke", "bluearchive", "arknights", "diablo",
            "toweroffantasy", "netease", "tencent", "garena", "standoff", "carx", "drift",
            "racing", "unreal", "unity"
        )
    }
}
