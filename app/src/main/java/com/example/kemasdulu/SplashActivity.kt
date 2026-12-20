package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AppPreferences

class SplashActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            // Sudah login -> Panel Admin (jika admin) atau Home, belum login -> Onboarding
            val tujuan = when {
                !AppPreferences.isLoggedIn(this) -> OnboardingActivity::class.java
                AccountStore.isAdmin(this) -> AdminDashboardActivity::class.java
                else -> HomeActivity::class.java
            }
            startActivity(Intent(this, tujuan))
            finish()
        }, 2000)
    }
}
