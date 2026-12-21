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
- **Role Admin**: Akun admin khusus dengan panel untuk mengelola produk, pesanan seluruh pengguna, dan akun pengguna. Lihat bagian [Panel Admin](#panel-admin-role-baru).

## Panel Admin (Role Baru)

Aplikasi sekarang punya dua role akun: **Pelanggan** (`user`) dan **Admin** (`admin`).

Akun admin bawaan (dibuat otomatis):

| Email | Password |
|---|---|
| `admin@kemasdulu.com` | `admin123` |

Di layar login ada petunjuk admin yang bisa diketuk untuk mengisi email & password otomatis. Setelah login sebagai admin, aplikasi langsung membuka **Panel Admin**.

Halaman khusus admin:
- **Panel Admin** (`AdminDashboardActivity`) - ringkasan jumlah produk, pengguna, pesanan, pendapatan, dan menu semua halaman kelola.
- **Kelola Produk** (`AdminProductsActivity`) - tambah produk (termasuk gambar sendiri dari galeri), ubah harga/stok/deskripsi, sembunyikan produk dari toko, dan atur ulang katalog.
- **Kelola Pesanan** (`AdminOrdersActivity` + `AdminOrderDetailActivity`) - melihat pesanan dari semua akun, detail lengkap dengan foto identitas & bukti transfer, mengubah status, menandai lunas/belum dibayar, dan menghapus pesanan.
- **Kelola Pengguna** (`AdminUsersActivity`) - menjadikan admin/pelanggan, reset password, blokir akun, dan hapus akun beserta datanya.
- **Laporan Penjualan** (`AdminReportActivity`) - ringkasan pendapatan, grafik 7 hari, produk terlaris, ekspor CSV & PDF.
- **Voucher & Promo** (`AdminVouchersActivity`) - membuat kode diskon persen/nominal, minimal belanja, aktif/nonaktif.
- **Rekening & QRIS** (`AdminPaymentSettingsActivity`) - mengubah rekening bank dan gambar QRIS yang dipakai di alur pembayaran.
- **Banner & Promo** (`AdminBannersActivity`) - menampilkan/menyembunyikan dan mengganti gambar 4 banner Beranda.
- **Riwayat Aktivitas** (`AdminAuditLogActivity`) - audit log aksi admin.
- **Pengaturan Aplikasi** - bahasa, notifikasi, tarif denda, dan reset data demo.

Menu **Panel Admin** juga muncul di halaman Profil saat login sebagai admin. Akun & role disimpan lokal di `SharedPreferences` (`kemasdulu_auth`), sedangkan perubahan katalog admin di `kemasdulu_admin`.

## Pembaruan Fitur

**Admin**
- Gambar produk sendiri saat menambah/mengubah produk.
- Halaman detail pesanan dengan foto identitas jaminan dan bukti pembayaran (bisa diperbesar).
- Laporan penjualan + ekspor CSV/PDF + grafik pendapatan 7 hari.
- Verifikasi pembayaran manual (tandai lunas/belum dibayar) dari detail pesanan.
- Audit log aktivitas admin.
- Kelola banner Beranda, rekening bank, QRIS, dan tarif denda.

**Pelanggan**
- Keranjang tersimpan per akun (tidak hilang saat aplikasi ditutup).
- Buku alamat (Rumah/Kantor) dengan alamat utama yang dipakai checkout.
- Lupa password dengan verifikasi NIK + tanggal lahir.
- Ulasan & rating produk (bisa ditulis setelah pesanan selesai).
- Voucher/promo di halaman checkout.
- Pengecekan ketersediaan stok per tanggal sewa.

**UI/UX**
- Notifikasi lokal saat admin mengubah status pesanan.
- Terjemahan Indonesia/Inggris lengkap (933 string, 0 yang belum diterjemahkan).

## Cara Menjalankan Proyek
1. Clone repository ini atau buka folder proyek di **Android Studio**.
2. Tunggu proses **Gradle Sync** selesai.
3. Jalankan aplikasi di Emulator atau perangkat Android (**Run ▶**).
