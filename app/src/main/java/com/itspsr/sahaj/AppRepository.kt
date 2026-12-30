package com.itspsr.sahaj

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import android.content.pm.ShortcutInfo
import android.os.UserHandle

data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val user: UserHandle,
    val profileSerial: Long? = null
) {
    val component: String get() = DrawerLogic.profileKey("$packageName/$className", profileSerial)
    fun componentName(): ComponentName = ComponentName(packageName, className)
}

/**
 * Loads launchable apps ONCE (background thread), caches in memory.
 * Work-profile apps included via LauncherApps. No polling — the list
 * refreshes only when Android tells us a package changed, or on demand.
 */
object AppRepository {

    @Volatile
    private var cached: List<AppEntry>? = null

    // Drawable cache: AppRepository.icon() used to call
    // LauncherApps.getActivityList() (IPC) for EVERY icon bind that
    // missed the styled-bitmap cache — a major drawer scroll-jank
    // source. Drawables are now cached per component+profile.
    private val drawableCache =
        android.util.LruCache<String, Drawable>(160)

    fun invalidate() {
        cached = null
        drawableCache.evictAll()
        IconStyler.clearCache()
    }

    fun load(ctx: Context, force: Boolean = false): List<AppEntry> {
        if (!force) cached?.let { return it }
        val apps = mutableListOf<AppEntry>()
        try {
            val launcherApps = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val users = ctx.getSystemService(android.os.UserManager::class.java)
            for (profile in launcherApps.profiles) {
                val serial = if (profile == Process.myUserHandle()) null
                    else users?.getSerialNumberForUser(profile)?.takeIf { it >= 0 } ?: continue
                for (info in launcherApps.getActivityList(null, profile)) {
                    val cn = info.componentName
                    if (cn.packageName == ctx.packageName) continue // hide Sahaj itself
                    apps.add(
                        AppEntry(
                            label = info.label?.toString()?.trim().orEmpty()
                                .ifEmpty { cn.packageName },
                            packageName = cn.packageName,
                            className = cn.className,
                            user = profile, profileSerial = serial
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Fallback: classic PackageManager query
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            for (ri in pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)) {
                if (ri.activityInfo.packageName == ctx.packageName) continue
                apps.add(
                    AppEntry(
                        label = ri.loadLabel(pm).toString(),
                        packageName = ri.activityInfo.packageName,
                        className = ri.activityInfo.name,
                        user = Process.myUserHandle()
                    )
                )
            }
        }
        val sorted = apps
            .distinctBy { it.component }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        cached = sorted
        return sorted
    }

    /**
     * Icon fallback chain — every step exception-safe, density-correct:
     *  1. LauncherApps activity icon at the display density
     *     (v0.1 passed density 0, which yields blank/tiny icons on many OEMs)
     *  2. PackageManager activity icon
     *  3. PackageManager application icon
     *  4. null -> caller draws a letter avatar (never a blank cell)
     */
    fun icon(ctx: Context, entry: AppEntry): Drawable? {
        val cacheKey = entry.component + "|" + entry.user.hashCode()
        // Hand out a fresh instance per caller: rendering mutates bounds,
        // and binds run on multiple threads (shared instance = race).
        drawableCache.get(cacheKey)?.let {
            return it.constantState?.newDrawable(ctx.resources)?.mutate() ?: it
        }
        val found = loadIcon(ctx, entry)
        if (found != null) {
            drawableCache.put(cacheKey, found)
            return found.constantState?.newDrawable(ctx.resources)?.mutate() ?: found
        }
        return null
    }

    private fun loadIcon(ctx: Context, entry: AppEntry): Drawable? {
        val density = ctx.resources.displayMetrics.densityDpi
        try {
            val launcherApps = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val info = launcherApps.getActivityList(entry.packageName, entry.user)
                .firstOrNull { it.componentName.className == entry.className }
                ?: launcherApps.getActivityList(entry.packageName, entry.user).firstOrNull()
            info?.getBadgedIcon(density)?.let { return it }
        } catch (_: Exception) { /* fall through */ }
        if (entry.user != Process.myUserHandle()) return null
        try {
            return ctx.packageManager.getActivityIcon(entry.componentName())
        } catch (_: Exception) { /* fall through */ }
        return try {
            ctx.packageManager.getApplicationIcon(entry.packageName)
        } catch (_: Exception) {
            null
        }
    }

    /** Android app shortcuts (long-press actions), empty when unsupported. */
    fun shortcuts(ctx: Context, entry: AppEntry): List<ShortcutInfo> {
        return try {
            val launcherApps = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            if (!launcherApps.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery()
                .setPackage(entry.packageName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            (launcherApps.getShortcuts(query, entry.user) ?: emptyList())
                .filter { it.isEnabled }
                .sortedBy { it.rank }
                .take(5)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun startShortcut(ctx: Context, shortcut: ShortcutInfo): Boolean {
        return try {
            val launcherApps = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            launcherApps.startShortcut(shortcut, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launch(ctx: Context, entry: AppEntry): Boolean {
        return try {
            val launcherApps = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            launcherApps.startMainActivity(entry.componentName(), entry.user, null, null)
            true
        } catch (_: Exception) {
            if (entry.user != Process.myUserHandle()) return false
            try {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = entry.componentName()
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
                ctx.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
