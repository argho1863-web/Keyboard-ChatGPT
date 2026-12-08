package com.example.cipherkeyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class CustomCipherIME : InputMethodService() {
    private var root: View? = null
    private var input: EditText? = null
    private var preview: TextView? = null
    private var modePreview: TextView? = null
    private var keysArea: LinearLayout? = null
    private var direct = false
    private var rawBuffer = StringBuilder()

    override fun onCreateInputView(): View {
        root = layoutInflater.inflate(R.layout.keyboard_view, null)
        input = root!!.findViewById(R.id.translatorInput)
        preview = root!!.findViewById(R.id.preview)
        modePreview = root!!.findViewById(R.id.modePreview)
        keysArea = root!!.findViewById(R.id.keysArea)
        val directSwitch = root!!.findViewById<Switch>(R.id.directMode)
        directSwitch.setOnCheckedChangeListener { _, checked ->
            direct = checked
            renderKeys()
        }
        input!!.addTextChangedListener(SimpleTextWatcher {
            preview?.text = CipherCodec.encode(input?.text?.toString().orEmpty())
        })
        root!!.findViewById<Button>(R.id.translateInsert).setOnClickListener {
            val text = input?.text?.toString().orEmpty()
            currentInputConnection?.commitText(CipherCodec.encode(text), 1)
            input?.text?.clear()
        }
        root!!.findViewById<Button>(R.id.modeToggle).setOnClickListener {
            direct = !direct
            directSwitch.isChecked = direct
            renderKeys()
        }
        root!!.findViewById<Button>(R.id.spaceKey).setOnClickListener {
            if (direct) insertRaw(" ") else commit(" ")
        }
        root!!.findViewById<Button>(R.id.enterKey).setOnClickListener {
            currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER))
        }
        root!!.findViewById<Button>(R.id.backKey).setOnClickListener {
            if (direct) {
                if (rawBuffer.isNotEmpty()) rawBuffer.deleteCharAt(rawBuffer.length - 1)
                refreshRaw()
            } else currentInputConnection?.deleteSurroundingText(1, 0)
        }
        renderKeys()
        return root!!
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        ImeState.setVisible(this, true)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        ImeState.setVisible(this, false)
        super.onFinishInputView(finishingInput)
    }

    private fun renderKeys() {
        val area = keysArea ?: return
        area.removeAllViews()
        val rows = if (direct) listOf(
            listOf(".", "-", "Letter Space", "Word /"),
            listOf("⌫", "Insert")
        ) else listOf(
            listOf("q","w","e","r","t","y","u","i","o","p"),
            listOf("a","s","d","f","g","h","j","k","l"),
            listOf("⇧","z","x","c","v","b","n","m","⌫")
        )
        rows.forEach { row ->
            val line = LinearLayout(this)
            line.orientation = LinearLayout.HORIZONTAL
            row.forEach { label ->
                val button = Button(this)
                button.text = label
                button.isAllCaps = false
                button.textSize = if (direct) 13f else 14f
                line.addView(button, LinearLayout.LayoutParams(0, 48, 1f))
                button.setOnClickListener { onKey(label) }
            }
            area.addView(line)
        }
    }

    private fun onKey(key: String) {
        if (direct) {
            when (key) {
                "." , "-" -> insertRaw(key)
                "Letter Space" -> insertRaw(" ")
                "Word /" -> insertRaw(" / ")
                "⌫" -> {
                    if (rawBuffer.isNotEmpty()) rawBuffer.deleteCharAt(rawBuffer.length - 1)
                    refreshRaw()
                }
                "Insert" -> {
                    currentInputConnection?.commitText(rawBuffer.toString(), 1)
                    rawBuffer.clear()
                    refreshRaw()
                }
            }
        } else {
            when (key) {
                "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                "⇧" -> Unit
                else -> commit(key)
            }
        }
    }

    private fun insertRaw(s: String) {
        rawBuffer.append(s)
        refreshRaw()
    }

    private fun refreshRaw() {
        modePreview?.text = rawBuffer.toString()
    }

    private fun commit(s: String) {
        currentInputConnection?.commitText(s, 1)
        modePreview?.text = CipherCodec.encode(s)
    }
}
