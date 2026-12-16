package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InvitationProject
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.RecipientMode
import com.example.render.DocxInvitationExporter
import com.example.render.InvitationCardPreview
import com.example.render.InvitationExportRenderer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SoftGoldTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.material.icons.rounded.AutoAwesome
import com.example.firebase.InvitationAiService
import com.example.ui.components.AiCompleteMissingSheet
import com.example.viewmodel.AiAssistUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewExportScreen(
    project: InvitationProject,
    previewRecipientIndex: Int,
    isSaving: Boolean,
    aiAssistState: AiAssistUiState = AiAssistUiState.Idle,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    onRecipientIndexChange: (Int) -> Unit,
    onEditInvitation: () -> Unit,
    onChangeTemplate: () -> Unit,
    onSaveDesign: () -> Unit,
    onCompleteMissingWithAi: (instruction: String, applyRecommendedTemplate: Boolean, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onRecordExport: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val layoutMode = LayoutMode.fromId(project.layoutMode)
    val pageType = remember(layoutMode) { InvitationExportRenderer.resolveSinglePageType(layoutMode) }
    var isExporting by remember { mutableStateOf(false) }
    var showAiCompleteSheet by remember(project.id) { mutableStateOf(false) }
    val detectedGaps = remember(project) { InvitationAiService.detectMissingParts(project) }
    val requiredGaps = remember(detectedGaps) { detectedGaps.filter { !it.isOptional } }

    val batchList = project.batchRecipients.filter { it.isNotBlank() }
    val isBatchMode = project.recipientMode == RecipientMode.BATCH.id && batchList.isNotEmpty()
    val isTwoUp = !project.isDesaOfficialLetter() &&
        pageType == com.example.render.PreviewPageType.TWO_UP_SHEET
    val safeIndex = if (isBatchMode) previewRecipientIndex.coerceIn(0, batchList.lastIndex) else 0
    val batchPairs = remember(batchList) { batchList.chunked(2) }
    val pairIndex = if (isBatchMode && isTwoUp) (safeIndex / 2).coerceIn(0, batchPairs.lastIndex) else 0
    val currentRecipientOverride = when {
        isBatchMode && isTwoUp -> batchPairs[pairIndex][0]
        isBatchMode -> batchList[safeIndex]
        else -> null
    }
    val currentSecondaryOverride = if (isBatchMode && isTwoUp) batchPairs[pairIndex].getOrNull(1) else null

    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Preview & Siap Cetak", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAiCompleteSheet = true },
                        modifier = Modifier.testTag("preview_top_ai_button")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Cek & Tambah Kekurangan dengan AI",
                            tint = ChampagneGold
                        )
                    }
                    IconButton(onClick = onSaveDesign, enabled = !isSaving, modifier = Modifier.testTag("preview_save_button")) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.Save, contentDescription = "Simpan Desain")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Batch Recipient Stepper
            if (isBatchMode) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SoftGoldTint),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    if (isTwoUp) {
                                        onRecipientIndexChange(((pairIndex - 1).coerceAtLeast(0)) * 2)
                                    } else {
                                        onRecipientIndexChange((safeIndex - 1).coerceAtLeast(0))
                                    }
                                },
                                enabled = if (isTwoUp) pairIndex > 0 else safeIndex > 0
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Penerima sebelumnya")
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isTwoUp) {
                                        "Lembar 2-in-1 (${pairIndex + 1} dari ${batchPairs.size} • ${batchList.size} Tamu)"
                                    } else {
                                        "Undangan Massal (${safeIndex + 1} dari ${batchList.size})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = if (isTwoUp) {
                                        "Kiri: ${batchPairs[pairIndex][0]}  |  Kanan: ${currentSecondaryOverride ?: "Kosong"}"
                                    } else {
                                        batchList[safeIndex]
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isTwoUp) {
                                        onRecipientIndexChange(((pairIndex + 1).coerceAtMost(batchPairs.lastIndex)) * 2)
                                    } else {
                                        onRecipientIndexChange((safeIndex + 1).coerceAtMost(batchList.lastIndex))
                                    }
                                },
                                enabled = if (isTwoUp) pairIndex < batchPairs.lastIndex else safeIndex < batchList.lastIndex
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Penerima berikutnya")
                            }
                        }
                    }
                }
            }

            // High-fidelity Live Card Preview
            item {
                InvitationCardPreview(
                    project = project,
                    pageType = pageType,
                    recipientOverride = currentRecipientOverride,
                    secondaryRecipientOverride = currentSecondaryOverride,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Navigation Actions: crisp 2x2 rows (prevents wrapped "Tem\nplate" / "Simp\nan" & fixes dark mode text contrast)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditInvitation,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("edit_invitation_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Teks", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onChangeTemplate,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("change_template_button")
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Template", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showAiCompleteSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp).testTag("preview_ai_complete_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah / Lengkapi AI", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onSaveDesign,
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(0.8f).height(48.dp).testTag("save_design_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // AI Gap Detector & Direct Helper Banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftGoldTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (requiredGaps.isNotEmpty()) {
                                    "AI mendeteksi ${requiredGaps.size} bagian masih kurang"
                                } else {
                                    "Ada acara/bagian kurang?"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F1B16)
                            )
                            Text(
                                text = if (requiredGaps.isNotEmpty()) {
                                    "${requiredGaps.take(3).joinToString(", ") { it.label }}. Ketuk untuk melengkapi otomatis."
                                } else {
                                    "Misalnya tambah 'Acara : Kumpulan Desa' di jadwal — AI hanya menambahkan sesuai perintah."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4A4137)
                            )
                        }
                        Button(
                            onClick = { showAiCompleteSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Buka AI", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Export & Print Section
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Download, Cetak & Bagikan", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = buildString {
                                append("Ukuran: ${PaperSize.fromId(project.paperSize).label}")
                                if (isTwoUp) {
                                    append(" • 2 undangan/lembar lanskap (kiri & kanan siap potong)")
                                } else {
                                    append(" • 1 lembar menyatu (siap cetak)")
                                }
                                if (isBatchMode) {
                                    append(
                                        if (isTwoUp) " • ${batchPairs.size} lembar (${batchList.size} tamu)"
                                        else " • ${batchList.size} penerima"
                                    )
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isExporting) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = EmeraldPrimary)
                                Text("Merender file resolusi tinggi...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        // PDF Siap Cetak
                        Button(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            InvitationExportRenderer.exportPdf(context, project)
                                        }
                                        onRecordExport("PDF (${res.pageCount} hal)")
                                        onNotify("PDF ${res.pageCount} halaman disimpan ke ${res.displayPath}")
                                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(res.uri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val chooser = Intent.createChooser(openIntent, "Buka / Cetak PDF Undangan")
                                        context.startActivity(chooser)
                                    } catch (e: Exception) {
                                        onNotify("Gagal membuat PDF: ${e.localizedMessage}")
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isBatchMode) {
                                    if (isTwoUp) "Download PDF Massal (${batchPairs.size} Lembar / ${batchList.size} Tamu)"
                                    else "Download PDF Massal (${batchList.size} Penerima)"
                                } else "Download PDF Siap Cetak"
                            )
                        }

                        // DOCX Word (Editable & Print-Ready)
                        Button(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            DocxInvitationExporter.exportDocx(context, project)
                                        }
                                        onRecordExport("DOCX (${res.pageCount} hal)")
                                        onNotify("DOCX ${res.pageCount} halaman disimpan ke ${res.displayPath}")
                                        val docxMime =
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(res.uri, docxMime)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        try {
                                            context.startActivity(
                                                Intent.createChooser(openIntent, "Buka / Edit DOCX di Word")
                                            )
                                        } catch (_: Exception) {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = docxMime
                                                putExtra(Intent.EXTRA_STREAM, res.uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Bagikan File DOCX")
                                            )
                                        }
                                    } catch (e: Exception) {
                                        onNotify("Gagal membuat DOCX: ${e.localizedMessage}")
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D4ED8),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_docx_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isBatchMode) {
                                    if (isTwoUp) "Download DOCX Massal (${batchPairs.size} Hal)"
                                    else "Download DOCX Massal (${batchList.size} Hal)"
                                } else "Download DOCX (Bisa Diedit di Word)"
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        try {
                                            val res = withContext(Dispatchers.IO) {
                                                InvitationExportRenderer.exportImageToGalleryAndCache(
                                                    context = context,
                                                    project = project,
                                                    pageType = pageType,
                                                    isPng = true,
                                                    recipientOverride = currentRecipientOverride,
                                                    secondaryRecipientOverride = currentSecondaryOverride
                                                )
                                            }
                                            onRecordExport("PNG HD")
                                            onNotify("PNG HD disimpan ke ${res.displayPath}")
                                        } catch (e: Exception) {
                                            onNotify("Gagal ekspor PNG: ${e.localizedMessage}")
                                        } finally {
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("download_png_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG HD")
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        try {
                                            val res = withContext(Dispatchers.IO) {
                                                InvitationExportRenderer.exportImageToGalleryAndCache(
                                                    context = context,
                                                    project = project,
                                                    pageType = pageType,
                                                    isPng = false,
                                                    recipientOverride = currentRecipientOverride,
                                                    secondaryRecipientOverride = currentSecondaryOverride
                                                )
                                            }
                                            onRecordExport("JPG HD")
                                            onNotify("JPG HD disimpan ke ${res.displayPath}")
                                        } catch (e: Exception) {
                                            onNotify("Gagal ekspor JPG: ${e.localizedMessage}")
                                        } finally {
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("download_jpg_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("JPG HD")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        try {
                                            val res = withContext(Dispatchers.IO) {
                                                InvitationExportRenderer.exportImageToGalleryAndCache(
                                                    context = context,
                                                    project = project,
                                                    pageType = pageType,
                                                    isPng = true,
                                                    recipientOverride = currentRecipientOverride,
                                                    secondaryRecipientOverride = currentSecondaryOverride
                                                )
                                            }
                                            val caption = InvitationExportRenderer.buildPlainShareText(project, currentRecipientOverride)
                                            onRecordExport("WhatsApp")
                                            InvitationExportRenderer.shareToWhatsAppOrChooser(context, res.uri, caption)
                                        } catch (e: Exception) {
                                            onNotify("Gagal membagikan: ${e.localizedMessage}")
                                        } finally {
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1E7E48),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("share_whatsapp_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp")
                            }

                            OutlinedButton(
                                onClick = {
                                    InvitationExportRenderer.printInvitation(context, project)
                                    onRecordExport("Cetak")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("print_direct_button")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cetak")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val text = InvitationExportRenderer.buildPlainShareText(project, currentRecipientOverride)
                                clipboard.setText(AnnotatedString(text))
                                onNotify("Teks undangan berhasil disalin ke papan klip.")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("copy_text_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Teks Undangan")
                        }
                    }
                }
            }
        }
    }

    if (showAiCompleteSheet) {
        AiCompleteMissingSheet(
            project = project,
            aiAssistState = aiAssistState,
            onSubmit = { instruction, applyTemplate ->
                onCompleteMissingWithAi(instruction, applyTemplate) {
                    showAiCompleteSheet = false
                }
            },
            onDismiss = { showAiCompleteSheet = false }
        )
    }
}
