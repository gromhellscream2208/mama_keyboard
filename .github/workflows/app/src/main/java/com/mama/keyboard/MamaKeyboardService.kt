package com.mama.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MamaKeyboardService : InputMethodService(), TextToSpeech.OnInitListener {

    private enum class Mode { ABC, QWERTY, NUM }

    private var currentMode = Mode.ABC
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var vibrator: Vibrator? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    private lateinit var rootLayout: TouchSlideLayout
    private lateinit var previewText: TextView
    private lateinit var keysContainer: LinearLayout
    private val keyViews = mutableListOf<KeyButton>()
    private var activeKey: KeyButton? = null

    private val abcRows = listOf(
        listOf("А", "Б", "В", "Г", "Д", "Е"),
        listOf("Ё", "Ж", "З", "И", "Й", "К"),
        listOf("Л", "М", "Н", "О", "П", "Р"),
        listOf("С", "Т", "У", "Ф", "Х", "Ц"),
        listOf("Ч", "Ш", "Щ", "Ъ", "Ы", "Ь"),
        listOf("Э", "Ю", "Я", ",", ".", "?")
    )

    private val qwertyRows = listOf(
        listOf("Й", "Ц", "У", "К", "Е", "Н", "Г", "Ш", "Щ", "З", "Х"),
        listOf("Ф", "Ы", "В", "А", "П", "Р", "О", "Л", "Д", "Ж", "Э"),
        listOf("Я", "Ч", "С", "М", "И", "Т", "Ь", "Б", "Ю", "Ё", "Ъ")
    )

    private val numRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", ","),
        listOf("+", "-", "?", "!", "@")
    )

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ru", "RU")
            ttsReady = true
        }
    }

    override fun onCreateInputView(): View {
        rootLayout = TouchSlideLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(4, 8, 4, 12)
        }

        // Верхняя полоса предпросмотра
        previewText = TextView(this).apply {
            text = "Ведите пальцем по буквам"
            textSize = 26f
            setTextColor(Color.YELLOW)
            setBackgroundColor(Color.parseColor("#111111"))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(58)
            )
        }
        rootLayout.addView(previewText)

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        rootLayout.addView(keysContainer)

        buildKeyboard()
        return rootLayout
    }

    private fun buildKeyboard() {
        keysContainer.removeAllViews()
        keyViews.clear()
        activeKey = null

        // Верхняя панель управления: ГОЛОС | ЧИТАТЬ | УДАЛИТЬ
        val topBar = createRow(dp(60))
        topBar.addView(createKey("🎤 ГОЛОС", "VOICE", 1.2f, Color.parseColor("#004400"), Color.WHITE, 18f))
        topBar.addView(createKey("🔊 ЧИТАТЬ", "READ", 1.2f, Color.parseColor("#002B5C"), Color.WHITE, 18f))
        topBar.addView(createKey("⌫ УДАЛИТЬ", "DEL", 1.2f, Color.parseColor("#660000"), Color.WHITE, 18f))
        keysContainer.addView(topBar)

        // Основная сетка клавиш
        val rows = when (currentMode) {
            Mode.ABC -> abcRows
            Mode.QWERTY -> qwertyRows
            Mode.NUM -> numRows
        }

        val rowHeight = when (currentMode) {
            Mode.ABC -> dp(54)
            Mode.QWERTY -> dp(68)
            Mode.NUM -> dp(62)
        }

        val fontSize = when (currentMode) {
            Mode.ABC -> 24f
            Mode.QWERTY -> 20f
            Mode.NUM -> 28f
        }

        for (row in rows) {
            val rowLayout = createRow(rowHeight)
            for (symbol in row) {
                rowLayout.addView(createKey(symbol, symbol, 1f, Color.parseColor("#1A1A1A"), Color.YELLOW, fontSize))
            }
            keysContainer.addView(rowLayout)
        }

        val bottomBar = createRow(dp(60))
        val numLabel = if (currentMode == Mode.NUM) "АБВ" else "123"
        bottomBar.addView(createKey(numLabel, "TOGGLE_NUM", 1.1f, Color.parseColor("#333300"), Color.YELLOW, 18f))

        val layoutLabel = if (currentMode == Mode.QWERTY) "АБВ" else "ЙЦУ"
        bottomBar.addView(createKey(layoutLabel, "TOGGLE_LAYOUT", 1.1f, Color.parseColor("#333300"), Color.YELLOW, 18f))

        bottomBar.addView(createKey("ПРОБЕЛ", "SPACE", 2.4f, Color.parseColor("#222222"), Color.WHITE, 20f))
        bottomBar.addView(createKey("↵ ВВОД", "ENTER", 1.3f, Color.parseColor("#004400"), Color.WHITE, 18f))
        keysContainer.addView(bottomBar)
    }

    private fun createRow(heightPx: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
    }

    private fun createKey(
        label: String,
        action: String,
        weight: Float,
        bgColor: Int,
        textColor: Int,
        textSizeSp: Float
    ): KeyButton {
        val btn = KeyButton(this, label, action, bgColor, textColor).apply {
            text = label
            textSize = textSizeSp
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(3, 3, 3, 3)
            }
            setHighlighted(false)
        }
        keyViews.add(btn)
        return btn
    }

    private fun handleSlide(x: Float, y: Float) {
        val found = findKeyAt(x, y)
        if (found != activeKey) {
            activeKey?.setHighlighted(false)
            activeKey = found

            if (found != null) {
                found.setHighlighted(true)
                vibrate(if (found.action == "DEL") 45L else 22L)
                val spoken = describeKey(found)
                previewText.text = found.label
                speak(spoken)
            } else {
                previewText.text = "Отмена (отпустите палец)"
                speak("Отмена")
            }
        }
    }

    private fun handleRelease() {
        val key = activeKey
        activeKey?.setHighlighted(false)
        activeKey = null

        if (key != null) {
            vibrate(35L)
            executeKey(key)
        }
        previewText.text = "Ведите пальцем по буквам"
    }

    private fun findKeyAt(x: Float, y: Float): KeyButton? {
        val rootLoc = IntArray(2)
        rootLayout.getLocationOnScreen(rootLoc)
        val screenX = rootLoc[0] + x
        val screenY = rootLoc[1] + y

        val keyLoc = IntArray(2)
        for (key in keyViews) {
            key.getLocationOnScreen(keyLoc)
            if (screenX >= keyLoc[0] && screenX <= keyLoc[0] + key.width &&
                screenY >= keyLoc[1] && screenY <= keyLoc[1] + key.height
            ) {
                return key
            }
        }
        return null
    }

    private fun describeKey(key: KeyButton): String {
        return when (key.action) {
            "VOICE" -> if (isListening) "Остановить запись" else "Голосовой ввод"
            "READ" -> "Прочитать текст"
            "DEL" -> {
                val before = currentInputConnection?.getTextBeforeCursor(1, 0)?.toString()
                if (before.isNullOrEmpty()) "Удалить. Поле пустое"
                else if (before == " ") "Удалить пробел"
                else "Удалить $before"
            }
            "SPACE" -> "Пробел"
            "ENTER" -> "Ввод"
            "TOGGLE_NUM" -> if (currentMode == Mode.NUM) "Буквы" else "Цифры"
            "TOGGLE_LAYOUT" -> if (currentMode == Mode.QWERTY) "Алфавит" else "Раскладка йцукен"
            "." -> "Точка"
            "," -> "Запятая"
            "?" -> "Вопросительный знак"
            "!" -> "Восклицательный знак"
            "+" -> "Плюс"
            "-" -> "Минус"
            "@" -> "Собака"
            else -> key.label.lowercase(Locale("ru", "RU"))
        }
    }

    private fun executeKey(key: KeyButton) {
        val ic = currentInputConnection ?: return
        when (key.action) {
            "VOICE" -> toggleVoiceInput()
            "READ" -> {
                val before = ic.getTextBeforeCursor(500, 0)?.toString() ?: ""
                val after = ic.getTextAfterCursor(500, 0)?.toString() ?: ""
                val full = (before + after).trim()
                if (full.isEmpty()) speak("Поле пустое") else speak(full)
            }
            "DEL" -> {
                ic.deleteSurroundingText(1, 0)
                speak("Удалено")
            }
            "SPACE" -> {
                ic.commitText(" ", 1)
                speak("Пробел")
            }
            "ENTER" -> {
                val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                    ?: EditorInfo.IME_ACTION_NONE
                if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(actionId)
                } else {
                    ic.commitText("\n", 1)
                }
                speak("Готово")
            }
            "TOGGLE_NUM" -> {
                currentMode = if (currentMode == Mode.NUM) Mode.ABC else Mode.NUM
                buildKeyboard()
                speak(if (currentMode == Mode.NUM) "Цифры" else "Алфавит")
            }
            "TOGGLE_LAYOUT" -> {
                currentMode = if (currentMode == Mode.QWERTY) Mode.ABC else Mode.QWERTY
                buildKeyboard()
                speak(if (currentMode == Mode.QWERTY) "Раскладка йцукен" else "Алфавит")
            }
            else -> {
                val charToInsert = key.action.lowercase(Locale("ru", "RU"))
                ic.commitText(charToInsert, 1)
            }
        }
    }

    private fun toggleVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            speak("Сначала разрешите микрофон в приложении Крупная Клавиатура")
            return
        }
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            speak("Запись остановлена")
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    previewText.text = "🎤 ГОВОРИТЕ..."
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                    previewText.text = "Распознаю..."
                }
                override fun onError(error: Int) {
                    isListening = false
                    previewText.text = "Ведите пальцем по буквам"
                    speak("Не расслышала, попробуйте ещё раз")
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    previewText.text = "Ведите пальцем по буквам"
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()
                    if (!spokenText.isNullOrBlank()) {
                        currentInputConnection?.commitText("$spokenText ", 1)
                        speak("Написано: $spokenText")
                    } else {
                        speak("Ничего не распознано")
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            }
            speak("Говорите")
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            speak("Голосовой ввод недоступен на этом телефоне")
        }
    }

    private fun speak(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "key_${System.currentTimeMillis()}")
        }
    }

    private fun vibrate(ms: Long) {
        vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
        super.onDestroy()
    }

    private inner class TouchSlideLayout(context: Context) : LinearLayout(context) {
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> handleSlide(event.x, event.y)
                MotionEvent.ACTION_UP -> handleRelease()
                MotionEvent.ACTION_CANCEL -> {
                    activeKey?.setHighlighted(false)
                    activeKey = null
                }
            }
            return true
        }

        override fun onInterceptHoverEvent(event: MotionEvent): Boolean = true

        override fun onHoverEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> handleSlide(event.x, event.y)
                MotionEvent.ACTION_HOVER_EXIT -> handleRelease()
            }
            return true
        }
    }

    private class KeyButton(
        context: Context,
        val label: String,
        val action: String,
        private val normalBg: Int,
        private val normalText: Int
    ) : TextView(context) {

        fun setHighlighted(highlighted: Boolean) {
            val bg = GradientDrawable().apply {
                cornerRadius = 10f
                if (highlighted) {
                    setColor(Color.YELLOW)
                    setStroke(4, Color.WHITE)
                } else {
                    setColor(normalBg)
                    setStroke(2, Color.YELLOW)
                }
            }
            background = bg
            setTextColor(if (highlighted) Color.BLACK else normalText)
        }
    }
}
