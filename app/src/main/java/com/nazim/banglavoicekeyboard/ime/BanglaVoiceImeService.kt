package com.nazim.banglavoicekeyboard.ime

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.nazim.banglavoicekeyboard.engine.AutoPunctuator
import com.nazim.banglavoicekeyboard.engine.BanglishTransliterator
import com.nazim.banglavoicekeyboard.engine.ThemeRegistry
import com.nazim.banglavoicekeyboard.ui.MainActivity

class BanglaVoiceImeService : InputMethodService() {

    private lateinit var rootContainer: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var matraStrip: LinearLayout
    private lateinit var voiceStatusText: TextView
    private var customTypeface: Typeface? = null

    private var activeLang = "bn"
    private var isSymbols = false
    private var isShift = false
    private var voiceMode = "bn" // bn, en, banglish, bn2en
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    private val bnMatras = listOf("া", "ি", "ী", "ু", "ূ", "ৃ", "ে", "ৈ", "ো", "ৌ", "্", "ঁ")

    private val bnRows = listOf(
        listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ"),
        listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ", "ঞ"),
        listOf("ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ", "ন"),
        listOf("প", "ফ", "ব", "ভ", "ম", "য", "র", "ল", "শ", "ষ"),
        listOf("স", "হ", "ড়", "ঢ়", "য়", "ৎ", "্য", "ঋ", "ং", "⌫")
    )

    private val enRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫")
    )

    private val hiRows = listOf(
        listOf("अ", "आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ"),
        listOf("क", "ख", "ग", "घ", "च", "छ", "ज", "झ", "ट", "ठ"),
        listOf("ड", "ढ", "ण", "त", "थ", "द", "ध", "न", "प", "फ"),
        listOf("ब", "भ", "म", "य", "र", "ल", "व", "श", "स", "⌫")
    )

    private val arRows = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
        listOf("ج", "د", "ش", "س", "ي", "ب", "ل", "ا", "ت", "ن"),
        listOf("م", "ك", "ط", "ئ", "ء", "ؤ", "ر", "لا", "ى", "ة"),
        listOf("و", "ز", "ظ", "ذ", "أ", "إ", "آ", "⌫")
    )

    private val symRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "৳", "%", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?", "_", "=", "~"),
        listOf("ABC", "<", ">", "[", "]", "{", "}", "\\", "⌫")
    )

    override fun onCreate() {
        super.onCreate()
        customTypeface = try {
            Typeface.createFromAsset(assets, "fonts/fn_badhon_anmona.ttf")
        } catch (_: Exception) {
            null
        }
    }

    override fun onCreateInputView(): View {
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(6))
        }
        buildToolbar()
        buildVoiceModeBar()

        voiceStatusText = TextView(this).apply {
            textSize = 11f
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(6), dp(2), dp(6), dp(2))
            customTypeface?.let { typeface = it }
        }
        rootContainer.addView(voiceStatusText)

        matraStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        rootContainer.addView(matraStrip)

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        rootContainer.addView(keysContainer)

        renderKeyboard()
        return rootContainer
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        renderKeyboard()
    }

    private fun buildToolbar() {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val theme = ThemeRegistry.getById(prefs.getString("theme", "dark-teal") ?: "dark-teal")

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }

        val items = listOf(
            "থিম" to { cycleTheme() },
            "বাংলা→EN" to {
                voiceMode = "bn2en"
                startVoiceTyping()
            },
            "সেটিংস" to {
                val i = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(i)
            },
            "ভয়েস" to { toggleVoiceTyping() }
        )

        items.forEach { (label, action) ->
            val btn = Button(this).apply {
                text = label
                textSize = 11f
                isAllCaps = false
                setTextColor(if (label == "ভয়েস") theme.enterTextColor else theme.textColor)
                background = roundedBg(if (label == "ভয়েস") theme.accentColor else theme.fnKeyColor, dp(14))
                customTypeface?.let { typeface = it }
                setPadding(dp(8), dp(2), dp(8), dp(2))
                layoutParams = LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
                setOnClickListener { action() }
            }
            bar.addView(btn)
        }
        rootContainer.addView(bar)
    }

    private fun buildVoiceModeBar() {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val theme = ThemeRegistry.getById(prefs.getString("theme", "dark-teal") ?: "dark-teal")

        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(2), dp(4), dp(3))
        }
        val modes = listOf(
            "bn" to "বাংলা ভয়েস",
            "en" to "English Voice",
            "banglish" to "বাংলিশ",
            "bn2en" to "বাংলা → English"
        )
        modes.forEach { (code, label) ->
            val chip = Button(this).apply {
                text = label
                textSize = 10.5f
                isAllCaps = false
                setTextColor(if (voiceMode == code) theme.enterTextColor else theme.textColor)
                background = roundedBg(if (voiceMode == code) theme.accentColor else theme.fnKeyColor, dp(12))
                customTypeface?.let { typeface = it }
                setPadding(dp(10), dp(2), dp(10), dp(2))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)
                ).apply { setMargins(dp(3), 0, dp(3), 0) }
                setOnClickListener {
                    voiceMode = code
                    Toast.makeText(this@BanglaVoiceImeService, "ভয়েস মোড: $label", Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(chip)
        }
        scroll.addView(row)
        rootContainer.addView(scroll)
    }

    private fun renderKeyboard() {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val theme = ThemeRegistry.getById(prefs.getString("theme", "dark-teal") ?: "dark-teal")
        rootContainer.setBackgroundColor(theme.bgColor)
        voiceStatusText.setTextColor(theme.tealTextColor)

        // Matra Strip
        matraStrip.removeAllViews()
        if (activeLang == "bn" && !isSymbols) {
            matraStrip.visibility = View.VISIBLE
            bnMatras.forEach { m ->
                val b = Button(this).apply {
                    text = m
                    textSize = 13f
                    setTextColor(theme.tealTextColor)
                    background = roundedBg(theme.fnKeyColor, dp(5))
                    customTypeface?.let { typeface = it }
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(0, dp(24), 1f).apply {
                        setMargins(dp(1), dp(1), dp(1), dp(3))
                    }
                    setOnClickListener { currentInputConnection?.commitText(m, 1) }
                }
                matraStrip.addView(b)
            }
        } else {
            matraStrip.visibility = View.GONE
        }

        keysContainer.removeAllViews()
        val rows = when {
            isSymbols -> symRows
            activeLang == "en" -> enRows
            activeLang == "hi" -> hiRows
            activeLang == "ar" -> arRows
            else -> bnRows
        }

        val bnTeals = setOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ", "ঋ")

        rows.forEach { row ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.forEach { keyLabel ->
                val btn = Button(this).apply {
                    val display = if (activeLang == "en" && !isSymbols && isShift && keyLabel.length == 1) {
                        keyLabel.uppercase()
                    } else keyLabel
                    text = display
                    textSize = 15f
                    isAllCaps = false
                    customTypeface?.let { typeface = it }
                    setPadding(0, 0, 0, 0)

                    val isFn = keyLabel == "⌫" || keyLabel == "⇧" || keyLabel == "ABC"
                    val bg = if (isFn) theme.fnKeyColor else theme.keyColor
                    val tc = when {
                        keyLabel in bnTeals -> theme.tealTextColor
                        else -> theme.textColor
                    }
                    setTextColor(tc)
                    background = roundedBg(bg, dp(6))

                    val weight = if (isFn) 1.4f else 1f
                    layoutParams = LinearLayout.LayoutParams(0, dp(34), weight).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    }

                    setOnClickListener {
                        when (keyLabel) {
                            "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                            "⇧" -> {
                                isShift = !isShift
                                renderKeyboard()
                            }
                            "ABC" -> {
                                isSymbols = false
                                renderKeyboard()
                            }
                            else -> {
                                currentInputConnection?.commitText(display, 1)
                                if (isShift) {
                                    isShift = false
                                    renderKeyboard()
                                }
                            }
                        }
                    }
                }
                rowLayout.addView(btn)
            }
            keysContainer.addView(rowLayout)
        }

        // Bottom Row (Red-circled Language Switcher at left of Spacebar)
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun addBottomKey(label: String, weight: Float, bg: Int, tc: Int, radius: Int = dp(6), onClick: () -> Unit) {
            val b = Button(this).apply {
                text = label
                textSize = 12.5f
                isAllCaps = false
                setTextColor(tc)
                background = roundedBg(bg, radius)
                customTypeface?.let { typeface = it }
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, dp(35), weight).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }
                setOnClickListener { onClick() }
            }
            bottomRow.addView(b)
        }

        val symLabel = if (isSymbols) (if (activeLang == "bn") "কখগ" else "ABC") else (if (activeLang == "bn") "?১২৩" else "?123")
        addBottomKey(symLabel, 1.3f, theme.fnKeyColor, theme.textColor) {
            isSymbols = !isSymbols
            renderKeyboard()
        }

        val commaChar = if (activeLang == "ar") "،" else ","
        addBottomKey(commaChar, 0.9f, theme.fnKeyColor, theme.textColor) {
            currentInputConnection?.commitText(commaChar, 1)
        }

        // Language Switcher Key (Red-circled spot!)
        val langShort = when (activeLang) {
            "en" -> "EN"
            "hi" -> "हिं"
            "ar" -> "عر"
            else -> "বাং"
        }
        addBottomKey(langShort, 1.15f, theme.fnKeyColor, theme.tealTextColor) {
            cycleLanguage()
        }

        val spaceLabel = when (activeLang) {
            "en" -> "English"
            "hi" -> "हिन्दी"
            "ar" -> "العربية"
            else -> "বাংলা"
        }
        addBottomKey(spaceLabel, 3.4f, theme.keyColor, theme.textColor) {
            currentInputConnection?.commitText(" ", 1)
        }

        val dotChar = if (activeLang == "bn" || activeLang == "hi") "।" else "."
        addBottomKey(dotChar, 0.9f, theme.fnKeyColor, theme.textColor) {
            currentInputConnection?.commitText(dotChar, 1)
        }

        addBottomKey("↵", 1.45f, theme.accentColor, theme.enterTextColor, dp(18)) {
            currentInputConnection?.commitText("\n", 1)
        }

        keysContainer.addView(bottomRow)
    }

    private fun cycleLanguage() {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val enabled = listOf("bn", "en", "hi", "ar").filter {
            prefs.getBoolean("lang_$it", true)
        }
        val list = enabled.ifEmpty { listOf("bn") }
        val idx = list.indexOf(activeLang)
        activeLang = list[(idx + 1) % list.size]
        isSymbols = false
        isShift = false
        renderKeyboard()
    }

    private fun cycleTheme() {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val cur = prefs.getString("theme", "dark-teal") ?: "dark-teal"
        val idx = ThemeRegistry.themes.indexOfFirst { it.id == cur }
        val next = ThemeRegistry.themes[(idx + 1) % ThemeRegistry.themes.size]
        prefs.edit().putString("theme", next.id).apply()
        renderKeyboard()
        Toast.makeText(this, "থিম: ${next.name}", Toast.LENGTH_SHORT).show()
    }

    private fun toggleVoiceTyping() {
        if (isListening) stopVoiceTyping() else startVoiceTyping()
    }

    private fun startVoiceTyping() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "ডিভাইসে ভয়েস ইঞ্জিন পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        isListening = true
        voiceStatusText.visibility = View.VISIBLE
        voiceStatusText.text = "শুনছি... ($voiceMode)"

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    isListening = false
                    voiceStatusText.visibility = View.GONE
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    voiceStatusText.visibility = View.GONE
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
                    handleSpokenText(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!p.isNullOrBlank()) voiceStatusText.text = p
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (voiceMode == "en") "en-US" else "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun stopVoiceTyping() {
        isListening = false
        voiceStatusText.visibility = View.GONE
        speechRecognizer?.stopListening()
    }

    private fun handleSpokenText(spoken: String) {
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val autoPunc = prefs.getBoolean("auto_punc", true)

        when (voiceMode) {
            "bn" -> {
                val out = AutoPunctuator.apply(spoken, "bn", autoPunc)
                currentInputConnection?.commitText(out + " ", 1)
            }
            "en" -> {
                val out = AutoPunctuator.apply(spoken, "en", autoPunc)
                currentInputConnection?.commitText(out + " ", 1)
            }
            "banglish" -> {
                val puncBn = AutoPunctuator.apply(spoken, "bn", autoPunc)
                val out = BanglishTransliterator.convert(puncBn)
                currentInputConnection?.commitText(out + " ", 1)
            }
            "bn2en" -> {
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.BENGALI)
                    .setTargetLanguage(TranslateLanguage.ENGLISH)
                    .build()
                val translator = Translation.getClient(options)
                val conditions = DownloadConditions.Builder().build()
                translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener {
                        translator.translate(spoken)
                            .addOnSuccessListener { translated ->
                                val out = AutoPunctuator.apply(translated, "en", autoPunc)
                                currentInputConnection?.commitText(out + " ", 1)
                            }
                            .addOnFailureListener {
                                currentInputConnection?.commitText(spoken + " ", 1)
                            }
                    }
                    .addOnFailureListener {
                        currentInputConnection?.commitText(spoken + " ", 1)
                    }
            }
        }
    }

    private fun roundedBg(color: Int, radiusPx: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx.toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}
