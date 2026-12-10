package com.example.kemasdulu

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.kemasdulu.models.CartItem
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.RentalDatePicker
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProductDetailActivity : BaseActivity() {

    private var dateText: String? = null
    private var tanggalMulaiMillis: Long = 0L
    private var durasiHari = 0
    private var disukai = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        val nama = intent.getStringExtra("EXTRA_NAMA") ?: "Naturehike Cloud Up 2"
        val harga = intent.getIntExtra("EXTRA_HARGA", 45000)
        val deskripsi = intent.getStringExtra("EXTRA_DESKRIPSI") ?: ""
        val kategori = intent.getStringExtra("EXTRA_KATEGORI") ?: "Tents"
        val jenis = intent.getStringExtra("EXTRA_JENIS") ?: "2 Orang"
        val gambar = intent.getIntExtra("EXTRA_GAMBAR", R.drawable.naturehike_cloudup2p)

        val ivDetailGambar = findViewById<ImageView>(R.id.ivDetailGambar)
        ivDetailGambar.setImageResource(gambar)
        findViewById<TextView>(R.id.tvDetailNama).text = nama
        findViewById<TextView>(R.id.tvDetailHarga).text = "${formatRupiah(harga)} / 24 jam"
        findViewById<TextView>(R.id.tvDetailDeskripsi).text = deskripsi
        findViewById<TextView>(R.id.tvSpec1).text = jenis
        findViewById<TextView>(R.id.tvSpec2).text = kategori

        // Info stok: label merah saat tersisa 1 / habis, tombol nonaktif saat habis
        val tvSpec3 = findViewById<TextView>(R.id.tvSpec3)
        val btnAddCart = findViewById<Button>(R.id.btnAddCart)
        val stok = AppPreferences.getStock(this, nama)
        when {
            stok <= 0 -> {
                tvSpec3.text = "Out of Stock"
                tvSpec3.setTextColor(getColor(R.color.red_error))
                btnAddCart.isEnabled = false
                btnAddCart.alpha = 0.5f
                btnAddCart.text = "Out of Stock"
            }
            stok == 1 -> {
                tvSpec3.text = "Tersisa 1 lagi"
                tvSpec3.setTextColor(getColor(R.color.red_error))
            }
            else -> {
                tvSpec3.text = "Stok: $stok"
                tvSpec3.setTextColor(getColor(R.color.green_dark))
            }
        }

        ivDetailGambar.setOnClickListener {
            val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            val container = FrameLayout(this).apply {
                setBackgroundColor(Color.parseColor("#F0000000"))
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val fullImage = ImageView(this).apply {
                setImageResource(gambar)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ).apply {
                    val pad = (20 * resources.displayMetrics.density).toInt()
                    setMargins(pad, pad, pad, pad)
                }
            }
            val btnClose = TextView(this).apply {
                text = "✕"
                textSize = 20f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_circle_green)
                val size = (40 * resources.displayMetrics.density).toInt()
                val margin = (20 * resources.displayMetrics.density).toInt()
                layoutParams = FrameLayout.LayoutParams(size, size).apply {
                    gravity = Gravity.TOP or Gravity.END
                    setMargins(margin, margin, margin, margin)
                }
                setOnClickListener { dialog.dismiss() }
            }
            container.setOnClickListener { dialog.dismiss() }
            container.addView(fullImage)
            container.addView(btnClose)
            dialog.setContentView(container)
            dialog.show()
        }

        findViewById<ImageView>(R.id.btnBackDetail).setOnClickListener { finish() }

        val tvHeart = findViewById<TextView>(R.id.tvHeart)
        disukai = AppPreferences.isWishlisted(this, nama)
        fun renderHeart() {
            tvHeart.text = if (disukai) "♥" else "♡"
            tvHeart.setTextColor(
                if (disukai) Color.RED else ContextCompat.getColor(this, R.color.green_dark)
            )
        }
        renderHeart()
        tvHeart.setOnClickListener {
            disukai = AppPreferences.toggleWishlist(this, nama)
            renderHeart()
        }

        val tvDate = findViewById<TextView>(R.id.tvDate)
        val tvDays = findViewById<TextView>(R.id.tvDays)
        val tvEstimasi = findViewById<TextView>(R.id.tvEstimasiTotal)

        findViewById<View>(R.id.boxDate).setOnClickListener {
            RentalDatePicker.tampilkan(this, "DATE_PICKER") { startUtc, endUtc, durasi ->
                tanggalMulaiMillis = startUtc
                durasiHari = durasi
                dateText = formatRentangTanggal(startUtc, endUtc)

                tvDate.text = dateText
                tvDays.text = getString(R.string.durasi_hari, durasiHari)
                tvEstimasi.text = getString(R.string.total_estimasi, formatRupiah(harga * durasiHari))
            }
        }

        findViewById<Button>(R.id.btnAddCart).setOnClickListener {
            if (dateText == null) {
                Toast.makeText(this, getString(R.string.t_pilih_tanggal), Toast.LENGTH_SHORT).show()
            } else {
                val stok = AppPreferences.getStock(this, nama)
                val existing = CartStorage.items.find {
                    it.nama == nama && it.tanggalSewa == dateText
                }
                if ((existing?.qty ?: 0) + 1 > stok) {
                    Toast.makeText(this, getString(R.string.t_stok_kurang, stok), Toast.LENGTH_SHORT).show()
                } else {
                    if (existing != null) {
                        existing.qty += 1
                    } else {
                        CartStorage.items.add(
                            CartItem(
                                nama = nama,
                                hargaPerHari = harga,
                                gambar = gambar,
                                tanggalSewa = dateText!!,
                                durasiHari = durasiHari,
                                tanggalMulaiMillis = tanggalMulaiMillis
                            )
                        )
                    }
                    Toast.makeText(this, getString(R.string.t_ditambahkan, nama), Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, CartActivity::class.java))
                }
            }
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