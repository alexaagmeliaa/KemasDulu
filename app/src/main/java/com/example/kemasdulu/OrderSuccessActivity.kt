package com.example.kemasdulu

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.OrderLabels
import java.io.Serializable
import java.text.NumberFormat
import java.util.Locale

class OrderSuccessActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_success)

        // Ambil order dari penyimpanan lokal berdasarkan Order ID (bukan objek kompleks via Intent).
        val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
        val order = if (orderId != null) {
            AppPreferences.getOrders(this).find { it.orderId == orderId }
        } else {
            intent.serializable<OrderModel>("EXTRA_ORDER")
        }

        findViewById<TextView>(R.id.tvSuccessOrderId).text = "Order ID: ${order?.orderId ?: "-"}"
        findViewById<TextView>(R.id.tvSuccessTotal).text =
            getString(R.string.success_total, formatRupiah(order?.totalAmount ?: 0))
        findViewById<TextView>(R.id.tvSuccessPayment).text =
            getString(R.string.track_metode, order?.paymentMethod ?: "-")

        val paymentStatus = order?.paymentStatus ?: OrderModel.PAYMENT_PENDING
        findViewById<TextView>(R.id.tvSuccessPaymentStatus).text =
            getString(R.string.success_status, OrderLabels.payment(this, paymentStatus))

        findViewById<TextView>(R.id.tvSuccessPendingNote).visibility =
            if (paymentStatus == OrderModel.PAYMENT_PAID) View.GONE else View.VISIBLE

        findViewById<Button>(R.id.btnTrackOrder).setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnBackHome).setOnClickListener {
            val intentHome = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intentHome)
            finish()
        }

        // Bottom navigation
        findViewById<View>(R.id.navHome).setOnClickListener {
            val intentHome = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intentHome)
            finish()
        }
        findViewById<View>(R.id.navCart).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.navOrders).setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.navProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private inline fun <reified T : Serializable> Intent.serializable(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSerializableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getSerializableExtra(key) as? T
        }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    companion object {
        const val EXTRA_ORDER_ID = "EXTRA_ORDER_ID"
    }
}
