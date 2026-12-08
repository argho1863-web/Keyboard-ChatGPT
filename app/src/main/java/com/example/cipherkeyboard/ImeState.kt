package com.example.cipherkeyboard

import android.content.Context

object ImeState {
    private const val PREFS = "cipher_ime_state"
    private const val KEY_VISIBLE = "ime_visible"
    fun setVisible(context: Context, visible: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_VISIBLE, visible).apply()
    }
    fun isVisible(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_VISIBLE, false)
}
