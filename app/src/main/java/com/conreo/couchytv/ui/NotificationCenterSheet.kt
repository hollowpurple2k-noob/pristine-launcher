package com.conreo.couchytv.ui

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.conreo.couchytv.notifications.NotificationFeed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun notificationAccessEnabled(context: android.content.Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    return enabled.contains(context.packageName)
}

@Composable
fun NotificationCenterSheet(
    accent: Color,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val enabled = notificationAccessEnabled(context)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            colors = SurfaceDefaults.colors(containerColor = Color(0xF21B1E24)),
            modifier = Modifier.width(680.dp),
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Notification centre", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                if (!enabled) {
                    Text(
                        "Enable notification access in Android settings to show notifications here. Access is optional.",
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Surface(
                        onClick = onOpenSettings,
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                        colors = ClickableSurfaceDefaults.colors(containerColor = accent.copy(alpha = 0.2f), focusedContainerColor = accent.copy(alpha = 0.35f)),
                    ) {
                        Text("Open notification access settings", color = Color.White, modifier = Modifier.padding(14.dp))
                    }
                } else if (NotificationFeed.items.isEmpty()) {
                    Text("You're all caught up.", color = Color.White.copy(alpha = 0.7f))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NotificationFeed.items, key = { it.key }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                colors = SurfaceDefaults.colors(containerColor = Color.White.copy(alpha = 0.07f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row {
                                        Text(item.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postedAt)),
                                            color = Color.White.copy(alpha = 0.5f),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                    if (item.message.isNotBlank()) {
                                        Text(item.message, color = Color.White.copy(alpha = 0.75f))
                                    }
                                    Text(item.packageName, color = Color.White.copy(alpha = 0.4f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Surface(
                        onClick = { NotificationFeed.clear() },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                        colors = ClickableSurfaceDefaults.colors(containerColor = accent.copy(alpha = 0.18f), focusedContainerColor = accent.copy(alpha = 0.32f)),
                    ) {
                        Text("Clear launcher list", color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
                Surface(onClick = onDismiss, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)), colors = ClickableSurfaceDefaults.colors(containerColor = Color.White.copy(alpha = 0.08f), focusedContainerColor = Color.White.copy(alpha = 0.2f))) {
                    Text("Close", color = Color.White, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}
