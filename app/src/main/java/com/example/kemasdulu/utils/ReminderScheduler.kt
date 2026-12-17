package com.example.kemasdulu.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.kemasdulu.ReminderReceiver
import com.example.kemasdulu.models.OrderModel
import java.util.Calendar
import java.util.TimeZone

/**
 * Menjadwalkan pengingat H-1 jatuh tempo sewa untuk pesanan aktif milik akun yang sedang login.
 * Jatuh tempo = hari terakhir sewa (sama dengan perhitungan denda di TrackOrderActivity).
 */
object ReminderScheduler {

    private const val PREF_NAME = "kemasdulu_reminders"
    private const val KEY_SCHEDULED = "scheduled_order_ids"
    private const val HARI_MILLIS = 24L * 60L * 60L * 1000L
    private const val JAM_PENGINGAT = 9
    private const val REQUEST_TEST = 9001
    private const val DELAY_TEST_MILLIS = 10_000L

    /** Pesanan yang masih berjalan (belum selesai / dibatalkan). */
    fun masihAktif(order: OrderModel): Boolean {
        return order.status != OrderModel.STATUS_COMPLETED &&
                order.status != OrderModel.STATUS_CANCELLED &&
                order.paymentStatus != OrderModel.PAYMENT_CANCELLED
    }

    /** Batalkan semua alarm lama, lalu jadwalkan ulang sesuai data pesanan & switch saat ini. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        cancelAll(app)
        if (!AppPreferences.getNotifReminder(app)) return

        val sekarang = System.currentTimeMillis()
        val dijadwalkan = mutableSetOf<String>()
        AppPreferences.getOrders(app).filter { masihAktif(it) }.forEach { order ->
            val waktu = hitungWaktuPengingat(order) ?: return@forEach
            if (waktu <= sekarang) return@forEach
            alarmManager(app).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                waktu,
                buatPendingIntent(app, order.orderId)
            )
            dijadwalkan.add(order.orderId)
        }
        prefs(app).edit().putStringSet(KEY_SCHEDULED, dijadwalkan).apply()
    }

    fun cancelAll(context: Context) {
        val app = context.applicationContext
        val ids = prefs(app).getStringSet(KEY_SCHEDULED, emptySet()) ?: emptySet()
        ids.forEach { alarmManager(app).cancel(buatPendingIntent(app, it)) }
        prefs(app).edit().remove(KEY_SCHEDULED).apply()
    }

    /** Alarm uji: notifikasi muncul sekitar 10 detik lagi lewat jalur yang sama dengan pengingat asli. */
    fun scheduleTest(context: Context) {
        val app = context.applicationContext
        val intent = Intent(app, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_TEST, true)
        }
        val pi = PendingIntent.getBroadcast(
            app,
            REQUEST_TEST,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarmManager(app).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + DELAY_TEST_MILLIS,
            pi
        )
    }

    /** Pukul 09.00 (waktu lokal) pada sehari sebelum hari terakhir sewa. */
    private fun hitungWaktuPengingat(order: OrderModel): Long? {
        val akhirUtc = order.items.maxOfOrNull { item ->
            item.tanggalMulaiMillis + (item.durasiHari - 1).coerceAtLeast(0) * HARI_MILLIS
        } ?: return null
        if (akhirUtc <= 0L) return null

        // Tanggal sewa disimpan sebagai tengah malam UTC (MaterialDatePicker)
        val tanggalUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = akhirUtc }
        val lokal = Calendar.getInstance().apply {
            set(
                tanggalUtc.get(Calendar.YEAR),
                tanggalUtc.get(Calendar.MONTH),
                tanggalUtc.get(Calendar.DAY_OF_MONTH),
                JAM_PENGINGAT, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        return lokal.timeInMillis
    }

    private fun buatPendingIntent(context: Context, orderId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_ORDER_ID, orderId)
        }
        return PendingIntent.getBroadcast(
            context,
            orderId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}