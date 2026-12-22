package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.OrderLabels
import com.example.kemasdulu.utils.PaymentConfig
import java.io.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotaDigitalActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nota_digital)

        val order: OrderModel = intent.serializable("EXTRA_ORDER") ?: run { finish(); return }
        val fineAmount = intent.getIntExtra("EXTRA_FINE", 0)

        findViewById<TextView>(R.id.tvNotaStoreAddress).text = PaymentConfig.STORE_ADDRESS
        findViewById<TextView>(R.id.tvNotaId).text = getString(R.string.x_nota_order, order.orderId)

        val dateStr = SimpleDateFormat("dd/MM/yyyy  hh:mm a", Labels.locale(this))
            .format(Date(order.orderTimeMillis))
        findViewById<TextView>(R.id.tvNotaDate).text = dateStr
        findViewById<TextView>(R.id.tvNotaFulfillment).text =
            "${Labels.fulfillment(this, order.fulfillmentType)} • ${order.addressOrStore}"

        val containerItems = findViewById<LinearLayout>(R.id.containerNotaItems)
        containerItems.removeAllViews()
        var subtotalItems = 0
        for (item in order.items) {
            val itemTotal = item.hargaPerHari * item.durasiHari * item.qty
            subtotalItems += itemTotal

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 4, 0, 4)
            }
            val tvNama = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = getString(R.string.x_nota_item, item.qty, item.nama, item.durasiHari)
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextColor(getColor(R.color.green_dark))
            }
            val tvHarga = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                gravity = Gravity.END
                text = formatRupiah(itemTotal)
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextColor(getColor(R.color.green_dark))
            }
            row.addView(tvNama)
            row.addView(tvHarga)
            containerItems.addView(row)
        }

        val selisih = (order.totalAmount - subtotalItems).coerceAtLeast(0)
        val biayaAdmin = if (selisih >= 2000) 2000 else 0
        val ongkir = if (order.fulfillmentType == "Delivery") {
            (selisih - biayaAdmin).coerceAtLeast(0)
        } else {
            0
        }

        findViewById<TextView>(R.id.tvNotaSubtotal).text = formatRupiah(subtotalItems)

        val rowShipping = findViewById<View>(R.id.rowNotaShipping)
        rowShipping.visibility = if (ongkir > 0) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.tvNotaShipping).text = formatRupiah(ongkir)

        if (biayaAdmin > 0) {
            val parentLayout = rowShipping.parent as? LinearLayout
            val idx = parentLayout?.indexOfChild(rowShipping) ?: -1
            if (parentLayout != null && idx >= 0) {
                val rowAdmin = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    setPadding(
                        rowShipping.paddingLeft,
                        rowShipping.paddingTop,
                        rowShipping.paddingRight,
                        rowShipping.paddingBottom
                    )
                }
                val tvLabelAdmin = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    text = getString(R.string.x_service_fee)
                    textSize = 12f
                    typeface = Typeface.MONOSPACE
                    setTextColor(getColor(R.color.gray))
                }
                val tvNilaiAdmin = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    gravity = Gravity.END
                    text = formatRupiah(biayaAdmin)
                    textSize = 12f
                    typeface = Typeface.MONOSPACE
                    setTextColor(getColor(R.color.green_dark))
                }
                rowAdmin.addView(tvLabelAdmin)
                rowAdmin.addView(tvNilaiAdmin)
                parentLayout.addView(rowAdmin, idx)
            }
        }

        findViewById<View>(R.id.rowNotaFine).visibility =
            if (fineAmount > 0) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.tvNotaFine).text = formatRupiah(fineAmount)

        val grandTotal = order.totalAmount + fineAmount
        findViewById<TextView>(R.id.tvNotaTotal).text = formatRupiah(grandTotal)

        findViewById<TextView>(R.id.tvNotaPayment).text = getString(R.string.x_nota_pay, Labels.metode(this, order.paymentMethod))
        val tvStatus = findViewById<TextView>(R.id.tvNotaPaymentStatus)
        val labelPembayaran = if (order.status == OrderModel.STATUS_CANCELLED) {
            OrderLabels.payment(this, OrderModel.PAYMENT_CANCELLED)
        } else {
            OrderLabels.payment(this, order)
        }
        tvStatus.text = labelPembayaran.uppercase(Locale.getDefault())
        tvStatus.setTextColor(
            getColor(
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        val ivBarcode = findViewById<ImageView>(R.id.ivNotaBarcode)
        ivBarcode.setImageBitmap(buatBarcodeCode39(order.orderId, 900, 160))

        // Tutup nota dan kembali ke halaman sebelumnya (Track Order)
        findViewById<Button>(R.id.btnCloseNota).setOnClickListener {
            finish()
        }
    }

    private fun buatBarcodeCode39(teksAsli: String, lebar: Int, tinggi: Int): Bitmap {
        val pola = mapOf(
            '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
            '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
            '8' to "wnnwnnwnn", '9' to "nnwwnnwnn", 'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw",
            'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn",
            'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
            'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
            'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
            'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn", 'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw",
            'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
            '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '*' to "nwnnwnwnn"
        )

        val bersih = teksAsli.uppercase(Locale.US).filter { it in pola && it != '*' }.ifEmpty { "KD-0001" }
        val isi = "*$bersih*"

        val daftarUnit = mutableListOf<Pair<Boolean, Int>>()
        isi.forEachIndexed { idx, ch ->
            val kode = pola[ch] ?: return@forEachIndexed
            kode.forEachIndexed { i, c ->
                val isBar = i % 2 == 0
                val unit = if (c == 'w') 3 else 1
                daftarUnit.add(isBar to unit)
            }
            if (idx < isi.length - 1) {
                daftarUnit.add(false to 1)
            }
        }

        val totalUnit = daftarUnit.sumOf { it.second }
        val bitmap = Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val paint = Paint().apply {
            color = getColor(R.color.green_dark)
            style = Paint.Style.FILL
        }

        val unitPx = lebar.toFloat() / totalUnit
        var x = 0f
        for ((isBar, unit) in daftarUnit) {
            val w = unit * unitPx
            if (isBar) {
                canvas.drawRect(x, 0f, x + w, tinggi.toFloat(), paint)
            }
            x += w
        }
        return bitmap
    }

    private inline fun <reified T : Serializable> Intent.serializable(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSerializableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getSerializableExtra(key) as? T
        }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}