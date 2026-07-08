package com.cccjka.tagfile

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import java.io.File
import java.util.ArrayList

class FileService : Service() {

    private val TAG = "FileService"

    private val binder = object : IFileService.Stub() {
        override fun listFiles(path: String?): MutableList<String> {
            val result = ArrayList<String>()
            if (path == null) {
                Log.w(TAG, "listFiles path is null")
                return result
            }
            try {
                val file = File(path)
                Log.d(TAG, "listFiles path: $path")
                Log.d(TAG, "listFiles file.exists(): ${file.exists()}")
                Log.d(TAG, "listFiles file.isDirectory(): ${file.isDirectory}")
                if (file.exists() && file.isDirectory) {
                    val files = file.listFiles()
                    Log.d(TAG, "listFiles files array length: ${files?.size ?: 0}")
                    if (files != null) {
                        for (f in files) {
                            val isDir = if (f.isDirectory) "d" else "-"
                            val size = if (f.isDirectory) 0 else f.length()
                            val name = f.name
                            result.add("$isDir $size $name")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "listFiles error: ${e.message}", e)
            }
            return result
        }

        override fun deleteFile(path: String?): Boolean {
            if (path == null) {
                return false
            }
            try {
                val file = File(path)
                if (file.exists()) {
                    return deleteRecursive(file)
                }
            } catch (e: Exception) {
                Log.e(TAG, "deleteFile error: ${e.message}", e)
            }
            return false
        }

        override fun renameFile(oldPath: String?, newPath: String?): Boolean {
            if (oldPath == null || newPath == null) {
                return false
            }
            try {
                val oldFile = File(oldPath)
                val newFile = File(newPath)
                if (oldFile.exists()) {
                    return oldFile.renameTo(newFile)
                }
            } catch (e: Exception) {
                Log.e(TAG, "renameFile error: ${e.message}", e)
            }
            return false
        }
    }

    private fun deleteRecursive(file: File): Boolean {
        return if (file.isDirectory) {
            val children = file.listFiles()
            var success = true
            if (children != null) {
                for (child in children) {
                    success = success && deleteRecursive(child)
                }
            }
            success && file.delete()
        } else {
            file.delete()
        }
    }

    override fun onBind(intent: Intent): IBinder {
        Log.d(TAG, "FileService.onBind called, intent: ${intent.action}")
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "FileService.onCreate called")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}