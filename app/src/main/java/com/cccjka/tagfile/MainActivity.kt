package com.cccjka.tagfile

import android.os.Bundle
import android.os.Environment
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.cccjka.tagfile.fragment.NormalFileFragment
import com.cccjka.tagfile.fragment.TagFileFragment
import com.cccjka.tagfile.pojo.FileItem
import java.io.File

class MainActivity : AppCompatActivity() {
    val NORMAL_FILE_FRAGMENT_NAME = NormalFileFragment::class.java.simpleName
    val TAG_FILE_FRAGMENT_NAME = TagFileFragment::class.java.simpleName

    private var btnHome: Button? = null
    private var btnTag: Button? = null

    private var normalFileFragment: NormalFileFragment? = null
    private var tagFileFragment: TagFileFragment? = null

    private var TagList = ArrayList<String>()
    private var fileItemList = ArrayList<FileItem>()

    private var isTagFragment = false

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
    }

    private fun initViews() {
        btnHome = findViewById(R.id.btnHome)
        btnTag = findViewById(R.id.btn_tag)


        normalFileFragment = NormalFileFragment()
        tagFileFragment = TagFileFragment()

        // 只添加normalFileFragment，TagFileFragment在点击按钮时再添加
        normalFileFragment?.let { addFragemnt(it, NORMAL_FILE_FRAGMENT_NAME) }

        btnHome!!.setOnClickListener {
            if (isTagFragment) {
                changeFragment(normalFileFragment!!)
            }
            normalFileFragment!!.navigateToDirectory(Environment.getExternalStorageDirectory())
        }

        btnTag!!.setOnClickListener {
            // 点击切换fragment
            changeFragment(if (isTagFragment) normalFileFragment!! else tagFileFragment!!)
        }

    }

    private fun addFragemnt(fragment: Fragment, tag: String) {
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .add(R.id.fragment_container, fragment, tag)
            .commit()
    }

    private fun changeFragment(fragment: Fragment){
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
        isTagFragment = !isTagFragment
    }

    fun navigateToDirectory(directory: File) {
        // 切换到NormalFileFragment并导航到指定目录
        if (normalFileFragment != null) {
            normalFileFragment!!.navigateToDirectory(directory)
            changeFragment(normalFileFragment!!)
        }
    }

    override fun onBackPressed() {
        if (!isTagFragment && normalFileFragment != null && !normalFileFragment!!.isRootDirectory()) {
            normalFileFragment!!.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}