package edu.ku.kupd.dailylog

import edu.ku.kupd.dailylog.voice.VoiceCommand
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceInputParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceInputParserTest {
    @Test
    fun parsesMilitaryTimeVariants() {
        assertEquals("0815", VoiceInputParser.parseMilitaryTime("eight fifteen"))
        assertEquals("1430", VoiceInputParser.parseMilitaryTime("2:30 pm"))
        assertEquals("0045", VoiceInputParser.parseMilitaryTime("zero zero four five"))
        assertEquals("1645", VoiceInputParser.parseMilitaryTime("now") { "1645" })
    }

    @Test
    fun parsesCallTypeAndNature() {
        val (type1, nature1) = VoiceInputParser.parseCallTypeAndNature("call for service fire alarm")
        assertEquals("CFS", type1)
        assertEquals("Fire alarm", nature1)

        val (type2, nature2) = VoiceInputParser.parseCallTypeAndNature("traffic stop speeding")
        assertEquals("TS", type2)
        assertEquals("Speeding", nature2)
    }

    @Test
    fun parsesDispositionAndHandling() {
        val (disp, handled) = VoiceInputParser.parseDispositionAndHandling("handled by officer unlocked vehicle")
        assertEquals("HBO", disp)
        assertEquals("Unlocked vehicle", handled)
    }

    @Test
    fun skipsNonBlankFieldsAndFindsNextBlank() {
        val filled = mapOf(
            VoiceFieldId.DATE to "11/29/2026",
            VoiceFieldId.VEHICLE_NUMBER to "42",
            VoiceFieldId.DISTRICT to "",
            VoiceFieldId.SHIFT to "Days",
            VoiceFieldId.OFFICER_NAME to "J. Doe",
            VoiceFieldId.ESN to "1234",
            VoiceFieldId.BEGINNING_MILEAGE to "104500",
            VoiceFieldId.ENDING_MILEAGE to ""
        )

        val next1 = VoiceInputParser.findNextBlankField(
            current = VoiceFieldId.DATE,
            orderedFields = VoiceFieldId.SHIFT_FIELDS
        ) { filled[it].isNullOrBlank() }
        assertEquals(VoiceFieldId.DISTRICT, next1)

        val next2 = VoiceInputParser.findNextBlankField(
            current = VoiceFieldId.DISTRICT,
            orderedFields = VoiceFieldId.SHIFT_FIELDS
        ) { filled[it].isNullOrBlank() }
        assertEquals(VoiceFieldId.ENDING_MILEAGE, next2)

        val next3 = VoiceInputParser.findNextBlankField(
            current = VoiceFieldId.ENDING_MILEAGE,
            orderedFields = VoiceFieldId.SHIFT_FIELDS
        ) { filled[it].isNullOrBlank() }
        assertNull(next3)
    }

    @Test
    fun detectsSkipAndStopCommands() {
        assertEquals(VoiceCommand.Skip, VoiceInputParser.parseCommand("skip"))
        assertEquals(VoiceCommand.Stop, VoiceInputParser.parseCommand("stop voice"))
        assertEquals(VoiceFieldId.CALL_DISPOSITION, VoiceFieldId.CALL_FIELDS.last())
    }
}
