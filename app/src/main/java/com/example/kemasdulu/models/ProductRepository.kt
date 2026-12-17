package com.example.kemasdulu.models

import com.example.kemasdulu.R

/**
 * Satu sumber data untuk seluruh 42 produk KemasDulu.
 * Dipakai oleh ProductListActivity dan WishlistActivity agar tidak duplikasi.
 */
object ProductRepository {

    val allProducts: List<Produk> = listOf(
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
}
