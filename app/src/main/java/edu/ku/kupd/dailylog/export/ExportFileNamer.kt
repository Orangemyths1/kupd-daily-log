package edu.ku.kupd.dailylog.export

import edu.ku.kupd.dailylog.model.DailyLogDocument

/**
 * Builds the shared base file name for the exported Word and PDF files:
 * `MM-DD-YYYY-ESN-ShiftLetter`, e.g. `12-03-2026-366-C`.
 *
 * - Date: the log's date with slashes turned into dashes; month and day are zero-padded
 *   when the date was typed as M/D/YYYY.
 * - ESN: letters and digits only.
 * - Shift: just the first letter of the Shift field, upper-cased ("C", "Charlie", "c shift" → "C").
 *
 * A blank part is left out (with its dash), so the name never has empty segments.
 */
object ExportFileNamer {

    fun baseName(log: DailyLogDocument): String =
        baseName(date = log.date, esn = log.esn, shift = log.shift)

    fun baseName(date: String, esn: String, shift: String): String {
        val parts = listOf(datePart(date), esnPart(esn), shiftPart(shift)).filter { it.isNotEmpty() }
        return parts.joinToString("-").ifEmpty { "KUPD_Daily_Log" }
    }

    private fun datePart(date: String): String {
        val trimmed = date.trim()
        val match = Regex("""^(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})$""").find(trimmed)
        if (match != null) {
            val (month, day, year) = match.destructured
            return "${month.padStart(2, '0')}-${day.padStart(2, '0')}-$year"
        }
        return trimmed.replace("/", "-").replace(Regex("[^A-Za-z0-9-]"), "")
    }

    private fun esnPart(esn: String): String = esn.replace(Regex("[^A-Za-z0-9]"), "")

    private fun shiftPart(shift: String): String =
        shift.firstOrNull { it.isLetter() }?.uppercaseChar()?.toString().orEmpty()
}
