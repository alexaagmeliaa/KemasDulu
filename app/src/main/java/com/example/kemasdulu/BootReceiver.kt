package com.example.kemasdulu

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.kemasdulu.utils.ReminderScheduler

/**
 * AlarmManager tidak bertahan setelah perangkat restart atau aplikasi diperbarui,
 * jadi pengingat H-1 sewa dijadwalkan ulang di sini.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> ReminderScheduler.refresh(context)
        }
    }
}
