package com.mama.keyboard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
        }

        val title = TextView(this).apply {
            text = "Настройка клавиатуры"
            textSize = 28f
            setTextColor(Color.YELLOW)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        layout.addView(title)

        layout.addView(makeButton("1. Разрешить микрофон (для голоса)") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            }
        })

        layout.addView(makeButton("2. Включить клавиатуру в настройках") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })

        layout.addView(makeButton("3. Выбрать нашу клавиатуру") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })

        val testLabel = TextView(this).apply {
            text = "Поле для проверки:"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(0, 40, 0, 12)
        }
        layout.addView(testLabel)

        val testInput = EditText(this).apply {
            hint = "Нажмите сюда, чтобы проверить..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.YELLOW)
            textSize = 24f
            setBackgroundColor(Color.parseColor("#1A1A1A"))
            setPadding(24, 24, 24, 24)
        }
        layout.addView(testInput)

        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 20f
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.YELLOW)
            setTypeface(null, Typeface.BOLD)
            isAllCaps = false
            setPadding(24, 36, 24, 36)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 28
            }
            setOnClickListener { onClick() }
        }
    }
} 
