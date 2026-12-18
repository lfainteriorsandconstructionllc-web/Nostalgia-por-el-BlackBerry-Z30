package com.lfa.bbz30.hub

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BB10NotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching { BB10HubRepository.initialize(applicationContext) }
        BB10HubRepository.setListenerConnected(true)
        try {
            activeNotifications?.forEach { sbn ->
                sbnToHubMessage(sbn)?.let { BB10HubRepository.upsertLiveNotification(it) }
            }
        } catch (_: Throwable) {
            // Safe ignore during system bind
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        BB10HubRepository.setListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        try {
            runCatching { BB10HubRepository.initialize(applicationContext) }
            sbnToHubMessage(sbn)?.let { BB10HubRepository.upsertLiveNotification(it) }
        } catch (_: Throwable) {
            // Never crash system notification listener
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        try {
            BB10HubRepository.removeLiveNotification(sbn.key)
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    @Suppress("DEPRECATION")
    private fun sbnToHubMessage(sbn: StatusBarNotification): HubMessage? {
        if (sbn.packageName == packageName) return null
        val notification = sbn.notification ?: return null
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        if (title.isEmpty() && text.isEmpty() && bigText.isEmpty()) return null

        val appName = resolveAppLabel(sbn.packageName)
        val sourceType = classifySource(sbn.packageName, notification.category)
        val fullBody = when {
            bigText.isNotEmpty() -> bigText
            text.isNotEmpty() -> text
            else -> title
        }
        val preview = text.ifEmpty { fullBody.lineSequence().firstOrNull().orEmpty() }
        val sender = title.ifEmpty { appName }
        val subject = subText.ifEmpty { "Notificación de $appName" }
        val highPrio = notification.priority >= Notification.PRIORITY_HIGH

        return HubMessage(
            id = "live-${sbn.key.hashCode()}",
            notificationKey = sbn.key,
            sender = sender,
            senderAddress = appName,
            subject = subject,
            preview = preview,
            body = fullBody,
            timestampMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
            sourceType = sourceType,
            accountLabel = appName,
            isUnread = true,
            isHighPriority = highPrio,
            isLiveNotification = true,
            packageName = sbn.packageName
        )
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Throwable) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun classifySource(pkg: String, category: String?): HubSourceType {
        val lower = pkg.lowercase()
        return when {
            lower.contains("whatsapp") -> HubSourceType.WHATSAPP
            lower.contains("bbm") -> HubSourceType.BBM
            lower.contains("gmail") -> HubSourceType.PERSONAL_EMAIL
            category == Notification.CATEGORY_EMAIL ||
                lower.contains("mail") ||
                lower.contains("outlook") -> HubSourceType.CORPORATE_EMAIL

            category == Notification.CATEGORY_CALL ||
                lower.contains("dialer") ||
                lower.contains("telecom") ||
                lower.contains("incallui") -> HubSourceType.MISSED_CALL

            category == Notification.CATEGORY_MESSAGE ||
                lower.contains("messaging") ||
                lower.contains("mms") ||
                lower.contains("sms") -> HubSourceType.SMS

            category == Notification.CATEGORY_SOCIAL ||
                lower.contains("instagram") ||
                lower.contains("facebook") ||
                lower.contains("telegram") ||
                lower.contains("twitter") ||
                lower.contains("youtube") ||
                lower.contains("tiktok") -> HubSourceType.SOCIAL

            else -> HubSourceType.LIVE_NOTIFICATION
        }
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return false
                val target = ComponentName(context, BB10NotificationListenerService::class.java)
                val targetFlat = target.flattenToString()
                val targetShort = target.flattenToShortString()
                flat.split(':').any { entry ->
                    entry.equals(targetFlat, ignoreCase = true) ||
                        entry.equals(targetShort, ignoreCase = true) ||
                        entry.contains(BB10NotificationListenerService::class.java.simpleName)
                }
            } catch (_: Throwable) {
                false
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                try {
                    val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                } catch (_: Throwable) {
                    // Safe no-op
                }
            }
        }
    }
}
