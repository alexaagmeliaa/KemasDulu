package com.example.kemasdulu

import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.OrderLabels

/** Admin: melihat pesanan SEMUA akun dan mengubah status / pembayaran / menghapusnya. */
class AdminOrdersActivity : BaseActivity() {

    private lateinit var adapter: AdminOrderAdapter
    private var semuaPesanan: List<AdminData.Entry> = emptyList()
    private var filterAktif = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_orders)

        findViewById<ImageView>(R.id.btnBackAdminOrders).setOnClickListener { finish() }

        findViewById<TextView>(R.id.chipAdminAll).setOnClickListener { pilihFilter("All") }
        findViewById<TextView>(R.id.chipAdminActive).setOnClickListener { pilihFilter("Active") }
        findViewById<TextView>(R.id.chipAdminCompleted).setOnClickListener { pilihFilter("Completed") }
        findViewById<TextView>(R.id.chipAdminCancelled).setOnClickListener { pilihFilter("Cancelled") }

        adapter = AdminOrderAdapter(emptyList()) { entry -> tampilkanAksi(entry) }
        findViewById<RecyclerView>(R.id.rvAdminOrders).apply {
            layoutManager = LinearLayoutManager(this@AdminOrdersActivity)
            adapter = this@AdminOrdersActivity.adapter
        }

        pilihFilter("All")
    }

    override fun onResume() {
        super.onResume()
        muatPesanan()
    }

    private fun pilihFilter(filter: String) {
        filterAktif = filter
        val chips = mapOf(
            "All" to R.id.chipAdminAll,
            "Active" to R.id.chipAdminActive,
            "Completed" to R.id.chipAdminCompleted,
            "Cancelled" to R.id.chipAdminCancelled
        )
        chips.forEach { (nama, id) ->
            val chip = findViewById<TextView>(id)
            val aktif = nama == filterAktif
            chip.setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
            chip.setTextColor(getColor(if (aktif) R.color.white else R.color.green_dark))
            chip.setTypeface(null, if (aktif) Typeface.BOLD else Typeface.NORMAL)
        }
        terapkanFilter()
    }

    private fun muatPesanan() {
        semuaPesanan = AdminData.allOrders(this)
        terapkanFilter()
    }

    private fun terapkanFilter() {
        val hasil = when (filterAktif) {
            "Active" -> semuaPesanan.filter { !AdminData.isFinal(it.order.status) }
            "Completed" -> semuaPesanan.filter { it.order.status == OrderModel.STATUS_COMPLETED }
            "Cancelled" -> semuaPesanan.filter { it.order.status == OrderModel.STATUS_CANCELLED }
            else -> semuaPesanan
        }
        adapter.updateData(hasil)
        findViewById<TextView>(R.id.tvAdminOrderCount).text = hasil.size.toString()
        findViewById<TextView>(R.id.tvAdminOrdersEmpty).visibility =
            if (hasil.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAdminOrders).visibility =
            if (hasil.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanAksi(entry: AdminData.Entry) {
        val aksi = mutableListOf<Pair<String, () -> Unit>>()
        aksi.add(getString(R.string.admin_order_change_status) to { ubahStatus(entry) })

        when (entry.order.paymentStatus) {
            OrderModel.PAYMENT_PAID -> aksi.add(
                getString(R.string.admin_order_mark_unpaid) to {
                    ubahPembayaran(entry, OrderModel.PAYMENT_PENDING)
                }
            )
            OrderModel.PAYMENT_CANCELLED -> aksi.add(
                getString(R.string.admin_order_mark_paid) to {
                    ubahPembayaran(entry, OrderModel.PAYMENT_PAID)
                }
            )
            else -> {
                aksi.add(
                    getString(R.string.admin_order_mark_paid) to {
                        ubahPembayaran(entry, OrderModel.PAYMENT_PAID)
                    }
                )
                aksi.add(
                    getString(R.string.admin_order_cancel_payment) to {
                        ubahPembayaran(entry, OrderModel.PAYMENT_CANCELLED)
                    }
                )
            }
        }

        aksi.add(getString(R.string.admin_order_delete) to { konfirmasiHapus(entry) })

        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_manage_title)
            .setItems(aksi.map { it.first }.toTypedArray()) { _, which ->
                aksi[which].second()
            }
            .setNegativeButton(R.string.admin_close, null)
            .show()
    }

    private fun ubahStatus(entry: AdminData.Entry) {
        val statuses = listOf(
            OrderModel.STATUS_PREPARING,
            OrderModel.STATUS_READY,
            OrderModel.STATUS_ONGOING,
            OrderModel.STATUS_COMPLETED,
            OrderModel.STATUS_CANCELLED
        )
        val labels = statuses.map { OrderLabels.status(this, it) }
        val posisiSekarang = statuses.indexOf(entry.order.status)

        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_choose_status)
            .setSingleChoiceItems(labels.toTypedArray(), posisiSekarang) { dialog, which ->
                val baru = statuses[which]
                val lama = entry.order.status
                if (baru != lama) {
                    AdminData.applyStatusStock(this, lama, baru, entry.order.items)
                    entry.order.status = baru
                    AdminData.updateOrder(this, entry, entry.order)
                    Toast.makeText(
                        this,
                        getString(R.string.admin_order_status_changed),
                        Toast.LENGTH_SHORT
                    ).show()
                    muatPesanan()
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.admin_cancel, null)
            .show()
    }

    private fun ubahPembayaran(entry: AdminData.Entry, status: String) {
        entry.order.paymentStatus = status
        AdminData.updateOrder(this, entry, entry.order)
        Toast.makeText(this, getString(R.string.admin_order_payment_changed), Toast.LENGTH_SHORT).show()
        muatPesanan()
    }

    private fun konfirmasiHapus(entry: AdminData.Entry) {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_order_delete_title)
            .setMessage(getString(R.string.admin_order_delete_msg, entry.order.orderId))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                // Pesanan yang belum selesai/dibatalkan: kembalikan stok sebelum dihapus.
                if (!AdminData.isFinal(entry.order.status)) {
                    AdminData.applyStatusStock(
                        this,
                        entry.order.status,
                        OrderModel.STATUS_CANCELLED,
                        entry.order.items
                    )
                }
                AdminData.deleteOrder(this, entry)
                Toast.makeText(this, getString(R.string.admin_order_deleted), Toast.LENGTH_SHORT).show()
                muatPesanan()
            }
            .show()
    }
}
