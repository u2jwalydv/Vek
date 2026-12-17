package com.ujjwal.vek

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ujjwal.vek.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class UpdateInfo(
    val latestVersion: String,
    val downloadUrl: String
)

suspend fun checkForVekUpdate(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://api.github.com/repos/u2jwalydv/Vek/releases/latest")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 5000
        conn.readTimeout = 5000

        if (conn.responseCode == 200) {
            val response = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val tagName = json.optString("tag_name", "").removePrefix("v").trim()
            val htmlUrl = json.optString("html_url", "https://github.com/u2jwalydv/Vek/releases/latest")

            if (tagName.isNotEmpty() && tagName != currentVersion) {
                return@withContext UpdateInfo(latestVersion = tagName, downloadUrl = htmlUrl)
            }
        }
        null
    } catch (e: Exception) {
        null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }

        setContent {
            VekTheme {
                var showSplash by remember { mutableStateOf(true) }
                var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    delay(1500)
                    showSplash = false
                    updateInfo = checkForVekUpdate(currentVersion)
                }

                Crossfade(targetState = showSplash, animationSpec = tween(500), label = "splash") { splash ->
                    if (splash) SplashScreen() else VekMainApp(userName = "Ujjwal")
                }

                updateInfo?.let { info ->
                    AlertDialog(
                        onDismissRequest = { updateInfo = null },
                        containerColor = CardDark,
                        title = {
                            Text(
                                text = "New Update Available! 🚀",
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        },
                        text = {
                            Text(
                                text = "Vek v${info.latestVersion} aa gaya hai! Naye features aur improvements ke liye abhi update karo.",
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
                                    context.startActivity(intent)
                                    updateInfo = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldPrimary,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text("Download Now", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateInfo = null }) {
                                Text("Later", color = TextSecondary)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SplashScreen() {
    val scale = remember { Animatable(0.7f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f))
        alpha.animateTo(1f, animationSpec = tween(800))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher),
                contentDescription = "Vek Logo",
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale.value)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "VEK",
                color = GoldPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
                modifier = Modifier.alpha(alpha.value)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Crafted by Ujjwal",
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.alpha(alpha.value)
            )
        }
    }
}

data class AlarmItem(
    val id: Int,
    val time: String,
    val period: String,
    val label: String,
    val mission: String,
    val isEnabled: Boolean
)

enum class VekTab(val label: String, val icon: ImageVector) {
    Alarm("Alarm", Icons.Default.Alarm),
    Study("Study", Icons.Default.Timer),
    Sleep("Sleep", Icons.Default.Bedtime),
    Morning("Morning", Icons.Default.WbSunny),
    Report("Report", Icons.Default.BarChart)
}

fun getDynamicGreeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }
    return "$greeting, $name!"
}

@Composable
fun VekMainApp(userName: String) {
    var selectedTab by remember { mutableStateOf(VekTab.Alarm) }

    Scaffold(
        containerColor = AmoledBlack,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0A0A0A)) {
                VekTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) GoldPrimary else TextSecondary
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                color = if (isSelected) GoldPrimary else TextSecondary,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color(0xFF261F0E)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Crossfade(targetState = selectedTab, animationSpec = tween(250), label = "tabs") { tab ->
                when (tab) {
                    VekTab.Alarm -> AlarmTabScreen(userName)
                    VekTab.Study -> StudyTabScreen()
                    VekTab.Sleep -> PlaceholderTabScreen("Sleep Tracker", "Snore detection & 90-min sleep calculator coming in next update.")
                    VekTab.Morning -> MorningTabScreen(userName)
                    VekTab.Report -> PlaceholderTabScreen("Stats & Reports", "Weekly wake-up accuracy and study hours synced with your Gmail.")
                }
            }
        }
    }
}

@Composable
fun AlarmTabScreen(userName: String) {
    var alarms by remember {
        mutableStateOf(
            listOf(
                AlarmItem(1, "05:30", "AM", "Morning Study", "Math (3 Hard)", true),
                AlarmItem(2, "06:30", "AM", "Revision Routine", "Shake (40x)", false)
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text(text = getDynamicGreeting(userName), color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(text = "Crafted by Ujjwal • Vek v1.0", color = TextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))
        }

        items(alarms, key = { it.id }) { alarm ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, if (alarm.isEnabled) GoldBorder else Color.DarkGray, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(text = alarm.time, color = TextPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = alarm.period, color = GoldSoft, fontSize = 14.sp, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Text(text = alarm.label, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mission: ${alarm.mission}",
                        color = GoldPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF261F0E))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = { checked ->
                        alarms = alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = GoldPrimary
                    )
                )
            }
        }
    }
}

@Composable
fun StudyTabScreen() {
    var seconds by remember { mutableStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000)
            seconds++
        }
    }

    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    val formatted = String.format("%02d:%02d:%02d", hrs, mins, secs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Focus Stopwatch", color = GoldPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(CardDark)
                .border(3.dp, GoldPrimary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = formatted, color = TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = { isRunning = !isRunning },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black)
            ) {
                Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    isRunning = false
                    seconds = 0L
                }
            ) {
                Text("Reset", color = GoldPrimary)
            }
        }
    }
}

@Composable
fun MorningTabScreen(userName: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(text = getDynamicGreeting(userName), color = GoldPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Daily checklist, mood check-in & streak hub.", color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
fun PlaceholderTabScreen(title: String, desc: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(desc, color = TextSecondary, fontSize = 14.sp)
    }
}
