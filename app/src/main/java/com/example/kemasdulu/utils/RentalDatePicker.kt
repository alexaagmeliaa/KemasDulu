package com.example.kemasdulu.utils

import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.BaseAdapter
import android.widget.GridView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.kemasdulu.R
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.MaterialDatePicker
import java.util.Calendar
import java.util.TimeZone

/**
 * Pemilihan tanggal sewa dengan satu dialog rentang tanggal (seperti desain awal).
 * Kalender dibatasi sampai akhir bulan depan, dan durasi maksimal 14 hari.
 *
 * Aturan tanggal yang tidak bisa diklik (tampil gelap):
 *  - sebelum hari ini;
 *  - setelah tanggal awal diketuk: lebih dari 14 hari dari tanggal awal.
 * Tanggal sebelum tanggal awal (sejak hari ini) tidak diubah.
 *
 * Kalender Material hanya menggambar ulang tanggal yang baru dipilih, sehingga warna
 * "tidak bisa diklik" tidak ikut berubah di tanggal lain. Karena itu setiap kali pilihan
 * berubah, semua kotak tanggal dipaksa dinilai ulang (lihat pasangPenyegar).
 */
object RentalDatePicker {

    private const val HARI_MILLIS = 86400000L
    const val MAKS_HARI_SEWA = 14

    @Volatile
    private var pickerAktif: MaterialDatePicker<androidx.core.util.Pair<Long, Long>>? = null

    /**
     * Tanggal awal yang baru diketuk (rentang belum lengkap), atau null jika
     * belum ada tanggal awal / rentang sudah lengkap (pengguna boleh mulai ulang).
     */
    fun awalPilihanSementara(): Long? {
        val pilihan = pickerAktif?.selection ?: return null
        val awal = pilihan.first ?: return null
        val akhir = pilihan.second
        return if (akhir == null) awal else null
    }

    /** Hari terakhir yang masih boleh dipilih untuk tanggal awal tertentu (awal + 13 hari = 14 hari). */
    fun tanggalTerakhirBoleh(awal: Long): Long = awal + (MAKS_HARI_SEWA - 1) * HARI_MILLIS

    fun tampilkan(
        activity: AppCompatActivity,
        tag: String,
        onPicked: (startUtc: Long, endUtc: Long, durasiHari: Int) -> Unit
    ) {
        if (activity.supportFragmentManager.findFragmentByTag(tag) != null) return

        val hariIni = MaterialDatePicker.todayInUtcMilliseconds()

        // Batas kalender: akhir bulan depan
        val kalender = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = hariIni
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 2)
        }
        val batasAkhir = kalender.timeInMillis - 1

        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(activity.getString(R.string.x_picker_title, MAKS_HARI_SEWA))
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setStart(hariIni)
                    .setEnd(batasAkhir)
                    .setValidator(BatasSewaValidator(hariIni, batasAkhir))
                    .build()
            )
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val startUtc = selection.first
            val endUtc = selection.second
            val durasi = ((endUtc - startUtc) / HARI_MILLIS).toInt() + 1

            if (durasi > MAKS_HARI_SEWA) {
                android.widget.Toast.makeText(
                    activity,
                    activity.getString(R.string.t_maks_hari, MAKS_HARI_SEWA),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return@addOnPositiveButtonClickListener
            }
            onPicked(startUtc, endUtc, durasi)
        }

        // Pasang penyegar saat tampilan dialog sudah dibuat
        val fm = activity.supportFragmentManager
        val callbacks = object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(
                fm: FragmentManager,
                f: Fragment,
                v: View,
                savedInstanceState: Bundle?
            ) {
                if (f === picker) pasangPenyegar(picker, v)
            }
        }
        fm.registerFragmentLifecycleCallbacks(callbacks, false)

        picker.addOnDismissListener {
            if (pickerAktif === picker) pickerAktif = null
            fm.unregisterFragmentLifecycleCallbacks(callbacks)
        }

        pickerAktif = picker
        picker.show(fm, tag)
    }

    /**
     * Memantau pilihan tanggal. Begitu tanggal awal / akhir berubah, semua kotak tanggal
     * dinilai ulang supaya warna "tidak bisa diklik" langsung sesuai aturan terbaru.
     */
    private fun pasangPenyegar(
        picker: MaterialDatePicker<androidx.core.util.Pair<Long, Long>>,
        root: View
    ) {
        var awalTerakhir: Long? = null
        var akhirTerakhir: Long? = null

        root.viewTreeObserver.addOnDrawListener(ViewTreeObserver.OnDrawListener {
            val pilihan = picker.selection
            val awal: Long? = pilihan?.first
            val akhir: Long? = pilihan?.second
            if (awal != awalTerakhir || akhir != akhirTerakhir) {
                awalTerakhir = awal
                akhirTerakhir = akhir
                root.post { segarkanKalender(root) }
            }
        })
    }

    /** Mencari semua grid tanggal di dalam dialog dan memaksanya dinilai ulang. */
    private fun segarkanKalender(view: View) {
        if (view is GridView) {
            (view.adapter as? BaseAdapter)?.notifyDataSetChanged()
            return
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) segarkanKalender(view.getChildAt(i))
        }
    }
}

/**
 * Aturan tanggal yang boleh dipilih:
 *  - tidak boleh sebelum hari ini dan tidak boleh melewati batas akhir kalender;
 *  - setelah tanggal awal diketuk, tanggal lebih dari 14 hari dari tanggal awal tidak valid
 *    (tampil gelap & tidak bisa diketuk). Tanggal sebelum tanggal awal tidak dibatasi.
 * Harus class publik karena CalendarConstraints menyimpan validator sebagai Parcelable.
 */
class BatasSewaValidator(
    private val tanggalAwal: Long,
    private val tanggalAkhir: Long
) : CalendarConstraints.DateValidator {

    override fun isValid(date: Long): Boolean {
        if (date < tanggalAwal || date > tanggalAkhir) return false
        val awalPilihan = RentalDatePicker.awalPilihanSementara() ?: return true
        // Tanggal sebelum tanggal awal dibiarkan valid; hanya yang lewat 14 hari yang dimatikan
        return date < awalPilihan || date <= RentalDatePicker.tanggalTerakhirBoleh(awalPilihan)
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeLong(tanggalAwal)
        dest.writeLong(tanggalAkhir)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BatasSewaValidator) return false
        return tanggalAwal == other.tanggalAwal && tanggalAkhir == other.tanggalAkhir
    }

    override fun hashCode(): Int = arrayOf<Any>(tanggalAwal, tanggalAkhir).contentHashCode()

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<BatasSewaValidator> =
            object : Parcelable.Creator<BatasSewaValidator> {
                override fun createFromParcel(source: Parcel): BatasSewaValidator =
                    BatasSewaValidator(source.readLong(), source.readLong())

                override fun newArray(size: Int): Array<BatasSewaValidator?> = arrayOfNulls(size)
            }
    }
}