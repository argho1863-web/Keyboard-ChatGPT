package com.example.cipherkeyboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
        }
        fun heading(text: String) = TextView(this).apply {
            this.text = text
            textSize = 19f
            setPadding(0, 14, 0, 6)
        }
        fun button(text: String, action: () -> Unit) =
            Button(this).apply { this.text = text; setOnClickListener { action() } }

        layout.addView(heading("Cipher Keyboard setup"))
        layout.addView(TextView(this).apply {
            text = "1. Enable the keyboard, then select Cipher Keyboard as your input method."
            textSize = 14f
        })
        layout.addView(button("Enable Keyboard") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        layout.addView(button("Select Keyboard") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()
        })
        layout.addView(heading("2. Display over other apps"))
        layout.addView(button("Allow Overlay Permission") {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })
        layout.addView(heading("3. Accessibility translator"))
        layout.addView(TextView(this).apply {
            text = "Disclosure: When Cipher Keyboard is selected, the accessibility service examines visible text nodes for strings made only of dots, dashes, spaces and slashes, then places decoded labels beside matches. It does not transmit screen content."
            textSize = 13f
        })
        layout.addView(button("Enable Screen Translator") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        status = TextView(this).apply { textSize = 13f; setPadding(0, 12, 0, 12) }
        layout.addView(status)
        layout.addView(heading("Live Playground"))
        val source = EditText(this).apply { hint = "Type text or cipher here" }
        val output = TextView(this).apply { textSize = 16f; setPadding(0, 10, 0, 10) }
        layout.addView(source)
        layout.addView(button("Encode") { output.text = CipherCodec.encode(source.text.toString()) })
        layout.addView(button("Decode") { output.text = CipherCodec.decode(source.text.toString()) })
        layout.addView(output)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS).orEmpty()
        val selected = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val accessEnabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val keyboardOn = enabled.contains(packageName)
        val selectedOn = selected.startsWith(packageName + "/")
        val overlayOn = Settings.canDrawOverlays(this)
        val serviceOn = accessEnabled.contains(packageName)
        status.text = "Status\nKeyboard enabled: $keyboardOn\nKeyboard selected: $selectedOn\nOverlay permission: $overlayOn\nAccessibility enabled: $serviceOn"
    }
}
