package com.example.kemasdulu

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AuditLog

/** Admin: riwayat aktivitas penting yang dilakukan lewat panel admin. */
class AdminAuditLogActivity : BaseActivity() {

    private lateinit var adapter: AuditLogAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_audit_log)

        findViewById<ImageView>(R.id.btnBackAuditLog).setOnClickListener { finish() }

        adapter = AuditLogAdapter(emptyList())
        findViewById<RecyclerView>(R.id.rvAuditLog).apply {
            layoutManager = LinearLayoutManager(this@AdminAuditLogActivity)
            adapter = this@AdminAuditLogActivity.adapter
        }

        findViewById<TextView>(R.id.btnClearAuditLog).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.admin_audit_clear_title)
                .setMessage(R.string.admin_audit_clear_msg)
                .setNegativeButton(R.string.admin_cancel, null)
                .setPositiveButton(R.string.admin_confirm) { _, _ ->
                    AuditLog.hapus(this)
                    Toast.makeText(this, getString(R.string.admin_audit_cleared), Toast.LENGTH_SHORT).show()
                    muat()
                }
                .show()
        }

        muat()
    }

    private fun muat() {
        val data = AuditLog.semua(this)
        adapter.updateData(data)
        findViewById<TextView>(R.id.tvAuditEmpty).visibility =
            if (data.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAuditLog).visibility =
            if (data.isEmpty()) View.GONE else View.VISIBLE
    }
}
