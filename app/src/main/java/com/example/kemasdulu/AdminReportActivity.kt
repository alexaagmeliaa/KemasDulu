package com.example.kemasdulu

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.Labels
import com.example.kemasdulu.utils.OrderLabels
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Admin: ringkasan penjualan, grafik 7 hari, produk terlaris, dan ekspor CSV/PDF. */
class AdminReportActivity : BaseActivity() {

    private var entries: List<AdminData.Entry> = emptyList()

    private val exportCsv =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) tulisCsv(uri)
        }

    private val exportPdf =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            if (uri != null) tulisPdf(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_report)

        findViewById<ImageView>(R.id.btnBackAdminReport).setOnClickListener { finish() }
        findViewById<View>(R.id.btnExportCsv).setOnClickListener {
            exportCsv.launch(namaFile("csv"))
        }
        findViewById<View>(R.id.btnExportPdf).setOnClickListener {
            exportPdf.launch(namaFile("pdf"))
        }
    }

    override fun onResume() {
        super.onResume()
        entries = AdminData.allOrders(this)
        render()
    }

    private fun render() {
        val lunas = entries.filter { it.order.paymentStatus == OrderModel.PAYMENT_PAID }
        val pendapatan = lunas.sumOf { it.order.totalAmount }

        findViewById<TextView>(R.id.tvReportRevenue).text = formatRupiah(pendapatan)
        findViewById<TextView>(R.id.tvReportOrders).text = entries.size.toString()
        findViewById<TextView>(R.id.tvReportPaid).text = lunas.size.toString()
        findViewById<TextView>(R.id.tvReportAvg).text =
            formatRupiah(if (lunas.isEmpty()) 0 else pendapatan / lunas.size)

        renderChart(lunas)
        renderTopProducts(lunas)
    }

    private fun renderChart(lunas: List<AdminData.Entry>) {
        val container = findViewById<LinearLayout>(R.id.llChartBars)
        container.removeAllViews()

        val awalHariIni = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val data = (6 downTo 0).map { offset ->
            val mulai = awalHariIni - offset * HARI_MILLIS
            val selesai = mulai + HARI_MILLIS
            val total = lunas
                .filter { it.order.orderTimeMillis in mulai until selesai }
                .sumOf { it.order.totalAmount }
            SimpleDateFormat("dd/MM", Labels.locale(this)).format(Date(mulai)) to total
        }

        val maks = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        val tinggiMaks = (96 * resources.displayMetrics.density).roundToInt()
        val lebarBar = (18 * resources.displayMetrics.density).roundToInt()

        data.forEach { (label, total) ->
            val kolom = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            }
            val tinggi = ((total.toFloat() / maks) * tinggiMaks)
                .roundToInt()
                .coerceAtLeast(if (total > 0) 6 else 2)
            kolom.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(lebarBar, tinggi)
                setBackgroundColor(getColor(if (total > 0) R.color.green else R.color.stroke))
            })
            kolom.addView(TextView(this).apply {
                text = label
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(getColor(R.color.gray))
            })
            container.addView(kolom)
        }
    }

    private fun renderTopProducts(lunas: List<AdminData.Entry>) {
        val container = findViewById<LinearLayout>(R.id.llTopProducts)
        container.removeAllViews()

        // nama produk -> [jumlah terjual, pendapatan]
        val agregat = mutableMapOf<String, IntArray>()
        lunas.forEach { entry ->
            entry.order.items.forEach { item ->
                val nilai = agregat.getOrPut(item.nama) { IntArray(2) }
                nilai[0] += item.qty
                nilai[1] += item.hargaPerHari * item.durasiHari * item.qty
            }
        }

        val urut = agregat.entries.sortedByDescending { it.value[1] }.take(8)
        findViewById<TextView>(R.id.tvReportNoData).visibility =
            if (urut.isEmpty()) View.VISIBLE else View.GONE

        urut.forEach { (nama, nilai) ->
            container.addView(TextView(this).apply {
                text = nama
                setTextColor(getColor(R.color.green_dark))
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 6.dp(), 0, 0)
            })
            container.addView(TextView(this).apply {
                text = getString(
                    R.string.admin_report_product_row,
                    nilai[0],
                    formatRupiah(nilai[1])
                )
                setTextColor(getColor(R.color.gray))
                textSize = 11f
                setPadding(0, 2.dp(), 0, 6.dp())
            })
        }
    }

    // ================= EKSPOR CSV =================

    private fun tulisCsv(uri: Uri) {
        try {
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write("ID Pesanan,Tanggal,Akun,Status,Pembayaran,Total,Item\n")
                entries.forEach { entry ->
                    val order = entry.order
                    val item = order.items.joinToString("; ") {
                        "${it.nama} x${it.qty} (${it.durasiHari} hari)"
                    }
                    val kolom = listOf(
                        order.orderId,
                        tanggal(order.orderTimeMillis),
                        entry.ownerEmail,
                        OrderLabels.status(this, order.status),
                        OrderLabels.payment(this, order.paymentStatus),
                        order.totalAmount.toString(),
                        item
                    )
                    writer.write(kolom.joinToString(",") { escapeCsv(it) })
                    writer.write("\n")
                }
            }
            AuditLog.catat(this, getString(R.string.audit_export), "CSV")
            Toast.makeText(this, getString(R.string.admin_report_exported), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.admin_report_export_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun escapeCsv(nilai: String): String {
        return if (nilai.contains(',') || nilai.contains('"') || nilai.contains('\n')) {
            "\"" + nilai.replace("\"", "\"\"") + "\""
        } else {
            nilai
        }
    }

    // ================= EKSPOR PDF =================

    private fun tulisPdf(uri: Uri) {
        val dokumen = PdfDocument()
        try {
            val lebarHalaman = 595
            val tinggiHalaman = 842
            val margin = 40f

            var nomorHalaman = 1
            var halaman = dokumen.startPage(
                PdfDocument.PageInfo.Builder(lebarHalaman, tinggiHalaman, nomorHalaman).create()
            )
            var canvas: Canvas = halaman.canvas
            var y = margin + 12f

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            fun halamanBaru() {
                dokumen.finishPage(halaman)
                nomorHalaman++
                halaman = dokumen.startPage(
                    PdfDocument.PageInfo.Builder(lebarHalaman, tinggiHalaman, nomorHalaman).create()
                )
                canvas = halaman.canvas
                y = margin + 12f
            }

            fun baris(
                teks: String,
                ukuran: Float = 10f,
                tebal: Boolean = false,
                warna: Int = Color.BLACK
            ) {
                if (y > tinggiHalaman - margin) halamanBaru()
                paint.textSize = ukuran
                paint.isFakeBoldText = tebal
                paint.color = warna
                var isi = teks
                while (isi.length > 3 &&
                    paint.measureText(isi) > lebarHalaman - 2 * margin
                ) {
                    isi = isi.dropLast(4) + "…"
                }
                canvas.drawText(isi, margin, y, paint)
                y += ukuran + 6f
            }

            val lunas = entries.filter { it.order.paymentStatus == OrderModel.PAYMENT_PAID }
            val pendapatan = lunas.sumOf { it.order.totalAmount }

            baris(getString(R.string.admin_report_pdf_title), 18f, true, Color.rgb(59, 74, 58))
            baris(
                getString(R.string.admin_report_pdf_date, tanggal(System.currentTimeMillis())),
                9f,
                false,
                Color.DKGRAY
            )
            baris(
                getString(
                    R.string.admin_report_pdf_summary,
                    entries.size,
                    lunas.size,
                    formatRupiah(pendapatan)
                ),
                10f,
                true
            )
            y += 8f
            baris(getString(R.string.admin_report_pdf_orders), 12f, true)

            entries.forEach { entry ->
                val order = entry.order
                baris("${order.orderId} • ${entry.ownerEmail}", 9.5f, true)
                baris(
                    "${tanggal(order.orderTimeMillis)} • ${OrderLabels.status(this, order.status)}" +
                            " • ${OrderLabels.payment(this, order.paymentStatus)}" +
                            " • ${formatRupiah(order.totalAmount)}",
                    8.5f,
                    false,
                    Color.DKGRAY
                )
                baris(
                    order.items.joinToString(", ") { "${it.nama} x${it.qty}" },
                    8.5f,
                    false,
                    Color.GRAY
                )
                y += 4f
            }

            dokumen.finishPage(halaman)
            contentResolver.openOutputStream(uri)?.use { dokumen.writeTo(it) }

            AuditLog.catat(this, getString(R.string.audit_export), "PDF")
            Toast.makeText(this, getString(R.string.admin_report_exported), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.admin_report_export_failed), Toast.LENGTH_SHORT).show()
        } finally {
            dokumen.close()
        }
    }

    // ================= UTIL =================

    private fun namaFile(ext: String): String {
        val waktu = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "laporan-kemasdulu-$waktu.$ext"
    }

    private fun tanggal(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Labels.locale(this)).format(Date(millis))

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val HARI_MILLIS = 24L * 60L * 60L * 1000L
    }
}
