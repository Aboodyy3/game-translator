package com.example.translator

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var keyBox: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
        keyBox = EditText(this).apply { hint = "Paste your Anthropic API key" }
        val pick = Button(this).apply { text = "Pick a game screenshot" }
        output = TextView(this).apply { textSize = 22f }
        layout.addView(keyBox)
        layout.addView(pick)
        layout.addView(output)
        setContentView(layout)
        pick.setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, 1)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        val bitmap = contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
        val translator = Translator(keyBox.text.toString().trim())
        CoroutineScope(Dispatchers.Main).launch {
            output.text = "Reading..."
            val english = translator.readSubtitle(bitmap)
            if (english.isEmpty()) { output.text = "No subtitle found."; return@launch }
            output.text = english + "\n\n" + translator.toArabic(english)
        }
    }
}
