package com.example.kemasdulu

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.models.CheckoutDraft
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PaymentConfig
import java.io.File
import java.io.IOException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckoutActivity : BaseActivity() {

    private lateinit var scrollCheckout: ScrollView
    private lateinit var etDeliveryAddress: EditText
    private lateinit var layoutDeliveryDetails: LinearLayout
    private lateinit var rbPickup: RadioButton
    private lateinit var rbDelivery: RadioButton
    private lateinit var btnUploadIdentity: AppCompatButton
    private lateinit var tvIdentityHint: TextView
    private lateinit var layoutIdentityFile: LinearLayout
    private lateinit var ivIdentityThumb: ImageView
    private lateinit var tvIdentityFileName: TextView
    private lateinit var cbTerms: CheckBox
    private lateinit var btnConfirmCheckout: Button
    private lateinit var tvTotalCheckout: TextView
    private lateinit var layoutTransferInfo: LinearLayout
    private lateinit var tvTransferInfo: TextView
    private lateinit var btnCopyRekening: AppCompatButton
    private lateinit var daftarRadio: Map<String, RadioButton>

    private var fulfillmentType = "Pickup at Store"
    private var deliveryCourier = "GoSend"
    private var paymentMethod = "GoPay"
    private var identityFile: File? = null
    private var identityName: String? = null
    private var pendingOrderId: String? = null
    private var isProcessing = false

    /** Pemilih foto lewat Activity Result API (OpenDocument) agar nama file asli tetap terbaca. */
    private val pickIdentityLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) prosesFotoIdentitas(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        bindViews()
        setupDeliveryOptions()
        setupIdentity()
        setupPaymentMethods()
        setupTerms()
        setupMaps()
        restoreDraft()
        updateTotal()
        setupPayNow()
    }

    override fun onPause() {
        super.onPause()
        // Simpan draft agar foto & pilihan tetap ada saat Activity dibuat ulang / aplikasi ditutup.
        if (!isFinishing) simpanDraft()
    }

    private fun bindViews() {
        scrollCheckout = findViewById(R.id.scrollCheckout)
        etDeliveryAddress = findViewById(R.id.etDeliveryAddress)
        layoutDeliveryDetails = findViewById(R.id.layoutDeliveryDetails)
        rbPickup = findViewById(R.id.rbPickup)
        rbDelivery = findViewById(R.id.rbDelivery)
        btnUploadIdentity = findViewById(R.id.btnUploadIdentity)
        tvIdentityHint = findViewById(R.id.tvIdentityHint)
        layoutIdentityFile = findViewById(R.id.layoutIdentityFile)
        ivIdentityThumb = findViewById(R.id.ivIdentityThumb)
        tvIdentityFileName = findViewById(R.id.tvIdentityFileName)
        cbTerms = findViewById(R.id.cbTerms)
        btnConfirmCheckout = findViewById(R.id.btnConfirmCheckout)
        tvTotalCheckout = findViewById(R.id.tvTotalCheckout)
        layoutTransferInfo = findViewById(R.id.layoutTransferInfo)
        tvTransferInfo = findViewById(R.id.tvTransferInfo)
        btnCopyRekening = findViewById(R.id.btnCopyRekening)
        daftarRadio = mapOf(
            "GoPay" to findViewById(R.id.rbGopay),
            "OVO" to findViewById(R.id.rbOvo),
            "DANA" to findViewById(R.id.rbDana),
            "Transfer Bank" to findViewById(R.id.rbTransfer),
            "QRIS" to findViewById(R.id.rbQris)
        )

        findViewById<ImageView>(R.id.btnBackCheckout).setOnClickListener { finish() }
    }

    // ================= DELIVERY =================

    private fun setupDeliveryOptions() {
        findViewById<View>(R.id.cardPickup).setOnClickListener { pilihFulfillment("Pickup at Store") }
        findViewById<View>(R.id.cardDelivery).setOnClickListener { pilihFulfillment("Delivery") }
        rbPickup.setOnClickListener { pilihFulfillment("Pickup at Store") }
        rbDelivery.setOnClickListener { pilihFulfillment("Delivery") }

        findViewById<Button>(R.id.btnGosend).setOnClickListener { pilihKurir("GoSend") }
        findViewById<Button>(R.id.btnGrab).setOnClickListener { pilihKurir("GrabExpress") }
    }

    private fun pilihFulfillment(type: String) {
        fulfillmentType = type
        val pickup = type == "Pickup at Store"
        rbPickup.isChecked = pickup
        rbDelivery.isChecked = !pickup
        layoutDeliveryDetails.visibility = if (pickup) View.GONE else View.VISIBLE
    }

    private fun pilihKurir(kurir: String) {
        deliveryCourier = kurir
        val btnGosend = findViewById<Button>(R.id.btnGosend)
        val btnGrab = findViewById<Button>(R.id.btnGrab)
        val gosendAktif = kurir == "GoSend"
        btnGosend.setBackgroundResource(if (gosendAktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
        btnGosend.setTextColor(getColor(if (gosendAktif) R.color.white else R.color.green_dark))
        btnGrab.setBackgroundResource(if (gosendAktif) R.drawable.bg_chip_off else R.drawable.bg_chip_on)
        btnGrab.setTextColor(getColor(if (gosendAktif) R.color.green_dark else R.color.white))
    }

    private fun setupMaps() {
        findViewById<AppCompatButton>(R.id.btnMaps).setOnClickListener {
            val encodedAddress = Uri.encode(PaymentConfig.STORE_ADDRESS)
            val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedAddress")
            val keAplikasiMaps = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
            try {
                if (keAplikasiMaps.resolveActivity(packageManager) != null) {
                    startActivity(keAplikasiMaps)
                } else {
                    // Fallback: buka lewat browser jika Google Maps tidak terpasang
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.t_tidak_ada_app_lokasi), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= IDENTITAS JAMINAN =================

    private fun setupIdentity() {
        btnUploadIdentity.setOnClickListener {
            pickIdentityLauncher.launch(arrayOf("image/*"))
        }
        findViewById<AppCompatButton>(R.id.btnPreviewIdentity).setOnClickListener { tampilkanPreviewIdentitas() }
        findViewById<AppCompatButton>(R.id.btnDeleteIdentity).setOnClickListener { hapusIdentitas() }
        renderIdentity()
    }

    private fun prosesFotoIdentitas(uri: Uri) {
        try {
            val namaAsli = ambilNamaFile(uri) ?: "identitas_${System.currentTimeMillis()}"
            val folder = File(filesDir, "identity_jaminan").apply { if (!exists()) mkdirs() }
            val namaAman = namaAsli.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val tujuan = File(folder, "${System.currentTimeMillis()}_$namaAman")

            contentResolver.openInputStream(uri)?.use { input ->
                tujuan.outputStream().use { output ->
                    var total = 0L
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val dibaca = input.read(buffer)
                        if (dibaca < 0) break
                        total += dibaca
                        if (total > MAKS_UKURAN_IDENTITAS) throw IOException("File terlalu besar")
                        output.write(buffer, 0, dibaca)
                    }
                }
            } ?: throw IOException("Tidak bisa membaca file")

            // Validasi: file harus benar-benar gambar yang bisa didekode
            if (!isGambarValid(tujuan)) {
                tujuan.delete()
                throw IOException("Bukan gambar yang valid")
            }

            hapusFileIdentitas()
            identityFile = tujuan
            identityName = namaAsli
            renderIdentity()
            simpanDraft()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.t_file_tidak_terbaca), Toast.LENGTH_LONG).show()
        }
    }

    private fun ambilNamaFile(uri: Uri): String? {
        var nama: String? = null
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) nama = cursor.getString(index)
            }
        }
        return nama
    }

    private fun isGambarValid(file: File?): Boolean {
        if (file == null || !file.exists()) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    private fun renderIdentity() {
        val file = identityFile
        if (file != null && file.exists() && isGambarValid(file)) {
            layoutIdentityFile.visibility = View.VISIBLE
            btnUploadIdentity.visibility = View.GONE
            tvIdentityHint.visibility = View.GONE
            tvIdentityFileName.text = getString(R.string.nama_file, identityName ?: file.name)
            ivIdentityThumb.setImageBitmap(loadSampledBitmap(file, 600, 400))
        } else {
            layoutIdentityFile.visibility = View.GONE
            btnUploadIdentity.visibility = View.VISIBLE
            tvIdentityHint.visibility = View.VISIBLE
            ivIdentityThumb.setImageDrawable(null)
        }
    }

    private fun hapusIdentitas() {
        hapusFileIdentitas()
        renderIdentity()
        simpanDraft()
        Toast.makeText(this, getString(R.string.t_foto_dihapus), Toast.LENGTH_SHORT).show()
    }

    private fun hapusFileIdentitas() {
        identityFile?.let { if (it.exists()) it.delete() }
        identityFile = null
        identityName = null
    }

    private fun tampilkanPreviewIdentitas() {
        val file = identityFile ?: return
        val bitmap = loadSampledBitmap(file, 1080, 1920)
        if (bitmap == null) {
            Toast.makeText(this, getString(R.string.t_preview_tidak_tersedia), Toast.LENGTH_SHORT).show()
            return
        }

        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F0000000"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val fullImage = ImageView(this).apply {
            setImageBitmap(bitmap)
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

    private fun loadSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= reqWidth &&
            bounds.outHeight / (sampleSize * 2) >= reqHeight
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    // ================= PAYMENT METHOD =================

    private fun setupPaymentMethods() {
        val kartu = mapOf(
            R.id.cardGopay to "GoPay",
            R.id.cardOvo to "OVO",
            R.id.cardDana to "DANA",
            R.id.cardTransfer to "Transfer Bank",
            R.id.cardQris to "QRIS"
        )
        kartu.forEach { (id, method) ->
            findViewById<View>(id).setOnClickListener { pilihPembayaran(method) }
        }
        daftarRadio.forEach { (method, radio) ->
            radio.setOnClickListener { pilihPembayaran(method) }
        }

        renderTransferInfo()

        btnCopyRekening.setOnClickListener {
            val nomor = PaymentConfig.bankAccountNumber ?: return@setOnClickListener
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Nomor Rekening KemasDulu", nomor))
            Toast.makeText(this, getString(R.string.t_rekening_disalin), Toast.LENGTH_SHORT).show()
        }
    }

    private fun pilihPembayaran(method: String) {
        paymentMethod = method
        daftarRadio.forEach { (nama, radio) -> radio.isChecked = nama == method }
        layoutTransferInfo.visibility = if (method == "Transfer Bank") View.VISIBLE else View.GONE
    }

    private fun renderTransferInfo() {
        if (PaymentConfig.isTransferConfigured) {
            tvTransferInfo.text = getString(
                R.string.d_info_transfer,
                PaymentConfig.bankName,
                PaymentConfig.bankAccountNumber,
                PaymentConfig.bankAccountHolder ?: "-"
            )
            btnCopyRekening.visibility = View.VISIBLE
        } else {
            // Jangan mengarang nama bank / nomor rekening.
            tvTransferInfo.text = getString(R.string.d_info_transfer_kosong)
            btnCopyRekening.visibility = View.GONE
        }
    }

    // ================= SYARAT & KETENTUAN =================

    private fun setupTerms() {
        cbTerms.setOnClickListener {
            // CheckBox otomatis ter-toggle sebelum listener; jika baru dicentang, tampilkan dialog.
            if (cbTerms.isChecked) tampilkanTermsDialog()
        }
    }

    private fun tampilkanTermsDialog() {
        val isi = layoutInflater.inflate(R.layout.dialog_terms, null)
        var disetujui = false
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_sk_title))
            .setView(isi)
            .setNegativeButton(getString(R.string.d_tutup)) { _, _ -> cbTerms.isChecked = false }
            .setPositiveButton(getString(R.string.d_setuju)) { _, _ ->
                disetujui = true
                cbTerms.isChecked = true
            }
            // Menutup dialog dengan tombol back / tap di luar tetap dianggap belum setuju
            .setOnDismissListener {
                if (!disetujui) cbTerms.isChecked = false
            }
            .show()
    }

    // ================= DRAFT & TOTAL =================

    private fun simpanDraft() {
        AppPreferences.saveCheckoutDraft(
            this,
            CheckoutDraft(
                identityPath = identityFile?.absolutePath,
                identityName = identityName,
                fulfillmentType = fulfillmentType,
                deliveryCourier = deliveryCourier,
                deliveryAddress = etDeliveryAddress.text.toString(),
                paymentMethod = paymentMethod,
                pendingOrderId = pendingOrderId
            )
        )
    }

    private fun restoreDraft() {
        val draft = AppPreferences.getCheckoutDraft(this) ?: return

        identityFile = draft.identityPath?.let { path -> File(path).takeIf { f -> f.exists() && isGambarValid(f) } }
        identityName = draft.identityName.takeIf { identityFile != null }
        if (identityFile == null) {
            identityName = null
        }

        fulfillmentType = draft.fulfillmentType
        deliveryCourier = draft.deliveryCourier
        etDeliveryAddress.setText(draft.deliveryAddress)
        paymentMethod = draft.paymentMethod
        pendingOrderId = draft.pendingOrderId

        pilihFulfillment(fulfillmentType)
        pilihKurir(deliveryCourier)
        pilihPembayaran(paymentMethod)
        renderIdentity()
    }

    private fun updateTotal() {
        val orderTertunda = pendingOrderId?.let { id ->
            AppPreferences.getOrders(this).find { it.orderId == id }
        }
        val total = orderTertunda?.totalAmount
            ?: CartStorage.items.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        tvTotalCheckout.text = formatRupiah(total)
    }

    // ================= PAY NOW =================

    private fun setupPayNow() {
        btnConfirmCheckout.setOnClickListener {
            if (isProcessing) return@setOnClickListener

            // Cegah transaksi ganda: lanjutkan order lama HANYA jika keranjang sudah kosong
            // (berarti order itu memang dibuat dari keranjang ini). Jika keranjang berisi
            // item baru, ini checkout baru -> order lama diabaikan.
            val tertunda = pendingOrderId
            if (tertunda != null && CartStorage.items.isEmpty()) {
                val order = AppPreferences.getOrders(this).find { it.orderId == tertunda }
                if (order != null && order.status != OrderModel.STATUS_CANCELLED) {
                    lanjutkanOrderTertunda(order)
                    return@setOnClickListener
                }
                pendingOrderId = null
                AppPreferences.clearCheckoutDraft(this)
            } else if (tertunda != null) {
                pendingOrderId = null
                AppPreferences.clearCheckoutDraft(this)
            }

            if (!validasiCheckout()) return@setOnClickListener

            isProcessing = true
            btnConfirmCheckout.isEnabled = false
            buatPesananDanLanjut()
        }
    }

    private fun validasiCheckout(): Boolean {
        val alamat = etDeliveryAddress.text.toString().trim()
        val masalah: Pair<Int, View?>? = when {
            CartStorage.items.isEmpty() -> R.string.t_keranjang_kosong to null
            fulfillmentType == "Delivery" && alamat.isEmpty() ->
                R.string.v_alamat_kosong to etDeliveryAddress
            identityFile == null || !(identityFile?.exists() ?: false) ->
                R.string.v_identitas_kosong to btnUploadIdentity
            !isGambarValid(identityFile) ->
                R.string.v_identitas_rusak to btnUploadIdentity
            paymentMethod.isBlank() -> R.string.v_metode_kosong to null
            !cbTerms.isChecked ->
                R.string.v_sk_belum to cbTerms
            else -> null
        }

        if (masalah != null) {
            Toast.makeText(this, getString(masalah.first), Toast.LENGTH_LONG).show()
            masalah.second?.let { fokusKe(it) }
            return false
        }
        return true
    }

    private fun fokusKe(target: View) {
        target.post {
            target.requestRectangleOnScreen(Rect(0, 0, target.width, target.height), true)
        }
    }

    private fun lanjutkanOrderTertunda(order: OrderModel) {
        bukaPembayaran(order.orderId)
    }

    private fun buatPesananDanLanjut() {
        val order = buatPesanan()
        if (order == null) {
            isProcessing = false
            btnConfirmCheckout.isEnabled = true
            return
        }

        pendingOrderId = order.orderId
        simpanDraft()
        updateTotal()
        bukaPembayaran(order.orderId)
    }

    private fun buatPesanan(): OrderModel? {
        if (CartStorage.items.isEmpty()) {
            Toast.makeText(this, getString(R.string.t_keranjang_kosong), Toast.LENGTH_SHORT).show()
            return null
        }

        // Validasi stok terakhir sebelum stok dikurangi
        val kurangStok = CartStorage.items.firstOrNull { it.qty > AppPreferences.getStock(this, it.nama) }
        if (kurangStok != null) {
            Toast.makeText(this, getString(R.string.t_stok_tidak_cukup_nama, kurangStok.nama), Toast.LENGTH_SHORT).show()
            return null
        }

        val totalAmount = CartStorage.items.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        if (totalAmount <= 0) {
            Toast.makeText(this, getString(R.string.t_total_tidak_valid), Toast.LENGTH_SHORT).show()
            return null
        }

        for (item in CartStorage.items) {
            val currentStock = AppPreferences.getStock(this, item.nama)
            val newStock = (currentStock - item.qty).coerceAtLeast(0)
            AppPreferences.setStock(this, item.nama, newStock)
        }

        val alamat = etDeliveryAddress.text.toString().trim()
        val addressOrStoreText = if (fulfillmentType == "Pickup at Store") {
            PaymentConfig.STORE_ADDRESS
        } else {
            "$deliveryCourier: $alamat"
        }

        val order = OrderModel(
            orderId = generateOrderId(),
            items = CartStorage.items.toList(),
            totalAmount = totalAmount,
            fulfillmentType = fulfillmentType,
            addressOrStore = addressOrStoreText,
            paymentMethod = paymentMethod,
            identityType = "Identitas Jaminan",
            identityImageUri = identityFile?.absolutePath,
            status = OrderModel.STATUS_PREPARING,
            orderTimeMillis = System.currentTimeMillis(),
            rentalDays = CartStorage.items.maxOfOrNull { it.durasiHari } ?: 1,
            paymentStatus = OrderModel.PAYMENT_PENDING
        )

        AppPreferences.saveOrder(this, order)
        CartStorage.items.clear()
        return order
    }

    private fun generateOrderId(): String {
        val waktu = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date())
        return "KD-$waktu${(10..99).random()}"
    }

    private fun bukaPembayaran(orderId: String) {
        startActivity(
            Intent(this, PaymentActivity::class.java)
                .putExtra(PaymentActivity.EXTRA_ORDER_ID, orderId)
        )
        finish()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    private companion object {
        private const val MAKS_UKURAN_IDENTITAS = 20L * 1024 * 1024 // 20 MB
    }
}
