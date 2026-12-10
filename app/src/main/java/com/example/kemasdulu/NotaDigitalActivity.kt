package com.example.kemasdulu

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.OrderLabels
import java.io.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotaDigitalActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nota_digital)

        val order: OrderModel = intent.serializable("EXTRA_ORDER") ?: run { finish(); return }
        val fineAmount = intent.getIntExtra("EXTRA_FINE", 0)

        findViewById<TextView>(R.id.tvNotaId).text = "Order ID: ${order.orderId}"
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(order.orderTimeMillis))
        findViewById<TextView>(R.id.tvNotaDate).text = getString(R.string.nota_tanggal, dateStr)
        findViewById<TextView>(R.id.tvNotaFulfillment).text =
            getString(R.string.nota_pengambilan, "${order.fulfillmentType} (${order.addressOrStore})")
        findViewById<TextView>(R.id.tvNotaPayment).text = order.paymentMethod
        findViewById<TextView>(R.id.tvNotaFine).text = formatRupiah(fineAmount)

        val tvStatus = findViewById<TextView>(R.id.tvNotaPaymentStatus)
        tvStatus.text = OrderLabels.payment(this, order.paymentStatus)
        tvStatus.setTextColor(
            getColor(
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )
        findViewById<View>(R.id.rowNotaFine).visibility =
            if (fineAmount > 0) View.VISIBLE else View.GONE

        val itemsBuilder = StringBuilder()
        val itemsList = order.items
        for (i in itemsList.indices) {
            val item = itemsList[i]
            val subtotal = item.hargaPerHari * item.durasiHari * item.qty
            itemsBuilder.append("${i + 1}. ${item.nama} (${item.qty}x) - ${formatRupiah(subtotal)}\n   Sewa: ${item.tanggalSewa} (${item.durasiHari} hari)")
            if (i < itemsList.size - 1) itemsBuilder.append("\n\n")
        }
        findViewById<TextView>(R.id.tvNotaItems).text = itemsBuilder.toString()

        val grandTotal = order.totalAmount + fineAmount
        findViewById<TextView>(R.id.tvNotaTotal).text = formatRupiah(grandTotal)

        findViewById<Button>(R.id.btnCloseNota).setOnClickListener {
            val intentHome = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intentHome)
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
}
