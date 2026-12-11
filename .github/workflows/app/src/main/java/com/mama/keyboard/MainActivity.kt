package com.mama.keyboard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var themeButtons: Map<String, Button>
    private lateinit var fontButtons: Map<Float, Button>
    private lateinit var vibrationButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 64)
            setBackgroundColor(Color.BLACK)
        }

        val title = TextView(this).apply {
            text = "Клавиатура для слабовидящих"
            textSize = 26f
            setTextColor(Color.YELLOW)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }
        layout.addView(title)

        // Блок 1: Первоначальная настройка
        layout.addView(createSectionHeader("1. Подключение клавиатуры"))

        layout.addView(createActionButton("1. Разрешить микрофон (для голоса)") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
            } else {
                Toast.makeText(this, "Микрофон уже разрешён", Toast.LENGTH_SHORT).show()
            }
        })

        layout.addView(createActionButton("2. Включить клавиатуру в настройках") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })

        layout.addView(createActionButton("3. Выбрать эту клавиатуру") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })

        val testField = EditText(this).apply {
            hint = "Нажмите сюда для проверки клавиатуры..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 20f
            setPadding(24, 24, 24, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A1A1A"))
                setStroke(3, Color.YELLOW)
                cornerRadius = 12f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 16, 0, 40)
            }
        }
        layout.addView(testField)

        // Блок 2: Цветовая схема
        layout.addView(createSectionHeader("2. Цветовая схема"))
        val tMap = mutableMapOf<String, Button>()
        for (theme in SettingsManager.themes) {
            val btn = createOptionButton(theme.name) {
                SettingsManager.setTheme(this, theme.id)
                refreshSelectionStates()
                Toast.makeText(this, "Схема: ${theme.name}", Toast.LENGTH_SHORT).show()
            }
            tMap[theme.id] = btn
            layout.addView(btn)
        }
        themeButtons = tMap

        // Блок 3: Размер шрифта
        layout.addView(createSectionHeader("3. Размер шрифта клавиш"))
        val fontRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 32)
            }
        }
        val fMap = mutableMapOf<Float, Button>()
        val fontOptions = listOf(
            1.0f to "Обычный",
            1.15f to "Крупный",
            1.3f to "Макс."
        )
        for ((scale, label) in fontOptions) {
            val btn = Button(this).apply {
                text = label
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                isAllCaps = false
                setPadding(12, 24, 12, 24)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(6, 0, 6, 0)
                }
                setOnClickListener {
                    SettingsManager.setFontScale(this@MainActivity, scale)
                    refreshSelectionStates()
                    Toast.makeText(this@MainActivity, "Шрифт: $label", Toast.LENGTH_SHORT).show()
                }
            }
            fMap[scale] = btn
            fontRow.addView(btn)
        }
        fontButtons = fMap
        layout.addView(fontRow)

        // Блок 4: Вибрация
        layout.addView(createSectionHeader("4. Виброотклик"))
        vibrationButton = createOptionButton("") {
            val newState = !SettingsManager.isVibrationEnabled(this)
            SettingsManager.setVibrationEnabled(this, newState)
            refreshSelectionStates()
        }
        layout.addView(vibrationButton)

        // Блок 5: О приложении
        layout.addView(createSectionHeader("О приложении"))
        val aboutText = TextView(this).apply {
            text = """Как пользоваться:
" +
                "• Ведите пальцем по экрану — клавиатура озвучивает каждую букву.
" +
                "• Отпустите палец, когда услышите нужную букву — она напечатается.
" +
                "• Чтобы отменить ввод, сдвиньте палец вверх на полосу предпросмотра и отпустите.

""" +
                "Приложение создано для помощи слабовидящим и незрячим людям. " +
                "Оно полностью бесплатно, не содержит рекламы, не требует доступа в интернет и не собирает личные данные."
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(20, 20, 20, 20)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#141414"))
                setStroke(2, Color.GRAY)
                cornerRadius = 12f
            }
        }
        layout.addView(aboutText)

        scrollView.addView(layout)
        setContentView(scrollView)
        refreshSelectionStates()
    }

    private fun refreshSelectionStates() {
        val currentThemeId = SettingsManager.getTheme(this).id
        for ((id, btn) in themeButtons) {
            styleSelectableButton(btn, id == currentThemeId)
        }

        val currentScale = SettingsManager.getFontScale(this)
        for ((scale, btn) in fontButtons) {
            styleSelectableButton(btn, kotlin.math.abs(scale - currentScale) < 0.05f)
        }

        val vibOn = SettingsManager.isVibrationEnabled(this)
        vibrationButton.text = if (vibOn) "Вибрация: ВКЛЮЧЕНА" else "Вибрация: ВЫКЛЮЧЕНА"
        styleSelectableButton(vibrationButton, vibOn)
    }

    private fun styleSelectableButton(btn: Button, selected: Boolean) {
        btn.background = GradientDrawable().apply {
            cornerRadius = 12f
            if (selected) {
                setColor(Color.parseColor("#006600"))
                setStroke(3, Color.YELLOW)
            } else {
                setColor(Color.parseColor("#1F1F1F"))
                setStroke(2, Color.GRAY)
            }
        }
        btn.setTextColor(if (selected) Color.WHITE else Color.YELLOW)
    }

    private fun createSectionHeader(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 21f
            setTextColor(Color.YELLOW)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 20, 0, 14)
        }
    }

    private fun createActionButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.BLACK)
            isAllCaps = false
            setPadding(24, 24, 24, 24)
            background = GradientDrawable().apply {
                setColor(Color.YELLOW)
                cornerRadius = 12f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createOptionButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            isAllCaps = false
            setPadding(24, 22, 24, 22)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 14)
            }
            setOnClickListener { onClick() }
        }
    }
}
