package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.DriverMapView
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.PaymentConfig
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.datepicker.MaterialDatePicker
import java.io.Serializable
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

class TrackOrderActivity : BaseActivity() {

    private lateinit var order: OrderModel
    private val handler = Handler(Looper.getMainLooper())
    private var statusRunnable: Runnable? = null
    private var etaRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_track_order)

        findViewById<ImageView>(R.id.btnBackTrack).setOnClickListener { finish() }

        order = muatOrder() ?: run {
            Toast.makeText(this, getString(R.string.t_order_tidak_ada), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        updateUI()
        jadwalkanSiapDiambil()
        setupButtons()
    }

    override fun onResume() {
        super.onResume()
        if (::order.isInitialized) {
            AppPreferences.getOrders(this).find { it.orderId == order.orderId }?.let {
                order = it
                updateUI()
            }
        }
    }

    private fun muatOrder(): OrderModel? {
        val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
        if (orderId != null) {
            return AppPreferences.getOrders(this).find { it.orderId == orderId }
        }
        return intent.serializable<OrderModel>("EXTRA_ORDER")
    }

    /** Demo admin: tanpa backend, status "Siap Diambil" muncul otomatis setelah 7 detik.
     *  Hanya berjalan jika pembayaran sudah diselesaikan. */
    private fun jadwalkanSiapDiambil() {
        if (order.status != OrderModel.STATUS_PREPARING) return
        if (order.paymentStatus != OrderModel.PAYMENT_PAID) return
        statusRunnable?.let { handler.removeCallbacks(it) }
        statusRunnable = Runnable {
            if (order.status == OrderModel.STATUS_PREPARING) {
                order.status = OrderModel.STATUS_READY
                AppPreferences.updateOrder(this, order)
                updateUI()
                Toast.makeText(this, getString(R.string.t_siap_diambil), Toast.LENGTH_LONG).show()
            }
        }
        handler.postDelayed(statusRunnable!!, 7000)
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnUserAction).setOnClickListener {
            when (order.status) {
                OrderModel.STATUS_READY -> {
                    order.status = OrderModel.STATUS_ONGOING
                    AppPreferences.updateOrder(this, order)
                    updateUI()
                    Toast.makeText(this, getString(R.string.t_sedang_berlangsung), Toast.LENGTH_SHORT).show()
                }
                OrderModel.STATUS_ONGOING -> {
                    if (getReturnCourier() != null) {
                        selesaikanPesanan()
                    } else {
                        tampilkanDialogPengembalian()
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnCancelOrder).setOnClickListener {
            if (order.status != OrderModel.STATUS_PREPARING) {
                Toast.makeText(this, getString(R.string.t_tidak_bisa_batal), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.d_batal_title))
                .setMessage(getString(R.string.d_batal_msg, order.orderId))
                .setPositiveButton(getString(R.string.d_ya_batalkan)) { _, _ ->
                    returnStock()
                    order.status = OrderModel.STATUS_CANCELLED
                    AppPreferences.updateOrder(this, order)
                    updateUI()
                    Toast.makeText(this, getString(R.string.t_dibatalkan), Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(getString(R.string.d_tidak), null)
                .show()
        }

        findViewById<Button>(R.id.btnViewNota).setOnClickListener { bukaNota() }
        findViewById<Button>(R.id.btnPayNow).setOnClickListener { tampilkanInfoPembayaran() }
        findViewById<Button>(R.id.btnMarkPaid).setOnClickListener { konfirmasiTandaiLunas() }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).roundToInt()

    private fun buatSheetContainer(
        judul: String,
        subjudul: String
    ): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 12.dp(), 20.dp(), 24.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FAF8F4"))
                cornerRadii = floatArrayOf(
                    24.dp().toFloat(), 24.dp().toFloat(),
                    24.dp().toFloat(), 24.dp().toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
        }

        val handle = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(42.dp(), 4.dp()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = 14.dp()
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CBD5CC"))
                cornerRadius = 4.dp().toFloat()
            }
        }
        root.addView(handle)

        val tvTitle = TextView(this).apply {
            text = judul
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.green_dark))
        }
        root.addView(tvTitle)

        val tvSub = TextView(this).apply {
            text = subjudul
            textSize = 12.5f
            setTextColor(getColor(R.color.gray))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 4.dp()
                bottomMargin = 14.dp()
            }
        }
        root.addView(tvSub)

        return root
    }

    private fun buatKartuOpsi(
        ikon: String,
        judul: String,
        deskripsi: String,
        badge: String,
        badgeBgHex: String,
        badgeTextHex: String,
        onClick: () -> Unit
    ): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14.dp(), 14.dp(), 14.dp(), 14.dp())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 14.dp().toFloat()
                setStroke(1.dp(), Color.parseColor("#DCE5DC"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 10.dp()
            }
            setOnClickListener { onClick() }
        }

        val tvIcon = TextView(this).apply {
            text = ikon
            textSize = 20f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EEF4EE"))
                cornerRadius = 12.dp().toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(42.dp(), 42.dp()).apply {
                marginEnd = 12.dp()
            }
        }
        card.addView(tvIcon)

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8.dp()
            }
        }
        textCol.addView(TextView(this).apply {
            text = judul
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.green_dark))
        })
        textCol.addView(TextView(this).apply {
            text = deskripsi
            textSize = 12f
            setTextColor(getColor(R.color.gray))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 2.dp()
            }
        })
        card.addView(textCol)

        val tvBadge = TextView(this).apply {
            text = badge
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(badgeTextHex))
            setPadding(10.dp(), 5.dp(), 10.dp(), 5.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor(badgeBgHex))
                cornerRadius = 20.dp().toFloat()
            }
        }
        card.addView(tvBadge)

        return card
    }

    private fun tampilkanDialogPengembalian() {
        val dialog = BottomSheetDialog(this)
        val root = buatSheetContainer(
            judul = getString(R.string.x_ret_title),
            subjudul = getString(R.string.x_ret_sub)
        )

        val hariTelatAsli = hitungHariTelat()
        val switchDemo = Switch(this).apply {
            text = if (hariTelatAsli > 0) {
                getString(R.string.x_ret_late, getString(R.string.x_fine_days, hariTelatAsli))
            } else {
                getString(R.string.x_ret_demo)
            }
            textSize = 12.5f
            setTextColor(getColor(R.color.green_dark))
            isChecked = hariTelatAsli > 0
            isEnabled = hariTelatAsli == 0
            setPadding(14.dp(), 10.dp(), 14.dp(), 10.dp())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFF8EE"))
                cornerRadius = 12.dp().toFloat()
                setStroke(1.dp(), Color.parseColor("#F5D7B2"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 2.dp()
                bottomMargin = 10.dp()
            }
        }

        root.addView(
            buatKartuOpsi(
                ikon = "🏪",
                judul = getString(R.string.x_ret_dropoff_t),
                deskripsi = getString(R.string.x_ret_dropoff_d),
                badge = getString(R.string.x_free),
                badgeBgHex = "#E8F5E9",
                badgeTextHex = "#2E7D32"
            ) {
                val demoTelat = switchDemo.isChecked
                dialog.dismiss()
                prosesSetelahPilihPengembalian(returnCourier = null, demoTelat = demoTelat)
            }
        )

        root.addView(
            buatKartuOpsi(
                ikon = "🛵",
                judul = getString(R.string.x_ret_courier_t),
                deskripsi = getString(R.string.x_ret_courier_d),
                badge = getString(R.string.x_ret_courier_badge),
                badgeBgHex = "#FFF3E0",
                badgeTextHex = "#E65100"
            ) {
                val demoTelat = switchDemo.isChecked
                dialog.dismiss()
                tampilkanDialogPilihKurirJemput(demoTelat)
            }
        )

        root.addView(switchDemo)

        val btnBatal = TextView(this).apply {
            text = getString(R.string.d_batal)
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.gray))
            gravity = Gravity.CENTER
            setPadding(0, 6.dp(), 0, 4.dp())
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(btnBatal)

        dialog.setContentView(root)
        dialog.show()
    }

    private fun tampilkanDialogPilihKurirJemput(demoTelat: Boolean) {
        val prefs = getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
        val savedAddress = AppPreferences.getProfileAddress(this).trim()
        if (savedAddress.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.x_addr_missing_t))
                .setMessage(getString(R.string.x_addr_missing_m))
                .setPositiveButton(getString(R.string.x_open_profile)) { _, _ ->
                    startActivity(Intent(this, ProfileActivity::class.java))
                }
                .setNegativeButton(getString(R.string.d_batal), null)
                .show()
            return
        }

        val ongkirGoSend = hitungOngkirKurir("GoSend", prefs)
        val ongkirGrab = hitungOngkirKurir("GrabExpress", prefs)

        val dialog = BottomSheetDialog(this)
        val root = buatSheetContainer(
            judul = getString(R.string.x_pick_courier_t),
            subjudul = getString(R.string.x_pick_courier_s, savedAddress)
        )

        root.addView(
            buatKartuOpsi(
                ikon = "🟢",
                judul = "GoSend Instant",
                deskripsi = getString(R.string.x_est_fee),
                badge = formatRupiah(ongkirGoSend),
                badgeBgHex = "#E8F5E9",
                badgeTextHex = "#1B5E20"
            ) {
                dialog.dismiss()
                prosesSetelahPilihPengembalian(returnCourier = "GoSend", demoTelat = demoTelat)
            }
        )

        root.addView(
            buatKartuOpsi(
                ikon = "🟩",
                judul = "GrabExpress Instant",
                deskripsi = getString(R.string.x_est_fee),
                badge = formatRupiah(ongkirGrab),
                badgeBgHex = "#E8F5E9",
                badgeTextHex = "#1B5E20"
            ) {
                dialog.dismiss()
                prosesSetelahPilihPengembalian(returnCourier = "GrabExpress", demoTelat = demoTelat)
            }
        )

        val btnBatal = TextView(this).apply {
            text = getString(R.string.auto_005)
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.gray))
            gravity = Gravity.CENTER
            setPadding(0, 10.dp(), 0, 4.dp())
            setOnClickListener {
                dialog.dismiss()
                tampilkanDialogPengembalian()
            }
        }
        root.addView(btnBatal)

        dialog.setContentView(root)
        dialog.show()
    }

    private fun prosesSetelahPilihPengembalian(returnCourier: String?, demoTelat: Boolean) {
        val hariTelatAsli = hitungHariTelat()
        val hariTelat = when {
            hariTelatAsli > 0 -> hariTelatAsli
            demoTelat -> 1
            else -> 0
        }

        if (hariTelat > 0 && !order.isLate) {
            val denda = hariTelat * DENDA_PER_HARI
            val infoMetode = if (returnCourier != null) {
                getString(R.string.x_fine_after_courier, returnCourier)
            } else {
                getString(R.string.x_fine_after_store)
            }
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.x_fine_dlg_t))
                .setMessage(
                    getString(
                        R.string.x_fine_dlg_m,
                        getString(R.string.x_fine_days, hariTelat),
                        formatRupiah(denda),
                        infoMetode
                    )
                )
                .setPositiveButton(getString(R.string.x_pay_fine)) { _, _ ->
                    bukaBayarDenda(denda, hariTelat, returnCourier)
                }
                .setNegativeButton(getString(R.string.d_batal), null)
                .show()
            return
        }

        if (returnCourier != null) {
            simpanReturnCourier(returnCourier)
            updateUI()
            Toast.makeText(
                this,
                getString(R.string.x_pickup_scheduled, returnCourier),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            selesaikanPesanan()
        }
    }

    private fun hitungOngkirKurir(kurir: String, prefs: SharedPreferences): Int {
        val lat = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lat"))
        val lng = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lng"))
        if (lat == 0.0 && lng == 0.0) {
            return if (kurir == "GrabExpress") 14000 else 15000
        }
        val hasil = FloatArray(1)
        Location.distanceBetween(DriverMapView.STORE_LAT, DriverMapView.STORE_LNG, lat, lng, hasil)
        val km = hasil[0] / 1000.0
        val dasar = if (kurir == "GrabExpress") 11000 else 12000
        val ekstraKm = ceil((km - 4.0).coerceAtLeast(0.0)).toInt()
        return dasar + ekstraKm * 2500
    }

    private fun getReturnCourier(): String? {
        return getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
            .getString("return_courier_${order.orderId}", null)
    }

    private fun simpanReturnCourier(kurir: String?) {
        val editor = getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE).edit()
        if (kurir == null) {
            editor.remove("return_courier_${order.orderId}")
        } else {
            editor.putString("return_courier_${order.orderId}", kurir)
        }
        editor.apply()
    }

    private fun bukaBayarDenda(denda: Int, hariTelat: Int, returnCourier: String? = null) {
        startActivity(
            Intent(this, BayarDendaActivity::class.java).apply {
                putExtra("EXTRA_ORDER", order)
                putExtra("EXTRA_FINE", denda)
                putExtra("EXTRA_LATE_DAYS", hariTelat)
                if (returnCourier != null) {
                    putExtra("EXTRA_RETURN_COURIER", returnCourier)
                }
            }
        )
    }

    private fun bukaNota() {
        startActivity(
            Intent(this, NotaDigitalActivity::class.java).apply {
                putExtra("EXTRA_ORDER", order)
                putExtra("EXTRA_FINE", order.fineAmount)
            }
        )
    }

    /** Mode demo: menandai lunas tanpa payment gateway. Hanya untuk presentasi. */
    private fun konfirmasiTandaiLunas() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_demo_title))
            .setMessage(getString(R.string.d_lunas_msg, order.orderId))
            .setPositiveButton(getString(R.string.d_ya_lunas)) { _, _ ->
                order.paymentStatus = OrderModel.PAYMENT_PAID
                AppPreferences.updateOrder(this, order)
                updateUI()
                jadwalkanSiapDiambil()
                Toast.makeText(this, getString(R.string.t_lunas_demo), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.d_batal), null)
            .show()
    }

    private fun selesaikanPesanan() {
        returnStock()
        simpanReturnCourier(null)
        order.status = OrderModel.STATUS_COMPLETED
        AppPreferences.updateOrder(this, order)
        updateUI()
        Toast.makeText(this, getString(R.string.t_pesanan_selesai), Toast.LENGTH_LONG).show()
        bukaNota()
    }

    private fun hitungAkhirSewaMillis(): Long {
        return order.items.maxOfOrNull { item ->
            item.tanggalMulaiMillis + (item.durasiHari - 1).coerceAtLeast(0) * HARI_MILLIS
        } ?: 0L
    }

    private fun hitungHariTelat(): Int {
        val akhirSewa = hitungAkhirSewaMillis()
        if (akhirSewa <= 0L) return 0
        val hariIni = MaterialDatePicker.todayInUtcMilliseconds()
        if (hariIni <= akhirSewa) return 0
        return ((hariIni - akhirSewa + HARI_MILLIS - 1) / HARI_MILLIS).toInt()
    }

    private fun returnStock() {
        for (item in order.items) {
            val currentStock = AppPreferences.getStock(this, item.nama)
            val newStock = (currentStock + item.qty).coerceAtMost(5)
            AppPreferences.setStock(this, item.nama, newStock)
        }
    }

    private fun tampilkanInfoPembayaran() {
        val isi = layoutInflater.inflate(R.layout.dialog_payment_info, null)
        val ivQris = isi.findViewById<ImageView>(R.id.ivPaymentQris)
        val tvInfo = isi.findViewById<TextView>(R.id.tvPaymentInfo)
        val status = OrderLabels.payment(this, order.paymentStatus)

        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_bayar_title, Labels.metode(this, order.paymentMethod)))
            .setView(isi)
            .setNegativeButton(getString(R.string.d_tutup), null)

        when {
            order.paymentMethod == "QRIS" -> {
                ivQris.visibility = View.VISIBLE
                ivQris.setImageResource(PaymentConfig.qrisImage)
                tvInfo.text = getString(R.string.d_status_bayar, status) + "\n\n" +
                        getString(R.string.d_info_qris)
            }
            PaymentConfig.isTransferMethod(order.paymentMethod) -> {
                val bank = PaymentConfig.getBank(PaymentConfig.parseBankName(order.paymentMethod))
                tvInfo.text = getString(R.string.d_status_bayar, status) + "\n\n" +
                        getString(
                            R.string.d_info_transfer,
                            bank.bankName,
                            bank.accountNumber,
                            bank.accountHolder
                        )
                builder.setPositiveButton(getString(R.string.bank_copy_short)) { _, _ ->
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Nomor Rekening KemasDulu", bank.accountNumber)
                    )
                    Toast.makeText(this, getString(R.string.bank_copied, bank.bankName), Toast.LENGTH_SHORT).show()
                }
            }
            else -> {
                tvInfo.text = getString(R.string.d_status_bayar, status) + "\n\n" +
                        getString(R.string.d_info_wallet_ada, order.paymentMethod)
                if (PaymentConfig.walletPackages.containsKey(order.paymentMethod)) {
                    builder.setPositiveButton(getString(R.string.x_open_named, order.paymentMethod)) { _, _ ->
                        val launchIntent = PaymentConfig.walletLaunchIntent(this, order.paymentMethod)
                        if (launchIntent != null) {
                            startActivity(launchIntent)
                        } else {
                            Toast.makeText(
                                this,
                                getString(R.string.d_info_wallet_tidak, order.paymentMethod),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }

        builder.show()
    }

    private fun updateUI() {
        findViewById<TextView>(R.id.tvTrackOrderId).text = getString(R.string.x_order_id, order.orderId)
        findViewById<TextView>(R.id.tvTrackStatus).text =
            getString(R.string.x_status_line, OrderLabels.status(this, order.status))

        val tvPaymentStatus = findViewById<TextView>(R.id.tvTrackPaymentStatus)
        tvPaymentStatus.text =
            getString(R.string.label_pembayaran, OrderLabels.payment(this, order.paymentStatus))
        tvPaymentStatus.setTextColor(
            getColor(
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        val namaPenerima = AppPreferences.getProfileName(this).ifBlank { "-" }
        val telpPenerima = AppPreferences.getProfilePhone(this).ifBlank { "-" }
        val infoFulfillment = if (order.fulfillmentType == "Delivery") {
            "${Labels.fulfillment(this, order.fulfillmentType)} (${order.addressOrStore})\n" +
                    getString(R.string.x_recipient, namaPenerima, telpPenerima)
        } else {
            "${Labels.fulfillment(this, order.fulfillmentType)} (${order.addressOrStore})"
        }
        findViewById<TextView>(R.id.tvTrackFulfillment).text =
            getString(R.string.track_metode, infoFulfillment)

        val itemsText = order.items.mapIndexed { index, item ->
            getString(
                R.string.x_track_item,
                index + 1,
                item.nama,
                item.qty,
                getString(R.string.x_fine_days, item.durasiHari),
                formatRupiah(item.hargaPerHari * item.durasiHari * item.qty)
            )
        }.joinToString("\n")
        findViewById<TextView>(R.id.tvTrackItems).text = itemsText.ifEmpty { getString(R.string.x_no_items) }
        findViewById<TextView>(R.id.tvTrackDates).text =
            getString(R.string.track_periode, order.items.firstOrNull()?.let { Labels.tanggalSewa(this, it) } ?: "-", order.rentalDays)
        findViewById<TextView>(R.id.tvTrackPayment).text =
            getString(R.string.track_metode_bayar, Labels.metode(this, order.paymentMethod))
        findViewById<TextView>(R.id.tvTrackTotal).text = formatRupiah(order.totalAmount)

        updateDriverCard()
        updateStepper()

        val btnUserAction = findViewById<Button>(R.id.btnUserAction)
        val btnCancelOrder = findViewById<Button>(R.id.btnCancelOrder)
        val btnViewNota = findViewById<Button>(R.id.btnViewNota)
        val btnPayNow = findViewById<Button>(R.id.btnPayNow)
        val btnMarkPaid = findViewById<Button>(R.id.btnMarkPaid)
        val btnSimulasiDenda = findViewById<Button>(R.id.btnSimulasiDenda)

        btnUserAction.visibility = View.GONE
        btnCancelOrder.visibility = View.GONE
        btnViewNota.visibility = View.VISIBLE
        btnSimulasiDenda.visibility = View.GONE
        val bolehTandaiLunas =
            order.paymentStatus == OrderModel.PAYMENT_PENDING &&
                    order.status != OrderModel.STATUS_CANCELLED
        btnPayNow.visibility = if (bolehTandaiLunas) View.VISIBLE else View.GONE
        btnMarkPaid.visibility = if (bolehTandaiLunas) View.VISIBLE else View.GONE

        when (order.status) {
            OrderModel.STATUS_PREPARING -> btnCancelOrder.visibility = View.VISIBLE
            OrderModel.STATUS_READY -> {
                if (order.paymentStatus == OrderModel.PAYMENT_PAID) {
                    btnUserAction.visibility = View.VISIBLE
                    btnUserAction.text = getString(R.string.btn_ambil_pesanan)
                }
            }
            OrderModel.STATUS_ONGOING -> {
                btnUserAction.visibility = View.VISIBLE
                btnUserAction.text = if (getReturnCourier() != null) {
                    getString(R.string.x_confirm_picked)
                } else {
                    getString(R.string.x_return_order)
                }
            }
        }
    }

    private fun updateDriverCard() {
        val cardDriver = findViewById<View>(R.id.cardDriverInfo)
        val returnCourier = if (order.status == OrderModel.STATUS_ONGOING) getReturnCourier() else null
        val isPengembalianKurir = returnCourier != null
        val tampilkanDriver = isPengembalianKurir || (order.fulfillmentType == "Delivery" &&
                (order.status == OrderModel.STATUS_READY || order.status == OrderModel.STATUS_ONGOING))

        etaRunnable?.let { handler.removeCallbacks(it) }
        etaRunnable = null

        if (!tampilkanDriver) {
            cardDriver.visibility = View.GONE
            return
        }

        cardDriver.visibility = View.VISIBLE
        val kurir = returnCourier ?: if (order.addressOrStore.startsWith("GrabExpress", ignoreCase = true)) {
            "GrabExpress"
        } else {
            "GoSend"
        }

        val drivers = listOf(
            "Budi Santoso" to "D 4821 KDU",
            "Agus Pratama" to "D 6190 VBT",
            "Rudi Hermawan" to "D 5312 ZAE",
            "Dedi Kurniawan" to "D 3745 YKM",
            "Fajar Nugraha" to "D 7208 BDP"
        )
        val seed = if (isPengembalianKurir) "${order.orderId}_RETURN" else order.orderId
        val idx = abs(seed.hashCode()) % drivers.size
        val (namaDriver, platNomor) = drivers[idx]

        findViewById<TextView>(R.id.tvDriverCourier).text = if (isPengembalianKurir) {
            getString(R.string.x_drv_pickup, kurir, platNomor)
        } else {
            getString(R.string.x_drv_instant, kurir, platNomor)
        }
        findViewById<TextView>(R.id.tvDriverName).text = getString(R.string.x_drv_name, namaDriver)

        val namaPenerima = AppPreferences.getProfileName(this).ifBlank { "-" }
        val telpPenerima = AppPreferences.getProfilePhone(this).ifBlank { getString(R.string.x_phone_missing) }
        findViewById<TextView>(R.id.tvDriverRecipient).text = if (isPengembalianKurir) {
            getString(R.string.x_drv_pickup_from, namaPenerima, telpPenerima)
        } else {
            getString(R.string.x_recipient, namaPenerima, telpPenerima)
        }

        val btnOpenCourierApp = findViewById<Button>(R.id.btnOpenCourierApp)
        btnOpenCourierApp.text = if (kurir == "GrabExpress") {
            getString(R.string.x_open_grab)
        } else {
            getString(R.string.x_open_gojek)
        }
        btnOpenCourierApp.setOnClickListener { bukaAplikasiKurir(kurir) }

        val tvEta = findViewById<TextView>(R.id.tvDriverEta)
        val mapView = findViewById<DriverMapView>(R.id.driverMapView)
        mapView.setCourierLabel(kurir)

        if (isPengembalianKurir) {
            val prefs = getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
            val userLat = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lat"))
            val userLng = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lng"))
            if (userLat != 0.0 || userLng != 0.0) {
                mapView.setRouteInfo(
                    destAddress = getString(R.string.x_store_label),
                    destLat = DriverMapView.STORE_LAT,
                    destLng = DriverMapView.STORE_LNG,
                    storeLat = userLat,
                    storeLng = userLng
                )
            }
        }

        val ticker = object : Runnable {
            override fun run() {
                tvEta.text = hitungTeksEtaRealTime(kurir, isPengembalianKurir)
                handler.postDelayed(this, 10_000L)
            }
        }
        etaRunnable = ticker
        handler.post(ticker)
    }

    private fun bukaAplikasiKurir(kurir: String) {
        val pkg = if (kurir == "GrabExpress") "com.grabtaxi.passenger" else "com.gojek.app"
        val namaApk = if (kurir == "GrabExpress") "Grab" else "Gojek"
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.x_app_missing_t, namaApk))
                .setMessage(getString(R.string.x_app_missing_m, namaApk))
                .setPositiveButton(getString(R.string.x_download_now)) { _, _ ->
                    runCatching {
                        startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                        )
                    }.onFailure {
                        runCatching {
                            startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
                                )
                            )
                        }
                    }
                }
                .setNegativeButton(getString(R.string.d_batal), null)
                .show()
        }
    }

    private fun hitungTeksEtaRealTime(kurir: String, isPengembalian: Boolean): String {
        val prefs = getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
        val destLat = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lat"))
        val destLng = bacaKoordinat(prefs, AppPreferences.userKey(this@TrackOrderActivity, "profile_lng"))

        if (destLat == 0.0 && destLng == 0.0) {
            return if (isPengembalian) {
                getString(R.string.x_eta_sched_return, kurir)
            } else {
                getString(R.string.x_eta_ready, kurir)
            }
        }

        val hasil = FloatArray(1)
        Location.distanceBetween(
            DriverMapView.STORE_LAT,
            DriverMapView.STORE_LNG,
            destLat,
            destLng,
            hasil
        )
        val totalKm = (hasil[0] / 1000.0).coerceAtLeast(0.1)

        val cal = Calendar.getInstance()
        val totalMenitHari = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val jamSibuk = totalMenitHari in (7 * 60)..(9 * 60 + 30) ||
                totalMenitHari in (16 * 60 + 30)..(19 * 60 + 30)
        val faktorMenit = if (jamSibuk) 4.5 else 3.0
        val estimasiMenitTotal = (totalKm * faktorMenit).roundToInt().coerceIn(5, 90)
        val totalDurasiMs = estimasiMenitTotal * 60_000L

        val startMs = prefs.getLong("driver_map_start_ms", System.currentTimeMillis())
        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
        val progress = (elapsedMs.toDouble() / totalDurasiMs.toDouble()).coerceIn(0.0, 1.0)

        val sisaKm = totalKm * (1.0 - progress)
        val sisaMenit = ((1.0 - progress) * estimasiMenitTotal).roundToInt()
        val localeId = Labels.locale(this)
        val totalKmStr = String.format(localeId, "%.1f km", totalKm)
        val sisaJarakStr = if (sisaKm < 1.0) {
            "${(sisaKm * 1000).roundToInt().coerceAtLeast(10)} m"
        } else {
            String.format(localeId, "%.1f km", sisaKm)
        }

        return if (isPengembalian) {
            when {
                progress < 0.85 -> getString(R.string.x_eta_ret_1, sisaJarakStr, sisaMenit)
                progress < 1.0 -> getString(R.string.x_eta_ret_2, sisaJarakStr, sisaMenit.coerceAtLeast(1))
                else -> getString(R.string.x_eta_ret_3, totalKmStr)
            }
        } else {
            when {
                progress < 0.15 -> getString(R.string.x_eta_del_1, sisaJarakStr, sisaMenit)
                progress < 0.85 -> getString(R.string.x_eta_del_2, sisaJarakStr, sisaMenit)
                progress < 1.0 -> getString(R.string.x_eta_del_3, sisaJarakStr, sisaMenit.coerceAtLeast(1))
                else -> getString(R.string.x_eta_del_4, totalKmStr)
            }
        }
    }

    private fun bacaKoordinat(prefs: SharedPreferences, key: String): Double {
        val raw = prefs.all[key] ?: return 0.0
        return when (raw) {
            is Float -> raw.toDouble()
            is Double -> raw
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull() ?: 0.0
            else -> 0.0
        }.let { if (it.isFinite()) it else 0.0 }
    }

    private fun updateStepper() {
        val posisiStatus = when (order.status) {
            OrderModel.STATUS_PREPARING -> 0
            OrderModel.STATUS_READY -> 1
            OrderModel.STATUS_ONGOING -> 2
            OrderModel.STATUS_COMPLETED -> 3
            else -> -1
        }

        val dotIds = listOf(R.id.dotStep1, R.id.dotStep2, R.id.dotStep3, R.id.dotStep4)
        val lineIds = listOf(R.id.lineStep12, R.id.lineStep23, R.id.lineStep34)
        val stepIds = listOf(R.id.step1, R.id.step2, R.id.step3, R.id.step4)
        val labels = listOf(
            getString(R.string.step_preparing),
            getString(R.string.step_ready),
            getString(R.string.step_ongoing),
            getString(R.string.step_completed)
        )

        stepIds.forEachIndexed { index, viewId ->
            val tv = findViewById<TextView>(viewId)
            val dotView = findViewById<View>(dotIds[index])
            tv.text = labels[index]

            when {
                posisiStatus < 0 -> {
                    tv.setTextColor(getColor(R.color.gray))
                    dotView.setBackgroundResource(R.drawable.bg_circle_gray)
                }
                index < posisiStatus -> {
                    tv.setTextColor(getColor(R.color.green))
                    dotView.setBackgroundResource(R.drawable.bg_circle_green)
                }
                index == posisiStatus -> {
                    val aktifColor = if (order.status == OrderModel.STATUS_COMPLETED) R.color.green else R.color.orange
                    tv.setTextColor(getColor(aktifColor))
                    dotView.setBackgroundResource(R.drawable.bg_circle_green)
                }
                else -> {
                    tv.setTextColor(getColor(R.color.gray))
                    dotView.setBackgroundResource(R.drawable.bg_circle_gray)
                }
            }
        }

        lineIds.forEachIndexed { index, lineId ->
            findViewById<View>(lineId).setBackgroundColor(
                getColor(if (posisiStatus > index) R.color.green_dark else R.color.stroke)
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        statusRunnable?.let { handler.removeCallbacks(it) }
        etaRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    private inline fun <reified T : Serializable> Intent.serializable(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSerializableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getSerializableExtra(key) as? T
        }
    }

    companion object {
        const val EXTRA_ORDER_ID = "EXTRA_ORDER_ID"
        const val DENDA_PER_HARI = 25000
        private const val HARI_MILLIS = 86400000L
    }
}