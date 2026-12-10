package com.example.kemasdulu

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.PaymentConfig
import com.google.android.material.datepicker.MaterialDatePicker
import java.io.Serializable
import java.text.NumberFormat
import java.util.Locale

class TrackOrderActivity : BaseActivity() {

    private lateinit var order: OrderModel
    private val handler = Handler(Looper.getMainLooper())
    private var statusRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_track_order)

        findViewById<ImageView>(R.id.btnBackTrack).setOnClickListener { finish() }

        order = muatOrder() ?: run {
            Toast.makeText(this, getString(R.string.t_order_tidak_ada), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        updateUI()
        jadwalkanSiapDiambil()
        setupButtons()
    }

    private fun muatOrder(): OrderModel? {
        val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
        if (orderId != null) {
            return AppPreferences.getOrders(this).find { it.orderId == orderId }
        }
        return intent.serializable<OrderModel>("EXTRA_ORDER")
    }

    /** Demo admin: tanpa backend, status "Siap Diambil" muncul otomatis setelah 7 detik.
     *  Hanya berjalan jika pembayaran sudah diselesaikan. */
    private fun jadwalkanSiapDiambil() {
        if (order.status != OrderModel.STATUS_PREPARING) return
        if (order.paymentStatus != OrderModel.PAYMENT_PAID) return
        statusRunnable?.let { handler.removeCallbacks(it) }
        statusRunnable = Runnable {
            if (order.status == OrderModel.STATUS_PREPARING) {
                order.status = OrderModel.STATUS_READY
                AppPreferences.updateOrder(this, order)
                updateUI()
                Toast.makeText(this, getString(R.string.t_siap_diambil), Toast.LENGTH_LONG).show()
            }
        }
        handler.postDelayed(statusRunnable!!, 7000)
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnUserAction).setOnClickListener {
            when (order.status) {
                OrderModel.STATUS_READY -> {
                    order.status = OrderModel.STATUS_ONGOING
                    AppPreferences.updateOrder(this, order)
                    updateUI()
                    Toast.makeText(this, getString(R.string.t_sedang_berlangsung), Toast.LENGTH_SHORT).show()
                }
                OrderModel.STATUS_ONGOING -> {
                    val hariTelat = hitungHariTelat()
                    if (hariTelat > 0) {
                        val denda = hariTelat * DENDA_PER_HARI
                        startActivity(
                            Intent(this, BayarDendaActivity::class.java).apply {
                                putExtra("EXTRA_ORDER", order)
                                putExtra("EXTRA_FINE", denda)
                                putExtra("EXTRA_LATE_DAYS", hariTelat)
                            }
                        )
                        finish()
                    } else {
                        selesaikanPesanan()
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnCancelOrder).setOnClickListener {
            if (order.status != OrderModel.STATUS_PREPARING) {
                Toast.makeText(this, getString(R.string.t_tidak_bisa_batal), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.d_batal_title))
                .setMessage(getString(R.string.d_batal_msg, order.orderId))
                .setPositiveButton(getString(R.string.d_ya_batalkan)) { _, _ ->
                    returnStock()
                    order.status = OrderModel.STATUS_CANCELLED
                    AppPreferences.updateOrder(this, order)
                    updateUI()
                    Toast.makeText(this, getString(R.string.t_dibatalkan), Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(getString(R.string.d_tidak), null)
                .show()
        }

        findViewById<Button>(R.id.btnViewNota).setOnClickListener { bukaNota() }

        findViewById<Button>(R.id.btnPayNow).setOnClickListener { tampilkanInfoPembayaran() }
        findViewById<Button>(R.id.btnMarkPaid).setOnClickListener { konfirmasiTandaiLunas() }

        // Demo: simulasi pesanan telat dikembalikan (1 hari) agar alur denda bisa diperagakan
        findViewById<Button>(R.id.btnSimulasiDenda).setOnClickListener {
            startActivity(
                Intent(this, BayarDendaActivity::class.java).apply {
                    putExtra("EXTRA_ORDER", order)
                    putExtra("EXTRA_FINE", DENDA_PER_HARI)
                    putExtra("EXTRA_LATE_DAYS", 1)
                }
            )
            finish()
        }
    }

    private fun bukaNota() {
        startActivity(
            Intent(this, NotaDigitalActivity::class.java).apply {
                putExtra("EXTRA_ORDER", order)
                putExtra("EXTRA_FINE", order.fineAmount)
            }
        )
    }

    /** Mode demo: menandai lunas tanpa payment gateway. Hanya untuk presentasi. */
    private fun konfirmasiTandaiLunas() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_demo_title))
            .setMessage(getString(R.string.d_lunas_msg, order.orderId))
            .setPositiveButton(getString(R.string.d_ya_lunas)) { _, _ ->
                order.paymentStatus = OrderModel.PAYMENT_PAID
                AppPreferences.updateOrder(this, order)
                updateUI()
                jadwalkanSiapDiambil()
                Toast.makeText(this, getString(R.string.t_lunas_demo), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.d_batal), null)
            .show()
    }

    private fun selesaikanPesanan() {
        returnStock()
        order.status = OrderModel.STATUS_COMPLETED
        AppPreferences.updateOrder(this, order)
        updateUI()
        Toast.makeText(this, getString(R.string.t_pesanan_selesai), Toast.LENGTH_LONG).show()
        // Langsung tampilkan Nota Digital (tanpa denda)
        bukaNota()
    }

    private fun hitungAkhirSewaMillis(): Long {
        return order.items.maxOfOrNull { item ->
            item.tanggalMulaiMillis + (item.durasiHari - 1).coerceAtLeast(0) * HARI_MILLIS
        } ?: 0L
    }

    private fun hitungHariTelat(): Int {
        val akhirSewa = hitungAkhirSewaMillis()
        if (akhirSewa <= 0L) return 0
        val hariIni = MaterialDatePicker.todayInUtcMilliseconds()
        if (hariIni <= akhirSewa) return 0
        return ((hariIni - akhirSewa + HARI_MILLIS - 1) / HARI_MILLIS).toInt()
    }

    private fun returnStock() {
        for (item in order.items) {
            val currentStock = AppPreferences.getStock(this, item.nama)
            val newStock = (currentStock + item.qty).coerceAtMost(5)
            AppPreferences.setStock(this, item.nama, newStock)
        }
    }

    private fun tampilkanInfoPembayaran() {
        val isi = layoutInflater.inflate(R.layout.dialog_payment_info, null)
        val ivQris = isi.findViewById<ImageView>(R.id.ivPaymentQris)
        val tvInfo = isi.findViewById<TextView>(R.id.tvPaymentInfo)
        val status = OrderLabels.payment(this, order.paymentStatus)

        when (order.paymentMethod) {
            "QRIS" -> {
                ivQris.visibility = View.VISIBLE
                ivQris.setImageResource(PaymentConfig.qrisImage)
                tvInfo.text = getString(R.string.d_status_bayar, status) + "\n\n" +
                    getString(R.string.d_info_qris)
            }
            "Transfer Bank" -> {
                tvInfo.text = if (PaymentConfig.isTransferConfigured) {
                    getString(R.string.d_status_bayar, status) + "\n\n" +
                        getString(
                            R.string.d_info_transfer,
                            PaymentConfig.bankName,
                            PaymentConfig.bankAccountNumber,
                            PaymentConfig.bankAccountHolder ?: "-"
                        )
                } else {
                    getString(R.string.d_status_bayar, status) + "\n\n" +
                        getString(R.string.d_info_transfer_kosong)
                }
            }
            else -> {
                tvInfo.text = getString(R.string.d_status_bayar, status) + "\n\n" +
                    getString(R.string.d_info_wallet_ada, order.paymentMethod)
            }
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_bayar_title, order.paymentMethod))
            .setView(isi)
            .setNegativeButton(getString(R.string.d_tutup), null)
            .show()
    }

    private fun updateUI() {
        findViewById<TextView>(R.id.tvTrackOrderId).text = "Order ID: ${order.orderId}"
        findViewById<TextView>(R.id.tvTrackStatus).text =
            "Status: ${OrderLabels.status(this, order.status)}"

        val tvPaymentStatus = findViewById<TextView>(R.id.tvTrackPaymentStatus)
        tvPaymentStatus.text =
            getString(R.string.label_pembayaran, OrderLabels.payment(this, order.paymentStatus))
        tvPaymentStatus.setTextColor(
            getColor(
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        findViewById<TextView>(R.id.tvTrackFulfillment).text =
            getString(R.string.track_metode, "${order.fulfillmentType} (${order.addressOrStore})")

        // Detail pesanan dari data order yang sebenarnya
        val itemsText = order.items.mapIndexed { index, item ->
            "${index + 1}. ${item.nama} (${item.qty}x ${item.durasiHari} hari) - " +
                formatRupiah(item.hargaPerHari * item.durasiHari * item.qty)
        }.joinToString("\n")
        findViewById<TextView>(R.id.tvTrackItems).text = itemsText.ifEmpty { "Tidak ada item." }
        findViewById<TextView>(R.id.tvTrackDates).text =
            getString(R.string.track_periode, order.items.firstOrNull()?.tanggalSewa ?: "-", order.rentalDays)
        findViewById<TextView>(R.id.tvTrackPayment).text =
            getString(R.string.track_metode_bayar, order.paymentMethod)
        findViewById<TextView>(R.id.tvTrackTotal).text = formatRupiah(order.totalAmount)

        // Timeline mengikuti status order yang tersimpan
        val posisiStatus = when (order.status) {
            OrderModel.STATUS_PREPARING -> 0
            OrderModel.STATUS_READY -> 1
            OrderModel.STATUS_ONGOING -> 2
            OrderModel.STATUS_COMPLETED -> 3
            else -> -1
        }
        val langkah = listOf(
            R.id.step1 to getString(R.string.step_preparing),
            R.id.step2 to getString(R.string.step_ready),
            R.id.step3 to getString(R.string.step_ongoing),
            R.id.step4 to getString(R.string.step_completed)
        )
        langkah.forEachIndexed { index, (viewId, label) ->
            val tv = findViewById<TextView>(viewId)
            when {
                posisiStatus < 0 -> {
                    tv.text = "○ $label"
                    tv.setTextColor(getColor(R.color.gray))
                }
                index < posisiStatus -> {
                    tv.text = "✓ $label"
                    tv.setTextColor(getColor(R.color.green))
                }
                index == posisiStatus -> {
                    tv.text = "● $label"
                    tv.setTextColor(
                        getColor(
                            if (order.status == OrderModel.STATUS_COMPLETED) R.color.green
                            else R.color.orange
                        )
                    )
                }
                else -> {
                    tv.text = "○ $label"
                    tv.setTextColor(getColor(R.color.gray))
                }
            }
        }

        val btnUserAction = findViewById<Button>(R.id.btnUserAction)
        val btnCancelOrder = findViewById<Button>(R.id.btnCancelOrder)
        val btnViewNota = findViewById<Button>(R.id.btnViewNota)
        val btnPayNow = findViewById<Button>(R.id.btnPayNow)
        val btnMarkPaid = findViewById<Button>(R.id.btnMarkPaid)
        val btnSimulasiDenda = findViewById<Button>(R.id.btnSimulasiDenda)

        btnUserAction.visibility = View.GONE
        btnCancelOrder.visibility = View.GONE
        btnViewNota.visibility = View.VISIBLE
        btnSimulasiDenda.visibility =
            if (order.status == OrderModel.STATUS_ONGOING) View.VISIBLE else View.GONE
        val bolehTandaiLunas =
            order.paymentStatus == OrderModel.PAYMENT_PENDING &&
                order.status != OrderModel.STATUS_CANCELLED
        btnPayNow.visibility = if (bolehTandaiLunas) View.VISIBLE else View.GONE
        btnMarkPaid.visibility = if (bolehTandaiLunas) View.VISIBLE else View.GONE

        when (order.status) {
            OrderModel.STATUS_PREPARING -> btnCancelOrder.visibility = View.VISIBLE
            OrderModel.STATUS_READY -> {
                // Tombol ambil hanya muncul jika pembayaran sudah lunas
                if (order.paymentStatus == OrderModel.PAYMENT_PAID) {
                    btnUserAction.visibility = View.VISIBLE
                    btnUserAction.text = getString(R.string.btn_ambil_pesanan)
                }
            }
            OrderModel.STATUS_ONGOING -> {
                btnUserAction.visibility = View.VISIBLE
                btnUserAction.text = getString(R.string.btn_selesai_pesanan)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        statusRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    private inline fun <reified T : Serializable> Intent.serializable(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSerializableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getSerializableExtra(key) as? T
        }
    }

    companion object {
        const val EXTRA_ORDER_ID = "EXTRA_ORDER_ID"
        const val DENDA_PER_HARI = 25000
        private const val HARI_MILLIS = 86400000L
    }
}
