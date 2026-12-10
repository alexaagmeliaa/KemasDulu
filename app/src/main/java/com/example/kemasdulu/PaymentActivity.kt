package com.example.kemasdulu

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.PaymentConfig
import java.text.NumberFormat
import java.util.Locale

/**
 * Halaman pembayaran di antara Checkout dan Order Success.
 * Menampilkan QRIS / info transfer / info e-wallet sesuai metode yang dipilih.
 * Tanpa payment gateway, pembayaran tidak bisa diverifikasi otomatis,
 * sehingga tersedia tombol "Tandai Sudah Dibayar" (mode demo).
 */
class PaymentActivity : BaseActivity() {

    private lateinit var order: OrderModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
        order = orderId?.let { id -> AppPreferences.getOrders(this).find { it.orderId == id } } ?: run {
            Toast.makeText(this, getString(R.string.t_order_tidak_ada), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<ImageView>(R.id.btnBackPayment).setOnClickListener { keOrders() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = keOrders()
        })

        render()

        findViewById<AppCompatButton>(R.id.btnTandaiBayar).setOnClickListener { konfirmasiTandaiBayar() }
        findViewById<AppCompatButton>(R.id.btnBatalkanBayar).setOnClickListener { konfirmasiBatalkanPembayaran() }
    }

    private fun render() {
        findViewById<TextView>(R.id.tvPaymentOrderId).text = "Order ID: ${order.orderId}"
        findViewById<TextView>(R.id.tvPaymentTotal).text = formatRupiah(order.totalAmount)
        findViewById<TextView>(R.id.tvPaymentMethod).text = getString(R.string.track_metode, order.paymentMethod)

        val tvStatus = findViewById<TextView>(R.id.tvPaymentStatus)
        tvStatus.text = getString(R.string.success_status, OrderLabels.payment(this, order.paymentStatus))
        tvStatus.setTextColor(
            getColor(if (order.paymentStatus == OrderModel.PAYMENT_PAID) R.color.green else R.color.orange)
        )

        val ivQris = findViewById<ImageView>(R.id.ivPaymentQris)
        val tvInfo = findViewById<TextView>(R.id.tvPaymentInfo)
        val btnCopyRekening = findViewById<AppCompatButton>(R.id.btnCopyRekening)

        when (order.paymentMethod) {
            "QRIS" -> {
                ivQris.visibility = View.VISIBLE
                ivQris.setImageResource(PaymentConfig.qrisImage)
                tvInfo.text = getString(R.string.d_info_qris)
            }
            "Transfer Bank" -> {
                if (PaymentConfig.isTransferConfigured) {
                    tvInfo.text = getString(
                        R.string.d_info_transfer,
                        PaymentConfig.bankName,
                        PaymentConfig.bankAccountNumber,
                        PaymentConfig.bankAccountHolder ?: "-"
                    )
                    btnCopyRekening.visibility = View.VISIBLE
                    btnCopyRekening.setOnClickListener {
                        val nomor = PaymentConfig.bankAccountNumber ?: return@setOnClickListener
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Nomor Rekening KemasDulu", nomor))
                        Toast.makeText(this, getString(R.string.t_rekening_disalin), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    tvInfo.text = getString(R.string.d_info_transfer_kosong)
                }
            }
            else -> {
                tvInfo.text = getString(R.string.d_info_wallet_ada, order.paymentMethod)
            }
        }
    }

    private fun konfirmasiTandaiBayar() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_tandai_title))
            .setMessage(getString(R.string.d_tandai_msg, order.orderId))
            .setPositiveButton(getString(R.string.d_ya_lunas)) { _, _ ->
                order.paymentStatus = OrderModel.PAYMENT_PAID
                AppPreferences.updateOrder(this, order)
                Toast.makeText(this, getString(R.string.t_lunas_demo), Toast.LENGTH_SHORT).show()
                lanjutKeSukses()
            }
            .setNegativeButton(getString(R.string.d_batal), null)
            .show()
    }

    private fun lanjutKeSukses() {        AppPreferences.clearCheckoutDraft(this)
        startActivity(
            Intent(this, OrderSuccessActivity::class.java)
                .putExtra(OrderSuccessActivity.EXTRA_ORDER_ID, order.orderId)
        )
        finish()
    }

    private fun konfirmasiBatalkanPembayaran() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_batal_bayar_title))
            .setMessage(getString(R.string.d_batal_bayar_msg, order.orderId))
            .setPositiveButton(getString(R.string.d_ya_batalkan)) { _, _ -> keOrders() }
            .setNegativeButton(getString(R.string.d_tidak), null)
            .show()
    }

    private fun keOrders() {
        // Draft checkout tidak diperlukan lagi setelah keluar dari halaman pembayaran,
        // supaya checkout berikutnya tidak membuka order lama.
        AppPreferences.clearCheckoutDraft(this)
        startActivity(Intent(this, OrdersActivity::class.java))
        finish()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    companion object {
        const val EXTRA_ORDER_ID = "EXTRA_ORDER_ID"
    }
}
