package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.AddressModel

class AddressAdapter(
    private var items: List<AddressModel>,
    private val onClick: (AddressModel) -> Unit
) : RecyclerView.Adapter<AddressAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val label: TextView = view.findViewById(R.id.tvAddressLabel)
        val defaultBadge: TextView = view.findViewById(R.id.tvAddressDefault)
        val recipient: TextView = view.findViewById(R.id.tvAddressRecipient)
        val full: TextView = view.findViewById(R.id.tvAddressFull)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_address, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val alamat = items[position]
        holder.label.text = alamat.label
        holder.defaultBadge.visibility = if (alamat.isDefault) View.VISIBLE else View.GONE

        holder.recipient.text = listOf(alamat.recipient, alamat.phone)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        holder.full.text = listOf(alamat.fullAddress, alamat.city, alamat.postalCode)
            .filter { it.isNotBlank() }
            .joinToString(", ")

        holder.itemView.setOnClickListener { onClick(alamat) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<AddressModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}
