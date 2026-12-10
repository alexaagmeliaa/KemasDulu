package com.example.kemasdulu.utils

import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.R
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.MaterialDatePicker
import java.util.Calendar
import java.util.TimeZone

/**
 * Pemilihan tanggal sewa dengan satu dialog rentang tanggal (seperti desain awal).
 * Kalender dibatasi sampai akhir bulan depan, dan durasi maksimal 14 hari.
 */
object RentalDatePicker {

    private const val HARI_MILLIS = 86400000L
    const val MAKS_HARI_SEWA = 14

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
            .setTitleText("Maksimal $MAKS_HARI_SEWA hari peminjaman")
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setStart(hariIni)
                    .setEnd(batasAkhir)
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

        picker.show(activity.supportFragmentManager, tag)
    }
}
