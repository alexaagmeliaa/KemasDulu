package com.example.kemasdulu.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ImageStorage {

    /**
     * Salin gambar dari galeri ke penyimpanan privat aplikasi.
     * Gambar di-crop tengah menjadi persegi lalu diperkecil (maks 512px) agar hemat memori.
     * Mengembalikan file hasil, atau null jika gambar tidak bisa dibaca.
     */
    fun simpanFotoProfil(context: Context, uri: Uri): File? {
        return try {
            val asli = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return null

            val sisi = minOf(asli.width, asli.height)
            if (sisi <= 0) return null
            val kiri = (asli.width - sisi) / 2
            val atas = (asli.height - sisi) / 2
            val persegi = Bitmap.createBitmap(asli, kiri, atas, sisi, sisi)

            val ukuran = minOf(512, sisi)
            val hasil = if (sisi > 512) Bitmap.createScaledBitmap(persegi, ukuran, ukuran, true) else persegi

            val folder = File(context.filesDir, "profile").apply { if (!exists()) mkdirs() }
            val file = File(folder, "profile_photo.jpg")
            FileOutputStream(file).use { out ->
                hasil.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file
        } catch (e: Exception) {
            null
        }
    }

    /** Muat bitmap dengan sampling agar tidak OOM untuk gambar besar. */
    fun muatSampel(file: File, ukuranMaks: Int): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= ukuranMaks &&
            bounds.outHeight / (sample * 2) >= ukuranMaks
        ) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    /** Seperti [muatSampel], tetapi hasilnya dipotong menjadi lingkaran (sudut transparan). */
    fun muatSampelBulat(file: File, ukuranMaks: Int): Bitmap? {
        val asli = muatSampel(file, ukuranMaks) ?: return null
        val sisi = minOf(asli.width, asli.height)
        if (sisi <= 0) return null
        val kiri = (asli.width - sisi) / 2
        val atas = (asli.height - sisi) / 2
        val persegi = Bitmap.createBitmap(asli, kiri, atas, sisi, sisi)

        val hasil = Bitmap.createBitmap(sisi, sisi, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(hasil)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(persegi, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = sisi / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        return hasil
    }
}
