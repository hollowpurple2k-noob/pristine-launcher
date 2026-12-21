package com.conreo.couchytv.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateListOf

data class CouchyNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val message: String,
    val postedAt: Long,
)

object NotificationFeed {
    val items = mutableStateListOf<CouchyNotification>()

    fun add(item: CouchyNotification) {
        items.removeAll { it.key == item.key }
        items.add(0, item)
        while (items.size > 30) items.removeAt(items.lastIndex)
    }

    fun remove(key: String) {
        items.removeAll { it.key == key }
    }

    fun clear() = items.clear()
}

/** Optional listener. Nothing is collected until the user enables notification access in Android settings. */
class CouchyNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && message.isBlank()) return
        NotificationFeed.add(
            CouchyNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title.ifBlank { sbn.packageName },
                message = message,
                postedAt = sbn.postTime,
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NotificationFeed.remove(sbn.key)
    }
}
