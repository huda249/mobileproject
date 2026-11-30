package com.example.photoapp

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// onClick runs when a memory in the list is tapped (opens the detail screen)
class MemoryAdapter(private val memories: List<Memory>, private val onClick: (Memory) -> Unit): RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder>() {

    class MemoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.ivItemPhoto)
        val titleText: TextView = itemView.findViewById(R.id.tvItemTitle)
        val descriptionText: TextView = itemView.findViewById(R.id.tvItemDescription)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_memory, parent, false)

        return MemoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: MemoryViewHolder, position: Int) {
        val memory = memories[position]

        holder.titleText.text = memory.title
        holder.descriptionText.text = memory.description

        if (!memory.imageUri.isNullOrEmpty()) {
            holder.imageView.setImageURI(Uri.parse(memory.imageUri))
        } else {
            holder.imageView.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        // Tap a memory to open it
        holder.itemView.setOnClickListener { onClick(memory) }
    }

    override fun getItemCount(): Int {
        return memories.size
    }
}