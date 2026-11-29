package edu.ku.kupd.dailylog

import edu.ku.kupd.dailylog.export.DocxGenerator
import edu.ku.kupd.dailylog.model.CallEntry
import edu.ku.kupd.dailylog.model.CleanDirtyChoice
import edu.ku.kupd.dailylog.model.ConditionChoice
import edu.ku.kupd.dailylog.model.ContrabandCheckState
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.VehicleInspectionState
import edu.ku.kupd.dailylog.model.YesNoChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class DocxGeneratorTest {
    private val wNs = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private val w14Ns = "http://schemas.microsoft.com/office/word/2010/wordml"

    private fun openTemplate(): ByteArray {
        val candidates = listOf(
            File("src/main/assets/KUPD_Template.dotx"),
            File("app/src/main/assets/KUPD_Template.dotx")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate KUPD_Template.dotx from ${File(".").absolutePath}")
        return file.readBytes()
    }

    @Test
    fun generatesValidDocxWithAllFieldsAndMoreThan40Calls() {
        val calls = (1..42).map { idx ->
            CallEntry(
                id = "call-$idx",
                timeIn = "%02d00".format(idx % 24),
                timeOut = "%02d30".format(idx % 24),
                callType = if (idx % 2 == 0) "CFS" else "TS",
                calledOutAs = "Call Nature $idx",
                location = "Location $idx",
                person = "Person $idx",
                description = "Description $idx",
                dispositionCode = if (idx % 3 == 0) "RPT" else "HBO",
                howHandled = "Handled $idx"
            )
        }

        val log = DailyLogDocument(
            date = "11/29/2026",
            vehicleNumber = "42",
            district = "D2",
            shift = "Days",
            officerName = "Officer J. Doe",
            esn = "1234",
            beginningMileage = "104500",
            endingMileage = "104612",
            inspection = VehicleInspectionState().standardAllPass().copy(
                headlights = PassFailChoice.FAIL,
                repairRequest = true,
                describeNewDamage = "Minor scratch on rear bumper",
                bwcVehicleInspection = true,
                roadConesCount = "4",
                mdcNumber = "5",
                exteriorCleanliness = CleanDirtyChoice.DIRTY,
                mdcCondition = ConditionChoice.OK
            ),
            contraband = ContrabandCheckState(
                beginningShift = YesNoChoice.YES,
                endingShift = YesNoChoice.YES
            ),
            calls = calls,
            officerSignature = "Officer J. Doe",
            officerSignatureEsn = "1234"
        )

        val outBytes = ByteArrayOutputStream().use { out ->
            DocxGenerator.generate(ByteArrayInputStream(openTemplate()), log, out)
            out.toByteArray()
        }

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(outBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val contentTypes = entries.getValue("[Content_Types].xml").toString(Charsets.UTF_8)
        assertTrue(contentTypes.contains("wordprocessingml.document.main+xml"))
        assertFalse(contentTypes.contains("wordprocessingml.template.main+xml"))

        val docXml = entries.getValue("word/document.xml")
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(ByteArrayInputStream(docXml))

        val sdtById = mutableMapOf<String, Element>()
        val sdts = doc.getElementsByTagNameNS(wNs, "sdt")
        for (i in 0 until sdts.length) {
            val sdt = sdts.item(i) as Element
            val id = sdt.getElementsByTagNameNS(wNs, "id").let {
                if (it.length > 0) (it.item(0) as Element).getAttributeNS(wNs, "val") else null
            }
            if (!id.isNullOrBlank()) sdtById[id] = sdt
        }

        // Headlights Fail (-2140874196) should be checked; Pass (1638765194) unchecked
        val failChecked = (sdtById.getValue("-2140874196").getElementsByTagNameNS(w14Ns, "checked").item(0) as Element)
            .getAttributeNS(w14Ns, "val")
        val passChecked = (sdtById.getValue("1638765194").getElementsByTagNameNS(w14Ns, "checked").item(0) as Element)
            .getAttributeNS(w14Ns, "val")
        assertEquals("1", failChecked)
        assertEquals("0", passChecked)

        // Describe New Damage (-660930849)
        assertTrue(sdtById.getValue("-660930849").textContent.contains("Minor scratch on rear bumper"))

        // MDC # (-1421102311)
        assertTrue(sdtById.getValue("-1421102311").textContent.contains("5"))

        // Table 10 should have 2 header rows + 42 call rows = 44 rows
        val body = doc.documentElement.getElementsByTagNameNS(wNs, "body").item(0) as Element
        val tables = (0 until body.childNodes.length)
            .map { body.childNodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.localName == "tbl" }
        val t10Rows = (0 until tables[9].childNodes.length)
            .map { tables[9].childNodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.localName == "tr" }
        assertEquals(44, t10Rows.size)
        assertTrue(t10Rows[43].textContent.contains("Call Nature 42"))
        assertTrue(t10Rows[43].textContent.contains("Handled 42"))
    }
}
