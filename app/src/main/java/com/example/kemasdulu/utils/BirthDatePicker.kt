package com.example.kemasdulu.utils

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.ConfigurationCompat
import com.example.kemasdulu.R
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pemilih tanggal lahir + format tampilan + hitung umur.
 * Dipakai bersama oleh halaman Daftar (LoginActivity) dan Edit Profil.
 */
object BirthDatePicker {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    fun formatIso(millisUtc: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }.format(millisUtc)

    fun parseIso(iso: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }.parse(iso)?.time
    } catch (e: Exception) {
        null
    }

    /** Umur dalam tahun penuh, atau null jika tanggal tidak terbaca atau di masa depan. */
    fun hitungUmur(iso: String): Int? {
        val millis = parseIso(iso) ?: return null
        val lahir = Calendar.getInstance(utc).apply { timeInMillis = millis }
        val sekarang = Calendar.getInstance()
        var umur = sekarang.get(Calendar.YEAR) - lahir.get(Calendar.YEAR)
        val belumUlangTahun =
            sekarang.get(Calendar.MONTH) < lahir.get(Calendar.MONTH) ||
                    (sekarang.get(Calendar.MONTH) == lahir.get(Calendar.MONTH) &&
                            sekarang.get(Calendar.DAY_OF_MONTH) < lahir.get(Calendar.DAY_OF_MONTH))
        if (belumUlangTahun) umur--
        return if (umur < 0) null else umur
    }

    /** Contoh hasil: "15 Maret 2004 (21 tahun)". Kosong jika belum diisi. */
    fun formatTampil(context: Context, iso: String): String {
        val millis = if (iso.isBlank()) null else parseIso(iso)
        if (millis == null) return ""
        val locale = ConfigurationCompat.getLocales(context.resources.configuration)[0] ?: Locale.getDefault()
        val tanggal = SimpleDateFormat("d MMMM yyyy", locale).apply { timeZone = utc }.format(millis)
        val umur = hitungUmur(iso) ?: return tanggal
        return "$tanggal (${context.getString(R.string.ep_age_inline, umur)})"
    }

    fun tampilkan(
        activity: AppCompatActivity,
        tag: String,
        isoSaatIni: String,
        onPicked: (iso: String) -> Unit
    ) {
        if (activity.supportFragmentManager.findFragmentByTag(tag) != null) return

        // Awal pilihan: tanggal tersimpan, atau 20 tahun lalu agar tidak perlu scroll jauh
        val awal = parseIso(isoSaatIni) ?: Calendar.getInstance(utc).apply {
            add(Calendar.YEAR, -20)
        }.timeInMillis

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(activity.getString(R.string.ep_birth_title))
            .setSelection(awal)
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointBackward.now())
                    .build()
            )
            .build()

        picker.addOnPositiveButtonClickListener { pilihan ->
            onPicked(formatIso(pilihan))
        }
        picker.show(activity.supportFragmentManager, tag)
    }
}