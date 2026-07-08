package com.cccjka.tagfile.application

import android.app.Application
import android.content.Context
import com.cccjka.tagfile.utils.SPUtils

class MyApplication: Application() {

    lateinit var context: Context

    override fun onCreate() {
        super.onCreate()
        context = this@MyApplication
        // 初始化SPUtils
        SPUtils.init(this)
    }
}