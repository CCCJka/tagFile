package com.cccjka.tagfile.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cccjka.tagfile.R
import com.cccjka.tagfile.adapter.FileAdapter
import com.cccjka.tagfile.dialog.TagDialog
import com.cccjka.tagfile.pojo.FileItem
import com.cccjka.tagfile.utils.SPUtils
import java.io.File
import java.util.Date

class TagFileFragment(): Fragment() {

    private var recyclerView: RecyclerView? = null
    private var adapter: FileAdapter? = null
    private var searchEditText: EditText? = null
    private var tagsContainer: LinearLayout? = null
    private var fileList = mutableListOf<FileItem>()
    private var selectedTag: String? = null
    private var processedTags = mutableSetOf<String>()
    private var isSingleTagMode = false // 标记是否只显示一个标签

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tag_file, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        searchEditText = view.findViewById(R.id.searchEditText)
        tagsContainer = view.findViewById(R.id.tagsContainer)

        recyclerView?.let {
            it.layoutManager = LinearLayoutManager(context)
            adapter = FileAdapter(fileList,
                onItemClick = { fileItem ->
                    if (fileItem.isDirectory) {
                        // 直接在TagFileFragment中打开文件夹
                        openDirectory(fileItem.file)
                    } else {
                        // 打开文件
                        openFile(fileItem.file)
                    }
                },
                onItemLongClick = { fileItem ->
                    showFileOptionsDialog(fileItem)
                    true
                }
            )
            it.adapter = adapter
        }

        searchEditText?.setOnTextChangedListener {
            filterTags(it)
        }

        initTags()
    }

    override fun onResume() {
        super.onResume()
        // 每次回到该Fragment时重新加载标签
        initTags()
    }

    private fun initTags() {
        tagsContainer?.removeAllViews()
        processedTags.clear()
        
        // 直接从SPUtils中获取所有标签
        val allKeys = SPUtils.getAllKey()
        allKeys.forEach { filePath ->
            val fileTags = SPUtils.get(filePath)
            if (!fileTags.isNullOrEmpty()) {
                // 按#号分割标签
                val tags = fileTags.split("#")
                tags.forEach { tag ->
                    if (tag.isNotEmpty()) {
                        // 确保标签以#号开始
                        val formattedTag = "#$tag"
                        processedTags.add(formattedTag)
                    }
                }
            }
        }
        
        // 显示处理后的标签
        val tagsToShow = if (isSingleTagMode && selectedTag != null) {
            listOf(selectedTag!!)
        } else {
            processedTags
        }
        
        tagsToShow.forEach { tag ->
            val tagView = LayoutInflater.from(context).inflate(R.layout.tag_item, null) as TextView
            tagView.text = tag
            tagView.setBackgroundResource(R.drawable.tag_bg)
            tagView.setTextColor(resources.getColor(R.color.tag_text))

            val dp10 = (10 * resources.displayMetrics.density).toInt()
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, dp10, 0, dp10)
            tagView.layoutParams = params

            tagView.setOnClickListener {
                if (isSingleTagMode && selectedTag == tag) {
                    isSingleTagMode = false
                    selectedTag = null
                    initTags()
                    fileList.clear()
                    adapter?.updateFiles(fileList)
                } else {
                    selectedTag = tag
                    isSingleTagMode = true
                    initTags()
                    loadFilesForTag(tag)
                }
            }
            tagView.setOnLongClickListener {
                showDeleteTagDialog(tag)
                true
            }
            tagsContainer?.addView(tagView)
        }
    }

    private fun highlightSelectedTag() {
        if (!isSingleTagMode) {
            for (i in 0 until tagsContainer!!.childCount) {
                val tagView = tagsContainer!!.getChildAt(i) as TextView
                if (tagView.text == selectedTag) {
                    tagView.setBackgroundResource(R.drawable.tag_bg_selected)
                    tagView.setTextColor(resources.getColor(R.color.tag_selected_text))
                } else {
                    tagView.setBackgroundResource(R.drawable.tag_bg)
                    tagView.setTextColor(resources.getColor(R.color.tag_text))
                }
            }
        }
    }

    private fun filterTags(query: String) {
        tagsContainer?.removeAllViews()
        val filteredTags = processedTags.filter { it.contains(query, ignoreCase = true) }
        filteredTags.forEach { tag ->
            val tagView = LayoutInflater.from(context).inflate(R.layout.tag_item, null) as TextView
            tagView.text = tag
            tagView.setBackgroundResource(R.drawable.tag_bg)
            tagView.setTextColor(resources.getColor(R.color.tag_text))

            val dp10 = (10 * resources.displayMetrics.density).toInt()
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, dp10, 0, dp10)
            tagView.layoutParams = params

            tagView.setOnClickListener {
                if (isSingleTagMode && selectedTag == tag) {
                    isSingleTagMode = false
                    selectedTag = null
                    filterTags(query)
                    fileList.clear()
                    adapter?.updateFiles(fileList)
                } else {
                    selectedTag = tag
                    isSingleTagMode = true
                    tagsContainer?.removeAllViews()
                    val singleTagView = LayoutInflater.from(context).inflate(R.layout.tag_item, null) as TextView
                    singleTagView.text = tag
                    singleTagView.setBackgroundResource(R.drawable.tag_bg)
                    singleTagView.setTextColor(resources.getColor(R.color.tag_text))

                    val dp10 = (10 * resources.displayMetrics.density).toInt()
                    val singleParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    singleParams.setMargins(0, dp10, 0, dp10)
                    singleTagView.layoutParams = singleParams

                    singleTagView.setOnClickListener {
                        isSingleTagMode = false
                        selectedTag = null
                        filterTags(query)
                        fileList.clear()
                        adapter?.updateFiles(fileList)
                    }
                    singleTagView.setOnLongClickListener {
                        showDeleteTagDialog(tag)
                        true
                    }
                    tagsContainer?.addView(singleTagView)
                    loadFilesForTag(tag)
                }
            }
            tagView.setOnLongClickListener {
                showDeleteTagDialog(tag)
                true
            }
            tagsContainer?.addView(tagView)
        }
    }

    private fun loadFilesForTag(tag: String) {
        fileList.clear()
        val fileSet = mutableSetOf<String>() // 用于存储已添加文件的绝对路径，避免重复
        val allKeys = SPUtils.getAllKey()
        allKeys.forEach { filePath ->
            val fileTags = SPUtils.get(filePath)
            if (fileTags?.contains(tag) == true) {
                val file = File(filePath)
                if (file.exists()) {
                    val absolutePath = file.absolutePath
                    if (!fileSet.contains(absolutePath)) {
                        val fileItem = FileItem(
                            file = file,
                            name = file.name,
                            path = absolutePath,
                            isDirectory = file.isDirectory,
                            size = if (file.isDirectory) 0 else file.length(),
                            lastModified = Date(file.lastModified())
                        )
                        fileList.add(fileItem)
                        fileSet.add(absolutePath)
                    }
                }
            }
        }
        adapter?.updateFiles(fileList)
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
        val details = java.lang.StringBuilder()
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
            android.app.AlertDialog.Builder(it)
                .setTitle("文件详细信息")
                .setMessage(details.toString())
                .setPositiveButton("确定", null)
                .show()
        }
    }

    private fun renameFile(fileItem: FileItem) {
        val editText = android.widget.EditText(context)
        editText.setText(fileItem.name)

        context?.let {
            android.app.AlertDialog.Builder(it)
                .setTitle("重命名")
                .setView(editText)
                .setPositiveButton("确定") { _, _ ->
                    val newName = editText.text.toString()
                    if (newName.isNotBlank() && newName != fileItem.name) {
                        val newFile = java.io.File(fileItem.file.parent, newName)
                        if (fileItem.file.renameTo(newFile)) {
                            // 更新标签数据中的文件路径
                            val oldPath = fileItem.path
                            val tags = SPUtils.get(oldPath)
                            if (tags != null) {
                                SPUtils.put(newFile.absolutePath, tags)
                                SPUtils.delete(oldPath)
                            }
                            android.widget.Toast.makeText(context, "重命名成功", android.widget.Toast.LENGTH_SHORT).show()
                            selectedTag?.let { tag -> loadFilesForTag(tag) }
                        } else {
                            android.widget.Toast.makeText(context, "重命名失败", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun deleteFile(fileItem: FileItem) {
        context?.let {
            android.app.AlertDialog.Builder(it)
                .setTitle("确认删除")
                .setMessage("确定要删除 ${fileItem.name} 吗？")
                .setPositiveButton("删除") { _, _ ->
                    if (deleteRecursive(fileItem.file)) {
                        // 删除标签数据
                        SPUtils.delete(fileItem.path)
                        android.widget.Toast.makeText(context, "删除成功", android.widget.Toast.LENGTH_SHORT).show()
                        selectedTag?.let { tag -> loadFilesForTag(tag) }
                        // 重新加载标签列表，因为可能有标签不再有文件
                        initTags()
                    } else {
                        android.widget.Toast.makeText(context, "删除失败", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun deleteRecursive(file: java.io.File): Boolean {
        return if (file.isDirectory) {
            val children = file.listFiles()
            var success = true
            if (children != null) {
                for (child in children) {
                    success = success && deleteRecursive(child)
                    // 删除子文件的标签数据
                    SPUtils.delete(child.absolutePath)
                }
            }
            success && file.delete()
        } else {
            file.delete()
        }
    }

    private fun tagFile(fileItem: FileItem){
        val dialog = context?.let {
            TagDialog(it).setConfirmClickListener(object : TagDialog.TagDiaLogListener{
                override fun confirm(tag: String) {
                    val fileTag = SPUtils.get(fileItem.path)
                    SPUtils.put(fileItem.path, fileTag + tag)
                    android.widget.Toast.makeText(context, "标签添加成功", android.widget.Toast.LENGTH_SHORT).show()
                    // 重新加载标签列表
                    initTags()
                }
            }).show()
        }
    }

    private fun openFile(file: File) {
        try {
            val uri = context?.let {
                androidx.core.content.FileProvider.getUriForFile(
                    it,
                    "${it.packageName}.fileprovider",
                    file
                )
            }

            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file.absolutePath))
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(android.content.Intent.createChooser(intent, "打开文件"))
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "无法打开此文件类型", android.widget.Toast.LENGTH_SHORT).show()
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

    private fun openDirectory(directory: File) {
        if (directory.exists() && directory.isDirectory) {
            val directoryItems = mutableListOf<FileItem>()
            val files = directory.listFiles()
            files?.forEach { file ->
                val fileItem = FileItem(
                    file = file,
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    size = if (file.isDirectory) 0 else file.length(),
                    lastModified = Date(file.lastModified())
                )
                directoryItems.add(fileItem)
            }
            fileList.clear()
            fileList.addAll(directoryItems)
            adapter?.updateFiles(fileList)
        } else {
            android.widget.Toast.makeText(context, "无法访问该目录", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDeleteTagDialog(tag: String) {
        context?.let {
            android.app.AlertDialog.Builder(it)
                .setTitle("确认删除")
                .setMessage("确定要删除标签 $tag 吗？")
                .setPositiveButton("删除") { _, _ ->
                    deleteTag(tag)
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun deleteTag(tag: String) {
        if (selectedTag == tag) {
            isSingleTagMode = false
            selectedTag = null
        }

        val allKeys = SPUtils.getAllKey()
        allKeys.forEach { filePath ->
            val fileTags = SPUtils.get(filePath)
            if (!fileTags.isNullOrEmpty()) {
                val tags = fileTags.split("#")
                val remainingTags = tags.filter { it.isNotEmpty() && "#$it" != tag }
                val newTags = remainingTags.joinToString("#", prefix = "#")
                if (newTags.isEmpty()) {
                    SPUtils.delete(filePath)
                } else {
                    SPUtils.put(filePath, newTags)
                }
            }
        }

        val searchQuery = searchEditText?.text?.toString()
        if (!searchQuery.isNullOrEmpty()) {
            filterTags(searchQuery)
        } else {
            initTags()
        }

        fileList.clear()
        adapter?.updateFiles(fileList)
        android.widget.Toast.makeText(context, "标签删除成功", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun EditText.setOnTextChangedListener(callback: (String) -> Unit) {
        this.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                callback(s.toString())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        recyclerView?.adapter = null
        recyclerView = null
        adapter = null
        searchEditText = null
        tagsContainer = null
    }
}