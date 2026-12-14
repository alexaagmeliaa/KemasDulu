package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.utils.RentalDatePicker
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class CartActivity : BaseActivity() {

    private lateinit var cartAdapter: CartAdapter
    private lateinit var rvCart: RecyclerView
    private lateinit var tvTotal: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var layoutSelectAll: View
    private lateinit var cbSelectAll: CheckBox
    private lateinit var tvSelectedCount: TextView
    private lateinit var btnCheckout: Button
    private var fromBottomNav = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        fromBottomNav = intent.getBooleanExtra(EXTRA_FROM_BOTTOM_NAV, false)
        setupBottomNav(TAB_CART, showBottomNav = fromBottomNav)

        findViewById<ImageView>(R.id.btnBackCart).setOnClickListener { finish() }

        rvCart = findViewById(R.id.rvCart)
        tvTotal = findViewById(R.id.tvTotalCart)
        tvEmpty = findViewById(R.id.tvEmptyCart)
        layoutSelectAll = findViewById(R.id.layoutSelectAll)
        cbSelectAll = findViewById(R.id.cbSelectAll)
        tvSelectedCount = findViewById(R.id.tvSelectedCount)
        btnCheckout = findViewById(R.id.btnCheckout)

        cartAdapter = CartAdapter(
            items = CartStorage.items,
            onAturUlangTanggal = { pos -> bukaKalenderUlang(pos) { updateSummary() } },
            onChanged = { updateSummary() }
        )

        rvCart.layoutManager = LinearLayoutManager(this)
        rvCart.adapter = cartAdapter

        cbSelectAll.setOnClickListener {
            val checked = cbSelectAll.isChecked
            CartStorage.items.forEach { it.isSelected = checked }
            cartAdapter.notifyDataSetChanged()
            updateSummary()
        }

        updateSummary()

        btnCheckout.setOnClickListener {
            val todayUtc = MaterialDatePicker.todayInUtcMilliseconds()
            val selected = CartStorage.selectedItems
            when {
                CartStorage.items.isEmpty() ->
                    Toast.makeText(this, getString(R.string.t_keranjang_kosong), Toast.LENGTH_SHORT).show()
                selected.isEmpty() ->
                    Toast.makeText(this, "Pilih minimal 1 item untuk checkout", Toast.LENGTH_SHORT).show()
                selected.any { it.tanggalMulaiMillis < todayUtc } ->
                    Toast.makeText(this, getString(R.string.t_tanggal_lewat), Toast.LENGTH_LONG).show()
                else -> {
                    startActivity(Intent(this, CheckoutActivity::class.java))
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupBottomNav(TAB_CART, showBottomNav = fromBottomNav)
        cartAdapter.notifyDataSetChanged()
        updateSummary()
    }

    private fun updateSummary() {
        val selected = CartStorage.selectedItems
        val total = selected.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        tvTotal.text = formatRupiah(total)
        tvSelectedCount.text = "${selected.size} item dipilih"
        cbSelectAll.isChecked = CartStorage.items.isNotEmpty() && selected.size == CartStorage.items.size
        btnCheckout.text = if (selected.isNotEmpty()) {
            "${getString(R.string.auto_010)} (${selected.size})"
        } else {
            getString(R.string.auto_010)
        }

        if (CartStorage.items.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvCart.visibility = View.GONE
            layoutSelectAll.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvCart.visibility = View.VISIBLE
            layoutSelectAll.visibility = View.VISIBLE
        }

        updateCartBadge()
    }

    private fun bukaKalenderUlang(position: Int, onDone: () -> Unit) {
        RentalDatePicker.tampilkan(this, "RESET_DATE") { startUtc, endUtc, durasi ->
            val item = CartStorage.items[position]
            item.tanggalMulaiMillis = startUtc
            item.durasiHari = durasi
            item.tanggalSewa = formatRentangTanggal(startUtc, endUtc)
            cartAdapter.notifyItemChanged(position)
            onDone()
        }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    private fun formatRentangTanggal(start: Long, end: Long): String {
        val loc = Locale("id", "ID")
        val utc = TimeZone.getTimeZone("UTC")
        fun fmt(pattern: String) = SimpleDateFormat(pattern, loc).apply { timeZone = utc }

        val s = Date(start)
        val e = Date(end)
        return when {
            start == end -> fmt("d MMM yyyy").format(s)
            fmt("MMyyyy").format(s) == fmt("MMyyyy").format(e) -> "${fmt("d").format(s)} - ${fmt("d MMM yyyy").format(e)}"
            else -> "${fmt("d MMM").format(s)} - ${fmt("d MMM yyyy").format(e)}"
        }
    }
}