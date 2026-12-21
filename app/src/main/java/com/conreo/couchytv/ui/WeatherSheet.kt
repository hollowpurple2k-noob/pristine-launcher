package com.conreo.couchytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.conreo.couchytv.data.WeatherNow
import com.conreo.couchytv.data.WeatherRepository
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.produceState
import kotlinx.coroutines.withContext

@Composable
fun WeatherSheet(
    currentCity: String,
    enabled: Boolean,
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var city by remember(currentCity) { mutableStateOf(currentCity) }
    var refresh by remember { mutableStateOf(0) }
    val result by produceState<WeatherNow?>(null, city, refresh) {
        value = if (city.isBlank()) null else withContext(Dispatchers.IO) { WeatherRepository.fetch(city) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            colors = SurfaceDefaults.colors(containerColor = Color(0xF21B1E24)),
            modifier = Modifier.width(520.dp),
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ambient weather", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Enter a city. Weather is fetched from Open-Meteo only while enabled.", color = Color.White.copy(alpha = 0.68f))
                BasicTextField(
                    value = city,
                    onValueChange = { city = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    modifier = Modifier.fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (city.isEmpty()) Text("City name", color = Color.White.copy(alpha = 0.4f))
                        inner()
                    },
                )
                if (result != null) {
                    Text(result!!.city + "  ·  " + result!!.temperatureC + "°C  ·  " + result!!.description,
                        color = Color.White, style = MaterialTheme.typography.titleMedium)
                } else if (city.isNotBlank()) {
                    Text("No weather result yet. Check the city spelling and connection.", color = Color.White.copy(alpha = 0.55f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { refresh++ }) { Text("Refresh") }
                    Button(onClick = { onSave(city.trim(), true); onDismiss() }, enabled = city.isNotBlank()) { Text("Enable") }
                    Button(onClick = { onSave(city.trim(), false); onDismiss() }) { Text("Off") }
                }
            }
        }
    }
}
