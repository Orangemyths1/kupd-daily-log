package edu.ku.kupd.dailylog

import edu.ku.kupd.dailylog.export.ExportFileNamer
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFileNamerTest {
    @Test
    fun matchesRequestedFormat() {
        assertEquals("12-03-2026-366-C", ExportFileNamer.baseName("12/03/2026", "366", "C"))
    }

    @Test
    fun shiftIsJustTheFirstLetterUppercased() {
        assertEquals("12-03-2026-366-C", ExportFileNamer.baseName("12/03/2026", "366", "Charlie"))
        assertEquals("12-03-2026-366-C", ExportFileNamer.baseName("12/03/2026", "366", " c shift"))
        assertEquals("12-03-2026-366-D", ExportFileNamer.baseName("12/03/2026", "366", "Days"))
    }

    @Test
    fun padsDateAndCleansEsn() {
        assertEquals("01-05-2026-366-A", ExportFileNamer.baseName("1/5/2026", " 366 ", "A"))
        assertEquals("12-03-2026-366-B", ExportFileNamer.baseName("12-03-2026", "#366", "B"))
    }

    @Test
    fun leavesOutBlankParts() {
        assertEquals("12-03-2026-366", ExportFileNamer.baseName("12/03/2026", "366", ""))
        assertEquals("12-03-2026-C", ExportFileNamer.baseName("12/03/2026", "", "C"))
        assertEquals("KUPD_Daily_Log", ExportFileNamer.baseName("", "", ""))
    }
}
