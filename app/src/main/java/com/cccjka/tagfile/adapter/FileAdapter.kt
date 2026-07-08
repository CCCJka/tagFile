package com.cccjka.tagfile.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.cccjka.tagfile.pojo.FileItem
import com.cccjka.tagfile.R

class FileAdapter(
    private var files: List<FileItem>,
    private val onItemClick: (FileItem) -> Unit,
    private val onItemLongClick: (FileItem) -> Boolean
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.iv_file_type)
        val name: TextView = itemView.findViewById(R.id.text1)
        val details: TextView = itemView.findViewById(R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.adapter_file_item, parent, false)
        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val fileItem = files[position]
        holder.name.text = fileItem.name
        holder.details.text = if (fileItem.isDirectory) {
            "文件夹 • ${fileItem.getFormattedDate()}"
        } else {
            "${fileItem.getFormattedSize()} • ${fileItem.getFormattedDate()}"
        }

        if (fileItem.isImageFile()) {
            Glide.with(holder.icon.context)
                .load(Uri.fromFile(fileItem.file))
                .centerCrop()
                .into(holder.icon)
        } else if (fileItem.isVideoFile()) {
            Glide.with(holder.icon.context)
                .asBitmap()
                .load(Uri.fromFile(fileItem.file))
                .centerCrop()
                .into(holder.icon)
        } else {
            holder.icon.setImageResource(fileItem.getIcon())
        }

        holder.itemView.setOnClickListener {
            onItemClick(fileItem)
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick(fileItem)
        }
    }

    override fun getItemCount(): Int = files.size

    fun updateFiles(newFiles: List<FileItem>) {
        files = newFiles
        notifyDataSetChanged()
    }
}