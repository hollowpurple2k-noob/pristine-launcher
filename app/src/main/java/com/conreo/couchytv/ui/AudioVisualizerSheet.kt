package com.conreo.couchytv.ui

import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import kotlin.math.sqrt

/** Explicitly opt-in system-output spectrum. It runs only while this panel is open. */
@Composable
fun AudioVisualizerSheet(accent: Color, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var unavailable by remember { mutableStateOf(false) }
    val levels = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.04f) } } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }

    DisposableEffect(allowed) {
        var visualizer: Visualizer? = null
        if (allowed) {
            try {
                val capture = Visualizer(0)
                visualizer = capture
                capture.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(512)
                capture.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        if (fft == null || fft.isEmpty()) return
                        val values = FloatArray(levels.size)
                        for (i in values.indices) {
                            val bin = (i + 1).coerceAtMost((fft.size / 2) - 1)
                            val real = fft[bin * 2].toInt()
                            val imaginary = fft[bin * 2 + 1].toInt()
                            values[i] = (sqrt((real * real + imaginary * imaginary).toFloat()) / 72f).coerceIn(0.04f, 1f)
                        }
                        Handler(Looper.getMainLooper()).post {
                            values.forEachIndexed { index, value -> levels[index] = value }
                        }
                    }
                }, (Visualizer.getMaxCaptureRate() / 3).coerceAtLeast(1), false, true)
                capture.enabled = true
            } catch (_: Throwable) {
                unavailable = true
                runCatching { visualizer?.release() }
                visualizer = null
            }
        }
        onDispose {
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), colors = SurfaceDefaults.colors(containerColor = Color(0xF21B1E24)), modifier = Modifier.width(640.dp)) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Audio visualiser", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Live system-output spectrum • active only while this panel is open",
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.62f))
                Row(
                    Modifier.fillMaxWidth().height(170.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    levels.forEach { level ->
                        Box(
                            Modifier.weight(1f).height((level * 150f + 5f).dp)
                                .background(accent.copy(alpha = 0.55f + level * 0.45f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        )
                    }
                }
                if (!allowed) {
                    Text("Audio permission is needed to analyse the device output. The microphone is not recorded or saved.",
                        color = Color.White.copy(alpha = 0.7f))
                    Button(onClick = { permission.launch(android.Manifest.permission.RECORD_AUDIO) }) {
                        Text("Enable visualiser")
                    }
                } else if (unavailable) {
                    Text("This TV does not expose an output visualiser session.", color = Color.White.copy(alpha = 0.7f))
                }
                Button(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}
