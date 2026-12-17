package com.ujjwal.vek.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ujjwal.vek.service.AlarmService
import com.ujjwal.vek.ui.theme.*
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun MissionScreen(label: String, missionType: String, onComplete: () -> Unit) {
    val context = LocalContext.current

    val stopAlarm = {
        val stopIntent = Intent(context, AlarmService::class.java).apply {
            action = "STOP_ALARM"
        }
        context.startService(stopIntent)
        onComplete()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Alarm, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text(label, color = GoldPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Mission: $missionType", color = TextSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(28.dp))

        when {
            missionType.contains("Shake", ignoreCase = true) -> ShakeMissionContent(targetShakes = 25, onDone = stopAlarm)
            missionType.contains("Typing", ignoreCase = true) -> TypingMissionContent(onDone = stopAlarm)
            else -> MathMissionContent(totalQuestions = 3, onDone = stopAlarm)
        }
    }
}

@Composable
private fun MathMissionContent(totalQuestions: Int, onDone: () -> Unit) {
    var solved by remember { mutableStateOf(0) }
    var a by remember { mutableStateOf(Random.nextInt(12, 35)) }
    var b by remember { mutableStateOf(Random.nextInt(8, 28)) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Text("Solve ${totalQuestions - solved} question(s)", color = TextSecondary, fontSize = 13.sp)
    Spacer(Modifier.height(14.dp))
    Text("$a + $b = ?", color = TextPrimary, fontSize = 40.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = input,
        onValueChange = { input = it.filter { ch -> ch.isDigit() }; error = "" },
        label = { Text("Your Answer") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldPrimary,
            focusedLabelColor = GoldPrimary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
    if (error.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(error, color = Color(0xFFFF6B6B), fontSize = 13.sp)
    }
    Spacer(Modifier.height(20.dp))
    Button(
        onClick = {
            if (input.toIntOrNull() == a + b) {
                solved++
                input = ""
                if (solved >= totalQuestions) onDone()
                else {
                    a = Random.nextInt(12, 35)
                    b = Random.nextInt(8, 28)
                }
            } else {
                error = "Galat jawab! Dobara try karo."
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
        modifier = Modifier.fillMaxWidth(0.7f)
    ) {
        Text("Submit", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ShakeMissionContent(targetShakes: Int, onDone: () -> Unit) {
    val context = LocalContext.current
    var shakes by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShakeTime = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z) / (SensorManager.GRAVITY_EARTH * SensorManager.GRAVITY_EARTH))
                val now = System.currentTimeMillis()
                if (gForce > 2.2f && now - lastShakeTime > 250) {
                    lastShakeTime = now
                    shakes++
                    if (shakes >= targetShakes) onDone()
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Text("Phone ko zor se hilao!", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(16.dp))
    Text("$shakes / $targetShakes", color = GoldPrimary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))
    LinearProgressIndicator(
        progress = { (shakes.toFloat() / targetShakes).coerceIn(0f, 1f) },
        color = GoldPrimary,
        trackColor = CardDark,
        modifier = Modifier.fillMaxWidth(0.8f).height(8.dp)
    )
}

@Composable
private fun TypingMissionContent(onDone: () -> Unit) {
    val targetPhrase = "I am awake and focused today"
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Text("Ye line exact type karo:", color = TextSecondary, fontSize = 13.sp)
    Spacer(Modifier.height(8.dp))
    Text("\"$targetPhrase\"", color = GoldSoft, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = input,
        onValueChange = { input = it; error = "" },
        label = { Text("Type here") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldPrimary,
            focusedLabelColor = GoldPrimary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
    if (error.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(error, color = Color(0xFFFF6B6B), fontSize = 13.sp)
    }
    Spacer(Modifier.height(20.dp))
    Button(
        onClick = {
            if (input.trim().equals(targetPhrase, ignoreCase = true)) onDone()
            else error = "Exact phrase match nahi hua!"
        },
        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
        modifier = Modifier.fillMaxWidth(0.7f)
    ) {
        Text("Dismiss Alarm", fontWeight = FontWeight.Bold)
    }
}
