package com.cccjka.tagfile.utils

import android.content.Context
import android.content.SharedPreferences

object SPUtils {

    private lateinit var sharedPref: SharedPreferences

    fun init(context: Context){
        sharedPref = context.getSharedPreferences("fileTag", Context.MODE_PRIVATE)
    }

    fun put(key: String, value: String) = sharedPref.edit().putString(key, value).apply()

    fun get(key: String): String? {
        val result = sharedPref.getString(key, "")
        return result
    }

    fun delete(key: String) = sharedPref.edit().remove(key).apply()

    fun getAllKey(): ArrayList<String> {
        var list: ArrayList<String> = ArrayList<String>()
        val allKeys = sharedPref.all.keys
        allKeys.forEach { key ->
            list.add(key)
        }
        return list
    }
}