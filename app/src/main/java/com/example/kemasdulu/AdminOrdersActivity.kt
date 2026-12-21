package com.example.kemasdulu

import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData

/** Admin: melihat pesanan SEMUA akun; detail & aksi kelola ada di [AdminOrderDetailActivity]. */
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

        adapter = AdminOrderAdapter(emptyList()) { entry -> bukaDetail(entry) }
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

    private fun bukaDetail(entry: AdminData.Entry) {
        startActivity(
            android.content.Intent(this, AdminOrderDetailActivity::class.java).apply {
                putExtra(AdminOrderDetailActivity.EXTRA_OWNER_EMAIL, entry.ownerEmail)
                putExtra(AdminOrderDetailActivity.EXTRA_ORDER_ID, entry.order.orderId)
            }
        )
    }
}
