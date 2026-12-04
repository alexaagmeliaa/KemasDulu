# KemasDulu — Outdoor Rental App

Aplikasi Android penyewaan perlengkapan camping dan hiking (**Sewa. Jelajah. Cerita.**) berbasis Kotlin (XML + View).

## Fitur yang Sudah Selesai
- **Splash Screen & Onboarding**: Halaman pembuka dan pengenalan aplikasi.
- **Login & Register**: Validasi kelengkapan data saat registrasi, toggle *visible/invisible* password, penyimpanan akun lokal menggunakan `SharedPreferences`, serta pengecekan akun terdaftar saat login.
- **Home**: Banner promo *auto-slide* (4 gambar), pencarian produk dengan kata kunci bahasa Indonesia, tombol *See all* ke halaman Categories, dan akses langsung dari grid kategori ke katalog produk.
- **Categories**: Daftar 6 kategori perlengkapan outdoor (*Tents, Backpacks, Sleeping Gear, Cooking Gear, Hiking Gear, Accessories*) dengan fitur pencarian kategori.
- **Product Catalog List**: Katalog berisi 42 produk dengan filter chip dinamis per jenis, pencarian produk, dan tombol favorit.
- **Product Detail**: Foto produk (*tap* untuk tampilan layar penuh), deskripsi & spesifikasi, pemilihan tanggal selesai sewa lewat kalender (`MaterialDatePicker`) dengan perhitungan durasi hari dan total estimasi otomatis, serta tombol *Add to Cart*.
- **My Cart**: Daftar item sewa, ubah jumlah (`+` / `-`), hapus item, dan perhitungan total harga otomatis.

## Cara Menjalankan Proyek
1. Clone repository ini atau buka folder proyek di **Android Studio**.
2. Tunggu proses **Gradle Sync** selesai.
3. Jalankan aplikasi di Emulator atau perangkat Android (**Run ▶**).
