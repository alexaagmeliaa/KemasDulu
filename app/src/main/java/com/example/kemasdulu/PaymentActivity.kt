package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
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
import androidx.appcompat.widget.AppCompatButton
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ImageStorage
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.PaymentConfig
import java.io.File
import java.text.NumberFormat
import java.util.Locale

/**
 * Halaman pembayaran di antara Checkout dan Order Success.
 * Menampilkan QRIS / info transfer VA / tombol buka aplikasi e-wallet sesuai metode yang dipilih.
 * Tanpa payment gateway, pembayaran tidak bisa diverifikasi otomatis,
 * sehingga tersedia tombol "Tandai Sudah Dibayar" (mode demo).
 */
class PaymentActivity : BaseActivity() {

    private lateinit var order: OrderModel

    private val pilihBuktiBayar =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            val path = ImageStorage.simpanBuktiBayar(this, uri)
            if (path == null) {
                Toast.makeText(this, getString(R.string.payment_proof_failed), Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            order.paymentProofUri = path
            AppPreferences.updateOrder(this, order)
            renderBuktiBayar()
            Toast.makeText(this, getString(R.string.payment_proof_saved), Toast.LENGTH_SHORT).show()
        }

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
        renderBuktiBayar()

        findViewById<AppCompatButton>(R.id.btnUploadProof).setOnClickListener {
            pilihBuktiBayar.launch("image/*")
        }
        findViewById<AppCompatButton>(R.id.btnTandaiBayar).setOnClickListener { konfirmasiTandaiBayar() }
        findViewById<AppCompatButton>(R.id.btnBatalkanBayar).setOnClickListener { konfirmasiBatalkanPembayaran() }
    }

    private fun render() {
        findViewById<TextView>(R.id.tvPaymentOrderId).text = getString(R.string.x_order_id, order.orderId)
        findViewById<TextView>(R.id.tvPaymentTotal).text = formatRupiah(order.totalAmount)
        findViewById<TextView>(R.id.tvPaymentMethod).text = getString(R.string.track_metode, Labels.metode(this, order.paymentMethod))

        val tvStatus = findViewById<TextView>(R.id.tvPaymentStatus)
        tvStatus.text = getString(R.string.success_status, OrderLabels.payment(this, order.paymentStatus))
        tvStatus.setTextColor(
            getColor(if (order.paymentStatus == OrderModel.PAYMENT_PAID) R.color.green else R.color.orange)
        )

        val ivQris = findViewById<ImageView>(R.id.ivPaymentQris)
        val tvVaNumber = findViewById<TextView>(R.id.tvPaymentVaNumber)
        val tvInfo = findViewById<TextView>(R.id.tvPaymentInfo)
        val btnCopyRekening = findViewById<AppCompatButton>(R.id.btnCopyRekening)
        val btnOpenWallet = findViewById<AppCompatButton>(R.id.btnOpenWallet)

        ivQris.visibility = View.GONE
        tvVaNumber.visibility = View.GONE
        btnCopyRekening.visibility = View.GONE
        btnOpenWallet.visibility = View.GONE

        when {
            order.paymentMethod == "QRIS" -> {
                ivQris.visibility = View.VISIBLE
                PaymentConfig.muatQris(this, ivQris)
                tvInfo.text = getString(R.string.d_info_qris)
            }
            PaymentConfig.isTransferMethod(order.paymentMethod) -> {
                val bank = PaymentConfig.getBank(PaymentConfig.parseBankName(order.paymentMethod))
                tvVaNumber.visibility = View.VISIBLE
                tvVaNumber.text = bank.accountNumber
                tvInfo.text = getString(
                    R.string.d_info_transfer,
                    bank.bankName,
                    bank.accountNumber,
                    bank.accountHolder
                )
                btnCopyRekening.visibility = View.VISIBLE
                btnCopyRekening.setOnClickListener {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Nomor Rekening KemasDulu", bank.accountNumber))
                    Toast.makeText(this, getString(R.string.bank_copied, bank.bankName), Toast.LENGTH_SHORT).show()
                }
            }
            else -> {
                tvInfo.text = getString(R.string.d_info_wallet_ada, order.paymentMethod)
                if (PaymentConfig.walletPackages.containsKey(order.paymentMethod)) {
                    btnOpenWallet.visibility = View.VISIBLE
                    btnOpenWallet.text = getString(R.string.d_buka_app_nama, order.paymentMethod)
                    btnOpenWallet.setOnClickListener {
                        val launchIntent = PaymentConfig.walletLaunchIntent(this, order.paymentMethod)
                        if (launchIntent != null) {
                            startActivity(launchIntent)
                        } else {
                            Toast.makeText(
                                this,
                                getString(R.string.d_info_wallet_tidak, order.paymentMethod),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }

    private fun renderBuktiBayar() {
        val iv = findViewById<ImageView>(R.id.ivPaymentProof)
        val status = findViewById<TextView>(R.id.tvPaymentProofStatus)
        val btn = findViewById<AppCompatButton>(R.id.btnUploadProof)

        val file = order.paymentProofUri?.let { File(it) }
        val bitmap = file?.takeIf { it.exists() }?.let { ImageStorage.muatSampel(it, 800) }
        if (bitmap != null) {
            iv.visibility = View.VISIBLE
            iv.setImageBitmap(bitmap)
            status.text = getString(R.string.payment_proof_uploaded)
            btn.text = getString(R.string.payment_proof_change)
        } else {
            iv.visibility = View.GONE
            status.text = getString(R.string.payment_proof_empty)
            btn.text = getString(R.string.payment_proof_upload)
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

    private fun lanjutKeSukses() {
        AppPreferences.clearCheckoutDraft(this)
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