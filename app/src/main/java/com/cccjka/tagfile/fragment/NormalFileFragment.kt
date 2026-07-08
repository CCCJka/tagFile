package com.cccjka.tagfile.fragment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cccjka.tagfile.R
import com.cccjka.tagfile.adapter.FileAdapter
import com.cccjka.tagfile.dialog.TagDialog
import com.cccjka.tagfile.pojo.FileItem
import com.cccjka.tagfile.utils.SPUtils
import com.cccjka.tagfile.utils.ShizukuManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.documentfile.provider.DocumentFile
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.Date

class NormalFileFragment: Fragment() {

    private var recyclerView: RecyclerView? = null
    private var adapter: FileAdapter? = null
    private var currentPathText: TextView? = null
    private var spinnerSort: Spinner? = null

    private var currentPath: File = Environment.getExternalStorageDirectory()
    private var fileList = mutableListOf<FileItem>()
    private var sortMode = SortMode.NAME
    private var selectedDirectoryUri: Uri? = null
    private var shizukuManager: ShizukuManager? = null
    private var isUsingShizuku = false

    enum class SortMode {
        NAME, DATE
    }

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
        private const val SAF_REQUEST_CODE = 101
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_normal_file, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerView = view.findViewById(R.id.recyclerView)
        currentPathText = view.findViewById(R.id.currentPathText)
        spinnerSort = view.findViewById(R.id.spinnerSort)

        val sortOptions = arrayOf("按名称排序", "按修改时间排序")
        val spinnerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, sortOptions)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSort?.adapter = spinnerAdapter

        spinnerSort?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                sortMode = when (position) {
                    0 -> SortMode.NAME
                    1 -> SortMode.DATE
                    else -> SortMode.NAME
                }
                loadFiles()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        recyclerView?.let {
            it.layoutManager = LinearLayoutManager(context)
            adapter = FileAdapter(fileList,
                onItemClick = { fileItem ->
                    if (fileItem.isDirectory) {
                        if (selectedDirectoryUri != null) {
                            navigateToSAFDirectory(fileItem.name)
                        } else if (isUsingShizuku) {
                            navigateToShizukuDirectory(fileItem.path)
                        } else {
                            navigateToDirectory(fileItem.file)
                        }
                    } else {
                        if (selectedDirectoryUri != null) {
                            openFileWithSAF(fileItem.path)
                        } else if (isUsingShizuku) {
                            openFileWithShizuku(fileItem.path)
                        } else {
                            openFile(fileItem.file)
                        }
                    }
                },
                onItemLongClick = { fileItem ->
                    showFileOptionsDialog(fileItem)
                    true
                }
            )
            it.adapter = adapter
        }

        shizukuManager = ShizukuManager()
        shizukuManager?.setListener(object : ShizukuManager.ShizukuListener {
            override fun onShizukuConnected() {
                if (isUsingShizuku) {
                    loadFilesWithShizuku(currentPath.absolutePath)
                }
            }

            override fun onShizukuDisconnected() {
                Toast.makeText(context, "Shizuku连接断开", Toast.LENGTH_SHORT).show()
            }

            override fun onPermissionDenied() {
                Toast.makeText(context, "Shizuku权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        })
        shizukuManager?.init()

    }

    fun loadFiles() {
        try {
            val files = currentPath.listFiles() ?: emptyArray()
            val fileItems = files.map { file ->
                FileItem(
                    file = file,
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    size = if (file.isDirectory) 0 else file.length(),
                    lastModified = Date(file.lastModified())
                )
            }.toMutableList()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && 
                currentPath.absolutePath == "${Environment.getExternalStorageDirectory().absolutePath}/Android") {
                val dataDir = File("${currentPath.absolutePath}/data")
                if (!fileItems.any { it.name == "data" }) {
                    fileItems.add(FileItem(
                        file = dataDir,
                        name = "data",
                        path = dataDir.absolutePath,
                        isDirectory = true,
                        size = 0,
                        lastModified = Date(dataDir.lastModified())
                    ))
                }
                val obbDir = File("${currentPath.absolutePath}/obb")
                if (!fileItems.any { it.name == "obb" }) {
                    fileItems.add(FileItem(
                        file = obbDir,
                        name = "obb",
                        path = obbDir.absolutePath,
                        isDirectory = true,
                        size = 0,
                        lastModified = Date(obbDir.lastModified())
                    ))
                }
            }

            fileItems.sortWith(when (sortMode) {
                SortMode.NAME -> compareByDescending<FileItem> { it.isDirectory }
                    .thenBy { it.name.lowercase() }
                SortMode.DATE -> compareByDescending<FileItem> { it.isDirectory }
                    .thenByDescending { it.lastModified }
            })

            fileList.clear()
            fileList.addAll(fileItems)
            adapter?.updateFiles(fileList)
            currentPathText?.text = currentPath.absolutePath
        } catch (e: SecurityException) {
            Toast.makeText(context, "无法访问该目录: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun navigateToDirectory(directory: File) {
        val path = directory.absolutePath
        android.util.Log.d("NormalFileFragment", "navigateToDirectory called, path: $path")
        val isRestrictedPath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && 
            (path.contains("/Android/data") || path.contains("/Android/obb"))
        android.util.Log.d("NormalFileFragment", "isRestrictedPath: $isRestrictedPath, SDK: ${Build.VERSION.SDK_INT}")

        if (isRestrictedPath || (directory.exists() && directory.isDirectory)) {
            if (isRestrictedPath) {
                android.util.Log.d("NormalFileFragment", "Shizuku available: ${shizukuManager?.isShizukuAvailable()}")
                android.util.Log.d("NormalFileFragment", "Shizuku hasPermission: ${shizukuManager?.hasPermission()}")
                if (shizukuManager?.isShizukuAvailable() == true && shizukuManager?.hasPermission() == true) {
                    android.util.Log.d("NormalFileFragment", "Using Shizuku to load: $path")
                    isUsingShizuku = true
                    currentPath = directory
                    selectedDirectoryUri = null
                    loadFilesWithShizuku(path)
                } else {
                    android.util.Log.d("NormalFileFragment", "Requesting Shizuku permission")
                    requestShizukuPermission(path)
                }
                return
            }
            isUsingShizuku = false
            currentPath = directory
            selectedDirectoryUri = null
            loadFiles()
        } else {
            android.util.Log.d("NormalFileFragment", "Cannot access directory")
            Toast.makeText(context, "无法访问该目录", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestSAFForDirectory(path: String) {
        val directoryName = if (path.contains("/Android/data")) "data" else "obb"
        
        context?.let {
            AlertDialog.Builder(it)
                .setTitle("访问受限目录")
                .setMessage("Android 11+限制了对此目录的直接访问。\n\n请按照以下步骤操作：\n\n步骤1: 在文件选择器中点击右上角的三个点菜单\n步骤2: 选择\"显示内部存储\"选项\n步骤3: 点击左侧的内部存储\n步骤4: 进入Android文件夹\n步骤5: 如果看不到${directoryName}文件夹，请点击右上角菜单选择\"新建文件夹\"，输入\"$directoryName\"并创建\n步骤6: 点击\"使用此文件夹\"按钮\n\n注意: 如果看不到$${directoryName}文件夹，这是正常的，请手动创建它。")
                .setPositiveButton("继续") { _, _ ->
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                        putExtra("android.content.extra.SHOW_ADVANCED", true)
                        putExtra("android.content.extra.FANCY", true)
                        putExtra("android.content.extra.SHOW_FILE_TREES", true)
                        putExtra("android.content.extra.SHOW_FILESIZE", true)
                        putExtra("android.content.extra.FOLDER_NAME", true)
                    }
                    startActivityForResult(intent, SAF_REQUEST_CODE)
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun requestShizukuPermission(path: String) {
        context?.let {
            AlertDialog.Builder(it)
                .setTitle("访问受限目录")
                .setMessage("Android 11+限制了对此目录的直接访问。\n\n本应用需要通过Shizuku获取更高权限来访问Android/data和Android/obb目录。\n\n请确保已安装并激活Shizuku，然后点击确定授权。")
                .setPositiveButton("确定") { _, _ ->
                    shizukuManager?.requestPermission()
                    currentPath = File(path)
                }
                .setNegativeButton("使用SAF方式") { _, _ ->
                    requestSAFForDirectory(path)
                }
                .show()
        }
    }

    private fun loadFilesWithShizuku(path: String) {
        android.util.Log.d("NormalFileFragment", "loadFilesWithShizuku called, path: $path")
        shizukuManager?.listFilesAsync(path, object : ShizukuManager.FileListCallback {
            override fun onResult(files: List<String>) {
                android.util.Log.d("NormalFileFragment", "onResult called, files size: ${files.size}")
                Handler(Looper.getMainLooper()).post {
                    val fileItems = mutableListOf<FileItem>()
                    for (line in files) {
                        android.util.Log.d("NormalFileFragment", "Parsing line: $line")
                        val trimmedLine = line.trim()
                        if (trimmedLine.isEmpty()) continue
                        if (trimmedLine.startsWith("total ")) continue

                        val parts = trimmedLine.split(Regex("\\s+"))
                        if (parts.size < 8) continue

                        val isDir = parts[0].startsWith("d")
                        val size = parts[4].toLongOrNull() ?: 0L

                        val nameStartIndex = if (parts[5].contains("-")) 7 else 8
                        val name = parts.subList(nameStartIndex, parts.size).joinToString(" ")
                        if (name == "." || name == "..") continue

                        val fullPath = if (path.endsWith("/")) "$path$name" else "$path/$name"

                        fileItems.add(FileItem(
                            file = File(fullPath),
                            name = name,
                            path = fullPath,
                            isDirectory = isDir,
                            size = if (isDir) 0 else size,
                            lastModified = Date()
                        ))
                    }
                    fileItems.sortWith(when (sortMode) {
                        SortMode.NAME -> compareByDescending<FileItem> { it.isDirectory }
                            .thenBy { it.name.lowercase() }
                        SortMode.DATE -> compareByDescending<FileItem> { it.isDirectory }
                            .thenByDescending { it.lastModified }
                    })
                    fileList.clear()
                    fileList.addAll(fileItems)
                    adapter?.updateFiles(fileList)
                    currentPathText?.text = path
                }
            }

            override fun onError() {
                android.util.Log.d("NormalFileFragment", "onError called")
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "Shizuku访问失败", Toast.LENGTH_SHORT).show()
                    requestSAFForDirectory(path)
                }
            }
        })
    }

    private fun navigateToShizukuDirectory(path: String) {
        isUsingShizuku = true
        currentPath = File(path)
        selectedDirectoryUri = null
        loadFilesWithShizuku(path)
    }

    private fun openFileWithShizuku(path: String) {
        try {
            val file = File(path)
            if (!file.exists()) {
                Toast.makeText(context, "文件不存在", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = context?.let {
                FileProvider.getUriForFile(
                    it,
                    "${it.packageName}.fileprovider",
                    file
                )
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(path))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "打开文件"))
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开此文件类型", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SAF_REQUEST_CODE && resultCode == android.app.Activity.RESULT_OK) {
            data?.data?.let { uri ->
                selectedDirectoryUri = uri
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                requireContext().contentResolver.takePersistableUriPermission(uri, takeFlags)
                loadFilesWithSAF(uri)
            }
        }
    }

    private fun loadFilesWithSAF(uri: Uri) {
        try {
            val documentFile = DocumentFile.fromTreeUri(requireContext(), uri)
            val fileItems = mutableListOf<FileItem>()
            
            documentFile?.listFiles()?.forEach { docFile ->
                fileItems.add(FileItem(
                    file = File(docFile.name ?: ""),
                    name = docFile.name ?: "",
                    path = docFile.uri.toString(),
                    isDirectory = docFile.isDirectory,
                    size = if (docFile.isDirectory) 0 else (docFile.length() ?: 0),
                    lastModified = Date(docFile.lastModified() ?: 0)
                ))
            }

            fileItems.sortWith(when (sortMode) {
                SortMode.NAME -> compareByDescending<FileItem> { it.isDirectory }
                    .thenBy { it.name.lowercase() }
                SortMode.DATE -> compareByDescending<FileItem> { it.isDirectory }
                    .thenByDescending { it.lastModified }
            })

            fileList.clear()
            fileList.addAll(fileItems)
            adapter?.updateFiles(fileList)
            currentPathText?.text = uri.toString()
        } catch (e: Exception) {
            Toast.makeText(context, "无法访问该目录: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToSAFDirectory(directoryName: String) {
        selectedDirectoryUri?.let { uri ->
            val documentFile = DocumentFile.fromTreeUri(requireContext(), uri)
            documentFile?.findFile(directoryName)?.let { subDir ->
                val newUri = subDir.uri
                selectedDirectoryUri = newUri
                loadFilesWithSAF(newUri)
            } ?: run {
                Toast.makeText(context, "无法找到该目录", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openFileWithSAF(uriString: String) {
        try {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(uriString))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "打开文件"))
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开此文件类型", Toast.LENGTH_SHORT).show()
        }
    }

    fun goBack() {
        if (selectedDirectoryUri != null) {
            val parentUri = DocumentFile.fromTreeUri(requireContext(), selectedDirectoryUri!!)?.parentFile?.uri
            if (parentUri != null) {
                selectedDirectoryUri = parentUri
                loadFilesWithSAF(parentUri)
            } else {
                selectedDirectoryUri = null
                currentPath = Environment.getExternalStorageDirectory()
                loadFiles()
            }
        } else if (isUsingShizuku) {
            val parentPath = currentPath.parentFile
            if (parentPath != null) {
                if (parentPath.absolutePath.contains("/Android/data") || parentPath.absolutePath.contains("/Android/obb")) {
                    navigateToShizukuDirectory(parentPath.absolutePath)
                } else {
                    isUsingShizuku = false
                    navigateToDirectory(parentPath)
                }
            } else {
                isUsingShizuku = false
                currentPath = Environment.getExternalStorageDirectory()
                loadFiles()
            }
        } else {
            val parentFile = currentPath.parentFile
            if (parentFile != null && parentFile.canRead()) {
                navigateToDirectory(parentFile)
            } else {
                Toast.makeText(context, "已经是根目录", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun isRootDirectory(): Boolean {
        return currentPath.parentFile == null || 
               currentPath.absolutePath == Environment.getExternalStorageDirectory().absolutePath
    }

    private fun openFile(file: File) {
        try {
            val uri = context?.let {
                FileProvider.getUriForFile(
                    it,
                    "${it.packageName}.fileprovider",
                    file
                )
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file.absolutePath))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "打开文件"))
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开此文件类型", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getMimeType(path: String): String {
        return when {
            path.endsWith(".txt") -> "text/plain"
            path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
            path.endsWith(".png") -> "image/png"
            path.endsWith(".pdf") -> "application/pdf"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".mp4") -> "video/mp4"
            path.endsWith(".apk") -> "application/vnd.android.package-archive"
            else -> "*/*"
        }
    }

    private fun showFileOptionsDialog(fileItem: FileItem) {
        val options = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        options.add("详细信息")
        actions.add { showFileDetails(fileItem) }

        if (!fileItem.isDirectory) {
            options.add("重命名")
            actions.add { renameFile(fileItem) }
        }

        options.add("删除")
        actions.add { deleteFile(fileItem) }

        options.add("标签")
        actions.add { tagFile(fileItem) }

        context?.let {
            AlertDialog.Builder(it)
                .setTitle("操作: ${fileItem.name}")
                .setItems(options.toTypedArray()) { _, which ->
                    actions[which].invoke()
                }
                .show()
        }
    }

    private fun showFileDetails(fileItem: FileItem) {
        val details = StringBuilder()
        details.append("名称: ${fileItem.name}\n")
        details.append("路径: ${fileItem.path}\n")
        details.append("类型: ${if (fileItem.isDirectory) "文件夹" else "文件"}\n")
        if (!fileItem.isDirectory) {
            details.append("大小: ${fileItem.getFormattedSize()}\n")
        }
        details.append("修改时间: ${fileItem.getFormattedDate()}\n")
        details.append("可读: ${fileItem.file.canRead()}\n")
        details.append("可写: ${fileItem.file.canWrite()}")

        context?.let {
            AlertDialog.Builder(it)
                .setTitle("文件详细信息")
                .setMessage(details.toString())
                .setPositiveButton("确定", null)
                .show()
        }
    }

    private fun renameFile(fileItem: FileItem) {
        val editText = EditText(context)
        editText.setText(fileItem.name)

        context?.let {
            AlertDialog.Builder(it)
                .setTitle("重命名")
                .setView(editText)
                .setPositiveButton("确定") { _, _ ->
                    val newName = editText.text.toString()
                    if (newName.isNotBlank() && newName != fileItem.name) {
                        val parentPath = fileItem.file.parent ?: return@setPositiveButton
                        val newPath = "$parentPath/$newName"
                        val success = if (isUsingShizuku) {
                            shizukuManager?.renameFile(fileItem.path, newPath) == true
                        } else {
                            fileItem.file.renameTo(File(newPath))
                        }
                        if (success) {
                            Toast.makeText(context, "重命名成功", Toast.LENGTH_SHORT).show()
                            if (isUsingShizuku) {
                                loadFilesWithShizuku(currentPath.absolutePath)
                            } else {
                                loadFiles()
                            }
                        } else {
                            Toast.makeText(context, "重命名失败", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun deleteFile(fileItem: FileItem) {
        context?.let {
            AlertDialog.Builder(it)
                .setTitle("确认删除")
                .setMessage("确定要删除 ${fileItem.name} 吗？")
                .setPositiveButton("删除") { _, _ ->
                    val success = if (isUsingShizuku) {
                        shizukuManager?.deleteFile(fileItem.path) == true
                    } else {
                        deleteRecursive(fileItem.file)
                    }
                    if (success) {
                        Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show()
                        if (isUsingShizuku) {
                            loadFilesWithShizuku(currentPath.absolutePath)
                        } else {
                            loadFiles()
                        }
                    } else {
                        Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("取消", null)
                .show()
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

    private fun tagFile(fileItem: FileItem){
        val filePath = fileItem.path // 使用完整的文件路径作为键
        val dialog = context?.let {
            TagDialog(it).setConfirmClickListener(object : TagDialog.TagDiaLogListener{
                override fun confirm(tag: String) {
                    val fileTag = SPUtils.get(filePath)
                    SPUtils.put(filePath, fileTag + tag)
                }
            }).show()
        }
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                requestManageStoragePermission()
            } else {
                loadFiles()
            }
        } else {
            val permissions = arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )

            val hasPermission = permissions.all {
                activity?.let { it1 -> ContextCompat.checkSelfPermission(it1, it) } == PackageManager.PERMISSION_GRANTED
            }

            if (hasPermission) {
                loadFiles()
            } else {
                activity?.let { ActivityCompat.requestPermissions(it, permissions, PERMISSION_REQUEST_CODE) }
            }
        }
    }

    private fun requestManageStoragePermission() {
        context?.let {
            AlertDialog.Builder(it)
                .setTitle("需要存储权限")
                .setMessage("应用需要管理所有文件的权限才能正常工作")
                .setPositiveButton("去设置") { _, _ ->
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:${it.packageName}")
                    startActivity(intent)
                }
                .setNegativeButton("退出", { _, _ -> activity?.finish() })
                .show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                loadFiles()
            } else {
                Toast.makeText(context, "需要存储权限才能使用文件管理器", Toast.LENGTH_LONG).show()
                activity?.finish()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        checkPermissions()
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                loadFiles()
            }
        } else if (context?.let {
                ContextCompat.checkSelfPermission(
                    it,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            } == PackageManager.PERMISSION_GRANTED
        ) {
            loadFiles()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        recyclerView?.adapter = null
        recyclerView = null
        adapter = null
        currentPathText = null
    }


}
