package com.example.kemasdulu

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

class ProductListActivity : AppCompatActivity() {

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
            kategoriDipilih != "All" -> kategoriDipilih
            searchAwal.isNotEmpty() -> "Search: $searchAwal"
            else -> "All Gear"
        }
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        // 1. Seluruh 42 data produk KemasDulu
        val semuaProduk = listOf(
            // TENTS (6)
            Produk("Naturehike Cloud Up 2", 45000, "Tenda ringan double layer untuk 2 orang dengan rangka freestanding. Praktis dibawa dan mudah didirikan untuk pendakian maupun camping santai.", "Tents", "2 Orang", R.drawable.naturehike_cloudup2p),
            Produk("Eiger Bayan 2P", 40000, "Tenda dari brand lokal untuk 2 orang. Pilihan hemat yang nyaman untuk pendakian atau camping berdua.", "Tents", "2 Orang", R.drawable.eiger_bayan_2p),
            Produk("Snow Peak Land Nest", 85000, "Tenda premium dari Snow Peak untuk 4 orang dengan ruang yang lega. Cocok untuk camping keluarga atau kelompok kecil.", "Tents", "4 Orang", R.drawable.snowpeak_landnest_4p),
            Produk("Eiger X-Santalum", 55000, "Tenda 4 orang yang kokoh dan lapang. Pas untuk camping bersama teman atau keluarga dengan harga bersahabat.", "Tents", "4 Orang", R.drawable.eiger_xsantalum_4p),
            Produk("Naturehike Cape", 120000, "Tenda besar untuk 8 orang dengan ruang luas. Ideal untuk camping rombongan, gathering, atau acara komunitas.", "Tents", "8 Orang", R.drawable.naturehike_cape_8p),
            Produk("Eiger Novus Guardian", 150000, "Tenda kapasitas besar 8 orang dari Eiger. Cocok untuk camping grup yang membutuhkan ruang berkumpul dan beristirahat bersama.", "Tents", "8 Orang", R.drawable.eiger_novusguardian_8p),

            // BACKPACKS (6)
            Produk("Salomon ADV SKIN 5", 155000, "Rompi hydropack 5 liter yang ringan dan pas di badan. Cocok untuk trail running dan hiking cepat dengan perlengkapan minimalis.", "Backpacks", "Hydropack", R.drawable.hydropack_salomon_advskin5),
            Produk("adidas Terrex Multi Climacool 5L", 90000, "Hydropack 5 liter yang ringkas dan nyaman dipakai. Muat untuk air minum, camilan, dan barang kecil saat trekking singkat.", "Backpacks", "Hydropack", R.drawable.hydropack_adidas_terrex5l),
            Produk("Osprey Sportlite 20", 85000, "Daypack ringan 20 liter dari Osprey. Praktis untuk pendakian tektok atau aktivitas outdoor sehari.", "Backpacks", "Daypack", R.drawable.daypack_osprey_sportlite20),
            Produk("Osprey Hikelite 26", 70000, "Daypack 26 liter dengan ruang lebih lega. Nyaman dipakai untuk pendakian sehari yang membawa jaket dan bekal.", "Backpacks", "Daypack", R.drawable.daypack_osprey_hikelite26),
            Produk("Osprey Atmos AG 50", 295000, "Carrier 50 liter dengan sistem punggung Anti-Gravity yang membuat beban terasa lebih nyaman. Cocok untuk pendakian beberapa hari.", "Backpacks", "Carrier", R.drawable.carrier_osprey_atmos50),
            Produk("Osprey Kestrel LT 65", 190000, "Carrier berkapasitas besar untuk perjalanan multi-hari. Muat membawa tenda, sleeping bag, dan logistik dalam satu tas.", "Backpacks", "Carrier", R.drawable.carrier_osprey_kestrel65),

            // SLEEPING GEAR (6)
            Produk("Rab Mythic Ultra", 150000, "Sleeping bag ultralight dari Rab dengan kehangatan tinggi. Cocok untuk malam yang dingin di gunung dan mudah dikemas kecil.", "Sleeping Gear", "Sleeping Bag", R.drawable.rab_mythic_ultra),
            Produk("Marmot Lithium", 100000, "Sleeping bag hangat dari Marmot untuk suhu sangat dingin. Pilihan tepat untuk pendakian di ketinggian.", "Sleeping Gear", "Sleeping Bag", R.drawable.marmot_lithium),
            Produk("Snow Peak Compact Mat", 60000, "Matras alas tidur yang ringkas dan ringan. Melindungi tubuh dari dinginnya tanah saat tidur di tenda.", "Sleeping Gear", "Matras", R.drawable.snowpeak_compact_mat),
            Produk("Decathlon Forclaz MT500", 25000, "Matras trekking seri MT500 yang ringan dan mudah dibawa. Menjadi alas tidur sekaligus penahan dingin dari tanah.", "Sleeping Gear", "Matras", R.drawable.decathlon_forclaz_mt500),
            Produk("Naturehike Inflatable Pillow", 15000, "Bantal tiup yang ringan dan bisa dilipat kecil. Membuat tidur di tenda lebih nyaman tanpa memenuhi ruang tas.", "Sleeping Gear", "Bantal", R.drawable.naturehike_inflatable_pillow),
            Produk("Decathlon Ultim Comfort", 20000, "Perlengkapan tidur seri Ultim Comfort dari Decathlon yang dirancang untuk kenyamanan istirahat saat camping.", "Sleeping Gear", "Lainnya", R.drawable.decathlon_ultim_comfort),

            // COOKING GEAR (6)
            Produk("Snow Peak GigaPower Stove 2.0", 35000, "Kompor gas portabel yang ringkas dan ringan. Praktis untuk merebus air dan memasak saat pendakian.", "Cooking Gear", "Kompor", R.drawable.snow_peak_gigapower_stove),
            Produk("Naturehike Snowfield G01", 45000, "Kompor gas lipat model meja. Ideal untuk camping santai dan memasak untuk kelompok kecil.", "Cooking Gear", "Kompor", R.drawable.naturehike_snowfield_g01),
            Produk("Snow Peak Trek 900 Titanium", 30000, "Cooker titanium yang ringan dan tahan karat. Cocok untuk merebus air, memasak mi, atau menyeduh minuman panas.", "Cooking Gear", "Alat Masak", R.drawable.snow_peak_trek_900),
            Produk("Naturehike TrailCook Cookset", 25000, "Set alat masak untuk camping dengan desain ringkas. Mudah dibawa dan lengkap untuk kebutuhan masak di tenda.", "Cooking Gear", "Alat Masak", R.drawable.naturehike_trailcook_set),
            Produk("Snow Peak GigaPower 110", 45000, "Tabung gas isi 110 gram untuk kompor gas. Ukuran kecil, pas untuk perjalanan singkat 1-2 hari.", "Cooking Gear", "Tabung Gas", R.drawable.snow_peak_gigapower_110),
            Produk("Snow Peak GigaPower 250", 65000, "Tabung gas isi 250 gram untuk kompor gas. Pilihan untuk perjalanan lebih lama atau kelompok yang lebih besar.", "Cooking Gear", "Tabung Gas", R.drawable.snow_peak_gigapower_250),

            // HIKING GEAR (8)
            Produk("Eiger Javelin", 45000, "Tongkat trekking untuk menjaga keseimbangan dan meringankan beban lutut saat menanjak maupun menurun.", "Hiking Gear", "Trekking Pole", R.drawable.eiger_javelin_trekking_pole),
            Produk("Decathlon Forclaz MT900", 50000, "Tongkat trekking seri MT900 yang kokoh dan nyaman digenggam untuk trek panjang.", "Hiking Gear", "Trekking Pole", R.drawable.decathlon_forclaz_mt900),
            Produk("Eiger Monocle 350", 25000, "Lampu kepala ringan untuk penerangan saat pendakian malam atau mendirikan tenda, sehingga tangan tetap bebas.", "Hiking Gear", "Headlamp", R.drawable.eiger_monocle_350),
            Produk("Decathlon Forclaz HL500 USB V3", 30000, "Lampu kepala yang bisa diisi ulang lewat USB, praktis tanpa perlu mengganti baterai.", "Hiking Gear", "Headlamp", R.drawable.decathlon_forclaz_hl500_usb_v3),
            Produk("Salomon Quest 4 GTX", 65000, "Sepatu hiking tinggi dengan lapisan Gore-Tex yang tahan air. Stabil dan melindungi pergelangan kaki di medan berat.", "Hiking Gear", "Hiking Shoes", R.drawable.salomon_quest_4_gtx),
            Produk("Salomon X Ultra Alpine GTX", 55000, "Sepatu hiking Gore-Tex yang tahan air, ringan, dan lincah untuk jalur berbatu maupun basah.", "Hiking Gear", "Hiking Shoes", R.drawable.salomon_x_ultra_alpine_gtx),
            Produk("Arc'teryx Beta AR", 100000, "Jaket hardshell premium yang tahan air dan angin. Melindungi dari hujan dan cuaca ekstrem di gunung.", "Hiking Gear", "Jacket", R.drawable.arcteryx_beta_ar_jacket),
            Produk("Rab Kinetic 2.0", 65000, "Jaket waterproof yang fleksibel dan breathable, nyaman dipakai bergerak saat mendaki.", "Hiking Gear", "Jacket", R.drawable.rab_kinetic_2_0_jacket),

            // ACCESSORIES (10)
            Produk("Eiger Dry Bag 13L", 25000, "Tas kedap air 13 liter untuk melindungi pakaian dan gadget dari hujan atau cipratan air.", "Accessories", "Dry Bag", R.drawable.drybag_eiger_13l),
            Produk("Naturehike Dry Bag 25L", 30000, "Tas kedap air 25 liter dengan ruang lebih besar untuk menyimpan perlengkapan agar tetap kering.", "Accessories", "Dry Bag", R.drawable.drybag_naturehike_25l),
            Produk("Eiger A11098KW", 15000, "Carabiner untuk menggantung dan mengamankan perlengkapan di tas atau tenda.", "Accessories", "Carabiner", R.drawable.carabiner_eiger_a11098kw),
            Produk("Eiger A2448-S", 18000, "Carabiner ringkas untuk menggantung botol, lampu, atau perlengkapan kecil lainnya.", "Accessories", "Carabiner", R.drawable.carabiner_eiger_a2448s),
            Produk("Osprey Ultralight Medium", 35000, "Pelindung hujan ultralight ukuran medium untuk menjaga isi tas tetap kering.", "Accessories", "Rain Cover", R.drawable.raincover_osprey_medium),
            Produk("The North Face Pack Rain Cover", 30000, "Pelindung hujan untuk tas carrier atau daypack yang melindungi dari hujan dan lumpur.", "Accessories", "Rain Cover", R.drawable.raincover_tnf_pack),
            Produk("Eiger Iron Crow Multy Tool", 25000, "Alat multifungsi dengan beberapa fungsi dalam satu genggaman. Berguna untuk kebutuhan darurat dan camping.", "Accessories", "Multifunction Knife", R.drawable.knife_eiger_iron_crow),
            Produk("Eiger Bishop 6119", 20000, "Pisau lipat multifungsi yang ringkas, praktis untuk memotong makanan, tali, dan keperluan camping.", "Accessories", "Multifunction Knife", R.drawable.knife_eiger_bishop_6119),
            Produk("Paracord Product 01", 10000, "Tali paracord yang kuat dan serbaguna. Cocok untuk memasang flysheet, jemuran, atau mengikat barang.", "Accessories", "Paracord", R.drawable.paracord_produk1),
            Produk("Paracord Product 02", 15000, "Tali paracord serbaguna untuk mengikat perlengkapan, membuat jemuran, atau menambah tali tenda.", "Accessories", "Paracord", R.drawable.paracord_produk1)
        )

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
                    text = jenis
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
                        item.deskripsi.contains(q, ignoreCase = true)
            }

            cocokFilter && cocokKeyword
        }
        adapter.updateData(hasil)
    }
}