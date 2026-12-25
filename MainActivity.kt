package com.example.batterymonitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

private val Ink = Color(0xFF171936)
private val Purple = Color(0xFF7040F5)
private val Blue = Color(0xFF159DEB)
private val Green = Color(0xFF19B96B)
private val Muted = Color(0xFF777B91)
private val Page = Color(0xFFF7F7FC)

data class BatterySnapshot(
    val level: Int = 0,
    val temperature: Float = 0f,
    val voltage: Float = 0f,
    val currentMa: Int? = null,
    val status: String = "Unknown",
    val health: String = "Unknown"
)

class MainActivity : ComponentActivity() {
    private var snapshot by mutableStateOf(BatterySnapshot())
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f
            val statusCode = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val healthCode = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
            val status = when (statusCode) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
                else -> "Unknown"
            }
            val health = when (healthCode) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Unknown"
            }
            val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
            val current = runCatching {
                val value = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                if (value == Int.MIN_VALUE) null else value / 1000
            }.getOrNull()
            snapshot = BatterySnapshot(
                level = (level * 100 / scale).coerceIn(0, 100),
                temperature = temp,
                voltage = voltage,
                currentMa = current,
                status = status,
                health = health
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        setContent { BatteryApp(snapshot) }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        super.onDestroy()
    }
}

@Composable
fun BatteryApp(data: BatterySnapshot) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Page)) {
        Column(
            Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                Text("ϟ", color = Purple, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Text("Battery Monitor", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("⚙", color = Ink, fontSize = 25.sp)
            }
            SummaryCard(data)
            HistoryCard(
                title = "Battery Temperature",
                value = if (data.temperature > 0) "%.1f °C".format(data.temperature) else "-- °C",
                color = Purple,
                unit = "°C",
                values = listOf(31.2f, 31.2f, 31.3f, 30.6f, 30.6f, 31.1f, 32.0f, 32.5f, 33.6f, 34.0f, 34.0f, 34.5f)
            )
            val watts = if (data.voltage > 0 && data.currentMa != null)
                data.voltage * kotlin.math.abs(data.currentMa) / 1000f else 0f
            HistoryCard(
                title = "Charging Power",
                value = if (watts > 0) "%.1f W".format(watts) else "-- W",
                color = Blue,
                unit = "W",
                values = listOf(2f, 3f, 4f, 9f, 14f, 15f, 12f, 7f, 3f, 8f, 14f, 18f)
            )
            Text("Live readings are provided by Android. Historical lines are demo placeholders in this starter build.",
                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround) {
                Text("⌂  Home", color = Purple, fontWeight = FontWeight.Bold)
                Text("◷  History", color = Muted)
                Text("▥  Stats", color = Muted)
                Text("ⓘ  About", color = Muted)
            }
        }
    }
}

@Composable
fun SummaryCard(data: BatterySnapshot) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("${data.level}%", color = Ink, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1.5f)) {
                    Text("●  ${data.status}", color = Green, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Battery level", color = Muted, fontSize = 14.sp)
                }
            }
            HorizontalDivider(color = Color(0xFFE9E9F1), modifier = Modifier.padding(vertical = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniMetric("Temp", if (data.temperature > 0) "%.1f°C".format(data.temperature) else "--", Purple)
                MiniMetric("Power", if (data.voltage > 0 && data.currentMa != null) "%.1fW".format(data.voltage * kotlin.math.abs(data.currentMa) / 1000f) else "--", Blue)
                MiniMetric("Current", data.currentMa?.let { "$it mA" } ?: "--", Green)
                MiniMetric("Health", data.health, Green)
            }
        }
    }
}

@Composable
fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun HistoryCard(title: String, value: String, color: Color, unit: String, values: List<Float>) {
    var range by remember { mutableStateOf("30m") }
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (unit == "W") "ϟ" else "♨", color = color, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(title, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("30m", "2h").forEach { option ->
                        FilterChip(
                            selected = range == option,
                            onClick = { range = option },
                            label = { Text(option) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.height(34.dp)) {
                            Text("☷  ⌄")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            listOf("4h", "8h", "24h").forEach {
                                DropdownMenuItem(text = { Text(it) }, onClick = { range = it; expanded = false })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(value, color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            SimpleChart(values, color, Modifier.fillMaxWidth().height(150.dp))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Average", if (unit == "W") "12.1 W" else "32.4 °C")
                Stat("Minimum", if (unit == "W") "0.0 W" else "30.6 °C")
                Stat("Maximum", if (unit == "W") "19.8 W" else "34.5 °C")
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SimpleChart(values: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val left = 8f
        val right = size.width - 8f
        val top = 8f
        val bottom = size.height - 18f
        val maxValue = max(values.maxOrNull() ?: 1f, 1f) * 1.12f
        val minValue = min(values.minOrNull() ?: 0f, 0f)
        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            drawLine(Color(0xFFE2E2EC), Offset(left, y), Offset(right, y), strokeWidth = 1.5f)
        }
        val path = Path()
        values.forEachIndexed { index, v ->
            val x = left + (right - left) * index / (values.size - 1).coerceAtLeast(1)
            val y = bottom - (v - minValue) / (maxValue - minValue).coerceAtLeast(1f) * (bottom - top)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        val last = values.last()
        val lastY = bottom - (last - minValue) / (maxValue - minValue).coerceAtLeast(1f) * (bottom - top)
        drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(right, lastY))
        drawCircle(color, radius = 5.dp.toPx(), center = Offset(right, lastY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
    }
}
