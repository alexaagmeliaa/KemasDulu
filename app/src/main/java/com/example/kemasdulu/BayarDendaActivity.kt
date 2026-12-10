package com.example.kemasdulu

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import java.io.Serializable
import java.text.NumberFormat
import java.util.Locale

class BayarDendaActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bayar_denda)

        val order = intent.serializable<OrderModel>("EXTRA_ORDER") ?: run { finish(); return }
        val fineAmount = intent.getIntExtra("EXTRA_FINE", 25000)
        val lateDays = intent.getIntExtra("EXTRA_LATE_DAYS", 0)

        findViewById<TextView>(R.id.tvFineAmount).text = buildString {
            append("Total Denda: ${formatRupiah(fineAmount)}")
            if (lateDays > 0) append(" ($lateDays hari telat)")
        }

        findViewById<Button>(R.id.btnPayFine).setOnClickListener {
            // Kembalikan stok
            for (item in order.items) {
                val currentStock = AppPreferences.getStock(this, item.nama)
                val newStock = (currentStock + item.qty).coerceAtMost(5)
                AppPreferences.setStock(this, item.nama, newStock)
            }

            order.status = OrderModel.STATUS_COMPLETED
            order.isLate = true
            order.fineAmount = fineAmount
            AppPreferences.updateOrder(this, order)

            val intentNota = Intent(this, NotaDigitalActivity::class.java).apply {
                putExtra("EXTRA_ORDER", order)
                putExtra("EXTRA_FINE", fineAmount)
            }
            startActivity(intentNota)
            finish()
            Toast.makeText(this, getString(R.string.t_denda_dibayar), Toast.LENGTH_SHORT).show()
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
