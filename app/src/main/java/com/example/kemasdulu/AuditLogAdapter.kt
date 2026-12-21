package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.utils.AuditEntry
import com.example.kemasdulu.utils.Labels
import java.text.SimpleDateFormat
import java.util.Date

class AuditLogAdapter(
    private var items: List<AuditEntry>
) : RecyclerView.Adapter<AuditLogAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val aksi: TextView = view.findViewById(R.id.tvAuditAction)
        val waktu: TextView = view.findViewById(R.id.tvAuditTime)
        val detail: TextView = view.findViewById(R.id.tvAuditDetail)
        val aktor: TextView = view.findViewById(R.id.tvAuditActor)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_audit_log, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        val context = holder.itemView.context

        holder.aksi.text = entry.aksi
        holder.waktu.text = SimpleDateFormat("dd MMM yyyy, HH:mm", Labels.locale(context))
            .format(Date(entry.waktu))
        holder.detail.text = entry.detail
        holder.detail.visibility = if (entry.detail.isBlank()) View.GONE else View.VISIBLE
        holder.aktor.text = context.getString(R.string.admin_audit_actor, entry.aktor)
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<AuditEntry>) {
        items = newItems
        notifyDataSetChanged()
    }
}
