package com.cccjka.tagfile.pojo

import com.cccjka.tagfile.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class FileItem(
    val file: File,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Date
) {
    fun getFormattedSize(): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> String.format("%.2f KB", size / 1024.0)
            size < 1024 * 1024 * 1024 -> String.format("%.2f MB", size / (1024.0 * 1024))
            else -> String.format("%.2f GB", size / (1024.0 * 1024 * 1024))
        }
    }

    fun getFormattedDate(): String {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return format.format(lastModified)
    }

    fun getIcon(): Int {
        return when {
            isDirectory -> R.drawable.icon_dir
            name.endsWith(".txt") -> android.R.drawable.ic_menu_edit
            name.endsWith(".jpg") || name.endsWith(".png") || name.endsWith(".jpeg") ->
                android.R.drawable.ic_menu_gallery
            name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a") -> R.drawable.mp3
            name.endsWith(".mp4") || name.endsWith(".avi") -> android.R.drawable.ic_media_play
            name.endsWith(".apk") -> android.R.drawable.ic_menu_manage
            else -> android.R.drawable.ic_menu_info_details
        }
    }

    fun isImageFile(): Boolean {
        val lowerName = name.lowercase()
        return lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || 
               lowerName.endsWith(".png") || lowerName.endsWith(".gif") || 
               lowerName.endsWith(".bmp") || lowerName.endsWith(".webp") ||
               lowerName.endsWith(".heic") || lowerName.endsWith(".heif")
    }

    fun isVideoFile(): Boolean {
        val lowerName = name.lowercase()
        return lowerName.endsWith(".mp4") || lowerName.endsWith(".avi") || 
               lowerName.endsWith(".mov") || lowerName.endsWith(".mkv") || 
               lowerName.endsWith(".flv") || lowerName.endsWith(".wmv") ||
               lowerName.endsWith(".3gp") || lowerName.endsWith(".webm")
    }
}
