package edu.ku.kupd.dailylog.export

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import edu.ku.kupd.dailylog.model.DailyLogDocument
import java.io.File

data class ExportedPair(
    val docxFile: File,
    val pdfFile: File,
    val docxUri: Uri,
    val pdfUri: Uri
)

object ExportShareHelper {
    private const val DOCX_MIME =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private const val PDF_MIME = "application/pdf"

    fun generateBothToCache(context: Context, log: DailyLogDocument): ExportedPair {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeDate = log.date.replace("/", "-").replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "Shift" }
        val safeOfficer = log.officerName.trim()
            .split(Regex("\\s+"))
            .lastOrNull()
            ?.replace(Regex("[^A-Za-z0-9_-]"), "")
            ?.ifBlank { "Officer" } ?: "Officer"
        val safeVeh = log.vehicleNumber.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "Veh" }
        val baseName = "KUPD_Daily_Log_${safeDate}_${safeOfficer}_Veh$safeVeh"

        val docxFile = File(exportDir, "$baseName.docx")
        val pdfFile = File(exportDir, "$baseName.pdf")

        context.assets.open("KUPD_Template.dotx").use { templateIn ->
            docxFile.outputStream().use { out ->
                DocxGenerator.generate(templateIn, log, out)
            }
        }

        pdfFile.outputStream().use { out ->
            PdfGenerator.generate(context, log, out)
        }

        val authority = "${context.packageName}.fileprovider"
        val docxUri = FileProvider.getUriForFile(context, authority, docxFile)
        val pdfUri = FileProvider.getUriForFile(context, authority, pdfFile)
        return ExportedPair(docxFile, pdfFile, docxUri, pdfUri)
    }

    fun buildEmailBothIntent(
        context: Context,
        log: DailyLogDocument,
        recipientEmail: String
    ): Intent {
        val pair = generateBothToCache(context, log)
        val clip = ClipData.newUri(context.contentResolver, "KUPD Word + PDF", pair.docxUri).apply {
            addItem(ClipData.Item(pair.pdfUri))
        }
        val subject = "KUPD Daily Activity Log - ${log.date} - ${log.officerName.ifBlank { "Officer" }} (Veh #${log.vehicleNumber})"
        val body = buildString {
            appendLine("Attached are both the Word (.docx) and PDF copies of the KUPD Daily Activity Log / Vehicle Inspection Form.")
            appendLine()
            appendLine("Date: ${log.date}")
            appendLine("Officer: ${log.officerName} (ESN: ${log.esn})")
            appendLine("Vehicle #: ${log.vehicleNumber} | District: ${log.district} | Shift: ${log.shift}")
            appendLine("Mileage: ${log.beginningMileage} -> ${log.endingMileage}")
            appendLine("Total Calls Logged: ${log.calls.size}")
        }

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(DOCX_MIME, PDF_MIME))
            if (recipientEmail.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
            }
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(pair.docxUri, pair.pdfUri))
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "Email Word + PDF Daily Log").apply {
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildUploadBothIntent(context: Context, log: DailyLogDocument): Intent {
        val pair = generateBothToCache(context, log)
        val clip = ClipData.newUri(context.contentResolver, "KUPD Word + PDF", pair.docxUri).apply {
            addItem(ClipData.Item(pair.pdfUri))
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(DOCX_MIME, PDF_MIME))
            putExtra(
                Intent.EXTRA_SUBJECT,
                "KUPD Daily Activity Log - ${log.date} - ${log.officerName}"
            )
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(pair.docxUri, pair.pdfUri))
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "Upload / Share Word + PDF").apply {
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun launchSafely(context: Context, chooserIntent: Intent) {
        if (context !is Activity) {
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooserIntent)
    }

    fun saveBothToDownloads(context: Context, log: DailyLogDocument): Pair<String, String> {
        val pair = generateBothToCache(context, log)
        saveFileToDownloads(context, pair.docxFile, DOCX_MIME)
        saveFileToDownloads(context, pair.pdfFile, PDF_MIME)
        return pair.docxFile.name to pair.pdfFile.name
    }

    private fun saveFileToDownloads(context: Context, source: File, mimeType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, source.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KUPD_Logs")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return
            context.contentResolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "KUPD_Logs"
            ).apply { mkdirs() }
            source.copyTo(File(dir, source.name), overwrite = true)
        }
    }
}
