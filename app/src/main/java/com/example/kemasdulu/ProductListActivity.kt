package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.Produk
import com.example.kemasdulu.utils.ProductStore

class ProductListActivity : BaseActivity() {

    private lateinit var adapter: ProdukAdapter
    private lateinit var produkKategori: List<Produk>
    private var filterAktif = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_list)

        val kategoriAwal = intent.getStringExtra("EXTRA_KATEGORI") ?: "Tents"
        val searchAwal = intent.getStringExtra("EXTRA_SEARCH").orEmpty()

        // Deteksi otomatis kategori jika datang dari Search Bar Home (misal "tas" -> "Backpacks")
        val qAwal = searchAwal.trim().lowercase()
        val kategoriDipilih = if (kategoriAwal.equals("All", ignoreCase = true) && qAwal.isNotEmpty()) {
            when {
                qAwal.contains("tenda") -> "Tents"
                qAwal == "tas" || qAwal.contains("ransel") || qAwal.contains("backpack") || qAwal.contains("carrier") || qAwal.contains("daypack") || qAwal.contains("hydropack") -> "Backpacks"
                qAwal.contains("tidur") || qAwal.contains("sleeping") || qAwal.contains("matras") || qAwal.contains("kasur") || qAwal.contains("bantal") -> "Sleeping Gear"
                qAwal.contains("masak") || qAwal.contains("kompor") || qAwal.contains("gas") || qAwal.contains("panci") -> "Cooking Gear"
                qAwal.contains("mendaki") || qAwal.contains("hiking") || qAwal.contains("sepatu") || qAwal.contains("jaket") || qAwal.contains("senter") || qAwal.contains("lampu") || qAwal.contains("tongkat") -> "Hiking Gear"
                qAwal.contains("aksesoris") || qAwal.contains("accessories") || qAwal.contains("pisau") || qAwal.contains("tali") || qAwal.contains("carabiner") || qAwal.contains("rain cover") || qAwal.contains("dry bag") -> "Accessories"
                else -> "All"
            }
        } else {
            kategoriAwal
        }

        findViewById<TextView>(R.id.tvTitle).text = when {
            kategoriDipilih != "All" -> Labels.kategori(this, kategoriDipilih)
            searchAwal.isNotEmpty() -> getString(R.string.pl_search_title, searchAwal)
            else -> getString(R.string.pl_all_gear)
        }
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        // 1. Seluruh data produk KemasDulu (termasuk produk tambahan admin)
        val semuaProduk = ProductStore.getVisible(this)

        // 2. Saring produk sesuai kategori yang dipilih
        produkKategori = if (kategoriDipilih.equals("All", ignoreCase = true)) {
            semuaProduk
        } else {
            semuaProduk.filter { it.kategori.equals(kategoriDipilih, ignoreCase = true) }
        }

        // 3. Setup RecyclerView Grid 2 Kolom & klik produk -> ProductDetailActivity
        val rvProducts = findViewById<RecyclerView>(R.id.rvProducts)
        rvProducts.layoutManager = GridLayoutManager(this, 2)
        adapter = ProdukAdapter(produkKategori) { produkDipilih ->
            val intentDetail = Intent(this, ProductDetailActivity::class.java).apply {
                putExtra("EXTRA_NAMA", produkDipilih.nama)
                putExtra("EXTRA_HARGA", produkDipilih.harga)
                putExtra("EXTRA_DESKRIPSI", produkDipilih.deskripsi)
                putExtra("EXTRA_KATEGORI", produkDipilih.kategori)
                putExtra("EXTRA_JENIS", produkDipilih.jenis)
                putExtra("EXTRA_GAMBAR", produkDipilih.gambar)
                putExtra("EXTRA_GAMBAR_URI", produkDipilih.gambarUri)
            }
            startActivity(intentDetail)
        }
        rvProducts.adapter = adapter

        // 4. Setup Filter Chip dinamis (selalu sama seperti dari Categories: All + jenis)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val chipRow = findViewById<LinearLayout>(R.id.chipRow)
        val daftarFilter = if (kategoriDipilih.equals("All", ignoreCase = true)) {
            listOf("All") + produkKategori.map { it.kategori }.distinct()
        } else {
            listOf("All") + produkKategori.map { it.jenis }.distinct()
        }

        fun renderChips() {
            chipRow.removeAllViews()
            for (jenis in daftarFilter) {
                val chip = TextView(this).apply {
                    text = if (kategoriDipilih.equals("All", ignoreCase = true)) {
                        Labels.kategori(context, jenis)
                    } else {
                        Labels.jenis(context, jenis)
                    }
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(36, 16, 36, 16)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = 16 }

                    val aktif = (jenis == filterAktif)
                    setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
                    setTextColor(ContextCompat.getColor(context, if (aktif) R.color.white else R.color.green_dark))

                    setOnClickListener {
                        filterAktif = jenis
                        renderChips()
                        filterProduk(etSearch.text.toString(), filterAktif, kategoriDipilih)
                    }
                }
                chipRow.addView(chip)
            }
        }

        renderChips()

        // 5. Pencarian awal & real-time
        if (searchAwal.isNotEmpty()) {
            etSearch.setText(searchAwal)
            filterProduk(searchAwal, filterAktif, kategoriDipilih)
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterProduk(etSearch.text.toString(), filterAktif, kategoriDipilih)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        // Segarkan label stok setelah checkout / pembatalan di layar lain
        adapter.notifyDataSetChanged()
    }

    private fun filterProduk(keyword: String, filter: String, kategoriDipilih: String) {
        val q = keyword.trim().lowercase()

        val targetJenis = when {
            q == "kompor" || q.contains("kompor") -> "Kompor"
            q.contains("alat masak") || q.contains("panci") -> "Alat Masak"
            q == "gas" || q.contains("tabung gas") -> "Tabung Gas"
            q.contains("bantal") -> "Bantal"
            q.contains("matras") || q.contains("kasur") -> "Matras"
            q.contains("sleeping bag") || q.contains("kantong tidur") -> "Sleeping Bag"
            q.contains("tongkat") || q.contains("pole") -> "Trekking Pole"
            q.contains("senter") || q.contains("lampu") || q.contains("headlamp") -> "Headlamp"
            q.contains("sepatu") -> "Hiking Shoes"
            q.contains("jaket") || q.contains("jacket") -> "Jacket"
            q.contains("pisau") || q.contains("knife") -> "Multifunction Knife"
            q.contains("tali") || q.contains("paracord") -> "Paracord"
            q.contains("jas hujan") || q.contains("rain cover") -> "Rain Cover"
            q.contains("dry bag") || q.contains("tas anti air") -> "Dry Bag"
            q.contains("carabiner") || q.contains("pengait") -> "Carabiner"
            else -> ""
        }

        val targetKategori = when {
            q.contains("tenda") -> "Tents"
            q == "tas" || q.contains("ransel") || q.contains("backpack") || q.contains("carrier") -> "Backpacks"
            q.contains("tidur") -> "Sleeping Gear"
            q.contains("masak") -> "Cooking Gear"
            q.contains("mendaki") || q.contains("hiking") -> "Hiking Gear"
            q.contains("aksesoris") || q.contains("accessories") -> "Accessories"
            else -> ""
        }

        val hasil = produkKategori.filter { item ->
            val cocokFilter = if (kategoriDipilih.equals("All", ignoreCase = true)) {
                filter == "All" || item.kategori.equals(filter, ignoreCase = true)
            } else {
                filter == "All" || item.jenis.equals(filter, ignoreCase = true)
            }

            val cocokKeyword = when {
                q.isEmpty() -> true
                targetJenis.isNotEmpty() -> item.jenis.equals(targetJenis, ignoreCase = true)
                targetKategori.isNotEmpty() -> item.kategori.equals(targetKategori, ignoreCase = true)
                else -> item.nama.contains(q, ignoreCase = true) ||
                        item.jenis.contains(q, ignoreCase = true) ||
                        item.kategori.contains(q, ignoreCase = true) ||
                        item.deskripsi.contains(q, ignoreCase = true) ||
                        Labels.jenis(this, item.jenis).contains(q, ignoreCase = true) ||
                        Labels.kategori(this, item.kategori).contains(q, ignoreCase = true) ||
                        Labels.deskripsi(this, item.nama, item.deskripsi).contains(q, ignoreCase = true)
            }

            cocokFilter && cocokKeyword
        }
        adapter.updateData(hasil)
    }
}