package com.example.kemasdulu

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.CartStorage
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class CartActivity : AppCompatActivity() {

    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        findViewById<ImageView>(R.id.btnBackCart).setOnClickListener { finish() }

        val rvCart = findViewById<RecyclerView>(R.id.rvCart)
        val tvTotal = findViewById<TextView>(R.id.tvTotalCart)
        val tvEmpty = findViewById<TextView>(R.id.tvEmptyCart)

        fun updateSummary() {
            val total = CartStorage.items.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
            tvTotal.text = formatRupiah(total)
            if (CartStorage.items.isEmpty()) {
                tvEmpty.visibility = View.VISIBLE
                rvCart.visibility = View.GONE
            } else {
                tvEmpty.visibility = View.GONE
                rvCart.visibility = View.VISIBLE
            }
        }

        cartAdapter = CartAdapter(
            items = CartStorage.items,
            onAturUlangTanggal = { pos -> bukaKalenderUlang(pos) { updateSummary() } },
            onChanged = { updateSummary() }
        )

        rvCart.layoutManager = LinearLayoutManager(this)
        rvCart.adapter = cartAdapter
        updateSummary()

        findViewById<Button>(R.id.btnCheckout).setOnClickListener {
            val todayUtc = MaterialDatePicker.todayInUtcMilliseconds()
            when {
                CartStorage.items.isEmpty() ->
                    Toast.makeText(this, "Keranjang masih kosong!", Toast.LENGTH_SHORT).show()
                CartStorage.items.any { it.tanggalMulaiMillis < todayUtc } ->
                    Toast.makeText(this, "Ada tanggal sewa yang sudah lewat, harap atur ulang tanggal!", Toast.LENGTH_LONG).show()
                else ->
                    Toast.makeText(this, "Menuju proses Checkout!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bukaKalenderUlang(position: Int, onDone: () -> Unit) {
        if (supportFragmentManager.findFragmentByTag("RESET_DATE") != null) return

        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Maksimal 14 hari peminjaman")
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointForward.now())
                    .build()
            )
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val startUtc = selection.first
            val endUtc = selection.second
            val durasi = ((endUtc - startUtc) / 86400000L).toInt() + 1

            if (durasi > 14) {
                Toast.makeText(this, "Maksimal peminjaman 14 hari", Toast.LENGTH_LONG).show()
                return@addOnPositiveButtonClickListener
            }

            val item = CartStorage.items[position]
            item.tanggalMulaiMillis = startUtc
            item.durasiHari = durasi
            item.tanggalSewa = formatRentangTanggal(startUtc, endUtc)
            cartAdapter.notifyItemChanged(position)
            onDone()
        }

        picker.show(supportFragmentManager, "RESET_DATE")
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