package com.ujjwal.vek

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.ujjwal.vek.data.AlarmItem
import com.ujjwal.vek.data.AlarmStorage
import com.ujjwal.vek.data.UserCloudRepository
import com.ujjwal.vek.data.UserProfile
import com.ujjwal.vek.ui.screens.FriendsScreen
import com.ujjwal.vek.ui.screens.MissionScreen
import com.ujjwal.vek.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class UpdateInfo(val latestVersion: String, val downloadUrl: String)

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
                return@withContext UpdateInfo(tagName, htmlUrl)
            }
        }
        null
    } catch (_: Exception) {
        null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0"
        } catch (_: Exception) {
            "2.0"
        }

        val isRingingInit = intent?.getBooleanExtra("RINGING", false) ?: false
        val ringingLabelInit = intent?.getStringExtra("ALARM_LABEL") ?: "Vek Alarm"
        val ringingMissionInit = intent?.getStringExtra("ALARM_MISSION") ?: "Math"

        setContent {
            VekTheme {
                var showSplash by remember { mutableStateOf(!isRingingInit) }
                var isRinging by remember { mutableStateOf(isRingingInit) }
                var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
                var userProfile by remember { mutableStateOf<UserProfile?>(null) }
                var isSignedIn by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
                val context = LocalContext.current

                val googleSignInLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    try {
                        val account = task.getResult(ApiException::class.java)
                        val idToken = account.idToken
                        if (idToken != null) {
                            val credential = GoogleAuthProvider.getCredential(idToken, null)
                            FirebaseAuth.getInstance().signInWithCredential(credential)
                                .addOnSuccessListener {
                                    isSignedIn = true
                                    UserCloudRepository.ensureUserProfile { profile ->
                                        userProfile = profile
                                        Toast.makeText(context, "Welcome, ${profile?.name ?: "User"}!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .addOnFailureListener {
                                    Toast.makeText(context, "Firebase Login failed.", Toast.LENGTH_SHORT).show()
                                }
                        }
                    } catch (e: ApiException) {
                        Toast.makeText(context, "Google Sign-In error: ${e.statusCode}", Toast.LENGTH_SHORT).show()
                    }
                }

                val launchGoogleSignIn = {
                    val webClientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
                    if (webClientIdRes != 0) {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(webClientIdRes))
                            .requestEmail()
                            .build()
                        val client = GoogleSignIn.getClient(context, gso)
                        googleSignInLauncher.launch(client.signInIntent)
                    } else {
                        Toast.makeText(context, "SHA-1 / google-services.json configure karo.", Toast.LENGTH_LONG).show()
                    }
                }

                LaunchedEffect(Unit) {
                    if (isSignedIn) {
                        UserCloudRepository.ensureUserProfile { userProfile = it }
                    }
                    if (showSplash) {
                        delay(1200)
                        showSplash = false
                    }
                    updateInfo = checkForVekUpdate(currentVersion)
                }

                when {
                    isRinging -> MissionScreen(
                        label = ringingLabelInit,
                        missionType = ringingMissionInit,
                        onComplete = {
                            isRinging = false
                            Toast.makeText(context, "Mission complete! Alarm stopped.", Toast.LENGTH_SHORT).show()
                        }
                    )
                    showSplash -> SplashScreen()
                    else -> VekMainApp(
                        userName = userProfile?.name ?: "Ujjwal",
                        isSignedIn = isSignedIn,
                        userProfile = userProfile,
                        onGoogleSignInClick = launchGoogleSignIn,
                        onRefreshProfile = {
                            UserCloudRepository.ensureUserProfile { userProfile = it }
                        }
                    )
                }

                updateInfo?.let { info ->
                    AlertDialog(
                        onDismissRequest = { updateInfo = null },
                        containerColor = CardDark,
                        title = { Text("New Update Available! 🚀", color = GoldPrimary, fontWeight = FontWeight.Bold) },
                        text = { Text("Vek v${info.latestVersion} aa gaya hai! Abhi download karo.", color = TextPrimary) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                                    updateInfo = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black)
                            ) {
                                Text("Download", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateInfo = null }) { Text("Later", color = TextSecondary) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SplashScreen() {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 200f))
        alpha.animateTo(1f, tween(700))
    }

    Box(Modifier.fillMaxSize().background(AmoledBlack), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher),
                contentDescription = "Vek Logo",
                modifier = Modifier.size(120.dp).scale(scale.value).clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text("VEK", color = GoldPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp, modifier = Modifier.alpha(alpha.value))
            Spacer(Modifier.height(6.dp))
            Text("v2.0 • Crafted by Ujjwal", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.alpha(alpha.value))
        }
    }
}

enum class VekTab(val label: String, val icon: ImageVector) {
    Alarm("Alarm", Icons.Default.Alarm),
    Study("Study", Icons.Default.Timer),
    Friends("Friends", Icons.Default.Group),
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
fun VekMainApp(
    userName: String,
    isSignedIn: Boolean,
    userProfile: UserProfile?,
    onGoogleSignInClick: () -> Unit,
    onRefreshProfile: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vek_prefs", Context.MODE_PRIVATE) }

    var selectedTab by remember { mutableStateOf(VekTab.Alarm) }
    var alarms by remember { mutableStateOf(AlarmStorage.loadAlarms(context)) }

    var studySeconds by remember { mutableStateOf(0L) }
    var isStudyRunning by remember { mutableStateOf(false) }
    var totalSavedStudySeconds by remember { mutableStateOf(prefs.getLong("total_study_seconds", 0L)) }

    var morningChecklist by remember {
        mutableStateOf(
            listOf(
                "Drink 1 glass water" to prefs.getBoolean("chk_0", false),
                "10 min stretch / workout" to prefs.getBoolean("chk_1", false),
                "Revise yesterday's notes" to prefs.getBoolean("chk_2", false),
                "Set today's top 3 goals" to prefs.getBoolean("chk_3", false)
            )
        )
    }

    LaunchedEffect(isStudyRunning) {
        while (isStudyRunning) {
            delay(1000)
            studySeconds++
        }
    }

    Scaffold(
        containerColor = AmoledBlack,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0A0A0A)) {
                VekTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label, tint = if (isSelected) GoldPrimary else TextSecondary) },
                        label = { Text(tab.label, color = if (isSelected) GoldPrimary else TextSecondary, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color(0xFF261F0E))
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Crossfade(targetState = selectedTab, animationSpec = tween(220), label = "tabs") { tab ->
                when (tab) {
                    VekTab.Alarm -> AlarmTabScreen(
                        userName = userName,
                        alarms = alarms,
                        onAlarmsChange = { updated ->
                            alarms = updated
                            AlarmStorage.saveAlarms(context, updated)
                            updated.forEach { AlarmStorage.scheduleAlarm(context, it) }
                        }
                    )
                    VekTab.Study -> StudyTabScreen(
                        seconds = studySeconds,
                        isRunning = isStudyRunning,
                        totalSavedSeconds = totalSavedStudySeconds,
                        onToggle = { isStudyRunning = !isStudyRunning },
                        onSaveAndReset = {
                            if (studySeconds > 0) {
                                totalSavedStudySeconds += studySeconds
                                prefs.edit().putLong("total_study_seconds", totalSavedStudySeconds).apply()
                                UserCloudRepository.updateStudyMinutes(totalSavedStudySeconds / 60)
                                Toast.makeText(context, "Saved & synced!", Toast.LENGTH_SHORT).show()
                            }
                            isStudyRunning = false
                            studySeconds = 0L
                        }
                    )
                    VekTab.Friends -> FriendsScreen(
                        isSignedIn = isSignedIn,
                        userProfile = userProfile,
                        onGoogleSignInClick = onGoogleSignInClick,
                        onRefreshProfile = onRefreshProfile
                    )
                    VekTab.Morning -> MorningTabScreen(
                        userName = userName,
                        checklist = morningChecklist,
                        onToggleItem = { idx ->
                            val updated = morningChecklist.mapIndexed { i, pair ->
                                if (i == idx) pair.first to !pair.second else pair
                            }
                            morningChecklist = updated
                            prefs.edit().putBoolean("chk_$idx", updated[idx].second).apply()
                        }
                    )
                    VekTab.Report -> ReportTabScreen(
                        activeAlarms = alarms.count { it.isEnabled },
                        totalAlarms = alarms.size,
                        totalStudySeconds = totalSavedStudySeconds + studySeconds,
                        completedTasks = morningChecklist.count { it.second },
                        totalTasks = morningChecklist.size
                    )
                }
            }
        }
    }
}

@Composable
fun AlarmTabScreen(
    userName: String,
    alarms: List<AlarmItem>,
    onAlarmsChange: (List<AlarmItem>) -> Unit
) {
    val context = LocalContext.current
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp)
        ) {
            item {
                Text(getDynamicGreeting(userName), color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Tap alarm to edit • Math, Shake & Typing Missions", color = TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
            }

            items(alarms, key = { it.id }) { alarm ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardDark)
                        .border(1.dp, if (alarm.isEnabled) GoldBorder else Color.DarkGray, RoundedCornerShape(18.dp))
                        .clickable {
                            isAddingNew = false
                            editingAlarm = alarm
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(alarm.time, color = TextPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(alarm.period, color = GoldSoft, fontSize = 14.sp, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        Text(alarm.label, color = TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Mission: ${alarm.mission}",
                            color = GoldPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF261F0E)).padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = { checked ->
                            val updated = alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it }
                            onAlarmsChange(updated)
                            Toast.makeText(context, if (checked) "Alarm set for ${alarm.time} ${alarm.period}" else "Alarm turned off", Toast.LENGTH_SHORT).show()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GoldPrimary)
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                isAddingNew = true
                editingAlarm = AlarmItem(
                    id = (alarms.maxOfOrNull { it.id } ?: 0) + 1,
                    time = "07:00",
                    period = "AM",
                    label = "New Alarm",
                    mission = "Math",
                    isEnabled = true
                )
            },
            containerColor = GoldPrimary,
            contentColor = Color.Black,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Alarm")
        }
    }

    editingAlarm?.let { alarm ->
        EditAlarmDialog(
            alarm = alarm,
            isNew = isAddingNew,
            onSave = { updated ->
                val list = if (isAddingNew) alarms + updated else alarms.map { if (it.id == updated.id) updated else it }
                onAlarmsChange(list)
                editingAlarm = null
            },
            onDelete = if (!isAddingNew) {
                {
                    AlarmStorage.scheduleAlarm(context, alarm.copy(isEnabled = false))
                    onAlarmsChange(alarms.filterNot { it.id == alarm.id })
                    editingAlarm = null
                }
            } else null,
            onDismiss = { editingAlarm = null }
        )
    }
}

@Composable
fun EditAlarmDialog(
    alarm: AlarmItem,
    isNew: Boolean,
    onSave: (AlarmItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var time by remember { mutableStateOf(alarm.time) }
    var period by remember { mutableStateOf(alarm.period) }
    var label by remember { mutableStateOf(alarm.label) }
    var mission by remember { mutableStateOf(alarm.mission) }
    val missions = listOf("Math", "Shake", "Typing")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text(if (isNew) "Add New Alarm" else "Edit Alarm", color = GoldPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { if (it.length <= 5) time = it },
                        label = { Text("Time (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Button(
                        onClick = { period = if (period == "AM") "PM" else "AM" },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF261F0E), contentColor = GoldPrimary)
                    ) {
                        Text(period, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Text("Select Mission:", color = TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    missions.forEach { m ->
                        val selected = mission.equals(m, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { mission = m },
                            label = { Text(m, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(alarm.copy(time = time.ifBlank { "07:00" }, period = period, label = label.ifBlank { "Alarm" }, mission = mission)) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = Color(0xFFFF6B6B)) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
            }
        }
    )
}

@Composable
fun StudyTabScreen(
    seconds: Long,
    isRunning: Boolean,
    totalSavedSeconds: Long,
    onToggle: () -> Unit,
    onSaveAndReset: () -> Unit
) {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    val formatted = String.format("%02d:%02d:%02d", hrs, mins, secs)

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Focus Stopwatch", color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            if (isRunning) "Running across all tabs" else "Saved total: ${totalSavedSeconds / 60} mins",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier.size(220.dp).clip(CircleShape).background(CardDark).border(3.dp, GoldPrimary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(formatted, color = TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = onToggle,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black)
            ) {
                Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onSaveAndReset) {
                Text("Save & Sync", color = GoldPrimary)
            }
        }
    }
}

@Composable
fun MorningTabScreen(
    userName: String,
    checklist: List<Pair<String, Boolean>>,
    onToggleItem: (Int) -> Unit
) {
    val fmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val nextWake = Calendar.getInstance().apply { add(Calendar.MINUTE, (5 * 90) + 15) }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(getDynamicGreeting(userName), color = GoldPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Best wake-up time (5 sleep cycles): ${fmt.format(nextWake.time)}", color = GoldSoft, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        checklist.forEachIndexed { idx, (task, done) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardDark).clickable { onToggleItem(idx) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = done,
                    onCheckedChange = { onToggleItem(idx) },
                    colors = CheckboxDefaults.colors(checkedColor = GoldPrimary, checkmarkColor = Color.Black)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    task,
                    color = if (done) TextSecondary else TextPrimary,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
fun ReportTabScreen(
    activeAlarms: Int,
    totalAlarms: Int,
    totalStudySeconds: Long,
    completedTasks: Int,
    totalTasks: Int
) {
    val hrs = totalStudySeconds / 3600
    val mins = (totalStudySeconds % 3600) / 60

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Vek Stats & Report", color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        StatCard("Total Focus Study Time", "${hrs}h ${mins}m", "Synced with Friends Leaderboard")
        StatCard("Active Alarms", "$activeAlarms / $totalAlarms", "Foreground Service + BootReceiver")
        StatCard("Morning Routine", "$completedTasks / $totalTasks", "Checklist tasks completed today")
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardDark).border(1.dp, GoldBorder, RoundedCornerShape(16.dp)).padding(18.dp)
    ) {
        Text(title, color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = GoldPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = TextSecondary, fontSize = 11.sp)
    }
}
