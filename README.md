# Cipher Keyboard (Android / Kotlin)

A starter Android Studio project containing:
- A custom Input Method Editor with translator bar, QWERTY keys and raw dot/dash mode.
- A bidirectional cipher codec.
- An opt-in AccessibilityService that finds visible dot/dash-only text and positions copyable translation overlays.
- Setup screen for keyboard, overlay and accessibility permissions.

## Build
1. Open this folder in Android Studio (Giraffe or newer).
2. Use JDK 17 and allow Gradle sync.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install the debug APK on an Android 7.0+ device.

## Enable
1. Open Cipher Keyboard and tap Enable Keyboard.
2. Enable Cipher Keyboard in system settings.
3. Tap Select Keyboard and choose it.
4. Grant Display over other apps.
5. Enable Cipher Screen Translator under Accessibility.

## Important behavior and limitations
- The overlay service checks the selected IME setting and hides overlays when another IME is selected.
- The IME also publishes whether its input view is currently visible. Android does not provide a direct cross-service callback for another service's `onStartInputView` / `onFinishInputView`; selected-IME state is the authoritative gate in the accessibility service.
- Accessibility node text is not guaranteed to expose every chat bubble. Some apps render messages in custom canvases or protect content from accessibility inspection.
- This implementation deliberately filters nodes to dot/dash/space/slash strings. Accessibility permission is powerful; enable it only if you understand and trust the app.
- Overlay permission and Accessibility permission must be granted by the user in Android settings.
- The requested alphabet contains two collisions: D/T and Z/7. Decoding defaults to T and Z in ordinary text, and prefers 7 when every code in a token is numeric-compatible. Perfect reversible decoding is impossible without extra disambiguation.
- The supplied alphabet includes a few unusual/nonstandard code patterns and is implemented exactly as requested.

## Notes
This is a functional project foundation, not a guarantee that every third-party messaging app exposes message bubbles to AccessibilityService. Test on target devices and apps.
