package com.ujjwal.vek.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ujjwal.vek.service.AlarmReceiver
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(
    val id: Int,
    val time: String,        // "05:30"
    val period: String,      // "AM" / "PM"
    val label: String,
    val mission: String,     // "Math", "Shake", "Typing"
    val isEnabled: Boolean
)

object AlarmStorage {
    private const val PREFS_NAME = "vek_prefs"
    private const val KEY_ALARMS = "alarms_v2_json"

    fun saveAlarms(context: Context, alarms: List<AlarmItem>) {
        val arr = JSONArray()
        alarms.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("time", it.time)
            obj.put("period", it.period)
            obj.put("label", it.label)
            obj.put("mission", it.mission)
            obj.put("isEnabled", it.isEnabled)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALARMS, arr.toString())
            .apply()
    }

    fun loadAlarms(context: Context): List<AlarmItem> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ALARMS, null)
        if (raw.isNullOrBlank()) {
            return listOf(
                AlarmItem(1, "05:30", "AM", "Morning Study", "Math", true),
                AlarmItem(2, "06:30", "AM", "Revision Routine", "Shake", false)
            )
        }
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AlarmItem(
                    id = o.getInt("id"),
                    time = o.getString("time"),
                    period = o.getString("period"),
                    label = o.getString("label"),
                    mission = o.getString("mission"),
                    isEnabled = o.getBoolean("isEnabled")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun scheduleAlarm(context: Context, alarm: AlarmItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("ALARM_ID", alarm.id)
            putExtra("ALARM_LABEL", alarm.label)
            putExtra("ALARM_MISSION", alarm.mission)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!alarm.isEnabled) {
            alarmManager.cancel(pi)
            return
        }

        val parts = alarm.time.split(":")
        val hour12 = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 12) ?: 7
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val hour24 = when {
            alarm.period == "AM" && hour12 == 12 -> 0
            alarm.period == "PM" && hour12 != 12 -> hour12 + 12
            else -> hour12
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}
