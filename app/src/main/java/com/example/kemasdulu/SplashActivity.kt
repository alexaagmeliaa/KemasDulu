package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.utils.AppPreferences

class SplashActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            // Sudah login -> langsung Home, belum login -> Onboarding
            val tujuan = if (AppPreferences.isLoggedIn(this)) {
                HomeActivity::class.java
            } else {
                OnboardingActivity::class.java
            }
            startActivity(Intent(this, tujuan))
            finish()
        }, 2000)
    }
}
