package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.R
import com.example.kemasdulu.models.AddressModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Buku alamat per akun. Alamat utama selalu disalin ke penyimpanan alamat profil
 * lama ([AppPreferences.saveProfileAddress]) agar checkout, kurir, dan peta tetap berjalan.
 */
object AddressStore {

    private const val PREF = "KemasDuluPrefs"
    private const val KEY = "address_book"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun key(context: Context) = AppPreferences.userKey(context, KEY)

    private fun parse(json: String?): MutableList<AddressModel> {
        if (json.isNullOrBlank()) return mutableListOf()
        val type = object : TypeToken<MutableList<AddressModel>>() {}.type
        return runCatching { Gson().fromJson<MutableList<AddressModel>>(json, type) }
            .getOrNull() ?: mutableListOf()
    }

    private fun simpan(context: Context, list: List<AddressModel>) {
        prefs(context).edit().putString(key(context), Gson().toJson(list)).apply()

        val utama = list.firstOrNull { it.isDefault } ?: list.firstOrNull()
        if (utama != null) {
            AppPreferences.saveProfileAddress(context, utama.fullAddress, utama.lat, utama.lng)
        } else {
            // Buku alamat kosong -> checkout tidak memakai alamat lama.
            AppPreferences.saveProfileAddress(context, "")
        }
    }

    fun semua(context: Context): MutableList<AddressModel> {
        val json = prefs(context).getString(key(context), null)
        if (json != null) return parse(json)

        // Migrasi alamat tunggal versi lama menjadi satu entri "Rumah".
        val lama = AppPreferences.getProfileAddress(context).trim()
        if (lama.isEmpty()) return mutableListOf()

        val awal = mutableListOf(
            AddressModel(
                id = "AD-${System.currentTimeMillis()}",
                label = context.getString(R.string.address_label_home),
                recipient = AppPreferences.getProfileName(context).ifBlank { "-" },
                phone = AppPreferences.getProfilePhone(context),
                fullAddress = lama,
                lat = AppPreferences.getSavedCoord(context, AppPreferences.KEY_PROFILE_LAT),
                lng = AppPreferences.getSavedCoord(context, AppPreferences.KEY_PROFILE_LNG),
                isDefault = true
            )
        )
        simpan(context, awal)
        return awal
    }

    fun utama(context: Context): AddressModel? {
        val list = semua(context)
        return list.firstOrNull { it.isDefault } ?: list.firstOrNull()
    }

    fun tambah(context: Context, alamat: AddressModel): AddressModel {
        val list = semua(context)
        val baru = alamat.copy(
            id = "AD-${System.currentTimeMillis()}",
            isDefault = alamat.isDefault || list.isEmpty()
        )
        val hasil = list.map { if (baru.isDefault) it.copy(isDefault = false) else it }.toMutableList()
        hasil.add(baru)
        simpan(context, hasil)
        return baru
    }

    fun update(context: Context, alamat: AddressModel) {
        val list = semua(context)
        val index = list.indexOfFirst { it.id == alamat.id }
        if (index < 0) return

        if (alamat.isDefault) {
            for (i in list.indices) list[i] = list[i].copy(isDefault = i == index)
            list[index] = alamat.copy(isDefault = true)
        } else {
            list[index] = alamat
            if (list.none { it.isDefault }) list[index] = list[index].copy(isDefault = true)
        }
        simpan(context, list)
    }

    fun setDefault(context: Context, id: String) {
        val list = semua(context)
        val hasil = list.map { it.copy(isDefault = it.id == id) }
        simpan(context, hasil)
    }

    fun hapus(context: Context, id: String) {
        val list = semua(context)
        val dihapus = list.firstOrNull { it.id == id }
        list.removeAll { it.id == id }
        if (dihapus?.isDefault == true && list.isNotEmpty()) {
            list[0] = list[0].copy(isDefault = true)
        }
        simpan(context, list)
    }
}
