package com.example.cipherkeyboard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.database.ContentObserver
import android.graphics.PixelFormat
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView

class CipherScreenTranslatorService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private val overlays = mutableMapOf<String, TextView>()
    private val handler = Handler(Looper.getMainLooper())

    private var scanRunnable: Runnable? = null
    private var selectedImeIsOurs = false
    private var observerRegistered = false

    private val imeObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            refreshImeState()

            if (!selectedImeIsOurs) {
                clearOverlays()
            } else {
                scheduleScan(0)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(
                Settings.Secure.DEFAULT_INPUT_METHOD
            ),
            false,
            imeObserver
        )

        observerRegistered = true
        refreshImeState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!selectedImeIsOurs) {
            clearOverlays()
            return
        }

        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                scheduleScan(150)
            }
        }
    }

    override fun onInterrupt() {
        clearOverlays()
    }

    override fun onDestroy() {
        scanRunnable?.let(handler::removeCallbacks)

        if (observerRegistered) {
            contentResolver.unregisterContentObserver(imeObserver)
            observerRegistered = false
        }

        clearOverlays()
        super.onDestroy()
    }

    private fun refreshImeState() {
        val current = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()

        selectedImeIsOurs = current.startsWith("$packageName/")

        if (!selectedImeIsOurs) {
            clearOverlays()
        }
    }

    private fun scheduleScan(delay: Long) {
        scanRunnable?.let(handler::removeCallbacks)

        scanRunnable = Runnable {
            scanVisibleNodes()
        }

        handler.postDelayed(scanRunnable!!, delay)
    }

    private fun scanVisibleNodes() {
        if (!selectedImeIsOurs || !Settings.canDrawOverlays(this)) {
            clearOverlays()
            return
        }

        val root = rootInActiveWindow ?: run {
            clearOverlays()
            return
        }

        val found = mutableMapOf<String, Pair<Rect, String>>()

        walk(root, found)

        val keep = found.keys

        overlays.keys
            .filter { it !in keep }
            .toList()
            .forEach(::removeOverlay)

        found.forEach { (key, pair) ->
            showOrMove(key, pair.first, pair.second)
        }
    }

    private fun walk(
        node: AccessibilityNodeInfo?,
        found: MutableMap<String, Pair<Rect, String>>
    ) {
        if (node == null) return

        val text = node.text?.toString()?.trim().orEmpty()

        if (CipherCodec.isCipherCandidate(text)) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)

            if (bounds.width() > 0 && bounds.height() > 0) {
                val decoded = CipherCodec.decode(text)

                if (decoded.isNotBlank()) {
                    found[text + bounds.flattenToString()] =
                        bounds to decoded
                }
            }
        }

        for (i in 0 until node.childCount) {
            walk(node.getChild(i), found)
        }
    }

    private fun showOrMove(
        key: String,
        bounds: Rect,
        decoded: String
    ) {
        val view = overlays[key] ?: TextView(this).apply {
            setTextColor(0xFF102A43.toInt())
            textSize = 13f
            setPadding(18, 10, 18, 10)
            setBackgroundColor(0xFFF0F7FF.toInt())
            elevation = 8f

            setOnClickListener {
                val value = tag?.toString().orEmpty()

                val clipboard =
                    getSystemService(Context.CLIPBOARD_SERVICE)
                            as android.content.ClipboardManager

                clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText(
                        "Decoded cipher",
                        value
                    )
                )
            }

            overlays[key] = this
            wm.addView(this, overlayParams(bounds))
        }

        view.text = decoded
        view.tag = decoded

        val params = view.layoutParams as WindowManager.LayoutParams

        params.x = bounds.left.coerceAtLeast(0)
        params.y = (bounds.bottom + 4).coerceAtLeast(0)

        try {
            wm.updateViewLayout(view, params)
        } catch (_: Exception) {
            // The overlay may already have been removed.
        }
    }

    private fun overlayParams(
        bounds: Rect
    ) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        },

        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,

        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = bounds.left.coerceAtLeast(0)
        y = (bounds.bottom + 4).coerceAtLeast(0)
    }

    private fun removeOverlay(key: String) {
        overlays.remove(key)?.let { view ->
            try {
                wm.removeView(view)
            } catch (_: Exception) {
                // Ignore already-removed views.
            }
        }
    }

    private fun clearOverlays() {
        overlays.keys.toList().forEach(::removeOverlay)
    }
}
