package com.ujjwal.vek.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ujjwal.vek.data.AlarmStorage

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val alarms = AlarmStorage.loadAlarms(context)
            alarms.filter { it.isEnabled }.forEach {
                AlarmStorage.scheduleAlarm(context, it)
            }
        }
    }
}
