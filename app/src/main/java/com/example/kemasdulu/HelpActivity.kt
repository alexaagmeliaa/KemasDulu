package com.example.kemasdulu

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.SupportConfig

class HelpActivity : BaseActivity() {

    private val daftarFaq = listOf(
        R.string.faq_q1 to R.string.faq_a1,
        R.string.faq_q2 to R.string.faq_a2,
        R.string.faq_q3 to R.string.faq_a3,
        R.string.faq_q4 to R.string.faq_a4,
        R.string.faq_q5 to R.string.faq_a5
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        findViewById<ImageView>(R.id.btnBackHelp).setOnClickListener { finish() }

        tampilkanFaq()

        findViewById<Button>(R.id.btnChatWa).setOnClickListener { bukaWhatsApp() }
        findViewById<Button>(R.id.btnEmailCs).setOnClickListener { bukaEmail() }
    }

    // ================= FAQ =================

    private fun tampilkanFaq() {
        val wadah = findViewById<LinearLayout>(R.id.layoutFaqList)
        wadah.removeAllViews()

        daftarFaq.forEach { (pertanyaan, jawaban) ->
            val baris = layoutInflater.inflate(R.layout.item_faq, wadah, false)
            val tvTanya = baris.findViewById<TextView>(R.id.tvFaqQuestion)
            val tvJawab = baris.findViewById<TextView>(R.id.tvFaqAnswer)
            val panah = baris.findViewById<ImageView>(R.id.ivFaqArrow)

            tvTanya.setText(pertanyaan)
            tvJawab.setText(jawaban)
            panah.rotation = 90f // tertutup: panah menunjuk ke bawah

            baris.findViewById<View>(R.id.layoutFaqHeader).setOnClickListener {
                val terbuka = tvJawab.visibility == View.VISIBLE
                tvJawab.visibility = if (terbuka) View.GONE else View.VISIBLE
                panah.rotation = if (terbuka) 90f else -90f // terbuka: panah menunjuk ke atas
            }
            wadah.addView(baris)
        }
    }

    // ================= KONTAK CS =================

    private fun bukaWhatsApp() {
        val nama = AppPreferences.getProfileName(this)
        val email = AppPreferences.getProfileEmail(this)
        val pesan = getString(R.string.help_wa_message, nama, email)
        val uri = Uri.parse("https://wa.me/${SupportConfig.WHATSAPP_NUMBER}?text=${Uri.encode(pesan)}")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.help_no_app), Toast.LENGTH_SHORT).show()
        }
    }

    private fun bukaEmail() {
        val nama = AppPreferences.getProfileName(this)
        val email = AppPreferences.getProfileEmail(this)
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SupportConfig.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.help_email_subject))
            putExtra(Intent.EXTRA_TEXT, getString(R.string.help_email_body, nama, email))
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.help_no_app), Toast.LENGTH_SHORT).show()
        }
    }
}