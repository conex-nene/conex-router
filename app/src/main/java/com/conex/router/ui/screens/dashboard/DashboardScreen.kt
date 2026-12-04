package com.conex.router.ui.screens.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.conex.router.data.ssh.RouterStats

@Composable
fun DashboardScreen(
    routerName: String,
    stats: RouterStats?,
    downHistory: List<Float>,
    upHistory: List<Float>,
    error: String?,
    onReboot: () -> Unit
) {
    var confirmReboot by remember { mutableStateOf(false) }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text("¿Reiniciar el router?") },
            text = { Text("Se perderá la conexión unos minutos.") },
            confirmButton = {
                TextButton(onClick = { confirmReboot = false; onReboot() }) { Text("Reiniciar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReboot = false }) { Text("Cancelar") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(routerName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (stats == null) {
            if (error == null) {
                Text("Leyendo datos del router…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("UPTIME", formatUptime(stats.uptimeSec), Modifier.weight(1f))
                StatCard("CARGA 1M", "%.2f".format(stats.load1), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PercentCard("CPU", stats.cpuPercent, Modifier.weight(1f))
                PercentCard("RAM", stats.ramPercent, Modifier.weight(1f))
                PercentCard("FLASH", stats.flashPercent, Modifier.weight(1f))
            }
            TrafficCard(stats, downHistory, upHistory)
            OutlinedButton(onClick = { confirmReboot = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Reiniciar router")
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun PercentCard(title: String, pct: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$pct%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            LinearProgressIndicator(
                progress = { pct.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = if (pct > 85) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TrafficCard(stats: RouterStats, down: List<Float>, up: List<Float>) {
    val downColor = MaterialTheme.colorScheme.primary
    val upColor = MaterialTheme.colorScheme.secondary
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TRÁFICO · br-lan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("↓ " + formatRate(stats.downBps), color = downColor, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("↑ " + formatRate(stats.upBps), color = upColor, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                val maxV = maxOf(1f, down.maxOrNull() ?: 0f, up.maxOrNull() ?: 0f)
                fun line(values: List<Float>, color: Color) {
                    if (values.size < 2) return
                    val path = Path()
                    values.forEachIndexed { i, v ->
                        val x = size.width * i / (values.size - 1)
                        val y = size.height - (v / maxV) * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color, style = Stroke(width = 4f))
                }
                line(down, downColor)
                line(up, upColor)
            }
        }
    }
}

private fun formatUptime(sec: Long): String {
    val d = sec / 86400
    val h = (sec % 86400) / 3600
    val m = (sec % 3600) / 60
    return "${d}d %02d:%02d".format(h, m)
}

private fun formatRate(bytesPerSec: Double): String {
    val bits = bytesPerSec * 8
    return when {
        bits >= 1_000_000 -> "%.1f Mbps".format(bits / 1_000_000)
        bits >= 1_000 -> "%.0f kbps".format(bits / 1_000)
        else -> "%.0f bps".format(bits)
    }
}
