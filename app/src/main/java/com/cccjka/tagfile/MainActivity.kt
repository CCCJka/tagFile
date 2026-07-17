package com.cccjka.tagfile

import android.os.Bundle
import android.os.Environment
import android.os.Build
import android.window.OnBackInvokedDispatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.cccjka.tagfile.fragment.NormalFileFragment
import com.cccjka.tagfile.fragment.TagFileFragment
import com.cccjka.tagfile.pojo.FileItem
import java.io.File

class MainActivity : AppCompatActivity() {
    private var viewPager: ViewPager2? = null

    private var fileItemList = ArrayList<FileItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) {
                handleBackPressed()
            }
        }
    }

    private fun handleBackPressed() {
        onBackPressed()
    }

    private fun initViews() {
        viewPager = findViewById(R.id.viewPager)
        viewPager?.adapter = FragmentPagerAdapter(this)
        viewPager?.isUserInputEnabled = true
    }

    inner class FragmentPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 2

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> NormalFileFragment()
                1 -> TagFileFragment()
                else -> NormalFileFragment()
            }
        }
    }

    private fun getNormalFileFragment(): NormalFileFragment? {
        val fragment = supportFragmentManager.findFragmentByTag("f0")
        return fragment as? NormalFileFragment
    }

    private fun getTagFileFragment(): TagFileFragment? {
        val fragment = supportFragmentManager.findFragmentByTag("f1")
        return fragment as? TagFileFragment
    }

    fun navigateToDirectory(directory: File) {
        getNormalFileFragment()?.navigateToDirectory(directory)
        viewPager?.currentItem = 0
    }

    override fun onBackPressed() {
        if (viewPager?.currentItem == 1) {
            val fragment = getTagFileFragment()
            if (fragment != null && !fragment.isRootDirectory()) {
                fragment.goBack()
            } else {
                viewPager?.currentItem = 0
            }
        } else if (viewPager?.currentItem == 0) {
            val fragment = getNormalFileFragment()
            if (fragment != null && !fragment.isRootDirectory()) {
                fragment.goBack()
            } else {
                super.onBackPressed()
            }
        } else {
            super.onBackPressed()
        }
    }
}