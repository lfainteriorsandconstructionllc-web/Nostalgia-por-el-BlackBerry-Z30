package com.lfa.bbz30

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lfa.bbz30.browser.PlayBookBridgeScreen
import com.lfa.bbz30.browser.PlayBookBrowserShellScreen
import com.lfa.bbz30.browser.PlayBookDocsToGoScreen
import com.lfa.bbz30.browser.PlayBookPrintToGoScreen
import com.lfa.bbz30.browser.PlayBookVideoCameraScreen
import com.lfa.bbz30.browser.PlayBookWeatherScreen
import com.lfa.bbz30.browser.PlayBookWorldScreen
import com.lfa.bbz30.calculator.Z30CalculatorScreen
import com.lfa.bbz30.calendar.Z30CalendarScreen
import com.lfa.bbz30.clock.Z30ClockScreen
import com.lfa.bbz30.contacts.Z30ContactsPhoneScreen
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Theme
import com.lfa.bbz30.designsystem.R as DesignR
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.files.Z30FileManagerScreen
import com.lfa.bbz30.hub.BB10HubRepository
import com.lfa.bbz30.hub.Z30HubScreen
import com.lfa.bbz30.launcher.Z30ShellHost
import com.lfa.bbz30.media.Z30MediaScreen
import com.lfa.bbz30.remember.Z30RememberScreen
import com.lfa.bbz30.settings.Z30QuickSettingsPanel

class MainActivity : ComponentActivity() {
    private var requestedApp by mutableStateOf<Z30AppId?>(null)
    private var homeGestureNonce by mutableIntStateOf(0)
    private var externalReturnNonce by mutableIntStateOf(0)

    private fun extractRequestedApp(intent: Intent?): Z30AppId? {
        return intent?.getStringExtra("open_app")
            ?.let { runCatching { Z30AppId.valueOf(it.uppercase()) }.getOrNull() }
    }

    private fun requestMaxDisplayRefreshRate120Hz() {
        runCatching {
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val maxRate = disp.supportedModes.maxOfOrNull { it.refreshRate } ?: return
            if (maxRate >= 90f) {
                window.attributes = window.attributes.apply {
                    preferredRefreshRate = maxRate
                }
            }
        }
    }

    private fun applySingleBlackBerryStatusBarMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        // Hide BOTH statusBars and navigationBars in Immersive Sticky mode so bottom-edge
        // upward swipes slide our PlayBook/BB10 bezel & tray up 1:1 instead of triggering Samsung One UI Home!
        controller.hide(WindowInsetsCompat.Type.systemBars())

        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
        )
        applySingleBlackBerryStatusBarMode()
        requestMaxDisplayRefreshRate120Hz()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                DesignR.anim.ios_front_close_enter,
                DesignR.anim.ios_front_close_exit
            )
            overrideActivityTransition(
                OVERRIDE_TRANSITION_CLOSE,
                DesignR.anim.ios_front_open_enter,
                DesignR.anim.ios_front_open_exit
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            if (insets.isVisible(WindowInsetsCompat.Type.statusBars())) {
                WindowCompat.getInsetsController(window, view)
                    .hide(WindowInsetsCompat.Type.statusBars())
            }
            insets
        }
        requestedApp = extractRequestedApp(intent)
        setContent {
            val ctx = applicationContext
            LaunchedEffect(ctx) {
                BB10HubRepository.initialize(ctx)
            }
            val hubMessages by BB10HubRepository.messages.collectAsState()
            val liveUnreadCount = remember(hubMessages) {
                hubMessages.count { !it.isArchived && it.isUnread }
            }
            val liveAppSnippets = remember(hubMessages) {
                val map = HashMap<String, Pair<String, String>>()
                hubMessages
                    .asSequence()
                    .filter { !it.isArchived }
                    .sortedByDescending { it.timestampMillis }
                    .forEach { msg ->
                        val snippet = msg.sender to msg.preview.ifBlank { msg.subject }
                        msg.packageName?.lowercase()?.takeIf { it.isNotBlank() }?.let { pkgKey ->
                            map.putIfAbsent(pkgKey, snippet)
                        }
                        msg.accountLabel.lowercase().takeIf { it.isNotBlank() }?.let { lblKey ->
                            map.putIfAbsent(lblKey, snippet)
                        }
                    }
                map
            }

            BB10Theme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BB10Colors.CanvasBlack)
                ) {
                    Z30ShellHost(
                        initialApp = requestedApp,
                        homeGestureNonce = homeGestureNonce,
                        externalReturnNonce = externalReturnNonce,
                        unreadHubCount = liveUnreadCount,
                        liveAppSnippets = liveAppSnippets,
                        hubContent = { isPeek, onClose ->
                            Z30HubScreen(onBack = onClose, isPeekOverlay = isPeek)
                        },
                        quickSettingsContent = { onDismiss, onOpenApp ->
                            Z30QuickSettingsPanel(onDismiss = onDismiss, onOpenApp = onOpenApp)
                        },
                        appContent = { appId, onMinimize, onSwitchApp ->
                            when (appId) {
                                Z30AppId.HUB -> Z30HubScreen(onBack = onMinimize, isPeekOverlay = false)
                                Z30AppId.BROWSER -> PlayBookBrowserShellScreen(onMinimize = onMinimize)
                                Z30AppId.CALCULATOR -> Z30CalculatorScreen(onBack = onMinimize)
                                Z30AppId.CLOCK -> Z30ClockScreen(onBack = onMinimize)
                                Z30AppId.REMEMBER -> Z30RememberScreen(onBack = onMinimize, initialVoiceMode = false)
                                Z30AppId.VOICE_NOTES -> Z30RememberScreen(onBack = onMinimize, initialVoiceMode = true)
                                Z30AppId.CALENDAR -> Z30CalendarScreen(onBack = onMinimize)
                                Z30AppId.FILE_MANAGER -> Z30FileManagerScreen(onBack = onMinimize)
                                Z30AppId.DOCS_TO_GO -> PlayBookDocsToGoScreen(onBack = onMinimize)
                                Z30AppId.PRINT_TO_GO -> PlayBookPrintToGoScreen(onBack = onMinimize)
                                Z30AppId.CONTACTS_PHONE -> Z30ContactsPhoneScreen(onBack = onMinimize, initialContactsMode = true)
                                Z30AppId.PHONE -> Z30ContactsPhoneScreen(onBack = onMinimize, initialContactsMode = false)
                                Z30AppId.PICTURES -> Z30MediaScreen(onBack = onMinimize, initialTabIndex = 1)
                                Z30AppId.MUSIC -> Z30MediaScreen(onBack = onMinimize, initialTabIndex = 0)
                                Z30AppId.VIDEOS -> Z30MediaScreen(onBack = onMinimize, initialTabIndex = 2)
                                Z30AppId.VIDEO_CAMERA -> PlayBookVideoCameraScreen(onBack = onMinimize)
                                Z30AppId.BLACKBERRY_WORLD -> PlayBookWorldScreen(
                                    onBack = onMinimize,
                                    onOpenApp = { target -> onSwitchApp(target) }
                                )
                                Z30AppId.WEATHER -> PlayBookWeatherScreen(onBack = onMinimize)
                                Z30AppId.BB_BRIDGE -> PlayBookBridgeScreen(
                                    onBack = onMinimize,
                                    onOpenApp = { target -> onSwitchApp(target) }
                                )
                                Z30AppId.SETTINGS -> Z30QuickSettingsPanel(
                                    onDismiss = onMinimize,
                                    onOpenApp = { target -> onSwitchApp(target) }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySingleBlackBerryStatusBarMode()
        window.decorView.postDelayed({ applySingleBlackBerryStatusBarMode() }, 160L)
        requestMaxDisplayRefreshRate120Hz()
        @Suppress("DEPRECATION")
        overridePendingTransition(
            DesignR.anim.ios_front_close_enter,
            DesignR.anim.ios_front_close_exit
        )
        externalReturnNonce++
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applySingleBlackBerryStatusBarMode()
        requestMaxDisplayRefreshRate120Hz()
        window.decorView.postDelayed({ applySingleBlackBerryStatusBarMode() }, 180L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySingleBlackBerryStatusBarMode()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applySingleBlackBerryStatusBarMode()
        val explicitApp = extractRequestedApp(intent)
        if (explicitApp != null) {
            requestedApp = explicitApp
        } else {
            requestedApp = null
            @Suppress("DEPRECATION")
            overridePendingTransition(
                DesignR.anim.ios_front_close_enter,
                DesignR.anim.ios_front_close_exit
            )
            homeGestureNonce++
            externalReturnNonce++
        }
    }
}
