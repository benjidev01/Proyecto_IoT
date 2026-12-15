package com.example.iot

import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

object ValidationUtils {

    // RFC-compliant email pattern that works cleanly in Android and JVM Unit Tests
    private val EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,64}$"
    )

    // Minimum 8 chars, at least 1 uppercase, 1 lowercase, 1 digit, 1 special character
    private val PASSWORD_PATTERN = Pattern.compile(
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#._\\-~+=`^()<>{}\\[\\]|:;\"',/\\\\])[A-Za-z\\d@$!%*?&#._\\-~+=`^()<>{}\\[\\]|:;\"',/\\\\]{8,}$"
    )

    // Letters (including accented Latin characters like á, é, í, ó, ú, ñ, ü) and spaces
    private val NAME_PATTERN = Pattern.compile("^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+$")

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && EMAIL_PATTERN.matcher(trimmed).matches()
    }

    fun isRobustPassword(password: String): Boolean {
        return PASSWORD_PATTERN.matcher(password).matches()
    }

    fun isValidName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotEmpty() && NAME_PATTERN.matcher(trimmed).matches()
    }

    /**
     * Strips accents/diacritics and converts to lowercase for accent-insensitive search
     */
    fun normalize(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return normalized.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "").lowercase(Locale.ROOT).trim()
    }
}
