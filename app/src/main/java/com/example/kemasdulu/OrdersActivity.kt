package com.example.kemasdulu

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences

class OrdersActivity : BaseActivity() {

    private var filterAktif = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_orders)

        findViewById<ImageView>(R.id.btnBackOrders).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tabAll).setOnClickListener { pilihFilter("All") }
        findViewById<TextView>(R.id.tabOngoing).setOnClickListener { pilihFilter("Ongoing") }
        findViewById<TextView>(R.id.tabCompleted).setOnClickListener { pilihFilter("Completed") }
        findViewById<TextView>(R.id.tabCancelled).setOnClickListener { pilihFilter("Cancelled") }

        setupBottomNav(TAB_ORDERS)

        pilihFilter("All")
    }

    override fun onResume() {
        super.onResume()
        muatOrders()
        updateCartBadge()
    }

    private fun pilihFilter(filter: String) {
        filterAktif = filter
        val tabs = mapOf(
            "All" to R.id.tabAll,
            "Ongoing" to R.id.tabOngoing,
            "Completed" to R.id.tabCompleted,
            "Cancelled" to R.id.tabCancelled
        )
        tabs.forEach { (nama, id) ->
            val tab = findViewById<TextView>(id)
            val aktif = nama == filterAktif
            tab.setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
            tab.setTextColor(getColor(if (aktif) R.color.white else R.color.green_dark))
            tab.setTypeface(null, if (aktif) Typeface.BOLD else Typeface.NORMAL)
        }
        muatOrders()
    }

    private fun muatOrders() {
        val semua = AppPreferences.getOrders(this)
        val hasil = when (filterAktif) {
            "Ongoing" -> semua.filter {
                it.status == OrderModel.STATUS_PREPARING ||
                        it.status == OrderModel.STATUS_READY ||
                        it.status == OrderModel.STATUS_ONGOING
            }
            "Completed" -> semua.filter { it.status == OrderModel.STATUS_COMPLETED }
            "Cancelled" -> semua.filter { it.status == OrderModel.STATUS_CANCELLED }
            else -> semua
        }

        val rvOrders = findViewById<RecyclerView>(R.id.rvOrders)
        val tvEmpty = findViewById<TextView>(R.id.tvEmptyOrders)

        if (hasil.isEmpty()) {
            tvEmpty.text = getString(
                when (filterAktif) {
                    "Ongoing" -> R.string.empty_ongoing
                    "Completed" -> R.string.empty_completed
                    "Cancelled" -> R.string.empty_cancelled
                    else -> R.string.empty_all
                }
            )
            tvEmpty.visibility = View.VISIBLE
            rvOrders.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvOrders.visibility = View.VISIBLE
            rvOrders.layoutManager = LinearLayoutManager(this)
            rvOrders.adapter = OrdersAdapter(hasil) { order ->
                val intent = Intent(this, TrackOrderActivity::class.java).apply {
                    putExtra(TrackOrderActivity.EXTRA_ORDER_ID, order.orderId)
                }
                startActivity(intent)
            }
        }
    }
}