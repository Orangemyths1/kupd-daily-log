package edu.ku.kupd.dailylog.ui.screens

import edu.ku.kupd.dailylog.ui.theme.kupdCardBorder
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PersistedAppState
import edu.ku.kupd.dailylog.model.YesNoChoice
import edu.ku.kupd.dailylog.ui.components.TactileButtonStyle
import edu.ku.kupd.dailylog.ui.components.TactileChipButton
import edu.ku.kupd.dailylog.ui.components.TactileHaptic
import edu.ku.kupd.dailylog.ui.components.TactilePrimaryButton
import java.io.File

@Composable
fun SubmitScreen(
    appState: PersistedAppState,
    previewPdfFile: File?,
    onDismissPreview: () -> Unit,
    onSetRecipientEmail: (String) -> Unit,
    onUpdateLog: ((DailyLogDocument) -> DailyLogDocument) -> Unit,
    onEmailBoth: () -> Unit,
    onUploadBoth: () -> Unit,
    onPreviewPdf: () -> Unit,
    onSaveToDownloads: () -> Unit,
    onLoadArchivedShift: (String) -> Unit
) {
    val log = appState.currentLog
    val warnings = buildList {
        if (log.officerName.isBlank()) add("Officer Name is blank")
        if (log.vehicleNumber.isBlank()) add("Vehicle # is blank")
        if (log.endingMileage.isBlank()) add("Ending Mileage is blank")
        if (log.contraband.endingShift == YesNoChoice.UNSET) add("Ending Shift Contraband Check is unchecked")
        if (!log.inspection.bwcVehicleInspection) add("BWC Vehicle Inspection / Upload Video is unchecked")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (warnings.isNotEmpty()) {
            Card(
                border = kupdCardBorder(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("End-of-Shift Checklist", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    warnings.forEach { w ->
                        Text("• $w", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), border = kupdCardBorder()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Submit Word (.docx) + PDF Together", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = appState.officerProfile.defaultRecipientEmail,
                    onValueChange = onSetRecipientEmail,
                    label = { Text("Submit To Email (Remembered)") },
                    placeholder = { Text("supervisor@ku.edu") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = log.officerSignature,
                    onValueChange = { v -> onUpdateLog { it.copy(officerSignature = v) } },
                    label = { Text("Officer Signature") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                TactilePrimaryButton(
                    onClick = onEmailBoth,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Email, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Email Word + PDF Together")
                }

                TactilePrimaryButton(
                    onClick = onUploadBoth,
                    modifier = Modifier.fillMaxWidth(),
                    style = TactileButtonStyle.Tonal
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload / Share Word + PDF Together")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TactileChipButton(
                        onClick = onPreviewPdf,
                        modifier = Modifier.weight(1f),
                        leadingIcon = Icons.Default.PictureAsPdf
                    ) {
                        Text("Preview PDF")
                    }
                    TactileChipButton(
                        onClick = onSaveToDownloads,
                        modifier = Modifier.weight(1f),
                        leadingIcon = Icons.Default.Download
                    ) {
                        Text("Save Both")
                    }
                }
            }
        }

        if (appState.archivedLogs.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), border = kupdCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Past Shifts History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    appState.archivedLogs.forEach { past ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${past.date} • Veh #${past.vehicleNumber.ifBlank { "?" }}",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${past.calls.size} calls • ${past.beginningMileage} -> ${past.endingMileage}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TactileChipButton(
                                text = "Open",
                                onClick = { onLoadArchivedShift(past.id) },
                                leadingIcon = Icons.Default.Restore
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (previewPdfFile != null) {
        PdfPreviewDialog(pdfFile = previewPdfFile, onDismiss = onDismissPreview)
    }
}

@Composable
private fun PdfPreviewDialog(pdfFile: File, onDismiss: () -> Unit) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
    }

    val rendererHolder = remember(pdfFile) {
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd to PdfRenderer(pfd)
    }
    DisposableEffect(rendererHolder) {
        onDispose {
            runCatching { rendererHolder.second.close() }
            runCatching { rendererHolder.first.close() }
        }
    }

    val renderer = rendererHolder.second
    val pageCount = renderer.pageCount.coerceAtLeast(1)
    val safeIndex = pageIndex.coerceIn(0, pageCount - 1)

    val bitmap = remember(pdfFile, safeIndex) {
        renderer.openPage(safeIndex).use { page ->
            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bmp
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        "PDF Preview (Page ${safeIndex + 1} / $pageCount)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TactilePrimaryButton(
                            enabled = safeIndex > 0,
                            onClick = { pageIndex = safeIndex - 1 },
                            style = TactileButtonStyle.Text,
                            haptic = TactileHaptic.Tick
                        ) { Text("Prev") }
                        TactilePrimaryButton(
                            enabled = safeIndex < pageCount - 1,
                            onClick = { pageIndex = safeIndex + 1 },
                            style = TactileButtonStyle.Text,
                            haptic = TactileHaptic.Tick
                        ) { Text("Next") }
                        TactilePrimaryButton(onClick = onDismiss) { Text("Close") }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(transformState),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "PDF Preview Page ${safeIndex + 1}",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
            }
        }
    }
}
