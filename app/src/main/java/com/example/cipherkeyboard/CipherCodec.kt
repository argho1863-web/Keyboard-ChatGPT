
package com.example.cipherkeyboard

object CipherCodec {

    private val encodeMap = mapOf(
        'A' to "--..-", 'B' to "-..-", 'C' to "-.-..", 'D' to "-...",
        'E' to "....", 'F' to "..--.", 'G' to "--.-", 'H' to "...",
        'I' to "..", 'J' to "..--", 'K' to "-.-.", 'L' to "..-.",
        'M' to "--..", 'N' to "-..-.", 'O' to "----", 'P' to ".--..",
        'Q' to "--.-.", 'R' to ".-.", 'S' to ".-..", 'T' to "-...",
        'U' to "...-", 'V' to "...--", 'W' to ".--.", 'X' to "-..-..",
        'Y' to "-.--", 'Z' to "--..."
    )

    private val numberMap = mapOf(
        '0' to "-----", '1' to "--..--", '2' to "--...-",
        '3' to "--..-.", '4' to "--....", '5' to ".....",
        '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
    )

    private val decodeMap = buildMap {
        encodeMap.forEach { (k, v) -> put(v, k) }
        numberMap.forEach { (k, v) -> put(v, k) }
    }

    fun encode(input: String): String {
        if (input.isBlank()) return ""

        val words = input.trim().split(Regex("\\s+"))

        return words.joinToString(" / ") { word ->
            word.map { ch ->
                val c = ch.uppercaseChar()
                encodeMap[c] ?: numberMap[c] ?: ch.toString()
            }.joinToString(" ")
        }
    }

    fun decode(input: String): String {
        if (input.isBlank()) return ""

        return input.split(Regex("\\s*/\\s*")).joinToString(" ") { token ->
            val parts = token.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }

            val numericToken = parts.isNotEmpty() && parts.all { p ->
                p in numberMap.values || p == "--..." || p == "-..."
            }

            parts.joinToString("") { code ->
                when {
                    code == "-..." -> "T"
                    code == "--..." -> if (numericToken) "7" else "Z"
                    else -> decodeMap[code]?.toString() ?: code
                }
            }
        }
    }

    fun isCipherCandidate(value: String): Boolean {
        val s = value.trim()

        return s.length >= 2 &&
            s.matches(Regex("^[.\\-\\s/]+$")) &&
            (s.contains('.') || s.contains('-'))
    }
}
