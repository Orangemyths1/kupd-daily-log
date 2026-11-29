package edu.ku.kupd.dailylog.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import edu.ku.kupd.dailylog.model.CallEntry
import edu.ku.kupd.dailylog.model.CleanDirtyChoice
import edu.ku.kupd.dailylog.model.ConditionChoice
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.YesNoChoice
import java.io.OutputStream
import kotlin.math.max

object PdfGenerator {
    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun generate(context: Context, log: DailyLogDocument, outputStream: OutputStream) {
        val pdf = PdfDocument()

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val smallBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 35, 90)
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 1.15f
            style = Paint.Style.STROKE
        }
        val descTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 35, 90)
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var c = page.canvas
        var y = MARGIN

        // Badge + Title
        runCatching {
            context.assets.open("kupd_badge.png").use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    val dest = Rect(MARGIN.toInt(), y.toInt(), (MARGIN + 32).toInt(), (y + 42).toInt())
                    c.drawBitmap(bmp, null, dest, null)
                }
            }
        }
        c.drawText("KUPD DAILY ACTIVITY LOG/VEHICLE INSPECTION FORM", PAGE_WIDTH / 2f, y + 20f, titlePaint)
        y += 42f

        // Header Row 1: Date | Veh.# | District # | Shift
        y = drawHeaderFieldsRow(
            c, y, labelPaint, valuePaint, linePaint,
            listOf(
                Triple("Date:", log.date, 0.25f),
                Triple("Veh.#:", log.vehicleNumber, 0.25f),
                Triple("District #:", log.district, 0.27f),
                Triple("Shift:", log.shift, 0.23f)
            )
        )
        // Header Row 2: Officer /s | ESN /s
        y = drawHeaderFieldsRow(
            c, y, labelPaint, valuePaint, linePaint,
            listOf(
                Triple("Officer /s:", log.officerName, 0.72f),
                Triple("ESN /s:", log.esn, 0.28f)
            )
        )
        // Header Row 3: Beginning Mileage | Ending Mileage
        y = drawHeaderFieldsRow(
            c, y, labelPaint, valuePaint, linePaint,
            listOf(
                Triple("Beginning Mileage:", log.beginningMileage, 0.50f),
                Triple("Ending Mileage:", log.endingMileage, 0.50f)
            )
        )
        y += 6f

        // Vehicle Condition
        val insp = log.inspection
        c.drawText("Vehicle Condition:", MARGIN, y + 8f, boldPaint)
        y += 11f
        val col4W = CONTENT_WIDTH / 4f
        val condRowH = 16f

        val passFailRows = listOf(
            listOf(
                "Headlights" to insp.headlights,
                "Brake Lights" to insp.brakeLights,
                "Spotlight" to insp.spotlight,
                "Emergency Lights" to insp.emergencyLights
            ),
            listOf(
                "Taillights" to insp.taillights,
                "Turn Signals" to insp.turnSignals,
                "Sirens/Horn" to insp.sirensHorn,
                "In-Car Camera" to insp.inCarCamera
            )
        )
        passFailRows.forEach { row ->
            row.forEachIndexed { idx, (label, choice) ->
                val x = MARGIN + idx * col4W
                c.drawRect(x, y, x + col4W, y + condRowH, linePaint)
                c.drawText(label, x + 3f, y + 10.5f, smallPaint)
                drawCheckWithLabel(c, x + col4W - 60f, y + 4.5f, "Pass", choice == PassFailChoice.PASS, smallPaint, linePaint, checkPaint)
                drawCheckWithLabel(c, x + col4W - 28f, y + 4.5f, "Fail", choice == PassFailChoice.FAIL, smallPaint, linePaint, checkPaint)
            }
            y += condRowH
        }

        // Exterior / Interior Check row
        val extRowH = 26f
        val c1W = CONTENT_WIDTH * 0.20f
        val c2W = CONTENT_WIDTH * 0.20f
        val c3W = CONTENT_WIDTH * 0.30f
        val c4W = CONTENT_WIDTH * 0.30f
        c.drawRect(MARGIN, y, MARGIN + c1W, y + extRowH, linePaint)
        c.drawRect(MARGIN + c1W, y, MARGIN + c1W + c2W, y + extRowH, linePaint)
        c.drawRect(MARGIN + c1W + c2W, y, MARGIN + c1W + c2W + c3W, y + extRowH, linePaint)
        c.drawRect(MARGIN + c1W + c2W + c3W, y, MARGIN + CONTENT_WIDTH, y + extRowH, linePaint)

        c.drawText("Exterior Check", MARGIN + 3f, y + 10f, smallPaint)
        drawCheckbox(c, MARGIN + c1W - 14f, y + 3f, insp.exteriorChecked, linePaint, checkPaint)
        c.drawText("Interior Check", MARGIN + 3f, y + 22f, smallPaint)
        drawCheckbox(c, MARGIN + c1W - 14f, y + 15f, insp.interiorChecked, linePaint, checkPaint)

        val xC2 = MARGIN + c1W
        drawCheckWithLabel(c, xC2 + 4f, y + 3f, "Clean", insp.exteriorCleanliness == CleanDirtyChoice.CLEAN, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, xC2 + 48f, y + 3f, "Dirty", insp.exteriorCleanliness == CleanDirtyChoice.DIRTY, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, xC2 + 4f, y + 15f, "Clean", insp.interiorCleanliness == CleanDirtyChoice.CLEAN, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, xC2 + 48f, y + 15f, "Dirty", insp.interiorCleanliness == CleanDirtyChoice.DIRTY, smallPaint, linePaint, checkPaint)

        val xC3 = xC2 + c2W
        c.drawText("New Damage", xC3 + 4f, y + 10f, smallPaint)
        drawCheckWithLabel(c, xC3 + 64f, y + 3f, "Yes", insp.exteriorNewDamage == YesNoChoice.YES, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, xC3 + 98f, y + 3f, "No", insp.exteriorNewDamage == YesNoChoice.NO, smallPaint, linePaint, checkPaint)
        c.drawText("New Damage", xC3 + 4f, y + 22f, smallPaint)
        drawCheckWithLabel(c, xC3 + 64f, y + 15f, "Yes", insp.interiorNewDamage == YesNoChoice.YES, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, xC3 + 98f, y + 15f, "No", insp.interiorNewDamage == YesNoChoice.NO, smallPaint, linePaint, checkPaint)

        val xC4 = xC3 + c3W
        drawCheckWithLabel(c, xC4 + 6f, y + 9f, "Repair Request", insp.repairRequest, smallPaint, linePaint, checkPaint)
        y += extRowH

        // Describe New Damage row
        val dmgH = 18f
        c.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + dmgH, linePaint)
        c.drawText("Describe New Damage:", MARGIN + 3f, y + 11.5f, smallPaint)
        c.drawText(insp.describeNewDamage.take(85), MARGIN + 95f, y + 11.5f, valuePaint)
        y += dmgH

        // BWC row
        val bwcH = 15f
        c.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + bwcH, linePaint)
        c.drawText("BWC Vehicle Inspection / Upload Video End of Shift", MARGIN + 3f, y + 10.5f, smallPaint)
        drawCheckbox(c, MARGIN + 220f, y + 3.5f, insp.bwcVehicleInspection, linePaint, checkPaint)
        y += bwcH + 6f

        // Equipment Inspection
        c.drawText("EQUIPMENT INSPECTION", MARGIN, y + 8f, boldPaint)
        y += 11f
        val col3W = CONTENT_WIDTH / 3f
        val eqRowH = 14.5f

        val weapons = listOf(
            "Patrol Rifle" to insp.patrolRifle,
            "Door Rifle Mag" to insp.doorRifleMag,
            "Go Bag" to insp.goBag
        )
        weapons.forEachIndexed { idx, (lbl, choice) ->
            val x = MARGIN + idx * col3W
            c.drawRect(x, y, x + col3W, y + eqRowH, linePaint)
            c.drawText(lbl, x + 3f, y + 10f, smallPaint)
            drawYesNoPair(c, x + col3W - 60f, y + 3.5f, choice, smallPaint, linePaint, checkPaint)
        }
        y += eqRowH

        val equipRows = listOf(
            listOf("Fuelman Card" to insp.fuelmanCard, "Flashlight / Charger" to insp.flashlightCharger, "Snow Brush/Scraper" to insp.snowBrushScraper),
            listOf("Fire Extinguisher" to insp.fireExtinguisher, "Summons Book" to insp.summonsBook, "Ez Cutters" to insp.ezCutters),
            listOf("Road Cones" to insp.roadCones, "Blank Forms Binder" to insp.blankFormsBinder, "Measurement" to insp.measurement),
            listOf("AED" to insp.aed, "Barrier Tape" to insp.barrierTape, "Glass Breaker" to insp.glassBreaker),
            listOf("First Aid Kit" to insp.firstAidKit, "Latent Print Kit" to insp.latentPrintKit, null)
        )
        equipRows.forEachIndexed { rIdx, row ->
            row.forEachIndexed { cIdx, item ->
                val x = MARGIN + cIdx * col3W
                c.drawRect(x, y, x + col3W, y + eqRowH, linePaint)
                if (item != null) {
                    c.drawText(item.first, x + 3f, y + 10f, smallPaint)
                    drawYesNoPair(c, x + col3W - 66f, y + 3.5f, item.second, smallPaint, linePaint, checkPaint)
                    if (rIdx == 2 && cIdx == 0) {
                        val coneText = if (insp.roadConesCount.isNotBlank()) "#${insp.roadConesCount}" else "#"
                        c.drawText(coneText, x + col3W - 18f, y + 10f, smallPaint)
                    }
                } else {
                    c.drawText("MDC #:", x + 3f, y + 10f, smallPaint)
                    c.drawText(insp.mdcNumber, x + 38f, y + 10f, valuePaint)
                }
            }
            y += eqRowH
        }

        // MDC row
        c.drawRect(MARGIN, y, MARGIN + col3W, y + eqRowH, linePaint)
        c.drawText("MDC:", MARGIN + 3f, y + 10f, smallPaint)
        drawYesNoPair(c, MARGIN + col3W - 60f, y + 3.5f, insp.mdcPresent, smallPaint, linePaint, checkPaint)
        c.drawRect(MARGIN + col3W, y, MARGIN + CONTENT_WIDTH, y + eqRowH, linePaint)
        c.drawText("MDC Condition:", MARGIN + col3W + 3f, y + 10f, smallPaint)
        drawCheckWithLabel(c, MARGIN + col3W + 76f, y + 3.5f, "OK", insp.mdcCondition == ConditionChoice.OK, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, MARGIN + col3W + 114f, y + 3.5f, "Damaged", insp.mdcCondition == ConditionChoice.DAMAGED, smallPaint, linePaint, checkPaint)
        y += eqRowH

        // Radar row
        val radarCols = listOf(0.30f, 0.28f, 0.19f, 0.23f)
        var rx = MARGIN
        val rW0 = CONTENT_WIDTH * radarCols[0]
        c.drawRect(rx, y, rx + rW0, y + eqRowH, linePaint)
        c.drawText("Radar / Remote", rx + 3f, y + 10f, smallPaint)
        drawYesNoPair(c, rx + rW0 - 58f, y + 3.5f, insp.radarUnit, smallPaint, linePaint, checkPaint)
        rx += rW0

        val rW1 = CONTENT_WIDTH * radarCols[1]
        c.drawRect(rx, y, rx + rW1, y + eqRowH, linePaint)
        c.drawText("Cond.", rx + 3f, y + 10f, smallPaint)
        drawCheckWithLabel(c, rx + 30f, y + 3.5f, "OK", insp.radarCondition == ConditionChoice.OK, smallPaint, linePaint, checkPaint)
        drawCheckWithLabel(c, rx + 62f, y + 3.5f, "Damaged", insp.radarCondition == ConditionChoice.DAMAGED, smallPaint, linePaint, checkPaint)
        rx += rW1

        val rW2 = CONTENT_WIDTH * radarCols[2]
        c.drawRect(rx, y, rx + rW2, y + eqRowH, linePaint)
        c.drawText("Forks", rx + 3f, y + 10f, smallPaint)
        drawYesNoPair(c, rx + rW2 - 54f, y + 3.5f, insp.radarForks, smallPaint, linePaint, checkPaint)
        rx += rW2

        val rW3 = CONTENT_WIDTH * radarCols[3]
        c.drawRect(rx, y, rx + rW3, y + eqRowH, linePaint)
        c.drawText("Func. Chk", rx + 3f, y + 10f, smallPaint)
        drawYesNoPair(c, rx + rW3 - 54f, y + 3.5f, insp.radarFunctionCheck, smallPaint, linePaint, checkPaint)
        y += eqRowH + 6f

        // Contraband Check
        c.drawText("CONTRABAND CHECK", MARGIN, y + 8f, boldPaint)
        y += 11f
        val col2W = CONTENT_WIDTH / 2f
        val contra = log.contraband
        val contraRows = listOf(
            ("Beginning Shift" to contra.beginningShift) to ("Before Transport" to contra.beforeTransport1),
            ("Before Transport" to contra.beforeTransport2) to ("After Transport" to contra.afterTransport1),
            ("After Transport" to contra.afterTransport2) to ("Ending Shift" to contra.endingShift)
        )
        contraRows.forEach { (left, right) ->
            c.drawRect(MARGIN, y, MARGIN + col2W, y + eqRowH, linePaint)
            c.drawText(left.first, MARGIN + 3f, y + 10f, smallPaint)
            drawYesNoPair(c, MARGIN + col2W - 70f, y + 3.5f, left.second, smallPaint, linePaint, checkPaint)

            c.drawRect(MARGIN + col2W, y, MARGIN + CONTENT_WIDTH, y + eqRowH, linePaint)
            c.drawText(right.first, MARGIN + col2W + 3f, y + 10f, smallPaint)
            drawYesNoPair(c, MARGIN + CONTENT_WIDTH - 70f, y + 3.5f, right.second, smallPaint, linePaint, checkPaint)
            y += eqRowH
        }
        y += 5f

        // Activity Summary Counts (3x3)
        val counts = log.computedCounts()
        val countRows = listOf(
            listOf(counts.cfs to "Calls for Service (CFS)", counts.rpt to "Reports Taken (RPT)", counts.tsPed to "Traffic Stop/Ped Check (TS/Ped)"),
            listOf(counts.brt to "Behavioral Response Team (BRT)", counts.aa to "Administrative Activity (AA)", counts.ar to "Arrest (AR)"),
            listOf(counts.ctw to "Criminal Trespass Warning (CTW)", counts.elopement to "Elopement (E)", counts.ac to "Area Check (AC)")
        )
        val cntBoxW = 30f
        val cntLblW = col3W - cntBoxW
        countRows.forEach { row ->
            row.forEachIndexed { idx, (num, label) ->
                val x = MARGIN + idx * col3W
                c.drawLine(x + 2f, y + 11f, x + cntBoxW - 4f, y + 11f, linePaint)
                c.drawText(num.toString(), x + 10f, y + 9.5f, valuePaint)
                c.drawText(label, x + cntBoxW, y + 9.5f, smallPaint)
            }
            y += 13f
        }
        y += 4f

        // Activity Log Table
        val wIn = 42f
        val wOut = 42f
        val wType = 44f
        val wDisp = 48f
        val wDesc = CONTENT_WIDTH - (wIn + wOut + wType + wDisp)

        fun drawActivityHeader(canvas: Canvas, startY: Float): Float {
            val h1 = 13f
            val h2 = 12f
            // TIME spans IN+OUT
            canvas.drawRect(MARGIN, startY, MARGIN + wIn + wOut, startY + h1, linePaint)
            canvas.drawText("TIME", MARGIN + (wIn + wOut) / 2f - 10f, startY + 9.5f, smallBoldPaint)
            canvas.drawRect(MARGIN, startY + h1, MARGIN + wIn, startY + h1 + h2, linePaint)
            canvas.drawText("IN", MARGIN + 15f, startY + h1 + 9f, smallBoldPaint)
            canvas.drawRect(MARGIN + wIn, startY + h1, MARGIN + wIn + wOut, startY + h1 + h2, linePaint)
            canvas.drawText("OUT", MARGIN + wIn + 11f, startY + h1 + 9f, smallBoldPaint)

            val xType = MARGIN + wIn + wOut
            canvas.drawRect(xType, startY, xType + wType, startY + h1 + h2, linePaint)
            canvas.drawText("TYPE", xType + 10f, startY + 15f, smallBoldPaint)

            val xDesc = xType + wType
            canvas.drawRect(xDesc, startY, xDesc + wDesc, startY + h1 + h2, linePaint)
            canvas.drawText(
                "DESCRIPTION OF ACTIVITY (Location / Nature / Assisting / PC / RS / Handling)",
                xDesc + 6f,
                startY + 15f,
                smallBoldPaint
            )

            val xDisp = xDesc + wDesc
            canvas.drawRect(xDisp, startY, xDisp + wDisp, startY + h1 + h2, linePaint)
            canvas.drawText("DISP.", xDisp + 12f, startY + 11f, smallBoldPaint)
            canvas.drawText("CODE", xDisp + 11f, startY + 21f, smallBoldPaint)
            return startY + h1 + h2
        }

        y = drawActivityHeader(c, y)

        val totalRows = max(40, log.calls.size)
        val sigBlockHeight = 68f
        val bottomLimit = PAGE_HEIGHT - MARGIN

        for (i in 0 until totalRows) {
            val call: CallEntry? = log.calls.getOrNull(i)
            val descText = call?.formattedActivityDescription().orEmpty()
            val layout = if (descText.isNotEmpty()) {
                StaticLayout.Builder.obtain(descText, 0, descText.length, descTextPaint, (wDesc - 8f).toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.05f)
                    .build()
            } else null

            val rowH = max(14.5f, (layout?.height?.toFloat() ?: 0f) + 6f)
            val reserveForSig = if (i == totalRows - 1) sigBlockHeight else 0f
            if (y + rowH + reserveForSig > bottomLimit) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                c = page.canvas
                y = drawActivityHeader(c, MARGIN)
            }

            val xIn = MARGIN
            val xOut = xIn + wIn
            val xType = xOut + wOut
            val xDesc = xType + wType
            val xDisp = xDesc + wDesc

            c.drawRect(xIn, y, xOut, y + rowH, linePaint)
            c.drawRect(xOut, y, xType, y + rowH, linePaint)
            c.drawRect(xType, y, xDesc, y + rowH, linePaint)
            c.drawRect(xDesc, y, xDisp, y + rowH, linePaint)
            c.drawRect(xDisp, y, xDisp + wDisp, y + rowH, linePaint)

            if (call != null) {
                c.drawText(call.timeIn, xIn + 8f, y + 10.5f, valuePaint)
                c.drawText(call.timeOut, xOut + 8f, y + 10.5f, valuePaint)
                c.drawText(call.callType, xType + 8f, y + 10.5f, valuePaint)
                if (layout != null) {
                    c.save()
                    c.translate(xDesc + 4f, y + 3f)
                    layout.draw(c)
                    c.restore()
                }
                c.drawText(call.dispositionCode, xDisp + 10f, y + 10.5f, valuePaint)
            }
            y += rowH
        }

        // Signatures block
        if (y + sigBlockHeight > bottomLimit) {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            c = page.canvas
            y = MARGIN
        }
        y += 8f
        y = drawSignatureRow(
            c, y, "Officer Signature:", log.officerSignature.ifBlank { log.officerName },
            log.officerSignatureEsn.ifBlank { log.esn }, labelPaint, valuePaint, linePaint
        )
        y = drawSignatureRow(
            c, y, "Sergeant Signature:", log.sergeantSignature,
            log.sergeantEsn, labelPaint, valuePaint, linePaint
        )
        y = drawSignatureRow(
            c, y, "Commander Signature:", log.commanderSignature,
            log.commanderEsn, labelPaint, valuePaint, linePaint
        )
        c.drawText("Form 10 KUPD / Rev. 11/2026", MARGIN, y + 12f, smallPaint)

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    private fun drawHeaderFieldsRow(
        c: Canvas,
        y: Float,
        labelPaint: Paint,
        valuePaint: Paint,
        linePaint: Paint,
        fields: List<Triple<String, String, Float>>
    ): Float {
        var x = MARGIN
        val rowH = 15f
        fields.forEach { (label, value, ratio) ->
            val w = CONTENT_WIDTH * ratio
            c.drawText(label, x, y + 11f, labelPaint)
            val lblW = labelPaint.measureText(label) + 4f
            c.drawLine(x + lblW, y + 13f, x + w - 6f, y + 13f, linePaint)
            c.drawText(value, x + lblW + 3f, y + 11f, valuePaint)
            x += w
        }
        return y + rowH
    }

    private fun drawSignatureRow(
        c: Canvas,
        y: Float,
        label: String,
        sig: String,
        esn: String,
        labelPaint: Paint,
        valuePaint: Paint,
        linePaint: Paint
    ): Float {
        val rowH = 16f
        c.drawText(label, MARGIN, y + 11f, labelPaint)
        val lblW = 98f
        val esnLabelX = MARGIN + CONTENT_WIDTH * 0.78f
        c.drawLine(MARGIN + lblW, y + 13f, esnLabelX - 10f, y + 13f, linePaint)
        c.drawText(sig, MARGIN + lblW + 4f, y + 11f, valuePaint)

        c.drawText("ESN:", esnLabelX, y + 11f, labelPaint)
        c.drawLine(esnLabelX + 24f, y + 13f, MARGIN + CONTENT_WIDTH, y + 13f, linePaint)
        c.drawText(esn, esnLabelX + 28f, y + 11f, valuePaint)
        return y + rowH
    }

    private fun drawYesNoPair(
        c: Canvas,
        x: Float,
        y: Float,
        choice: YesNoChoice,
        textPaint: Paint,
        boxPaint: Paint,
        checkPaint: Paint
    ) {
        drawCheckWithLabel(c, x, y, "Yes", choice == YesNoChoice.YES, textPaint, boxPaint, checkPaint)
        drawCheckWithLabel(c, x + 28f, y, "No", choice == YesNoChoice.NO, textPaint, boxPaint, checkPaint)
    }

    private fun drawCheckWithLabel(
        c: Canvas,
        x: Float,
        y: Float,
        label: String,
        checked: Boolean,
        textPaint: Paint,
        boxPaint: Paint,
        checkPaint: Paint
    ) {
        drawCheckbox(c, x, y, checked, boxPaint, checkPaint)
        c.drawText(label, x + 10f, y + 6.8f, textPaint)
    }

    private fun drawCheckbox(
        c: Canvas,
        x: Float,
        y: Float,
        checked: Boolean,
        boxPaint: Paint,
        checkPaint: Paint
    ) {
        val size = 7.5f
        c.drawRect(x, y, x + size, y + size, boxPaint)
        if (checked) {
            c.drawLine(x + 1.4f, y + 3.8f, x + 3.2f, y + 6.0f, checkPaint)
            c.drawLine(x + 3.2f, y + 6.0f, x + 6.4f, y + 1.6f, checkPaint)
        }
    }
}
