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
import java.text.NumberFormat
import java.util.Locale

class CartActivity : AppCompatActivity() {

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

        rvCart.layoutManager = LinearLayoutManager(this)
        rvCart.adapter = CartAdapter(CartStorage.items) {
            updateSummary()
        }
        updateSummary()

        findViewById<Button>(R.id.btnCheckout).setOnClickListener {
            if (CartStorage.items.isEmpty()) {
                Toast.makeText(this, "Keranjang masih kosong!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Menuju proses Checkout!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}