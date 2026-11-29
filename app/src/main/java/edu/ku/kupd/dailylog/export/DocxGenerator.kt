package edu.ku.kupd.dailylog.export

import edu.ku.kupd.dailylog.model.CleanDirtyChoice
import edu.ku.kupd.dailylog.model.ConditionChoice
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.YesNoChoice
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

object DocxGenerator {
    private const val W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val W14_NS = "http://schemas.microsoft.com/office/word/2010/wordml"
    private const val XML_NS = "http://www.w3.org/XML/1998/namespace"

    private const val TEMPLATE_CONTENT_TYPE =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.template.main+xml"
    private const val DOCUMENT_CONTENT_TYPE =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"

    fun generate(templateStream: InputStream, log: DailyLogDocument, outputStream: OutputStream) {
        ZipInputStream(templateStream).use { zis ->
            ZipOutputStream(outputStream).use { zos ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outEntry = ZipEntry(entry.name)
                    zos.putNextEntry(outEntry)
                    when (entry.name) {
                        "[Content_Types].xml" -> {
                            val raw = zis.readBytes().toString(Charsets.UTF_8)
                            val updated = raw.replace(TEMPLATE_CONTENT_TYPE, DOCUMENT_CONTENT_TYPE)
                            zos.write(updated.toByteArray(Charsets.UTF_8))
                        }

                        "word/document.xml" -> {
                            val xmlBytes = zis.readBytes()
                            val populated = populateDocumentXml(xmlBytes, log)
                            zos.write(populated)
                        }

                        else -> {
                            zos.write(zis.readBytes())
                        }
                    }
                    zos.closeEntry()
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
    }

    private fun populateDocumentXml(xmlBytes: ByteArray, log: DailyLogDocument): ByteArray {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val doc = factory.newDocumentBuilder().parse(xmlBytes.inputStream())
        val body = directChildren(doc.documentElement, W_NS, "body").first()
        val tables = directChildren(body, W_NS, "tbl")

        val sdtById = mutableMapOf<String, Element>()
        val allSdts = doc.getElementsByTagNameNS(W_NS, "sdt")
        for (i in 0 until allSdts.length) {
            val sdt = allSdts.item(i) as Element
            val id = findSdtId(sdt)
            if (!id.isNullOrEmpty()) {
                sdtById[id] = sdt
            }
        }

        // Table 1: Date, Veh.#, District #, Shift
        if (tables.size > 0) {
            val row = directChildren(tables[0], W_NS, "tr").firstOrNull()
            val cells = row?.let { directChildren(it, W_NS, "tc") }.orEmpty()
            if (cells.size >= 8) {
                setLegacyFormText(cells[1], log.date)
                setLegacyFormText(cells[3], log.vehicleNumber)
                setLegacyFormText(cells[5], log.district)
                setLegacyFormText(cells[7], log.shift)
            }
        }

        // Table 2: Officer /s, ESN /s
        if (tables.size > 1) {
            val row = directChildren(tables[1], W_NS, "tr").firstOrNull()
            val cells = row?.let { directChildren(it, W_NS, "tc") }.orEmpty()
            if (cells.size >= 4) {
                setLegacyFormText(cells[1], log.officerName)
                setLegacyFormText(cells[3], log.esn)
            }
        }

        // Table 3: Beginning Mileage, Ending Mileage
        if (tables.size > 2) {
            val row = directChildren(tables[2], W_NS, "tr").firstOrNull()
            val cells = row?.let { directChildren(it, W_NS, "tc") }.orEmpty()
            if (cells.size >= 4) {
                setLegacyFormText(cells[1], log.beginningMileage)
                setLegacyFormText(cells[3], log.endingMileage)
            }
        }

        // Table 4: Vehicle Condition
        val insp = log.inspection
        setPassFail(sdtById, "1638765194", "-2140874196", insp.headlights)
        setPassFail(sdtById, "-1932428032", "418835174", insp.brakeLights)
        setPassFail(sdtById, "606237643", "158659541", insp.spotlight)
        setPassFail(sdtById, "233748304", "975191576", insp.emergencyLights)
        setPassFail(sdtById, "-1546519745", "2067296741", insp.taillights)
        setPassFail(sdtById, "1549177668", "-1922939712", insp.turnSignals)
        setPassFail(sdtById, "284240422", "388998520", insp.sirensHorn)
        setPassFail(sdtById, "1380510305", "892166204", insp.inCarCamera)

        setSdtCheckbox(sdtById, "-1548292259", insp.exteriorChecked)
        setSdtCheckbox(sdtById, "-1822654992", insp.interiorChecked)
        setCleanDirty(sdtById, "-326135365", "1604540584", insp.exteriorCleanliness)
        setCleanDirty(sdtById, "-556630756", "81345936", insp.interiorCleanliness)
        setYesNo(sdtById, "-82300338", "-102115809", insp.exteriorNewDamage)
        setYesNo(sdtById, "1266811638", "-653521062", insp.interiorNewDamage)
        setSdtCheckbox(sdtById, "-2068021014", insp.repairRequest)
        sdtById["-660930849"]?.let { setSdtText(doc, it, insp.describeNewDamage) }
        setSdtCheckbox(sdtById, "1288931667", insp.bwcVehicleInspection)

        // Table 5: Weapons & Tactical
        setYesNo(sdtById, "-774553720", "1831481031", insp.patrolRifle)
        setYesNo(sdtById, "-740716805", "-1948379595", insp.doorRifleMag)
        setYesNo(sdtById, "1079866461", "1833253685", insp.goBag)

        // Table 6: Equipment
        setYesNo(sdtById, "-1515756412", "1471788592", insp.fuelmanCard)
        setYesNo(sdtById, "-1221431698", "-1908132960", insp.flashlightCharger)
        setYesNo(sdtById, "-90396015", "-814181242", insp.snowBrushScraper)
        setYesNo(sdtById, "-1094015040", "733279299", insp.fireExtinguisher)
        setYesNo(sdtById, "1503476633", "-1084068077", insp.summonsBook)
        setYesNo(sdtById, "896170326", "-122315314", insp.ezCutters)
        setYesNo(sdtById, "951433181", "-194079960", insp.roadCones)
        if (tables.size > 5 && insp.roadConesCount.isNotBlank()) {
            val t6Rows = directChildren(tables[5], W_NS, "tr")
            if (t6Rows.size >= 3) {
                val r3Cells = directChildren(t6Rows[2], W_NS, "tc")
                if (r3Cells.isNotEmpty()) {
                    appendTextAfterHash(doc, r3Cells[0], insp.roadConesCount.trim())
                }
            }
        }
        setYesNo(sdtById, "1072928295", "1897775818", insp.blankFormsBinder)
        setYesNo(sdtById, "1966080340", "-1506582580", insp.measurement)
        setYesNo(sdtById, "-708261704", "364562628", insp.aed)
        setYesNo(sdtById, "-903282649", "2061747078", insp.barrierTape)
        setYesNo(sdtById, "2142607977", "753630667", insp.glassBreaker)
        setYesNo(sdtById, "1496841217", "-2058536191", insp.firstAidKit)
        setYesNo(sdtById, "77727782", "-1344781437", insp.latentPrintKit)
        sdtById["-1421102311"]?.let { setSdtText(doc, it, insp.mdcNumber) }
        setYesNo(sdtById, "-1128770111", "-559099100", insp.mdcPresent)
        setCondition(sdtById, "480811988", "2060284534", insp.mdcCondition)

        // Table 7: Radar
        setYesNo(sdtById, "-1918858087", "-139816749", insp.radarUnit)
        setCondition(sdtById, "-201720896", "1811978672", insp.radarCondition)
        setYesNo(sdtById, "-772089888", "-1500641863", insp.radarForks)
        setYesNo(sdtById, "-1912601150", "-504202710", insp.radarFunctionCheck)

        // Table 8: Contraband Check
        val contra = log.contraband
        setYesNo(sdtById, "1115939241", "-2096541998", contra.beginningShift)
        setYesNo(sdtById, "-1173104247", "-1058701955", contra.beforeTransport1)
        setYesNo(sdtById, "-1272006879", "642394907", contra.beforeTransport2)
        setYesNo(sdtById, "-482929870", "951361374", contra.afterTransport1)
        setYesNo(sdtById, "-135731175", "-1023550915", contra.afterTransport2)
        setYesNo(sdtById, "1840654268", "544641159", contra.endingShift)

        // Table 9: Activity Summary Counts
        if (tables.size > 8) {
            val counts = log.computedCounts()
            val t9Rows = directChildren(tables[8], W_NS, "tr")
            if (t9Rows.size >= 3) {
                val r0 = directChildren(t9Rows[0], W_NS, "tc")
                val r1 = directChildren(t9Rows[1], W_NS, "tc")
                val r2 = directChildren(t9Rows[2], W_NS, "tc")
                if (r0.size >= 5) {
                    setLegacyFormText(r0[0], counts.cfs.toString())
                    setLegacyFormText(r0[2], counts.rpt.toString())
                    setLegacyFormText(r0[4], counts.tsPed.toString())
                }
                if (r1.size >= 5) {
                    setLegacyFormText(r1[0], counts.brt.toString())
                    setLegacyFormText(r1[2], counts.aa.toString())
                    setLegacyFormText(r1[4], counts.ar.toString())
                }
                if (r2.size >= 5) {
                    setLegacyFormText(r2[0], counts.ctw.toString())
                    setLegacyFormText(r2[2], counts.elopement.toString())
                    setLegacyFormText(r2[4], counts.ac.toString())
                }
            }
        }

        // Table 10: Activity Log Rows (rows 2..41 in template; clone if > 40 calls)
        if (tables.size > 9) {
            val t10 = tables[9]
            var rows = directChildren(t10, W_NS, "tr")
            val availableSlots = (rows.size - 2).coerceAtLeast(0)
            if (log.calls.size > availableSlots && rows.isNotEmpty()) {
                val prototypeRow = rows.last()
                var nextSdtId = 900001
                repeat(log.calls.size - availableSlots) {
                    val cloned = prototypeRow.cloneNode(true) as Element
                    stripBookmarks(cloned)
                    reassignSdtIds(cloned) { nextSdtId++ }
                    t10.appendChild(cloned)
                }
                rows = directChildren(t10, W_NS, "tr")
            }

            for (i in 2 until rows.size) {
                val callIdx = i - 2
                val call = log.calls.getOrNull(callIdx)
                val tr = rows[i]
                val rowElements = elementChildren(tr)
                // Expected structure: tc(IN), tc(OUT), sdt(TYPE), tc(DESC), sdt(DISP)
                val cellsAndSdts = rowElements.filter {
                    it.namespaceURI == W_NS && (it.localName == "tc" || it.localName == "sdt")
                }
                if (cellsAndSdts.size >= 5) {
                    setLegacyFormText(cellsAndSdts[0], call?.timeIn.orEmpty())
                    setLegacyFormText(cellsAndSdts[1], call?.timeOut.orEmpty())
                    setSdtText(doc, cellsAndSdts[2], call?.callType.orEmpty())
                    setLegacyFormText(cellsAndSdts[3], call?.formattedActivityDescription().orEmpty())
                    setSdtText(doc, cellsAndSdts[4], call?.dispositionCode.orEmpty())
                }
            }
        }

        // Table 11: Signatures
        if (tables.size > 10) {
            val t11Rows = directChildren(tables[10], W_NS, "tr")
            if (t11Rows.size >= 3) {
                val r0 = directChildren(t11Rows[0], W_NS, "tc")
                val r1 = directChildren(t11Rows[1], W_NS, "tc")
                val r2 = directChildren(t11Rows[2], W_NS, "tc")
                if (r0.size >= 4) {
                    setLegacyFormText(r0[1], log.officerSignature.ifBlank { log.officerName })
                    setLegacyFormText(r0[3], log.officerSignatureEsn.ifBlank { log.esn })
                }
                if (r1.size >= 4) {
                    setLegacyFormText(r1[1], log.sergeantSignature)
                    setLegacyFormText(r1[3], log.sergeantEsn)
                }
                if (r2.size >= 4) {
                    setLegacyFormText(r2[1], log.commanderSignature)
                    setLegacyFormText(r2[3], log.commanderEsn)
                }
            }
        }

        val baos = ByteArrayOutputStream()
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.STANDALONE, "yes")
        }
        transformer.transform(DOMSource(doc), StreamResult(baos))
        return baos.toByteArray()
    }

    private fun setPassFail(
        sdtById: Map<String, Element>,
        passId: String,
        failId: String,
        choice: PassFailChoice
    ) {
        setSdtCheckbox(sdtById, passId, choice == PassFailChoice.PASS)
        setSdtCheckbox(sdtById, failId, choice == PassFailChoice.FAIL)
    }

    private fun setYesNo(
        sdtById: Map<String, Element>,
        yesId: String,
        noId: String,
        choice: YesNoChoice
    ) {
        setSdtCheckbox(sdtById, yesId, choice == YesNoChoice.YES)
        setSdtCheckbox(sdtById, noId, choice == YesNoChoice.NO)
    }

    private fun setCleanDirty(
        sdtById: Map<String, Element>,
        cleanId: String,
        dirtyId: String,
        choice: CleanDirtyChoice
    ) {
        setSdtCheckbox(sdtById, cleanId, choice == CleanDirtyChoice.CLEAN)
        setSdtCheckbox(sdtById, dirtyId, choice == CleanDirtyChoice.DIRTY)
    }

    private fun setCondition(
        sdtById: Map<String, Element>,
        okId: String,
        damagedId: String,
        choice: ConditionChoice
    ) {
        setSdtCheckbox(sdtById, okId, choice == ConditionChoice.OK)
        setSdtCheckbox(sdtById, damagedId, choice == ConditionChoice.DAMAGED)
    }

    private fun setSdtCheckbox(sdtById: Map<String, Element>, id: String, checked: Boolean) {
        val sdt = sdtById[id] ?: return
        val checkedNodes = sdt.getElementsByTagNameNS(W14_NS, "checked")
        if (checkedNodes.length > 0) {
            val checkedEl = checkedNodes.item(0) as Element
            checkedEl.setAttributeNS(W14_NS, "w14:val", if (checked) "1" else "0")
        }
        val content = directChildren(sdt, W_NS, "sdtContent").firstOrNull() ?: return
        val tNodes = content.getElementsByTagNameNS(W_NS, "t")
        if (tNodes.length > 0) {
            tNodes.item(0).textContent = if (checked) "\u2612" else "\u2610"
        }
    }

    private fun setSdtText(doc: Document, sdt: Element, value: String) {
        val sdtPr = directChildren(sdt, W_NS, "sdtPr").firstOrNull()
        if (sdtPr != null) {
            directChildren(sdtPr, W_NS, "showingPlcHdr").forEach { sdtPr.removeChild(it) }
        }
        val content = directChildren(sdt, W_NS, "sdtContent").firstOrNull() ?: return
        val rStyles = content.getElementsByTagNameNS(W_NS, "rStyle")
        for (i in rStyles.length - 1 downTo 0) {
            val rs = rStyles.item(i) as Element
            if (rs.getAttributeNS(W_NS, "val") == "PlaceholderText") {
                rs.parentNode?.removeChild(rs)
            }
        }
        val tNodes = content.getElementsByTagNameNS(W_NS, "t")
        if (tNodes.length > 0) {
            val firstT = tNodes.item(0) as Element
            firstT.setAttributeNS(XML_NS, "xml:space", "preserve")
            firstT.textContent = value
            for (i in 1 until tNodes.length) {
                tNodes.item(i).textContent = ""
            }
        } else {
            val p = content.getElementsByTagNameNS(W_NS, "p").let {
                if (it.length > 0) it.item(0) as Element else doc.createElementNS(W_NS, "w:p").also { np ->
                    content.appendChild(np)
                }
            }
            val r = doc.createElementNS(W_NS, "w:r")
            val t = doc.createElementNS(W_NS, "w:t")
            t.setAttributeNS(XML_NS, "xml:space", "preserve")
            t.textContent = value
            r.appendChild(t)
            p.appendChild(r)
        }
    }

    private fun setLegacyFormText(tc: Element, value: String) {
        val doc = tc.ownerDocument
        val paragraphs = tc.getElementsByTagNameNS(W_NS, "p")
        for (pIdx in 0 until paragraphs.length) {
            val p = paragraphs.item(pIdx) as Element
            val children = elementChildren(p)
            var sepIdx = -1
            var endIdx = -1
            for (i in children.indices) {
                val child = children[i]
                if (child.namespaceURI == W_NS && child.localName == "r") {
                    val fldChars = child.getElementsByTagNameNS(W_NS, "fldChar")
                    if (fldChars.length > 0) {
                        val fc = fldChars.item(0) as Element
                        when (fc.getAttributeNS(W_NS, "fldCharType")) {
                            "separate" -> sepIdx = i
                            "end" -> if (sepIdx >= 0) {
                                endIdx = i
                                break
                            }
                        }
                    }
                }
            }
            if (sepIdx >= 0 && endIdx > sepIdx) {
                val endNode = children[endIdx]
                for (i in sepIdx + 1 until endIdx) {
                    p.removeChild(children[i])
                }
                val newRun = doc.createElementNS(W_NS, "w:r")
                // Copy run properties from paragraph's pPr/rPr if present
                val pPr = directChildren(p, W_NS, "pPr").firstOrNull()
                val pRpr = pPr?.let { directChildren(it, W_NS, "rPr").firstOrNull() }
                if (pRpr != null) {
                    newRun.appendChild(pRpr.cloneNode(true))
                }
                val t = doc.createElementNS(W_NS, "w:t")
                t.setAttributeNS(XML_NS, "xml:space", "preserve")
                t.textContent = value
                newRun.appendChild(t)
                p.insertBefore(newRun, endNode)
                return
            }
        }
    }

    private fun appendTextAfterHash(doc: Document, tc: Element, count: String) {
        val tNodes = tc.getElementsByTagNameNS(W_NS, "t")
        for (i in 0 until tNodes.length) {
            val t = tNodes.item(i) as Element
            if (t.textContent.contains("#")) {
                t.setAttributeNS(XML_NS, "xml:space", "preserve")
                t.textContent = t.textContent.replace("#", "# $count")
                return
            }
        }
    }

    private fun stripBookmarks(root: Element) {
        val toRemove = mutableListOf<Node>()
        val starts = root.getElementsByTagNameNS(W_NS, "bookmarkStart")
        for (i in 0 until starts.length) toRemove.add(starts.item(i))
        val ends = root.getElementsByTagNameNS(W_NS, "bookmarkEnd")
        for (i in 0 until ends.length) toRemove.add(ends.item(i))
        toRemove.forEach { it.parentNode?.removeChild(it) }
    }

    private fun reassignSdtIds(root: Element, idProvider: () -> Int) {
        val sdts = root.getElementsByTagNameNS(W_NS, "sdt")
        for (i in 0 until sdts.length) {
            val sdt = sdts.item(i) as Element
            val sdtPr = directChildren(sdt, W_NS, "sdtPr").firstOrNull() ?: continue
            val idEl = directChildren(sdtPr, W_NS, "id").firstOrNull() ?: continue
            idEl.setAttributeNS(W_NS, "w:val", idProvider().toString())
        }
    }

    private fun findSdtId(sdt: Element): String? {
        val sdtPr = directChildren(sdt, W_NS, "sdtPr").firstOrNull() ?: return null
        val idEl = directChildren(sdtPr, W_NS, "id").firstOrNull() ?: return null
        return idEl.getAttributeNS(W_NS, "val")
    }

    private fun directChildren(parent: Element, ns: String, localName: String): List<Element> {
        val result = mutableListOf<Element>()
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val n = children.item(i)
            if (n is Element && n.namespaceURI == ns && n.localName == localName) {
                result.add(n)
            }
        }
        return result
    }

    private fun elementChildren(parent: Element): List<Element> {
        val result = mutableListOf<Element>()
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val n = children.item(i)
            if (n is Element) result.add(n)
        }
        return result
    }
}
