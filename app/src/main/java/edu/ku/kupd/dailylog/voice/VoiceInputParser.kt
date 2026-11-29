package edu.ku.kupd.dailylog.voice

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VoiceFieldId {
    // Shift & Vehicle fields
    DATE,
    VEHICLE_NUMBER,
    DISTRICT,
    SHIFT,
    OFFICER_NAME,
    ESN,
    BEGINNING_MILEAGE,
    ENDING_MILEAGE,

    // Vehicle Inspection
    DESCRIBE_NEW_DAMAGE,

    // Call Entry fields
    CALL_TIME_IN,
    CALL_TIME_OUT,
    CALL_CALLED_OUT_AS,
    CALL_LOCATION,
    CALL_PERSON,
    CALL_DESCRIPTION,
    CALL_DISPOSITION,
    CALL_HOW_HANDLED;

    companion object {
        val SHIFT_FIELDS = listOf(
            DATE,
            VEHICLE_NUMBER,
            DISTRICT,
            SHIFT,
            OFFICER_NAME,
            ESN,
            BEGINNING_MILEAGE,
            ENDING_MILEAGE
        )

        val CALL_FIELDS = listOf(
            CALL_TIME_IN,
            CALL_TIME_OUT,
            CALL_CALLED_OUT_AS,
            CALL_LOCATION,
            CALL_PERSON,
            CALL_DESCRIPTION,
            CALL_DISPOSITION
        )
    }
}

sealed interface VoiceCommand {
    data object Skip : VoiceCommand
    data object Stop : VoiceCommand
    data class Text(val value: String) : VoiceCommand
}

object VoiceInputParser {

    fun parseCommand(spoken: String): VoiceCommand {
        val norm = spoken.trim().lowercase(Locale.US)
        return when (norm) {
            "skip", "skip field", "next", "next field" -> VoiceCommand.Skip
            "stop", "stop voice", "cancel", "cancel voice", "done" -> VoiceCommand.Stop
            else -> VoiceCommand.Text(spoken.trim())
        }
    }

    fun <T> findNextBlankField(
        current: T?,
        orderedFields: List<T>,
        isBlank: (T) -> Boolean
    ): T? {
        val idx = if (current == null) -1 else orderedFields.indexOf(current)
        val start = if (idx >= 0) idx + 1 else 0
        for (i in start until orderedFields.size) {
            val candidate = orderedFields[i]
            if (isBlank(candidate)) return candidate
        }
        return null
    }

    fun parseMilitaryTime(
        spoken: String,
        nowProvider: () -> String = { SimpleDateFormat("HHmm", Locale.US).format(Date()) }
    ): String {
        val raw = spoken.trim()
        if (raw.isEmpty()) return ""
        val lower = raw.lowercase(Locale.US)
        if (lower in setOf("now", "current", "current time", "right now")) {
            return nowProvider()
        }

        val isPm = lower.contains("p.m") || Regex("""\bpm\b""").containsMatchIn(lower)
        val isAm = lower.contains("a.m") || Regex("""\bam\b""").containsMatchIn(lower)

        val colonMatch = Regex("""(\d{1,2})\s*[:.]\s*(\d{2})""").find(lower)
        if (colonMatch != null) {
            var hour = colonMatch.groupValues[1].toIntOrNull() ?: 0
            val min = colonMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            if (isPm && hour in 1..11) hour += 12
            if (isAm && hour == 12) hour = 0
            hour = hour.coerceIn(0, 23)
            return "%02d%02d".format(Locale.US, hour, min)
        }

        // Convert spoken number words into tokens
        val converted = wordsToDigitsText(lower)
        val digitsOnly = converted.filter { it.isDigit() }
        if (digitsOnly.length == 4) {
            var h = digitsOnly.substring(0, 2).toInt()
            val m = digitsOnly.substring(2, 4).toInt().coerceIn(0, 59)
            if (isPm && h in 1..11) h += 12
            if (isAm && h == 12) h = 0
            return "%02d%02d".format(Locale.US, h.coerceIn(0, 23), m)
        }
        if (digitsOnly.length == 3) {
            var h = digitsOnly.substring(0, 1).toInt()
            val m = digitsOnly.substring(1, 3).toInt().coerceIn(0, 59)
            if (isPm && h in 1..11) h += 12
            return "%02d%02d".format(Locale.US, h.coerceIn(0, 23), m)
        }
        if (digitsOnly.length in 1..2) {
            var h = digitsOnly.toInt().coerceIn(0, 23)
            if (isPm && h in 1..11) h += 12
            if (isAm && h == 12) h = 0
            return "%02d00".format(Locale.US, h)
        }
        return raw.take(4)
    }

    fun parseMileageOrNumber(spoken: String): String {
        val converted = wordsToDigitsText(spoken.lowercase(Locale.US))
        val digits = converted.filter { it.isDigit() }
        return digits.ifEmpty { spoken.trim() }
    }

    fun parseCallTypeAndNature(spoken: String): Pair<String?, String> {
        val trimmed = spoken.trim()
        if (trimmed.isEmpty()) return null to ""

        val patterns: List<Pair<Regex, String>> = listOf(
            Regex("""^(call for service|cfs)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "CFS",
            Regex("""^(traffic stop|t\.?s\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "TS",
            Regex("""^(pedestrian check|ped check|p\.?c\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "PC",
            Regex("""^(area check|building check|a\.?c\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "AC",
            Regex("""^(administrative activity|admin activity|admin|a\.?a\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "AA",
            Regex("""^(investigation|invest|inv)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "INV",
            Regex("""^(special assignment|s\.?a\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "SA",
            Regex("""^(training|trng)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "TRNG"
        )

        for ((regex, code) in patterns) {
            val match = regex.find(trimmed)
            if (match != null) {
                val remainder = trimmed.removeRange(match.range).trim()
                val formatted = remainder.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                }
                return code to formatted
            }
        }

        val formatted = trimmed.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        return null to formatted
    }

    fun parseDispositionAndHandling(spoken: String): Pair<String?, String> {
        val trimmed = spoken.trim()
        if (trimmed.isEmpty()) return null to ""

        val patterns: List<Pair<Regex, String>> = listOf(
            Regex("""^(handled by officer|h\.?b\.?o\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "HBO",
            Regex("""^(report taken|taken report|report|r\.?p\.?t\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "RPT",
            Regex("""^(verbal warning|written warning|warning|w\.?r\.?n\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "WRN",
            Regex("""^(citation|ticket|cited|c\.?i\.?t\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "CIT",
            Regex("""^(criminal trespass warning|trespass warning|trespass|c\.?t\.?w\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "CTW",
            Regex("""^(gone on arrival|g\.?o\.?a\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "GOA",
            Regex("""^(canceled|cancelled|cancel|c\.?n\.?c\.?l\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "CNCL",
            Regex("""^(field interview form|field interview|f\.?i\.?f\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "FIF",
            Regex("""^(standby|stand by|s\.?d\.?b\.?y\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "SDBY",
            Regex("""^(turned over to another agency|turned over|t\.?o\.?t\.?a\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "TOTA",
            Regex("""^(answered query|assisted|a\.?q\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "AQ",
            Regex("""^(handled by ems|ems|h\.?e\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "HE",
            Regex("""^(intervention|i\.?n\.?t\.?v\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "INTV",
            Regex("""^(security check|s\.?c\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "SC",
            Regex("""^(special enforcement|s\.?e\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "SE",
            Regex("""^(unfounded|error|u\.?e\.?)\b[:,.\-\s]*""", RegexOption.IGNORE_CASE) to "UE"
        )

        for ((regex, code) in patterns) {
            val match = regex.find(trimmed)
            if (match != null) {
                val remainder = trimmed.removeRange(match.range).trim()
                val formatted = remainder.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                }
                return code to formatted
            }
        }

        val formatted = trimmed.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        return null to formatted
    }

    private fun wordsToDigitsText(input: String): String {
        val wordMap = mapOf(
            "zero" to "0", "oh" to "0", "o" to "0",
            "one" to "1", "two" to "2", "three" to "3",
            "four" to "4", "five" to "5", "six" to "6",
            "seven" to "7", "eight" to "8", "nine" to "9",
            "ten" to "10", "eleven" to "11", "twelve" to "12",
            "thirteen" to "13", "fourteen" to "14", "fifteen" to "15",
            "sixteen" to "16", "seventeen" to "17", "eighteen" to "18",
            "nineteen" to "19", "twenty" to "20", "thirty" to "30",
            "forty" to "40", "fifty" to "50", "hundred" to "00"
        )
        val tokens = input.split(Regex("""[\s\-]+"""))
        val out = StringBuilder()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if (t == "twenty" && i + 1 < tokens.size) {
                val nextDigit = wordMap[tokens[i + 1]]?.toIntOrNull()
                if (nextDigit != null && nextDigit in 1..9) {
                    out.append(20 + nextDigit)
                    i += 2
                    continue
                }
            }
            if (t == "thirty" && i + 1 < tokens.size) {
                val nextDigit = wordMap[tokens[i + 1]]?.toIntOrNull()
                if (nextDigit != null && nextDigit in 1..9) {
                    out.append(30 + nextDigit)
                    i += 2
                    continue
                }
            }
            if (t == "forty" && i + 1 < tokens.size) {
                val nextDigit = wordMap[tokens[i + 1]]?.toIntOrNull()
                if (nextDigit != null && nextDigit in 1..9) {
                    out.append(40 + nextDigit)
                    i += 2
                    continue
                }
            }
            if (t == "fifty" && i + 1 < tokens.size) {
                val nextDigit = wordMap[tokens[i + 1]]?.toIntOrNull()
                if (nextDigit != null && nextDigit in 1..9) {
                    out.append(50 + nextDigit)
                    i += 2
                    continue
                }
            }
            out.append(wordMap[t] ?: t)
            i++
        }
        return out.toString()
    }
}
