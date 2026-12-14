package com.guillehack.callblocker.domain.util

import javax.inject.Inject
import javax.inject.Singleton

data class NormalizedPhoneResult(
    val rawInput: String,
    val normalizedDigits: String,
    val regexPattern: String
)

@Singleton
class PhoneNumberNormalizer @Inject constructor() {

    fun normalize(rawInput: String): NormalizedPhoneResult? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = extractDigits(trimmed)
        if (digitsOnly.length < 6) return null

        val without00 = if (!hasPlus && digitsOnly.startsWith("00") && digitsOnly.length > 8) {
            digitsOnly.drop(2)
        } else {
            digitsOnly
        }

        // Non-Argentine explicit international number (e.g. +1..., +34..., 0034...)
        val isExplicitForeign = (hasPlus || (!hasPlus && digitsOnly.startsWith("00"))) &&
            !without00.startsWith("54")

        if (isExplicitForeign) {
            val pattern = "^(?:00)?${Regex.escape(without00)}$"
            return NormalizedPhoneResult(
                rawInput = trimmed,
                normalizedDigits = without00,
                regexPattern = pattern
            )
        }

        // Argentine or local number normalization
        val arNational = extractArgentineNational(without00)
        if (arNational != null) {
            val pattern = buildArgentineRegex(arNational)
            return NormalizedPhoneResult(
                rawInput = trimmed,
                normalizedDigits = "54$arNational",
                regexPattern = pattern
            )
        }

        // Local 8-digit number or "15 + 8 digits" without area code
        val local8 = extractLocal8Digits(without00)
        if (local8 != null) {
            val pattern = "^(?:(?:00)?549?|0)?(?:\\d{2,4})?(?:15)?${Regex.escape(local8)}$"
            return NormalizedPhoneResult(
                rawInput = trimmed,
                normalizedDigits = local8,
                regexPattern = pattern
            )
        }

        // Fallback for other numbers (e.g. short codes or other formats >= 6 digits)
        val pattern = "^(?:00)?${Regex.escape(without00)}$"
        return NormalizedPhoneResult(
            rawInput = trimmed,
            normalizedDigits = without00,
            regexPattern = pattern
        )
    }

    fun matches(incomingRaw: String, regexPattern: String): Boolean {
        val incomingDigits = extractDigits(incomingRaw)
        if (incomingDigits.isEmpty()) return false
        return runCatching {
            Regex(regexPattern).matches(incomingDigits)
        }.getOrDefault(false)
    }

    fun extractDigits(input: String): String =
        input.filter { it.isDigit() }

    private fun extractArgentineNational(digits: String): String? {
        var working = digits

        if (working.startsWith("54")) {
            working = working.drop(2)
            if (working.startsWith("9") && working.length >= 11) {
                working = working.drop(1)
            }
        }

        if (working.startsWith("0") && working.length > 10) {
            working = working.drop(1)
        }

        // Case 1: 10 digits national number (area code + subscriber, no 15)
        // Note: if it starts with "15" and is 10 digits, it's "15 + 8-digit subscriber" without area code,
        // NOT area code 15 (area code 15 does not exist in Argentina).
        if (working.length == 10 && !working.startsWith("15")) {
            return working
        }

        // Case 2: 12 digits with domestic mobile prefix "15" after 2-, 3-, or 4-digit area code
        if (working.length == 12) {
            if (working.startsWith("11") && working.substring(2, 4) == "15") {
                return working.substring(0, 2) + working.substring(4)
            }
            if (working.substring(3, 5) == "15") {
                return working.substring(0, 3) + working.substring(5)
            }
            if (working.substring(4, 6) == "15") {
                return working.substring(0, 4) + working.substring(6)
            }
        }

        return null
    }

    private fun extractLocal8Digits(digits: String): String? {
        if (digits.length == 10 && digits.startsWith("15")) {
            return digits.drop(2)
        }
        if (digits.length == 8) {
            return digits
        }
        return null
    }

    private fun buildArgentineRegex(national10: String): String {
        val prefix = "^(?:(?:00)?549?|0)?"
        return if (national10.startsWith("11")) {
            val area = national10.substring(0, 2)
            val subscriber = national10.substring(2)
            "$prefix${Regex.escape(area)}(?:15)?${Regex.escape(subscriber)}$"
        } else {
            val area3 = national10.substring(0, 3)
            val sub7 = national10.substring(3)
            val area4 = national10.substring(0, 4)
            val sub6 = national10.substring(4)
            "$prefix(?:${Regex.escape(area3)}(?:15)?${Regex.escape(sub7)}|${Regex.escape(area4)}(?:15)?${Regex.escape(sub6)})$"
        }
    }
}
