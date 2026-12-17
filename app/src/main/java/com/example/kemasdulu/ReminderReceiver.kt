package com.example.kemasdulu

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ReminderScheduler
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val isTest = intent.getBooleanExtra(EXTRA_TEST, false)

        val order: OrderModel? = if (isTest) {
            AppPreferences.getOrders(app).firstOrNull { ReminderScheduler.masihAktif(it) }
        } else {
            if (!AppPreferences.getNotifReminder(app)) return
            val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
            AppPreferences.getOrders(app)
                .firstOrNull { it.orderId == orderId && ReminderScheduler.masihAktif(it) }
                ?: return
        }

        tampilkan(app, order, isTest)
    }

    private fun tampilkan(app: Context, order: OrderModel?, isTest: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val ctx = konteksBahasa(app)
        buatChannel(app, ctx)

        val judul = ctx.getString(if (isTest) R.string.rem_title_test else R.string.rem_title)
        val isi = if (order == null) {
            ctx.getString(R.string.rem_text_generic)
        } else {
            ctx.getString(R.string.rem_text, namaBarang(ctx, order))
        }

        val bukaPesanan = PendingIntent.getActivity(
            app,
            0,
            Intent(app, OrdersActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tent)
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setContentIntent(bukaPesanan)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notifId = order?.orderId?.hashCode() ?: NOTIF_ID_TEST
        NotificationManagerCompat.from(app).notify(notifId, notif)
    }

    private fun namaBarang(ctx: Context, order: OrderModel): String {
        val pertama = order.items.firstOrNull()?.nama ?: return ctx.getString(R.string.rem_text_generic)
        val sisa = order.items.size - 1
        return if (sisa > 0) pertama + ctx.getString(R.string.rem_more, sisa) else pertama
    }

    /** Receiver tidak lewat BaseActivity, jadi bahasa aplikasi diterapkan manual. */
    private fun konteksBahasa(app: Context): Context {
        val locale = if (AppPreferences.getLanguage(app) == "English") Locale.ENGLISH else Locale("in", "ID")
        val config = Configuration(app.resources.configuration)
        config.setLocale(locale)
        return app.createConfigurationContext(config)
    }

    private fun buatChannel(app: Context, ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    ctx.getString(R.string.rem_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.example.kemasdulu.ACTION_RENTAL_REMINDER"
        const val EXTRA_ORDER_ID = "extra_order_id"
        const val EXTRA_TEST = "extra_test"
        private const val CHANNEL_ID = "kemasdulu_rental_reminder"
        private const val NOTIF_ID_TEST = 9001
    }
}