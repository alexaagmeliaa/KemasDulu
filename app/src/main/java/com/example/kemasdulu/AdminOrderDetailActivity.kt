package com.example.kemasdulu

import android.Manifest
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.ImageStorage
import com.example.kemasdulu.utils.Labels
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.OrderNotifier
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Admin: detail lengkap satu pesanan, termasuk foto identitas jaminan & aksi kelola. */
class AdminOrderDetailActivity : BaseActivity() {

    private lateinit var ownerEmail: String
    private lateinit var orderId: String
    private lateinit var order: OrderModel

    private val izinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_order_detail)

        ownerEmail = intent.getStringExtra(EXTRA_OWNER_EMAIL).orEmpty()
        orderId = intent.getStringExtra(EXTRA_ORDER_ID).orEmpty()

        val ditemukan = AppPreferences.getOrdersFor(this, ownerEmail)
            .firstOrNull { it.orderId == orderId }
        if (ditemukan == null) {
            Toast.makeText(this, getString(R.string.admin_order_not_found), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        order = ditemukan

        findViewById<ImageView>(R.id.btnBackAdminOrderDetail).setOnClickListener { finish() }
        findViewById<View>(R.id.btnDetailStatus).setOnClickListener {
            // Status dipilih setelah pembayaran disetujui.
            if (order.paymentStatus != OrderModel.PAYMENT_PAID) {
                Toast.makeText(this, getString(R.string.admin_order_pay_first), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            ubahStatus()
        }
        findViewById<View>(R.id.btnDetailPayment).setOnClickListener { ubahPembayaran() }
        findViewById<View>(R.id.btnDetailDelete).setOnClickListener { konfirmasiHapus() }

        mintaIzinNotifikasi()
        render()
    }

    private fun mintaIzinNotifikasi() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).roundToInt()

    private fun render() {
        findViewById<TextView>(R.id.tvDetailOrderId).text = order.orderId
        findViewById<TextView>(R.id.tvDetailOwner).text =
            getString(R.string.admin_order_owner, ownerEmail)
        findViewById<TextView>(R.id.tvDetailDate).text =
            SimpleDateFormat("d MMM yyyy, HH:mm", Labels.locale(this))
                .format(Date(order.orderTimeMillis))

        val tvStatus = findViewById<TextView>(R.id.tvDetailStatus)
        tvStatus.text = OrderLabels.status(this, order.status)
        tvStatus.setTextColor(
            getColor(
                when (order.status) {
                    OrderModel.STATUS_COMPLETED -> R.color.green
                    OrderModel.STATUS_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        val tvPayment = findViewById<TextView>(R.id.tvDetailPayment)
        tvPayment.text = OrderLabels.payment(this, order)
        tvPayment.setTextColor(
            getColor(
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        // Status hanya bisa diubah admin selama pesanan belum berjalan.
        findViewById<View>(R.id.btnDetailStatus).visibility =
            if (order.status == OrderModel.STATUS_PREPARING || order.status == OrderModel.STATUS_READY) {
                View.VISIBLE
            } else {
                View.GONE
            }

        // Pembayaran yang sudah Lunas tidak bisa dibatalkan lagi; pesanan batal otomatis refund.
        findViewById<View>(R.id.btnDetailPayment).visibility =
            if (order.status == OrderModel.STATUS_CANCELLED ||
                order.paymentStatus == OrderModel.PAYMENT_PAID
            ) {
                View.GONE
            } else {
                View.VISIBLE
            }

        findViewById<TextView>(R.id.tvDetailFulfillment).text =
            Labels.fulfillment(this, order.fulfillmentType)
        findViewById<TextView>(R.id.tvDetailAddress).text = order.addressOrStore
        findViewById<TextView>(R.id.tvDetailPaymentMethod).text =
            getString(R.string.track_metode_bayar, Labels.metode(this, order.paymentMethod))
        findViewById<TextView>(R.id.tvDetailTotal).text = formatRupiah(order.totalAmount)

        findViewById<TextView>(R.id.btnDetailPayment).text = getString(
            if (order.paymentStatus == OrderModel.PAYMENT_PAID) {
                R.string.admin_order_mark_unpaid
            } else {
                R.string.admin_order_mark_paid
            }
        )

        renderItems()
        renderIdentity()
        renderProof()
    }

    private fun renderItems() {
        val container = findViewById<LinearLayout>(R.id.containerDetailItems)
        container.removeAllViews()
        order.items.forEach { item ->
            container.addView(TextView(this).apply {
                text = item.nama
                setTextColor(getColor(R.color.green_dark))
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 6.dp(), 0, 0)
            })
            container.addView(TextView(this).apply {
                text = getString(
                    R.string.admin_order_item_line,
                    item.qty,
                    item.durasiHari,
                    formatRupiah(item.hargaPerHari * item.durasiHari * item.qty)
                )
                setTextColor(getColor(R.color.gray))
                textSize = 11f
                setPadding(0, 2.dp(), 0, 6.dp())
            })
        }
    }

    private fun renderIdentity() {
        val iv = findViewById<ImageView>(R.id.ivDetailIdentity)
        val tvEmpty = findViewById<TextView>(R.id.tvDetailIdentityEmpty)
        val tvHint = findViewById<TextView>(R.id.tvDetailIdentityHint)

        findViewById<TextView>(R.id.tvDetailIdentityType).text =
            getString(R.string.admin_order_identity_type, Labels.kartu(this, order.identityType))

        val file = order.identityImageUri?.let { File(it) }
        val bitmap = file?.takeIf { it.exists() }?.let { ImageStorage.muatSampel(it, 800) }
        if (file != null && bitmap != null) {
            iv.visibility = View.VISIBLE
            iv.setImageBitmap(bitmap)
            iv.setOnClickListener { tampilkanFotoBesar(file) }
            tvEmpty.visibility = View.GONE
            tvHint.visibility = View.VISIBLE
        } else {
            iv.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
            tvHint.visibility = View.GONE
        }
    }

    private fun renderProof() {
        val iv = findViewById<ImageView>(R.id.ivDetailProof)
        val tvEmpty = findViewById<TextView>(R.id.tvDetailProofEmpty)
        val tvHint = findViewById<TextView>(R.id.tvDetailProofHint)

        val file = order.paymentProofUri?.let { File(it) }
        val bitmap = file?.takeIf { it.exists() }?.let { ImageStorage.muatSampel(it, 800) }
        if (file != null && bitmap != null) {
            iv.visibility = View.VISIBLE
            iv.setImageBitmap(bitmap)
            iv.setOnClickListener { tampilkanFotoBesar(file) }
            tvEmpty.visibility = View.GONE
            tvHint.visibility = View.VISIBLE
            tvHint.text = getString(
                when {
                    order.paymentStatus == OrderModel.PAYMENT_PAID -> R.string.admin_order_identity_tap
                    else -> R.string.admin_order_proof_waiting
                }
            )
        } else {
            iv.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
            tvHint.visibility = View.GONE
        }
    }

    private fun tampilkanFotoBesar(file: File) {
        val bitmap = ImageStorage.muatSampel(file, 1600) ?: return
        val iv = ImageView(this).apply {
            setImageBitmap(bitmap)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_identity)
            .setView(iv)
            .setPositiveButton(R.string.admin_close, null)
            .show()
    }

    private fun ubahStatus() {
        // Alur maju saja: status yang sudah dilewati tidak bisa dipilih lagi.
        // "Sedang Berlangsung" dan "Selesai" berubah otomatis dari aksi pengguna.
        val opsi = mutableListOf(order.status)
        if (order.status == OrderModel.STATUS_PREPARING) opsi.add(OrderModel.STATUS_READY)
        if (order.status == OrderModel.STATUS_PREPARING || order.status == OrderModel.STATUS_READY) {
            opsi.add(OrderModel.STATUS_CANCELLED)
        }
        if (opsi.size <= 1) {
            Toast.makeText(this, getString(R.string.admin_order_status_locked), Toast.LENGTH_SHORT).show()
            return
        }
        val labels = opsi.map { OrderLabels.status(this, it) }
        val posisiSekarang = opsi.indexOf(order.status).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_choose_status)
            .setSingleChoiceItems(labels.toTypedArray(), posisiSekarang) { dialog, which ->
                val baru = opsi[which]
                val lama = order.status
                if (baru != lama) {
                    AdminData.applyStatusStock(this, lama, baru, order.items)
                    order.status = baru
                    if (baru == OrderModel.STATUS_CANCELLED) {
                        // Pesanan batal: pembayaran ikut dibatalkan (refund otomatis).
                        order.paymentStatus = OrderModel.PAYMENT_CANCELLED
                    }
                    AppPreferences.updateOrderFor(this, ownerEmail, order)
                    AuditLog.catat(
                        this,
                        getString(R.string.audit_order_status),
                        "$orderId: ${OrderLabels.status(this, lama)} → ${OrderLabels.status(this, baru)}"
                    )
                    Toast.makeText(
                        this,
                        getString(R.string.admin_order_status_changed),
                        Toast.LENGTH_SHORT
                    ).show()
                    OrderNotifier.tampilkan(this, orderId, OrderLabels.status(this, baru))
                    render()
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.admin_cancel, null)
            .show()
    }

    private fun ubahPembayaran() {
        val jadiLunas = order.paymentStatus != OrderModel.PAYMENT_PAID
        AlertDialog.Builder(this)
            .setTitle(
                getString(
                    if (jadiLunas) R.string.admin_order_confirm_paid_title
                    else R.string.admin_order_confirm_unpaid_title
                )
            )
            .setMessage(
                getString(
                    if (jadiLunas) R.string.admin_order_confirm_paid_msg
                    else R.string.admin_order_confirm_unpaid_msg,
                    orderId
                )
            )
            .setPositiveButton(
                getString(
                    if (jadiLunas) R.string.admin_order_mark_paid
                    else R.string.admin_order_mark_unpaid
                )
            ) { _, _ -> terapkanPembayaran(jadiLunas) }
            .setNegativeButton(R.string.admin_cancel, null)
            .show()
    }

    private fun terapkanPembayaran(jadiLunas: Boolean) {
        val baru = if (jadiLunas) OrderModel.PAYMENT_PAID else OrderModel.PAYMENT_PENDING
        order.paymentStatus = baru
        AppPreferences.updateOrderFor(this, ownerEmail, order)
        AuditLog.catat(
            this,
            getString(R.string.audit_order_payment),
            "$orderId: ${OrderLabels.payment(this, baru)}"
        )
        Toast.makeText(this, getString(R.string.admin_order_payment_changed), Toast.LENGTH_SHORT).show()
        OrderNotifier.tampilkan(this, orderId, OrderLabels.payment(this, baru))
        render()
    }

    private fun konfirmasiHapus() {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_delete_title)
            .setMessage(getString(R.string.admin_order_delete_msg, order.orderId))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                if (!AdminData.isFinal(order.status)) {
                    AdminData.applyStatusStock(
                        this,
                        order.status,
                        OrderModel.STATUS_CANCELLED,
                        order.items
                    )
                }
                AppPreferences.deleteOrderFor(this, ownerEmail, order.orderId)
                AuditLog.catat(this, getString(R.string.audit_order_deleted), order.orderId)
                Toast.makeText(this, getString(R.string.admin_order_deleted), Toast.LENGTH_SHORT).show()
                finish()
            }
            .show()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    companion object {
        const val EXTRA_OWNER_EMAIL = "EXTRA_OWNER_EMAIL"
        const val EXTRA_ORDER_ID = "EXTRA_ORDER_ID"
    }
}
