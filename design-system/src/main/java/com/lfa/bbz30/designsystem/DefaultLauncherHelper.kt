package com.lfa.bbz30.designsystem

import android.app.Activity
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.provider.Settings
import android.view.View

/**
 * Exact screen-space origin rectangle of an App Icon or Active Frame Window Card,
 * driving iPhone/iOS-style front-facing spring zoom transitions for BOTH BlackBerry
 * native apps and external Android / Samsung applications!
 */
data class Z30LaunchOrigin(
    val leftPx: Int = -1,
    val topPx: Int = -1,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val isFromWindowCard: Boolean = false
) {
    val hasValidBounds: Boolean
        get() = widthPx > 8 && heightPx > 8 && leftPx >= 0 && topPx >= 0

    fun centerX(screenW: Float): Float =
        if (hasValidBounds) (leftPx + widthPx * 0.5f) else screenW * 0.5f

    fun centerY(screenH: Float): Float =
        if (hasValidBounds) (topPx + heightPx * 0.5f) else screenH * 0.5f
}

object DefaultLauncherHelper {

    fun isDefaultHomeLauncher(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                }
            }
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun currentHomeLauncherLabel(context: Context): String {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            resolved?.loadLabel(context.packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: "Sistema"
        }.getOrDefault("Sistema")
    }

    fun createRoleHomeRequestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return runCatching {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                } else {
                    null
                }
            }.getOrNull()
        }
        return null
    }

    fun openHomeSettings(context: Context) {
        val primary = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(primary)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    private fun Context.findActivity(): Activity? {
        if (this is Activity) return this
        var cur: Context? = this
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
    }

    /**
     * Launches any external Android or Samsung app with a pure centered frontal iPhone zoom
     * (`R.anim.ios_front_open_enter` / `R.anim.ios_front_open_exit` with 50%/50% center pivot and
     * ZERO lateral `<translate>`), honoring Task-level transitions (`TRANSIT_OPEN` & `TRANSIT_TO_FRONT`)
     * on Android 14–17 / Samsung One UI!
     */
    @Suppress("DEPRECATION")
    fun launchPackage(
        context: Context,
        packageName: String,
        activityName: String? = null,
        origin: Z30LaunchOrigin? = null
    ): Boolean {
        return runCatching {
            val intent = if (!activityName.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } ?: return false

            val hostActivity = context.findActivity()
            val launchCtx = hostActivity ?: context
            val customOpts = runCatching {
                ActivityOptions.makeCustomAnimation(
                    launchCtx,
                    R.anim.ios_front_open_enter,
                    R.anim.ios_front_open_exit
                )
            }.getOrNull()

            if (customOpts != null) {
                launchCtx.startActivity(intent, customOpts.toBundle())
                hostActivity?.overridePendingTransition(
                    R.anim.ios_front_open_enter,
                    R.anim.ios_front_open_exit
                )
                return true
            }

            launchCtx.startActivity(intent)
            hostActivity?.overridePendingTransition(
                R.anim.ios_front_open_enter,
                R.anim.ios_front_open_exit
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Launches an Android/Samsung package requesting floating Multi-Window / Pop-Up window bounds
     * (supported on Samsung One UI / Galaxy Z Fold & freeform Android tablets), safely falling back
     * to standard launch if the OS declines freeform windowing.
     */
    fun launchPackageFreeformWindow(
        context: Context,
        packageName: String,
        activityName: String? = null
    ): Boolean {
        val intent = runCatching {
            if (!activityName.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
            }
        }.getOrNull() ?: return launchPackage(context, packageName, activityName)

        val dm = context.resources.displayMetrics
        val sw = dm.widthPixels.coerceAtLeast(600)
        val sh = dm.heightPixels.coerceAtLeast(800)
        val isWide = (sw / dm.density) >= 580f
        val winW = if (isWide) (sw * 0.72f).toInt() else (sw * 0.88f).toInt()
        val winH = if (isWide) (sh * 0.76f).toInt() else (sh * 0.70f).toInt()
        val left = ((sw - winW) / 2).coerceAtLeast(16)
        val top = ((sh - winH) / 2).coerceAtLeast(48)
        val bounds = Rect(left, top, left + winW, top + winH)

        // Attempt 1: Freeform WindowingMode (5 = WINDOWING_MODE_FREEFORM) + bounds
        val launchedFreeform = runCatching {
            val opts = ActivityOptions.makeBasic().setLaunchBounds(bounds)
            runCatching {
                val m = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                m.invoke(opts, 5)
            }
            context.startActivity(intent, opts.toBundle())
            true
        }.getOrDefault(false)
        if (launchedFreeform) return true

        // Attempt 2: Bounds-only launch
        val launchedBounds = runCatching {
            val opts = ActivityOptions.makeBasic().setLaunchBounds(bounds)
            context.startActivity(intent, opts.toBundle())
            true
        }.getOrDefault(false)
        if (launchedBounds) return true

        return launchPackage(context, packageName, activityName)
    }

    fun launchHomeLauncherPackage(context: Context, packageName: String): Boolean {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = context.packageManager.resolveActivity(homeIntent, 0)
            if (resolved != null) {
                context.startActivity(homeIntent)
                true
            } else {
                launchPackage(context, packageName)
            }
        }.getOrDefault(false)
    }
}
