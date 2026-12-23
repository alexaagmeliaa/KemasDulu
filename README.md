# KemasDulu — Outdoor Rental App

> **Sewa. Jelajah. Cerita.**

**KemasDulu** adalah aplikasi Android berbasis **Kotlin (XML View)** untuk penyewaan perlengkapan camping dan hiking. Pelanggan dapat memilih perlengkapan, mengatur tanggal sewa, membayar, melacak pesanan, hingga mengembalikan barang. Aplikasi ini juga menyediakan **Panel Admin** untuk mengelola toko.

---

## Fitur Pelanggan

- **Splash Screen & Onboarding**: halaman pembuka dan pengenalan aplikasi.
- **Akun**: daftar, login, lihat/sembunyikan password, lupa password (verifikasi email, NIK, dan tanggal lahir), serta data terpisah untuk setiap akun.
- **Beranda**: banner promo otomatis, pencarian produk, dan akses cepat ke kategori.
- **Katalog**: 42 produk dalam 6 kategori (*Tenda, Tas Ransel, Perlengkapan Tidur, Perlengkapan Masak, Perlengkapan Pendakian, Aksesori*) dengan filter, pencarian, dan Wishlist.
- **Detail Produk**: foto layar penuh, deskripsi, kalender tanggal sewa (maksimal 14 hari), pengecekan stok, serta ulasan dan rating.
- **Keranjang**: ubah jumlah, pilih item, atur ulang tanggal, hapus item, dan total otomatis.
- **Checkout**: Ambil di Toko atau Antar ke Alamat (GoSend / GrabExpress), buku alamat, scan identitas jaminan, voucher, ongkir, dan biaya layanan.
- **Pembayaran & Nota**: QRIS, Transfer Bank, GoPay, OVO, DANA (mode demo), unggah bukti bayar, dan nota digital dengan barcode.
- **Pesanan & Pengembalian**: lacak status, peta kurir, pembatalan pesanan, pengembalian (antar ke toko atau jemput kurir), dan denda keterlambatan.
- **Pengaturan**: Bahasa Indonesia / English, notifikasi pengingat, ubah password, dan reset data demo.

---

## Panel Admin

Akun admin bawaan untuk demo:

| Email | Password |
|---|---|
| `admin@kemasdulu.com` | `admin123` |

Menu yang tersedia:

- **Dashboard**: jumlah produk, pengguna, pesanan, dan pendapatan.
- **Kelola Produk**: tambah, ubah, sembunyikan, hapus, dan atur ulang katalog.
- **Kelola Pesanan**: lihat identitas dan bukti bayar, ubah status, tandai lunas, dan hapus pesanan.
- **Kelola Pengguna**: reset password, blokir, dan hapus akun.
- **Voucher & Promo**: kode diskon persen atau nominal.
- **Banner & Promo**: gambar dan visibilitas banner Beranda.
- **Rekening & QRIS**: kelola rekening bank dan gambar QRIS.
- **Laporan Penjualan**: ringkasan, grafik 7 hari, produk terlaris, serta ekspor CSV dan PDF.
- **Riwayat Aktivitas**: catatan perubahan yang dilakukan admin.
- **Pengaturan Aplikasi**: bahasa, notifikasi, tarif denda, dan reset data demo.

---

## Teknologi

- **Bahasa**: Kotlin
- **Tampilan**: XML Layout dan Material Components
- **Penyimpanan**: lokal dengan SharedPreferences dan Gson
- **Build System**: Gradle

---

## Cara Menjalankan

1. Clone repository:
   ```bash
   git clone https://github.com/alexaagmeliaa/KemasDulu.git
   ```
2. Buka folder proyek di Android Studio.
3. Tunggu proses Gradle Sync selesai.
4. Hubungkan HP Android (USB Debugging) atau jalankan emulator.
5. Klik tombol **Run ▶**.

---

## Tim Pengembang

| No | Nama | NIM |
|---|---|---|
| 1 | Arya Kusuma Dinata | 1224005 |
| 2 | Alexa Agmelia Rahayu | 1224016 |
| 3 | Muhammad Irfan Abdul Aziz Ramdani | 1224014 |

Mata Kuliah Pemrograman Mobile · Dosen Pengampu: Tantra, S.Kom  
Program Studi Teknik Informatika, STMIK Bandung · 2026
