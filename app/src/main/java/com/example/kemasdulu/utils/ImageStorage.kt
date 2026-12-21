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
            val asli = decodeSampled(context, uri, 1024) ?: return null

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
        } catch (e: OutOfMemoryError) {
            null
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

    /** Simpan gambar produk pilihan admin ke penyimpanan privat (maks 1024px). */
    fun simpanGambarProduk(context: Context, uri: Uri): String? =
        simpanGambar(context, uri, "products", "product", 1024)

    /** Simpan bukti transfer / pembayaran ke penyimpanan privat. */
    fun simpanBuktiBayar(context: Context, uri: Uri): String? =
        simpanGambar(context, uri, "payment_proofs", "proof", 1600)

    /** Simpan gambar QRIS milik admin. */
    fun simpanGambarQris(context: Context, uri: Uri): String? =
        simpanGambar(context, uri, "settings", "qris", 1200)

    /** Simpan gambar banner promo milik admin. */
    fun simpanGambarBanner(context: Context, uri: Uri): String? =
        simpanGambar(context, uri, "banners", "banner", 1200)

    private fun simpanGambar(
        context: Context,
        uri: Uri,
        folder: String,
        prefix: String,
        maksDim: Int
    ): String? {
        return try {
            val asli = decodeSampled(context, uri, maksDim) ?: return null

            val sisiTerpanjang = maxOf(asli.width, asli.height)
            val hasil = if (sisiTerpanjang > maksDim) {
                val skala = maksDim.toFloat() / sisiTerpanjang
                Bitmap.createScaledBitmap(
                    asli,
                    (asli.width * skala).toInt().coerceAtLeast(1),
                    (asli.height * skala).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                asli
            }

            val dir = File(context.filesDir, folder).apply { if (!exists()) mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                hasil.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            file.absolutePath
        } catch (e: OutOfMemoryError) {
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decode gambar dari galeri dengan sampling agar foto beresolusi besar
     * tidak menghabiskan memori (penyebab force close di perangkat tertentu).
     */
    private fun decodeSampled(context: Context, uri: Uri, maksDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maksDim) {
            sample *= 2
        }

        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }

    /** Muat gambar produk dari path milik admin, atau null jika tidak ada. */
    fun muatProduk(path: String?, ukuranMaks: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        return muatSampel(File(path), ukuranMaks)
    }
}
