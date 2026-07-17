package com.cccjka.tagfile.utils

import android.os.Handler
import android.os.Looper
import android.util.Log
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuProvider
import java.io.BufferedReader
import java.io.InputStreamReader

class ShizukuManager {

    private val TAG = "ShizukuManager"

    interface ShizukuListener {
        fun onShizukuConnected()
        fun onShizukuDisconnected()
        fun onPermissionDenied()
    }

    interface FileListCallback {
        fun onResult(files: List<String>)
        fun onError()
    }

    private var listener: ShizukuListener? = null

    fun setListener(listener: ShizukuListener) {
        this.listener = listener
    }

    fun init() {
        Log.d(TAG, "init() called")
        Shizuku.addBinderReceivedListenerSticky {
            Log.d(TAG, "BinderReceivedListener triggered")
            listener?.onShizukuConnected()
        }
        Shizuku.addBinderDeadListener {
            Log.d(TAG, "BinderDeadListener triggered")
            listener?.onShizukuDisconnected()
        }
        Shizuku.addRequestPermissionResultListener { _, grantResult ->
            Log.d(TAG, "RequestPermissionResultListener triggered, grantResult: $grantResult")
            if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                listener?.onShizukuConnected()
            } else {
                listener?.onPermissionDenied()
            }
        }
    }

    fun isShizukuAvailable(): Boolean {
        return Shizuku.pingBinder()
    }

    fun requestPermission() {
        if (!Shizuku.isPreV11()) {
            Shizuku.requestPermission(100)
        }
    }

    fun hasPermission(): Boolean {
        return Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun listFilesAsync(path: String, callback: FileListCallback) {
        Log.d(TAG, "listFilesAsync called, path: $path")

        if (!isShizukuAvailable() || !hasPermission()) {
            Log.e(TAG, "Shizuku not available or no permission")
            callback.onError()
            return
        }

        listFilesWithReflection(path, callback)
    }

    private fun listFilesWithReflection(path: String, callback: FileListCallback) {
        Log.d(TAG, "listFilesWithReflection called, path: $path")
        Thread {
            try {
                val cmd = "ls -la \"$path\""
                Log.d(TAG, "Executing command via reflection: $cmd")

                val shizukuClass = Shizuku::class.java
                val newProcessMethod = shizukuClass.getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )
                newProcessMethod.isAccessible = true

                val process = newProcessMethod.invoke(
                    null,
                    arrayOf("/system/bin/sh", "-c", cmd),
                    null,
                    null
                ) as Process

                Log.d(TAG, "Process created successfully")

                val reader = BufferedReader(InputStreamReader(process.inputStream))
                val result = mutableListOf<String>()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    line?.let {
                        Log.d(TAG, "Output line: $it")
                        result.add(it)
                    }
                }

                val exitCode = process.waitFor()
                Log.d(TAG, "Command exit code: $exitCode, result size: ${result.size}")

                Handler(Looper.getMainLooper()).post {
                    callback.onResult(result)
                }
            } catch (e: Exception) {
                Log.e(TAG, "listFilesWithReflection error: ${e.message}", e)
                Handler(Looper.getMainLooper()).post {
                    callback.onError()
                }
            }
        }.start()
    }

    fun deleteFile(path: String): Boolean {
        if (!isShizukuAvailable() || !hasPermission()) {
            Log.e(TAG, "deleteFile: Shizuku not available or no permission")
            return false
        }

        try {
            val cmd = "rm -rf \"$path\""
            Log.d(TAG, "Executing delete command via reflection: $cmd")

            val shizukuClass = Shizuku::class.java
            val newProcessMethod = shizukuClass.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true

            val process = newProcessMethod.invoke(
                null,
                arrayOf("/system/bin/sh", "-c", cmd),
                null,
                null
            ) as Process

            val exitCode = process.waitFor()
            Log.d(TAG, "deleteFile exit code: $exitCode")
            return exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "deleteFile error: ${e.message}", e)
            return false
        }
    }

    fun renameFile(oldPath: String, newPath: String): Boolean {
        if (!isShizukuAvailable() || !hasPermission()) {
            Log.e(TAG, "renameFile: Shizuku not available or no permission")
            return false
        }

        try {
            val cmd = "mv \"$oldPath\" \"$newPath\""
            Log.d(TAG, "Executing rename command via reflection: $cmd")

            val shizukuClass = Shizuku::class.java
            val newProcessMethod = shizukuClass.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true

            val process = newProcessMethod.invoke(
                null,
                arrayOf("/system/bin/sh", "-c", cmd),
                null,
                null
            ) as Process

            val exitCode = process.waitFor()
            Log.d(TAG, "renameFile exit code: $exitCode")
            return exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "renameFile error: ${e.message}", e)
            return false
        }
    }

    data class FileMetadata(
        val exists: Boolean,
        val isDirectory: Boolean,
        val size: Long,
        val lastModified: Long
    )

    fun getFileMetadata(path: String): FileMetadata {
        if (!isShizukuAvailable() || !hasPermission()) {
            Log.e(TAG, "getFileMetadata: Shizuku not available or no permission")
            return FileMetadata(false, false, 0, 0)
        }

        try {
            val escapedPath = path.replace("'", "'\\''")
            val cmd = "stat -c '%F|%s|%Y' '$escapedPath'"
            Log.d(TAG, "Executing stat command via reflection: $cmd")

            val shizukuClass = Shizuku::class.java
            val newProcessMethod = shizukuClass.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true

            val process = newProcessMethod.invoke(
                null,
                arrayOf("/system/bin/sh", "-c", cmd),
                null,
                null
            ) as Process

            val exitCode = process.waitFor()
            if (exitCode != 0) {
                Log.d(TAG, "getFileMetadata exit code: $exitCode, file may not exist")
                return FileMetadata(false, false, 0, 0)
            }

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val line = reader.readLine()
            reader.close()

            if (line != null) {
                val parts = line.split("|")
                if (parts.size >= 3) {
                    val isDirectory = parts[0].trim() == "directory"
                    val size = parts[1].trim().toLongOrNull() ?: 0L
                    val lastModified = parts[2].trim().toLongOrNull() ?: 0L
                    return FileMetadata(true, isDirectory, size, lastModified)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "getFileMetadata error: ${e.message}", e)
        }
        return FileMetadata(false, false, 0, 0)
    }

    fun ensureShizukuProvider(context: android.content.Context) {
        try {
            ShizukuProvider.enableMultiProcessSupport(true)
        } catch (e: Exception) {
            Log.e(TAG, "ensureShizukuProvider error: ${e.message}", e)
        }
    }

    fun executeCommand(cmd: String): String {
        if (!isShizukuAvailable() || !hasPermission()) {
            Log.e(TAG, "executeCommand: Shizuku not available or no permission")
            return ""
        }

        try {
            Log.d(TAG, "Executing command via reflection: $cmd")

            val shizukuClass = Shizuku::class.java
            val newProcessMethod = shizukuClass.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true

            val process = newProcessMethod.invoke(
                null,
                arrayOf("/system/bin/sh", "-c", cmd),
                null,
                null
            ) as Process

            val exitCode = process.waitFor()
            Log.d(TAG, "executeCommand exit code: $exitCode")

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val line = reader.readLine()
            reader.close()

            return line ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "executeCommand error: ${e.message}", e)
            return ""
        }
    }
}