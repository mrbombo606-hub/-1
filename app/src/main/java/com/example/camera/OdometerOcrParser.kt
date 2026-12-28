package com.example.camera

import kotlin.math.abs

object OdometerOcrParser {

    /**
     * Extracts ranked candidate odometer readings from raw OCR text.
     * Supports standard Western digits, Arabic-Indic digits, and odometer spacing/commas.
     */
    fun extractCandidates(rawText: String, currentOdometerKm: Int): List<Int> {
        if (rawText.isBlank()) return emptyList()

        val normalized = normalizeDigits(rawText)
        val candidates = linkedSetOf<Int>()

        // Match sequences like "42,350", "042 350", "123456", ignoring decimals like "12.4"
        val pattern = Regex("""(?<![.\d])(\d{1,3}(?:[\s,]\d{3})+|\d{3,7})(?![.\d])""")
        pattern.findAll(normalized).forEach { match ->
            val digitsOnly = match.value.filter { it.isDigit() }
            val value = digitsOnly.toIntOrNull() ?: return@forEach
            if (value in 100..999_999) {
                candidates.add(value)
            }
        }

        // Also check each line stripped of common dashboard labels ("ODO", "KM", "كم")
        normalized.lineSequence().forEach { line ->
            val upper = line.uppercase()
            val isLikelyTripOrSpeed = upper.contains("TRIP") ||
                upper.contains("KM/H") ||
                upper.contains("RPM") ||
                upper.contains("AVG") ||
                upper.contains("RANGE")
            if (!isLikelyTripOrSpeed) {
                val cleaned = upper
                    .replace("ODO", "")
                    .replace("KM", "")
                    .replace("كم", "")
                    .replace(",", "")
                    .replace(" ", "")
                    .trim()
                if (cleaned.length in 3..7 && cleaned.all { it.isDigit() }) {
                    val value = cleaned.toIntOrNull()
                    if (value != null && value in 100..999_999) {
                        candidates.add(value)
                    }
                }
            }
        }

        return candidates.sortedByDescending { scoreCandidate(it, currentOdometerKm) }.take(4)
    }

    private fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                'O', 'o' -> sb.append('0') // Common OCR confusion on digital odometers
                '٬', '،' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun scoreCandidate(value: Int, currentOdometerKm: Int): Double {
        var score = 0.0
        // Favor 5–6 digit numbers typical of car odometers
        score += when (value) {
            in 10_000..400_000 -> 35.0
            in 1_000..9_999 -> 20.0
            in 400_001..999_999 -> 15.0
            else -> 0.0
        }

        if (currentOdometerKm > 0) {
            val diff = value - currentOdometerKm
            when {
                diff in 0..5_000 -> score += 80.0 - (diff / 500.0)
                diff in 5_001..25_000 -> score += 45.0
                diff in -500..-1 -> score += 25.0
                abs(diff) > 250_000 -> score -= 25.0
            }
        }

        // Slightly penalize round years like 2020..2030 if odometer is far from it
        if (value in 1990..2035 && currentOdometerKm > 5_000) {
            score -= 40.0
        }

        return score
    }
}
