package com.os8a.launcher.data

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.os8a.launcher.model.OsNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationBridge : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        syncActive()
    }

    override fun onListenerDisconnected() {
        instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncActive()
    }

    private fun syncActive() {
        val current = runCatching { activeNotifications }.getOrNull() ?: return
        val pm = packageManager
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val mapped = current
            .asSequence()
            .filter { sbn ->
                val flags = sbn.notification?.flags ?: 0
                (flags and Notification.FLAG_GROUP_SUMMARY) == 0 &&
                    sbn.packageName != packageName
            }
            .sortedByDescending { it.postTime }
            .take(25)
            .mapNotNull { sbn ->
                val notification = sbn.notification ?: return@mapNotNull null
                val extras = notification.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                val appName = runCatching {
                    val ai = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(sbn.packageName.substringAfterLast('.'))
                intents[sbn.key] = notification.contentIntent
                OsNotification(
                    key = sbn.key,
                    appName = appName,
                    title = title.ifEmpty { appName },
                    text = text,
                    timeLabel = timeFmt.format(Date(sbn.postTime)),
                    packageName = sbn.packageName
                )
            }
            .toList()

        // Drop stale PendingIntent references so memory stays tiny
        val activeKeys = mapped.map { it.key }.toSet()
        intents.keys.retainAll(activeKeys)
        _notifications.value = mapped
    }

    companion object {
        private var instance: NotificationBridge? = null
        private val intents = HashMap<String, PendingIntent?>()
        private val _notifications = MutableStateFlow<List<OsNotification>>(emptyList())
        val notifications: StateFlow<List<OsNotification>> = _notifications.asStateFlow()

        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, NotificationBridge::class.java).flattenToString()
            return enabled.contains(target) || enabled.contains(context.packageName)
        }

        fun openAccessSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        fun openNotification(context: Context, key: String, fallbackPackage: String) {
            val pending = intents[key]
            val opened = runCatching {
                if (pending != null) {
                    pending.send()
                    true
                } else false
            }.getOrDefault(false)
            if (!opened) {
                runCatching {
                    val launch = context.packageManager.getLaunchIntentForPackage(fallbackPackage)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launch)
                    }
                }
            }
        }

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
            intents.remove(key)
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun clearAll() {
            runCatching { instance?.cancelAllNotifications() }
            intents.clear()
            _notifications.value = emptyList()
        }
    }
}
