package com.cccjka.tagfile.dialog

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import com.cccjka.tagfile.R

class TagDialog(context: Context): Dialog(context) {

    private var btnConfirm: Button
    private var btnCancel: Button
    private var etTag: EditText

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_tag)

        etTag = findViewById(R.id.et_tag)
        btnConfirm = findViewById(R.id.btn_confirm)
        btnCancel = findViewById(R.id.btn_cancel)

        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window?.attributes?.gravity = android.view.Gravity.CENTER

        btnCancel.setOnClickListener {
            dismiss()
        }
    }

    fun setConfirmClickListener(listener: TagDiaLogListener): TagDialog {
        btnConfirm.setOnClickListener {
            val tagText = etTag.text.toString().trim()
            if (tagText.isNotEmpty()) {
                listener.confirm("#" + tagText)
                dismiss()
            }
        }
        return this
    }

    interface TagDiaLogListener{
        fun confirm(tag: String)
    }
}