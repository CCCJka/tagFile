package com.cccjka.tagfile.dialog

import android.app.Dialog
import android.content.Context
import android.widget.Button
import android.widget.EditText
import com.cccjka.tagfile.R

class TagDialog(context: Context): Dialog(context) {

    private var btnConfirm: Button
    private var btnCancel: Button
    private var etTag: EditText

    init {
        setContentView(R.layout.dialog_tag)

        etTag = findViewById(R.id.et_tag)
        btnConfirm = findViewById(R.id.btn_confirm)
        btnCancel = findViewById(R.id.btn_cancel)

        btnCancel.setOnClickListener {
            dismiss()
        }
    }

    fun setConfirmClickListener(listener: TagDiaLogListener): TagDialog {
        btnConfirm.setOnClickListener {
            listener.confirm("#" + etTag.text.toString())
            dismiss()
        }
        return this
    }

    interface TagDiaLogListener{
        fun confirm(tag: String)
    }
}