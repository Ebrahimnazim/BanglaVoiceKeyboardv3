package com.nazim.banglavoicekeyboard.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.nazim.banglavoicekeyboard.engine.ThemeRegistry

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)
        val tf = try {
            Typeface.createFromAsset(assets, "fonts/fn_badhon_anmona.ttf")
        } catch (_: Exception) { null }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#111619"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        fun addTitle(txt: String) {
            root.addView(TextView(this).apply {
                text = txt
                textSize = 18f
                setTextColor(Color.parseColor("#84DCD0"))
                tf?.let { typeface = it }
                setPadding(0, 24, 0, 12)
            })
        }

        fun addActionButton(txt: String, onClick: () -> Unit) {
            root.addView(Button(this).apply {
                text = txt
                isAllCaps = false
                setBackgroundColor(Color.parseColor("#2B343A"))
                setTextColor(Color.WHITE)
                tf?.let { typeface = it }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 8, 0, 8) }
                setOnClickListener { onClick() }
            })
        }

        addTitle("Bangla Voice Keyboard সেটআপ")

        addActionButton("১. কীবোর্ড চালু করুন (Enable Keyboard)") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        addActionButton("২. ডিফল্ট কীবোর্ড হিসেবে নির্বাচন করুন") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        addActionButton("৩. মাইক্রোফোন অনুমতি দিন (Voice Typing)") {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            } else {
                Toast.makeText(this, "মাইক্রোফোন অনুমতি দেওয়া আছে", Toast.LENGTH_SHORT).show()
            }
        }

        addTitle("ভাষাসমূহ (Languages)")
        listOf("bn" to "বাংলা", "en" to "English", "hi" to "हिन्दी", "ar" to "العربية").forEach { (code, name) ->
            val sw = Switch(this).apply {
                text = name
                isChecked = prefs.getBoolean("lang_$code", true)
                setTextColor(Color.WHITE)
                tf?.let { typeface = it }
                setPadding(0, 16, 0, 16)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean("lang_$code", checked).apply()
                }
            }
            root.addView(sw)
        }

        addTitle("ভয়েস টাইপিং")
        root.addView(Switch(this).apply {
            text = "অটো দাঁড়ি ও কমা (Auto Punctuation)"
            isChecked = prefs.getBoolean("auto_punc", true)
            setTextColor(Color.WHITE)
            tf?.let { typeface = it }
            setPadding(0, 16, 0, 16)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("auto_punc", checked).apply()
            }
        })

        addTitle("থিমস (Themes)")
        ThemeRegistry.themes.forEach { th ->
            addActionButton(th.name) {
                prefs.edit().putString("theme", th.id).apply()
                Toast.makeText(this, "থিম নির্বাচন হয়েছে: ${th.name}", Toast.LENGTH_SHORT).show()
            }
        }

        scroll.addView(root)
        setContentView(scroll)
    }
}
