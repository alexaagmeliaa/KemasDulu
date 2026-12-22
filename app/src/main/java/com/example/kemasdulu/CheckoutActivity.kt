package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.location.Location
import android.net.Uri
import android.os.Bundle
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
import androidx.appcompat.widget.AppCompatButton
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.models.CheckoutDraft
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PaymentConfig
import com.example.kemasdulu.utils.PaymentPreferences
import com.example.kemasdulu.utils.ProductStore
import com.example.kemasdulu.utils.StockAvailability
import com.example.kemasdulu.utils.Voucher
import com.example.kemasdulu.utils.VoucherStore
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

class CheckoutActivity : BaseActivity() {

    private lateinit var scrollCheckout: ScrollView
    private lateinit var tvDeliveryAddress: TextView
    private lateinit var tvDeliveryDistance: TextView
    private lateinit var btnAturAlamatProfile: AppCompatButton
    private lateinit var layoutDeliveryDetails: LinearLayout
    private lateinit var rbPickup: RadioButton
    private lateinit var rbDelivery: RadioButton
    private lateinit var btnGosend: Button
    private lateinit var btnGrab: Button
    private lateinit var btnUploadIdentity: AppCompatButton
    private lateinit var tvIdentityHint: TextView
    private lateinit var layoutIdentityFile: LinearLayout
    private lateinit var ivIdentityThumb: ImageView
    private lateinit var tvIdentityFileName: TextView
    private lateinit var cbTerms: CheckBox
    private lateinit var btnConfirmCheckout: Button
    private lateinit var tvSubtotalCheckout: TextView
    private lateinit var tvShippingCheckout: TextView
    private lateinit var tvAdminFeeCheckout: TextView
    private lateinit var tvTotalCheckout: TextView
    private lateinit var layoutTransferInfo: LinearLayout
    private lateinit var tvTransferVaNumber: TextView
    private lateinit var tvTransferInfo: TextView
    private lateinit var btnCopyRekening: AppCompatButton
    private lateinit var btnBankBca: AppCompatButton
    private lateinit var btnBankBri: AppCompatButton
    private lateinit var btnBankMandiri: AppCompatButton
    private lateinit var btnBankBni: AppCompatButton
    private lateinit var daftarRadio: Map<String, RadioButton>

    /**
     * Tombol bank di layout adalah 4 slot generik. Isinya (teks & tampil/sembunyi)
     * mengikuti PaymentConfig.supportedBanks, jadi daftar bank cukup diatur di satu tempat.
     */
    private val tombolBank: Map<String, AppCompatButton> by lazy { petaTombolBank() }

    private var fulfillmentType = "Pickup at Store"
    private var deliveryCourier = "GoSend"
    private var paymentMethod = "GoPay"
    private var selectedBank = PaymentConfig.defaultBank.bankName
    private var identityFile: File? = null
    private var identityName: String? = null
    private var identityType: String = "KTP"
    private var pendingOrderId: String? = null
    private var isProcessing = false
    private var jarakKm: Double? = null
    private var voucherAktif: Voucher? = null

    /** Membuka kamera scan khusus (KTP / Kartu Pelajar / Kartu Mahasiswa) dan menerima hasil crop. */
    private val scanIdentityLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val path = result.data?.getStringExtra(IdentityScannerActivity.EXTRA_IMAGE_PATH)
            val jenis = result.data?.getStringExtra(IdentityScannerActivity.EXTRA_IDENTITY_TYPE) ?: "KTP"
            if (!path.isNullOrBlank()) {
                val fileBaru = File(path)
                if (isGambarValid(fileBaru)) {
                    hapusFileIdentitas()
                    identityFile = fileBaru
                    identityType = jenis
                    identityName = getString(R.string.x_scan_result, Labels.kartu(this, jenis))
                    renderIdentity()
                    simpanDraft()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_checkout)

        bindViews()
        setupDeliveryOptions()
        setupIdentity()
        setupPaymentMethods()
        setupTerms()
        setupMaps()
        restoreDraft()
        refreshAlamatDanOngkir()
        setupVoucher()
        updateTotal()
        setupPayNow()
    }

    override fun onResume() {
        super.onResume()
        refreshAlamatDanOngkir()
        updateTotal()
    }

    override fun onPause() {
        super.onPause()
        if (!isFinishing) simpanDraft()
    }

    private fun bindViews() {
        scrollCheckout = findViewById(R.id.scrollCheckout)
        tvDeliveryAddress = findViewById(R.id.tvDeliveryAddress)
        tvDeliveryDistance = findViewById(R.id.tvDeliveryDistance)
        btnAturAlamatProfile = findViewById(R.id.btnAturAlamatProfile)
        layoutDeliveryDetails = findViewById(R.id.layoutDeliveryDetails)
        rbPickup = findViewById(R.id.rbPickup)
        rbDelivery = findViewById(R.id.rbDelivery)
        btnGosend = findViewById(R.id.btnGosend)
        btnGrab = findViewById(R.id.btnGrab)
        btnUploadIdentity = findViewById(R.id.btnUploadIdentity)
        tvIdentityHint = findViewById(R.id.tvIdentityHint)
        layoutIdentityFile = findViewById(R.id.layoutIdentityFile)
        ivIdentityThumb = findViewById(R.id.ivIdentityThumb)
        tvIdentityFileName = findViewById(R.id.tvIdentityFileName)
        cbTerms = findViewById(R.id.cbTerms)
        btnConfirmCheckout = findViewById(R.id.btnConfirmCheckout)
        tvSubtotalCheckout = findViewById(R.id.tvSubtotalCheckout)
        tvShippingCheckout = findViewById(R.id.tvShippingCheckout)
        tvAdminFeeCheckout = findViewById(R.id.tvAdminFeeCheckout)
        tvTotalCheckout = findViewById(R.id.tvTotalCheckout)
        layoutTransferInfo = findViewById(R.id.layoutTransferInfo)
        tvTransferVaNumber = findViewById(R.id.tvTransferVaNumber)
        tvTransferInfo = findViewById(R.id.tvTransferInfo)
        btnCopyRekening = findViewById(R.id.btnCopyRekening)
        btnBankBca = findViewById(R.id.btnBankBca)
        btnBankBri = findViewById(R.id.btnBankBri)
        btnBankMandiri = findViewById(R.id.btnBankMandiri)
        btnBankBni = findViewById(R.id.btnBankBni)
        daftarRadio = mapOf(
            "GoPay" to findViewById(R.id.rbGopay),
            "OVO" to findViewById(R.id.rbOvo),
            "DANA" to findViewById(R.id.rbDana),
            "Transfer Bank" to findViewById(R.id.rbTransfer),
            "QRIS" to findViewById(R.id.rbQris),
            "Cash" to findViewById(R.id.rbCash)
        )

        findViewById<ImageView>(R.id.btnBackCheckout).setOnClickListener { finish() }
    }

    // ================= DELIVERY & ALAMAT PROFILE =================

    private fun setupDeliveryOptions() {
        findViewById<View>(R.id.cardPickup).setOnClickListener { pilihFulfillment("Pickup at Store") }
        findViewById<View>(R.id.cardDelivery).setOnClickListener { pilihFulfillment("Delivery") }
        rbPickup.setOnClickListener { pilihFulfillment("Pickup at Store") }
        rbDelivery.setOnClickListener { pilihFulfillment("Delivery") }

        btnGosend.setOnClickListener { pilihKurir("GoSend") }
        btnGrab.setOnClickListener { pilihKurir("GrabExpress") }

        btnAturAlamatProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun pilihFulfillment(type: String) {
        fulfillmentType = type
        val pickup = type == "Pickup at Store"
        rbPickup.isChecked = pickup
        rbDelivery.isChecked = !pickup
        layoutDeliveryDetails.visibility = if (pickup) View.GONE else View.VISIBLE
        // Cash hanya tersedia untuk pengambilan di toko.
        findViewById<View>(R.id.cardCash).visibility = if (pickup) View.VISIBLE else View.GONE
        if (!pickup && paymentMethod == "Cash") pilihPembayaran("GoPay")
        updateTotal()
    }

    private fun pilihKurir(kurir: String) {
        deliveryCourier = kurir
        val gosendAktif = kurir == "GoSend"
        btnGosend.setBackgroundResource(if (gosendAktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
        btnGosend.setTextColor(getColor(if (gosendAktif) R.color.white else R.color.green_dark))
        btnGrab.setBackgroundResource(if (gosendAktif) R.drawable.bg_chip_off else R.drawable.bg_chip_on)
        btnGrab.setTextColor(getColor(if (gosendAktif) R.color.green_dark else R.color.white))
        updateTotal()
    }

    private fun refreshAlamatDanOngkir() {
        val alamatProfile = AppPreferences.getProfileAddress(this).trim()
        val prefs = getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
        val rawLat = prefs.all[AppPreferences.userKey(this, "profile_lat")]
        val rawLng = prefs.all[AppPreferences.userKey(this, "profile_lng")]
        val lat = (rawLat as? Number)?.toDouble() ?: rawLat?.toString()?.toDoubleOrNull()
        val lng = (rawLng as? Number)?.toDouble() ?: rawLng?.toString()?.toDoubleOrNull()

        jarakKm = if (lat != null && lng != null && !(lat == 0.0 && lng == 0.0)) {
            val hasil = FloatArray(1)
            Location.distanceBetween(STORE_LAT, STORE_LNG, lat, lng, hasil)
            (hasil[0] / 1000.0).coerceAtLeast(0.1)
        } else {
            null
        }

        if (alamatProfile.isBlank()) {
            tvDeliveryAddress.text = getString(R.string.x_co_addr_blank)
            tvDeliveryAddress.setTextColor(getColor(R.color.red_error))
            tvDeliveryDistance.visibility = View.GONE
            btnAturAlamatProfile.text = getString(R.string.x_co_set_addr)
        } else {
            tvDeliveryAddress.text = alamatProfile
            tvDeliveryAddress.setTextColor(getColor(R.color.green_dark))
            btnAturAlamatProfile.text = getString(R.string.x_co_edit_addr)
            val km = jarakKm
            if (km != null) {
                tvDeliveryDistance.visibility = View.VISIBLE
                tvDeliveryDistance.text = getString(R.string.x_co_distance, km)
            } else {
                tvDeliveryDistance.visibility = View.GONE
            }
        }

        btnGosend.text = "GoSend (${formatRupiah(hitungOngkirKurir("GoSend"))})"
        btnGrab.text = "GrabExpress (${formatRupiah(hitungOngkirKurir("GrabExpress"))})"
    }

    private fun hitungOngkirKurir(kurir: String): Int {
        val km = jarakKm
        if (km == null) {
            return if (kurir == "GrabExpress") ONGKIR_GRAB_DEFAULT else ONGKIR_GOSEND_DEFAULT
        }
        val extraKm = ceil((km - 4.0).coerceAtLeast(0.0)).toInt()
        val tarifDasar = if (kurir == "GrabExpress") 11000 else 12000
        return tarifDasar + extraKm * 2500
    }

    private fun hitungOngkir(): Int {
        if (fulfillmentType == "Pickup at Store") return 0
        return hitungOngkirKurir(deliveryCourier)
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
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.t_tidak_ada_app_lokasi), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= SCAN IDENTITAS JAMINAN =================

    private fun setupIdentity() {
        btnUploadIdentity.setOnClickListener {
            val intent = Intent(this, IdentityScannerActivity::class.java).apply {
                putExtra(IdentityScannerActivity.EXTRA_IDENTITY_TYPE, identityType)
            }
            scanIdentityLauncher.launch(intent)
        }
        findViewById<AppCompatButton>(R.id.btnPreviewIdentity).setOnClickListener { tampilkanPreviewIdentitas() }
        findViewById<AppCompatButton>(R.id.btnDeleteIdentity).setOnClickListener { hapusIdentitas() }
        renderIdentity()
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
            tvIdentityFileName.text = getString(R.string.x_scan_result, Labels.kartu(this, identityType))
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
            text = "\u2715"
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

    /** Mengisi 4 slot tombol bank sesuai PaymentConfig.supportedBanks; slot sisa disembunyikan. */
    private fun petaTombolBank(): Map<String, AppCompatButton> {
        val slot = listOf(btnBankBca, btnBankBri, btnBankMandiri, btnBankBni)
        slot.forEachIndexed { index, tombol ->
            val bank = PaymentConfig.supportedBanks.getOrNull(index)
            if (bank == null) {
                tombol.visibility = View.GONE
            } else {
                tombol.visibility = View.VISIBLE
                tombol.text = bank.bankName
            }
        }
        return PaymentConfig.supportedBanks.zip(slot).associate { (bank, tombol) -> bank.bankName to tombol }
    }

    private fun setupPaymentMethods() {
        val kartu = mapOf(
            R.id.cardGopay to "GoPay",
            R.id.cardOvo to "OVO",
            R.id.cardDana to "DANA",
            R.id.cardTransfer to "Transfer Bank",
            R.id.cardQris to "QRIS",
            R.id.cardCash to "Cash"
        )
        kartu.forEach { (id, method) ->
            findViewById<View>(id).setOnClickListener { pilihPembayaran(method) }
        }
        daftarRadio.forEach { (method, radio) ->
            radio.setOnClickListener { pilihPembayaran(method) }
        }

        tombolBank.forEach { (bank, tombol) ->
            tombol.setOnClickListener {
                pilihBank(bank, updateMethod = true)
            }
        }

        pilihBank(selectedBank, updateMethod = false)

        btnCopyRekening.setOnClickListener {
            val nomor = PaymentConfig.getBank(selectedBank).accountNumber
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Nomor Rekening KemasDulu", nomor))
            Toast.makeText(this, getString(R.string.bank_copied, selectedBank), Toast.LENGTH_SHORT).show()
        }
    }

    private fun pilihPembayaran(method: String) {
        if (method == "Cash" && fulfillmentType != "Pickup at Store") {
            pilihPembayaran("GoPay")
            return
        }
        val isTransfer = PaymentConfig.isTransferMethod(method)
        if (isTransfer) {
            if (method.contains("-")) {
                selectedBank = PaymentConfig.parseBankName(method)
            }
            // Bank lama yang sudah tidak tersedia (mis. dari draft lama) dialihkan ke bank default
            selectedBank = PaymentConfig.getBank(selectedBank).bankName
            paymentMethod = "Transfer Bank - $selectedBank"
        } else {
            paymentMethod = method
        }
        daftarRadio.forEach { (nama, radio) ->
            radio.isChecked = if (nama == "Transfer Bank") isTransfer else nama == paymentMethod
        }
        layoutTransferInfo.visibility = if (isTransfer) View.VISIBLE else View.GONE
        if (isTransfer) {
            pilihBank(selectedBank, updateMethod = false)
        }
    }

    private fun pilihBank(bank: String, updateMethod: Boolean) {
        selectedBank = PaymentConfig.getBank(bank).bankName
        if (updateMethod) {
            paymentMethod = "Transfer Bank - $selectedBank"
        }
        tombolBank.forEach { (nama, tombol) ->
            val aktif = nama == selectedBank
            tombol.setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
            tombol.setTextColor(getColor(if (aktif) R.color.white else R.color.green_dark))
        }
        renderTransferInfo()
    }

    private fun renderTransferInfo() {
        val bank = PaymentConfig.getBank(selectedBank)
        tvTransferVaNumber.text = bank.accountNumber
        tvTransferInfo.text = getString(R.string.bank_info_line, bank.bankName, bank.accountHolder)
        btnCopyRekening.visibility = View.VISIBLE
    }

    // ================= SYARAT & KETENTUAN =================

    private fun setupTerms() {
        cbTerms.setOnClickListener {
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
                deliveryAddress = AppPreferences.getProfileAddress(this),
                paymentMethod = paymentMethod,
                pendingOrderId = pendingOrderId
            )
        )
    }

    private fun restoreDraft() {
        val draft = AppPreferences.getCheckoutDraft(this) ?: run {
            // Belum ada draft: pakai metode pembayaran utama yang dipilih di menu Profile
            pilihFulfillment(fulfillmentType)
            pilihPembayaran(PaymentPreferences.getDefaultMethod(this))
            return
        }

        identityFile = draft.identityPath?.let { path -> File(path).takeIf { f -> f.exists() && isGambarValid(f) } }
        identityName = draft.identityName.takeIf { identityFile != null }
        if (identityFile == null) {
            identityName = null
        }

        fulfillmentType = draft.fulfillmentType
        deliveryCourier = draft.deliveryCourier
        paymentMethod = draft.paymentMethod
        if (PaymentConfig.isTransferMethod(paymentMethod)) {
            selectedBank = PaymentConfig.parseBankName(paymentMethod)
        }
        pendingOrderId = draft.pendingOrderId

        pilihFulfillment(fulfillmentType)
        pilihKurir(deliveryCourier)
        pilihPembayaran(paymentMethod)
        renderIdentity()
    }

    private fun setupVoucher() {
        findViewById<View>(R.id.btnPakaiVoucher).setOnClickListener { terapkanVoucher() }
    }

    private fun terapkanVoucher() {
        val etKode = findViewById<EditText>(R.id.etVoucherCode)
        val tvInfo = findViewById<TextView>(R.id.tvVoucherInfo)
        val kode = etKode.text.toString().trim()
        val subtotal = CartStorage.selectedItems.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        val voucher = VoucherStore.cari(this, kode)

        val pesan = when {
            voucher == null -> getString(R.string.voucher_not_found)
            !voucher.aktif -> getString(R.string.voucher_inactive)
            subtotal < voucher.minBelanja ->
                getString(R.string.voucher_min, formatRupiah(voucher.minBelanja))
            else -> null
        }

        if (voucher == null || pesan != null) {
            voucherAktif = null
            tvInfo.text = pesan
            tvInfo.setTextColor(getColor(R.color.red_error))
            tvInfo.visibility = View.VISIBLE
            updateTotal()
            return
        }

        voucherAktif = voucher
        val potongan = VoucherStore.hitungPotongan(voucher, subtotal)
        tvInfo.text = getString(R.string.voucher_applied, voucher.code, formatRupiah(potongan))
        tvInfo.setTextColor(getColor(R.color.green))
        tvInfo.visibility = View.VISIBLE
        updateTotal()
    }

    private fun updateTotal() {
        val orderTertunda = pendingOrderId?.let { id ->
            AppPreferences.getOrders(this).find { it.orderId == id }
        }
        if (orderTertunda != null) {
            tvSubtotalCheckout.text = formatRupiah(orderTertunda.totalAmount)
            tvShippingCheckout.text = "-"
            tvAdminFeeCheckout.text = "-"
            tvTotalCheckout.text = formatRupiah(orderTertunda.totalAmount)
            findViewById<View>(R.id.rowDiskon).visibility = View.GONE
            return
        }

        val subtotal = CartStorage.selectedItems.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        val ongkir = hitungOngkir()
        val potongan = voucherAktif?.let { VoucherStore.hitungPotongan(it, subtotal) } ?: 0
        val total = (subtotal + ongkir + ADMIN_FEE - potongan).coerceAtLeast(0)

        tvSubtotalCheckout.text = formatRupiah(subtotal)
        if (ongkir == 0) {
            tvShippingCheckout.text = getString(R.string.x_free)
            tvShippingCheckout.setTextColor(getColor(R.color.green))
        } else {
            tvShippingCheckout.text = formatRupiah(ongkir)
            tvShippingCheckout.setTextColor(getColor(R.color.green_dark))
        }
        tvAdminFeeCheckout.text = formatRupiah(ADMIN_FEE)

        val rowDiskon = findViewById<View>(R.id.rowDiskon)
        if (potongan > 0) {
            rowDiskon.visibility = View.VISIBLE
            findViewById<TextView>(R.id.tvDiskonCheckout).text = "- ${formatRupiah(potongan)}"
        } else {
            rowDiskon.visibility = View.GONE
        }
        tvTotalCheckout.text = formatRupiah(total)
    }

    // ================= PAY NOW =================

    private fun setupPayNow() {
        btnConfirmCheckout.setOnClickListener {
            if (isProcessing) return@setOnClickListener

            val tertunda = pendingOrderId
            if (tertunda != null && CartStorage.selectedItems.isEmpty()) {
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
        val alamatProfile = AppPreferences.getProfileAddress(this).trim()
        val produkNonaktif = CartStorage.selectedItems.firstOrNull {
            !ProductStore.isAvailable(this, it.nama)
        }
        val stokTanggalKurang = CartStorage.selectedItems.firstOrNull {
            !StockAvailability.cek(this, it.nama, it.tanggalMulaiMillis, it.durasiHari, it.qty).cukup
        }
        val masalah: Pair<String, View?>? = when {
            CartStorage.selectedItems.isEmpty() ->
                getString(R.string.t_keranjang_kosong) to null
            produkNonaktif != null ->
                getString(R.string.v_produk_nonaktif, produkNonaktif.nama) to null
            stokTanggalKurang != null -> {
                val cek = StockAvailability.cek(
                    this,
                    stokTanggalKurang.nama,
                    stokTanggalKurang.tanggalMulaiMillis,
                    stokTanggalKurang.durasiHari,
                    stokTanggalKurang.qty
                )
                getString(R.string.v_stok_tanggal, stokTanggalKurang.nama, cek.tersedia) to null
            }
            fulfillmentType == "Delivery" && alamatProfile.isEmpty() ->
                getString(R.string.x_co_set_addr_first) to btnAturAlamatProfile
            identityFile == null || !(identityFile?.exists() ?: false) ->
                getString(R.string.v_identitas_kosong) to btnUploadIdentity
            !isGambarValid(identityFile) ->
                getString(R.string.v_identitas_rusak) to btnUploadIdentity
            paymentMethod.isBlank() ->
                getString(R.string.v_metode_kosong) to null
            !cbTerms.isChecked ->
                getString(R.string.v_sk_belum) to cbTerms
            else -> null
        }

        if (masalah != null) {
            Toast.makeText(this, masalah.first, Toast.LENGTH_LONG).show()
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
        val itemsToCheckout = CartStorage.selectedItems
        if (itemsToCheckout.isEmpty()) {
            Toast.makeText(this, getString(R.string.t_keranjang_kosong), Toast.LENGTH_SHORT).show()
            return null
        }

        val kurangStok = itemsToCheckout.firstOrNull { it.qty > AppPreferences.getStock(this, it.nama) }
        if (kurangStok != null) {
            Toast.makeText(this, getString(R.string.t_stok_tidak_cukup_nama, kurangStok.nama), Toast.LENGTH_SHORT).show()
            return null
        }

        val subtotal = itemsToCheckout.sumOf { it.hargaPerHari * it.durasiHari * it.qty }
        if (subtotal <= 0) {
            Toast.makeText(this, getString(R.string.t_total_tidak_valid), Toast.LENGTH_SHORT).show()
            return null
        }

        val totalAmount = (subtotal + hitungOngkir() + ADMIN_FEE -
                (voucherAktif?.let { VoucherStore.hitungPotongan(it, subtotal) } ?: 0))
            .coerceAtLeast(0)

        for (item in itemsToCheckout) {
            val currentStock = AppPreferences.getStock(this, item.nama)
            val newStock = (currentStock - item.qty).coerceAtLeast(0)
            AppPreferences.setStock(this, item.nama, newStock)
        }

        val alamatProfile = AppPreferences.getProfileAddress(this).trim()
        val addressOrStoreText = if (fulfillmentType == "Pickup at Store") {
            PaymentConfig.STORE_ADDRESS
        } else {
            "$deliveryCourier: $alamatProfile"
        }

        val order = OrderModel(
            orderId = generateOrderId(),
            items = itemsToCheckout,
            totalAmount = totalAmount,
            fulfillmentType = fulfillmentType,
            addressOrStore = addressOrStoreText,
            paymentMethod = paymentMethod,
            identityType = identityType,
            identityImageUri = identityFile?.absolutePath,
            status = OrderModel.STATUS_PREPARING,
            orderTimeMillis = System.currentTimeMillis(),
            rentalDays = itemsToCheckout.maxOfOrNull { it.durasiHari } ?: 1,
            paymentStatus = OrderModel.PAYMENT_PENDING,
            voucherCode = voucherAktif?.code,
            discountAmount = voucherAktif?.let {
                VoucherStore.hitungPotongan(it, subtotal)
            } ?: 0
        )

        AppPreferences.saveOrder(this, order)
        CartStorage.removeSelected()
        CartStorage.save(this)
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
        private const val ADMIN_FEE = 2000
        private const val ONGKIR_GOSEND_DEFAULT = 15000
        private const val ONGKIR_GRAB_DEFAULT = 14000
        private const val STORE_LAT = -6.89806
        private const val STORE_LNG = 107.63739
    }
}