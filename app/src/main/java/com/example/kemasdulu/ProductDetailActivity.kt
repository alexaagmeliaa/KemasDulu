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
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProductDetailActivity : AppCompatActivity() {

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
        tvHeart.setOnClickListener {
            disukai = !disukai
            tvHeart.text = if (disukai) "♥" else "♡"
            tvHeart.setTextColor(
                if (disukai) Color.RED else ContextCompat.getColor(this, R.color.green_dark)
            )
        }

        val tvDate = findViewById<TextView>(R.id.tvDate)
        val tvDays = findViewById<TextView>(R.id.tvDays)
        val tvEstimasi = findViewById<TextView>(R.id.tvEstimasiTotal)

        findViewById<View>(R.id.boxDate).setOnClickListener {
            if (supportFragmentManager.findFragmentByTag("DATE_PICKER") != null) return@setOnClickListener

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
                val hitungDurasi = ((endUtc - startUtc) / 86400000L).toInt() + 1

                if (hitungDurasi > 14) {
                    Toast.makeText(
                        this,
                        "Maksimal peminjaman 14 hari",
                        Toast.LENGTH_LONG
                    ).show()
                    return@addOnPositiveButtonClickListener
                }

                tanggalMulaiMillis = startUtc
                durasiHari = hitungDurasi
                dateText = formatRentangTanggal(startUtc, endUtc)

                tvDate.text = dateText
                tvDays.text = "Durasi: $durasiHari hari"
                tvEstimasi.text = "Total Estimasi: ${formatRupiah(harga * durasiHari)}"
            }

            picker.show(supportFragmentManager, "DATE_PICKER")
        }

        findViewById<Button>(R.id.btnAddCart).setOnClickListener {
            if (dateText == null) {
                Toast.makeText(this, "Pilih tanggal sewa dulu di kalender", Toast.LENGTH_SHORT).show()
            } else {
                val existing = CartStorage.items.find {
                    it.nama == nama && it.tanggalSewa == dateText
                }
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
                Toast.makeText(this, "$nama ditambahkan ke keranjang!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, CartActivity::class.java))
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