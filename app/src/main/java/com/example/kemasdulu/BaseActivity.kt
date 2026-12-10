package com.example.kemasdulu

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.utils.AppPreferences
import java.util.Locale

/**
 * Activity dasar yang menerapkan bahasa pilihan pengguna sebelum layout dimuat.
 * Berlaku di semua versi Android tanpa bergantung pada pengaturan per-app locale sistem.
 */
open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val bahasa = AppPreferences.getLanguage(newBase)
        val locale = if (bahasa == "English") Locale.ENGLISH else Locale("in", "ID")
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }
}
