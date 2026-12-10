# Lanjutan Perbaikan KemasDulu

Aplikasi: KemasDulu (sewa perlengkapan outdoor) - Kotlin + XML Views, tanpa backend, data lokal di SharedPreferences (`AppPreferences`).

## Prioritas utama: halaman Profile yang masih Toast

Keempat menu ini ada di `ProfileActivity` (`menuAddress`, `menuPayment`, `menuHelp`, `menuAbout`) dan saat ini hanya menampilkan Toast. Buat Activity sungguhan untuk masing-masing.

Pola umum untuk semua halaman baru:
- Extend `BaseActivity` (agar bahasa ID/EN mengikuti pengaturan).
- Header dengan tombol back (`ic_back`) + judul, background `@color/cream_card`, kartu `bg_card`.
- Daftarkan activity di `AndroidManifest.xml`.
- Tambahkan semua teks ke `res/values/strings_ui.xml` dan `res/values-en/strings_ui.xml` (jangan hardcode).

### 1. Address
- **Sekarang:** Toast "Alamat Toko: ...".
- **Saran:** `AddressActivity` berisi daftar alamat (label: Rumah/Kantor), form tambah/edit (nama penerima, no. HP, alamat lengkap, kota, kode pos), tandai satu sebagai alamat utama.
- Simpan daftar alamat di SharedPreferences (Gson), sama seperti `OrderModel`.
- Alamat utama otomatis mengisi `etDeliveryAddress` di Checkout saat memilih Delivery.

### 2. Payment Method
- **Sekarang:** Toast daftar metode.
- **Saran:** `PaymentMethodActivity` menampilkan kartu GoPay/OVO/DANA/Transfer Bank/QRIS, bisa memilih metode default yang tersimpan.
- Metode default dipakai otomatis di Checkout dan halaman Pembayaran.
- Tanpa payment gateway - hanya preferensi metode.

### 3. Help & Support
- **Sekarang:** Toast email support.
- **Saran:** `HelpSupportActivity` berisi FAQ (daftar pertanyaan yang bisa dibuka-tutup), kontak support (email/WhatsApp), dan tombol "Kirim Email" yang membuka aplikasi email via `Intent.ACTION_SENDTO`.

### 4. About
- **Sekarang:** Toast versi.
- **Saran:** `AboutActivity` berisi logo, nama aplikasi, versi (`BuildConfig.VERSION_NAME`), deskripsi singkat, kontak/developer, dan lisensi library open-source (uCrop, Gson, Material Components).

## Opsional (jika masih ada waktu)

| Fitur | Kondisi sekarang | Saran |
|---|---|---|
| Banner promo Home | Statis | Auto-slide dengan `ViewFlipper.startFlipping()` |
| Keranjang | Hilang saat app ditutup (in-memory) | Simpan `CartStorage` ke SharedPreferences (Gson) |
| Notifikasi pengingat | Toggle hanya menyimpan preferensi | `NotificationManager` + `AlarmManager`/WorkManager |
| Wishlist kosong | Grid kosong tanpa pesan | Tampilkan empty state |
| Reset data demo | Hanya stok | Reset juga order & wishlist |
| Pembayaran | Mode demo | Integrasi Midtrans sandbox (butuh backend kecil) |
| Kurir GoSend/Grab | Input alamat simulasi | Integrasi API kurir resmi |
| Verifikasi pembayaran | Manual/demo | Backend + webhook payment gateway |
| Bahasa | UI sudah ID/EN | Konten katalog produk masih Indonesia (data produk) |

## Catatan penting untuk pengembang berikutnya

- **Bahasa:** semua activity extend `BaseActivity` (menerapkan locale dari `AppPreferences.getLanguage`). String ada di `values/` dan `values-en/` (`strings_auto.xml`, `strings_ui.xml`, `strings_toast.xml`, `strings.xml`). Jangan menambah teks hardcoded.
- **Akun:** prefs `kemasdulu_auth`; password hash SHA-256 (`utils/PasswordUtils.kt`).
- **Katalog produk:** satu sumber data di `models/ProductRepository.kt` (42 produk).
- **Order:** `OrderModel` (status pesanan + `paymentStatus`) disimpan sebagai JSON di prefs; helper di `utils/AppPreferences.kt`.
- **Stok:** maks 5 per produk; berkurang saat checkout, kembali saat batal/selesai.
- **Build:** `gradlew assembleDebug` (JDK 17+; di mesin ini JDK 25 dari folder `.gradle`). APK: `app/build/outputs/apk/debug/app-debug.apk`.
- **Uji cepat:** install APK ke HP/emulator, lalu cek alur Home → kategori → produk → pilih tanggal → keranjang → checkout → pembayaran → order success, serta My Orders → Track Order.
