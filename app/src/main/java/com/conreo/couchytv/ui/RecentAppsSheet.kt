package com.conreo.couchytv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.compose.runtime.Composable
import com.conreo.couchytv.data.AppEntry

/** D-pad friendly, in-memory recent-launch switcher. History is persisted in LauncherConfig. */
@Composable
fun RecentAppsSheet(
    apps: List<AppEntry>,
    accent: Color,
    onLaunch: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            colors = SurfaceDefaults.colors(containerColor = Color(0xF21B1E24)),
            modifier = Modifier.width(620.dp),
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Recent apps", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                if (apps.isEmpty()) {
                    Text("Apps you launch will appear here.", color = Color.White.copy(alpha = 0.68f))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(apps, key = { it.pkg }) { app ->
                            Surface(
                                onClick = { onLaunch(app) },
                                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                                colors = ClickableSurfaceDefaults.colors(containerColor = Color.White.copy(alpha = 0.07f), focusedContainerColor = Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (app.icon != null) {
                                        Image(app.icon, contentDescription = null, modifier = Modifier.size(42.dp))
                                    } else {
                                        Spacer(Modifier.size(42.dp))
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(app.label, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                        Text(app.pkg, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(containerColor = accent.copy(alpha = 0.18f), focusedContainerColor = accent.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Close", color = Color.White, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}
