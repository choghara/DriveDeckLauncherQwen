package com.drivedeck.launcher.qwen

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NavNotificationListenerService : NotificationListenerService() {

    private val navPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.sygic.aura",
        "com.mapswithme.maps.pro"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!navPackages.contains(sbn.packageName)) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        if (title.contains("started", ignoreCase = true) ||
            title.contains("arrived", ignoreCase = true)) {
            NavStateManager.update("Navigation Active", "Tap to open map")
            return
        }

        if (title.isNotEmpty() || text.isNotEmpty()) {
            NavStateManager.update(title, text)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (navPackages.contains(sbn.packageName)) {
            NavStateManager.update("No active navigation", "Tap to open maps")
        }
    }
}
