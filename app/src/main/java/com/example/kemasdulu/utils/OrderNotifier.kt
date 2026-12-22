package com.example.kemasdulu.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.kemasdulu.OrdersActivity
import com.example.kemasdulu.R

/** Notifikasi lokal saat admin mengubah status pesanan. */
object OrderNotifier {

    private const val CHANNEL_ID = "kemasdulu_order_status"

    fun tampilkan(context: Context, orderId: String, statusText: String, titleText: String? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val app = context.applicationContext
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    app.getString(R.string.notif_order_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val bukaPesanan = PendingIntent.getActivity(
            app,
            0,
            Intent(app, OrdersActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val isi = app.getString(R.string.notif_order_text, orderId, statusText)
        val notif = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_orders)
            .setContentTitle(titleText ?: app.getString(R.string.notif_order_title))
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setContentIntent(bukaPesanan)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(app).notify(orderId.hashCode(), notif)
    }
}
