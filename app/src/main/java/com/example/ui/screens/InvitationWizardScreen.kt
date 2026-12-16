package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.model.FontStyleOption
import com.example.model.FrameStyle
import com.example.model.InvitationCategory
import com.example.model.InvitationLanguage
import com.example.model.InvitationProject
import com.example.model.LayoutMode
import com.example.model.OrnamentStyle
import com.example.model.PaperSize
import com.example.model.PhotoPlacement
import com.example.model.PhotoShape
import com.example.model.RecipientList
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.example.render.InvitationCardPreview
import com.example.render.InvitationExportRenderer
import com.example.render.parseHexColor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SoftGoldTint
import com.example.firebase.InvitationAiService
import com.example.ui.components.AiCompleteMissingSheet
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.AiCopyUiState
import com.example.viewmodel.UiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvitationWizardScreen(
    project: InvitationProject,
    aiState: AiCopyUiState,
    aiAssistState: AiAssistUiState = AiAssistUiState.Idle,
    initialOpenAiMissingSheet: Boolean = false,
    isSaving: Boolean,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    recipientListsState: UiState<List<RecipientList>>,
    onUpdateProject: ((InvitationProject) -> InvitationProject) -> Unit,
    onSwitchLanguage: (InvitationLanguage) -> Unit,
    onSetPaperSize: (PaperSize) -> Unit,
    onApplyTemplate: (com.example.model.InvitationTemplate) -> Unit,
    onGenerateAiCopy: (Boolean) -> Unit,
    onCompleteMissingWithAi: (instruction: String, applyRecommendedTemplate: Boolean, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onApplyRecipientList: (RecipientList) -> Unit,
    onSaveProject: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenAllTemplates: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAiCompleteSheet by remember(project.id, initialOpenAiMissingSheet) {
        mutableStateOf(initialOpenAiMissingSheet)
    }
    val isDesa = project.isDesaOfficialLetter()
    val tabs = if (isDesa) {
        listOf("1. Kop & Isi Surat", "2. Penerima & Logo", "3. Ukuran & Cetak")
    } else {
        listOf("1. Isi & AI", "2. Penerima & Foto", "3. Editor Desain")
    }

    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Editor Undangan", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAiCompleteSheet = true },
                        modifier = Modifier.testTag("wizard_top_ai_button")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Cek & Tambah Kekurangan dengan AI",
                            tint = ChampagneGold
                        )
                    }
                    IconButton(onClick = onSaveProject, enabled = !isSaving, modifier = Modifier.testTag("wizard_save_button")) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.Save, contentDescription = "Simpan Desain")
                    }
                    Button(
                        onClick = onOpenPreview,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp).testTag("wizard_preview_button")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lihat", maxLines = 1, softWrap = false)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }

            when (selectedTab) {
                0 -> EventAndAiTab(
                    project = project,
                    aiState = aiState,
                    onUpdateProject = onUpdateProject,
                    onSwitchLanguage = onSwitchLanguage,
                    onGenerateAiCopy = onGenerateAiCopy,
                    onOpenAiComplete = { showAiCompleteSheet = true }
                )
                1 -> RecipientAndPhotoTab(
                    project = project,
                    recipientListsState = recipientListsState,
                    onUpdateProject = onUpdateProject,
                    onApplyRecipientList = onApplyRecipientList
                )
                else -> DesignEditorTab(
                    project = project,
                    onUpdateProject = onUpdateProject,
                    onSetPaperSize = onSetPaperSize,
                    onApplyTemplate = onApplyTemplate,
                    onOpenAllTemplates = onOpenAllTemplates,
                    onOpenPreview = onOpenPreview
                )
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

@Composable
private fun EventAndAiTab(
    project: InvitationProject,
    aiState: AiCopyUiState,
    onUpdateProject: ((InvitationProject) -> InvitationProject) -> Unit,
    onSwitchLanguage: (InvitationLanguage) -> Unit,
    onGenerateAiCopy: (Boolean) -> Unit,
    onOpenAiComplete: () -> Unit
) {
    val detectedGaps = remember(project) { InvitationAiService.detectMissingParts(project) }
    val requiredGaps = remember(detectedGaps) { detectedGaps.filter { !it.isOptional } }
    val context = LocalContext.current
    val category = InvitationCategory.fromId(project.categoryId)
    val calendar = remember { Calendar.getInstance() }

    val openDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                val fmt = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))
                onUpdateProject { it.copy(eventDateText = fmt.format(calendar.time)) }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val openTimePicker = {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val formatted = String.format(Locale.US, "%02d.%02d WIB - Selesai", hour, minute)
                onUpdateProject { it.copy(eventTimeText = formatted) }
            },
            19, 0, true
        ).show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Banner Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftGoldTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                        Text(
                            text = "Asisten Penulis & Pelengkap AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1F1B16),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (requiredGaps.isNotEmpty()) {
                            "AI mendeteksi ${requiredGaps.size} bagian masih kurang (${requiredGaps.take(3).joinToString(", ") { it.label }}). Ketuk di bawah untuk melengkapi otomatis atau menambah acara khusus seperti acara khitan."
                        } else {
                            "Isi nama & tanggal, AI menyusun kalimat undangan santun sekaligus bisa menambahkan bagian yang kurang."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF3F352B)
                    )
                    Button(
                        onClick = onOpenAiComplete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wizard_ai_complete_missing_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cek & Tambah Kekurangan dengan AI", maxLines = 1)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onGenerateAiCopy(false) },
                            enabled = aiState !is AiCopyUiState.Generating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_generate_copy_button")
                        ) {
                            if (aiState is AiCopyUiState.Generating) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Menyusun...", maxLines = 1, softWrap = false)
                            } else {
                                Text("Susun Teks AI", maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = { onGenerateAiCopy(true) },
                            enabled = aiState !is AiCopyUiState.Generating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_generate_and_design_button")
                        ) {
                            Text("Teks + Desain AI", color = Color(0xFF1F1B16), maxLines = 1, softWrap = false)
                        }
                    }
                    when (aiState) {
                        is AiCopyUiState.Success -> Text(
                            text = "Rekomendasi desain AI: ${TemplateCatalog.findById(aiState.result.recommendedTemplateId).name} — ${aiState.result.recommendationReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                        is AiCopyUiState.Error -> Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Unit
                    }
                }
            }
        }

        // Category & Sub-category & Language
        item {
            Text("Kategori & Bahasa Undangan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InvitationCategory.entries) { cat ->
                    FilterChip(
                        selected = cat.id == project.categoryId,
                        onClick = {
                            if (cat.id != project.categoryId) {
                                val currentLang = InvitationLanguage.fromId(project.language)
                                val fresh = TemplateCatalog.buildDefaultProject(
                                    category = cat,
                                    subCategory = cat.subCategories.first(),
                                    language = currentLang
                                ).copy(id = project.id)
                                onUpdateProject { fresh }
                            }
                        },
                        label = { Text(cat.shortLabel) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(category.subCategories) { sub ->
                    FilterChip(
                        selected = sub == project.subCategory,
                        onClick = { onUpdateProject { it.copy(subCategory = sub) } },
                        label = { Text(sub) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InvitationLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = project.language == lang.id,
                        onClick = { onSwitchLanguage(lang) },
                        label = { Text(lang.label) }
                    )
                }
            }
        }

        // Dynamic Form Fields
        item {
            OutlinedTextField(
                value = project.title,
                onValueChange = { v -> onUpdateProject { it.copy(title = v) } },
                label = { Text("Judul Proyek (untuk daftar proyek)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.subCategory,
                onValueChange = { v -> onUpdateProject { it.copy(subCategory = v) } },
                label = {
                    Text(
                        if (category == InvitationCategory.DESA) "Perihal Surat"
                        else "Jenis Acara / Judul Besar Undangan"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (category == InvitationCategory.DESA) {
            item {
                val (kop1, kop2, kop3) = project.desaKopLines()
                Text("Kop Surat Resmi Desa", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = kop1,
                    onValueChange = { v -> onUpdateProject { it.withDesaKopLines(v, kop2, kop3) } },
                    label = { Text("Baris 1 Kop (Kabupaten)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = kop2,
                    onValueChange = { v -> onUpdateProject { it.withDesaKopLines(kop1, v, kop3) } },
                    label = { Text("Baris 2 Kop (Kecamatan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = kop3,
                    onValueChange = { v -> onUpdateProject { it.withDesaKopLines(kop1, kop2, v) } },
                    label = { Text("Baris 3 Kop (Kantor / Desa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.venueAddress,
                    onValueChange = { v -> onUpdateProject { it.copy(venueAddress = v) } },
                    label = { Text("Alamat Kop Surat (Jl. / Kec. / Kab.)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = project.tahlilDayLabel,
                        onValueChange = { v -> onUpdateProject { it.copy(tahlilDayLabel = v) } },
                        label = { Text("Nomor Surat") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = project.arabicOpening,
                        onValueChange = { v -> onUpdateProject { it.copy(arabicOpening = v) } },
                        label = { Text("Lampiran") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.arabicQuote,
                    onValueChange = { v -> onUpdateProject { it.copy(arabicQuote = v) } },
                    label = { Text("Kota & Tanggal Surat (Kanan Atas & TTD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else if (category == InvitationCategory.TAHLIL) {
            item {
                OutlinedTextField(
                    value = project.honoredPersonName,
                    onValueChange = { v -> onUpdateProject { it.copy(honoredPersonName = v) } },
                    label = { Text("Nama Almarhum / Almarhumah") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("honored_person_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = project.binBinti,
                        onValueChange = { v -> onUpdateProject { it.copy(binBinti = v) } },
                        label = { Text("Bin / Binti") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = project.tahlilDayLabel,
                        onValueChange = { v -> onUpdateProject { it.copy(tahlilDayLabel = v) } },
                        label = { Text("Ke-berapa Hari") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else if (category == InvitationCategory.PERNIKAHAN) {
            item {
                val p1 = project.couplePartnerOneName()
                val l1 = project.couplePartnerOneLineage()
                val p2 = project.couplePartnerTwoName()
                val l2 = project.couplePartnerTwoLineage()
                Text("Data Kedua Mempelai", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = p1,
                    onValueChange = { v ->
                        onUpdateProject { it.withCoupleDetails(v, l1, p2, l2) }
                    },
                    label = { Text("Nama Mempelai 1 (Wanita / Pertama)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("honored_person_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = l1,
                    onValueChange = { v ->
                        onUpdateProject { it.withCoupleDetails(p1, v, p2, l2) }
                    },
                    label = { Text("Putri / Putra dari (Orang Tua Mempelai 1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = p2,
                    onValueChange = { v ->
                        onUpdateProject { it.withCoupleDetails(p1, l1, v, l2) }
                    },
                    label = { Text("Nama Mempelai 2 (Pria / Kedua)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partner_two_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = l2,
                    onValueChange = { v ->
                        onUpdateProject { it.withCoupleDetails(p1, l1, p2, v) }
                    },
                    label = { Text("Putri / Putra dari (Orang Tua Mempelai 2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item {
                OutlinedTextField(
                    value = project.honoredPersonName,
                    onValueChange = { v -> onUpdateProject { it.copy(honoredPersonName = v) } },
                    label = {
                        Text(
                            when (category) {
                                InvitationCategory.MASJID -> "Penceramah / Mubaligh / Tema Pengajian"
                                InvitationCategory.KHITAN -> "Nama Anak yang Dikhitan / Diaqiqah"
                                InvitationCategory.SYUKURAN -> "Nama Calon Haji / Pemilik Hajat"
                                InvitationCategory.KELUARGA -> "Nama yang Berulang Tahun / Wisudawan / Acara"
                                InvitationCategory.RAPAT_ORGANISASI -> "Agenda Utama Rapat / Tema Kegiatan"
                                InvitationCategory.CUSTOM -> "Judul / Tokoh Utama Acara"
                                else -> "Nama Tokoh Acara / Pemilik Hajat"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("honored_person_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.binBinti,
                    onValueChange = { v -> onUpdateProject { it.copy(binBinti = v) } },
                    label = {
                        Text(
                            when (category) {
                                InvitationCategory.MASJID -> "Jabatan / Keterangan (opsional)"
                                InvitationCategory.KHITAN -> "Putra / Putri dari Bapak & Ibu"
                                InvitationCategory.SYUKURAN -> "Keterangan Syukuran / Doa (opsional)"
                                InvitationCategory.KELUARGA -> "Keterangan (Usia / Gelar / Angkatan)"
                                InvitationCategory.RAPAT_ORGANISASI -> "Pembicara / Pimpinan Rapat (opsional)"
                                InvitationCategory.CUSTOM -> "Sub-judul / Keterangan (opsional)"
                                else -> "Keterangan Putra/Putri (opsional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            if (category != InvitationCategory.DESA) {
                OutlinedTextField(
                    value = project.hostFamilyName,
                    onValueChange = { v -> onUpdateProject { it.copy(hostFamilyName = v) } },
                    label = {
                        Text(
                            when (category) {
                                InvitationCategory.MASJID -> "Nama Masjid / Takmir / DKM"
                                InvitationCategory.PERNIKAHAN -> "Keluarga Pemilik Hajat (Kiri Atas & Hormat Kami)"
                                InvitationCategory.RAPAT_ORGANISASI -> "Nama Panitia / Organisasi / Lembaga / RT"
                                InvitationCategory.CUSTOM -> "Nama Penyelenggara / Tuan Rumah"
                                else -> "Nama Keluarga / Pengirim Undangan"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = project.eventDateText,
                    onValueChange = { v -> onUpdateProject { it.copy(eventDateText = v) } },
                    label = { Text("Hari & Tanggal") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = openDatePicker,
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pilih Tanggal")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = project.eventTimeText,
                    onValueChange = { v -> onUpdateProject { it.copy(eventTimeText = v) } },
                    label = { Text("Waktu / Jam Acara") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = openTimePicker,
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "Pilih Jam")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.venueName,
                onValueChange = { v -> onUpdateProject { it.copy(venueName = v) } },
                label = { Text("Tempat Acara") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.eventAgendaText,
                onValueChange = { v -> onUpdateProject { it.copy(eventAgendaText = v.take(200)) } },
                label = { Text("Acara (Opsional, tampil baris 'Acara :' di jadwal)") },
                placeholder = { Text("Misal: Kumpulan Desa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("event_agenda_input")
            )
            if (category != InvitationCategory.DESA) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.venueAddress,
                    onValueChange = { v -> onUpdateProject { it.copy(venueAddress = v) } },
                    label = { Text("Alamat Lengkap") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Editable Text & Signer / Arabic
        item {
            Text(
                text = if (category == InvitationCategory.DESA) "Isi Surat & Penandatangan" else "Isi Teks Undangan (Dapat Diedit Manual)",
                style = MaterialTheme.typography.titleMedium
            )
            if (category != InvitationCategory.DESA) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = project.arabicOpening,
                    onValueChange = { v -> onUpdateProject { it.copy(arabicOpening = v) } },
                    label = { Text("Kaligrafi Pembuka (Basmalah)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (category == InvitationCategory.TAHLIL) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.arabicQuote,
                    onValueChange = { v -> onUpdateProject { it.copy(arabicQuote = v) } },
                    label = { Text("Kaligrafi Istirja (Inna Lillahi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.openingGreeting,
                onValueChange = { v -> onUpdateProject { it.copy(openingGreeting = v) } },
                label = { Text("Salam Pembuka") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.bodyText,
                onValueChange = { v -> onUpdateProject { it.copy(bodyText = v) } },
                label = { Text(if (category == InvitationCategory.DESA) "Paragraf Pembuka Surat" else "Kalimat Isi Undangan") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.prayerText,
                onValueChange = { v -> onUpdateProject { it.copy(prayerText = v) } },
                label = { Text(if (category == InvitationCategory.DESA) "Paragraf Keterangan / Imbauan" else "Doa / Harapan") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.closingText,
                onValueChange = { v -> onUpdateProject { it.copy(closingText = v) } },
                label = { Text(if (category == InvitationCategory.DESA) "Paragraf Penutup Surat" else "Ucapan Terima Kasih & Salam Penutup") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            if (category != InvitationCategory.DESA) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.additionalNotes,
                    onValueChange = { v -> onUpdateProject { it.copy(additionalNotes = v) } },
                    label = {
                        Text(
                            if (category == InvitationCategory.PERNIKAHAN) {
                                "Catatan Kecil Bawah Kotak Penerima (Kanan Atas)"
                            } else {
                                "Catatan Tambahan (Dresscode / Perlengkapan / Kontak)"
                            }
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (category == InvitationCategory.DESA) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.binBinti,
                    onValueChange = { v -> onUpdateProject { it.copy(binBinti = v) } },
                    label = { Text("Jabatan Penandatangan (misal: Kepala Desa Tenggong)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = project.honoredPersonName,
                    onValueChange = { v -> onUpdateProject { it.copy(honoredPersonName = v) } },
                    label = { Text("Nama Penandatangan (Kepala Desa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("honored_person_input")
                )
            }
        }
    }
}

@Composable
private fun RecipientAndPhotoTab(
    project: InvitationProject,
    recipientListsState: UiState<List<RecipientList>>,
    onUpdateProject: ((InvitationProject) -> InvitationProject) -> Unit,
    onApplyRecipientList: (RecipientList) -> Unit
) {
    val context = LocalContext.current
    var newBatchName by remember { mutableStateOf("") }
    var bulkPasteText by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateProject { it.copy(photoUri = uri.toString()) }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            onUpdateProject { it.copy(photoUri = pendingCameraUri.toString()) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Kolom Nama Penerima Undangan", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Pilih nama penerima tunggal, kotak kosong untuk ditulis tangan saat cetak, atau undangan massal untuk banyak tamu sekaligus.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecipientMode.entries.forEach { mode ->
                    FilterChip(
                        selected = project.recipientMode == mode.id,
                        onClick = { onUpdateProject { it.copy(recipientMode = mode.id) } },
                        label = {
                            Text(
                                when (mode) {
                                    RecipientMode.BLANK -> "Kosong (Garis Tulis)"
                                    RecipientMode.SINGLE -> "Ketik Nama"
                                    RecipientMode.BATCH -> "Massal (${project.batchRecipients.size})"
                                }
                            )
                        }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = project.recipientPrefix,
                onValueChange = { v -> onUpdateProject { it.copy(recipientPrefix = v) } },
                label = { Text("Sapaan Atas (Kepada yang Terhormat)") },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = project.recipientSuffix,
                onValueChange = { v -> onUpdateProject { it.copy(recipientSuffix = v) } },
                label = { Text("Keterangan Bawah (misal: Di Tempat)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (RecipientMode.fromId(project.recipientMode)) {
            RecipientMode.SINGLE -> item {
                OutlinedTextField(
                    value = project.recipientName,
                    onValueChange = { v -> onUpdateProject { it.copy(recipientName = v) } },
                    label = { Text("Nama Penerima Undangan (Orang / Keluarga / Grup)") },
                    placeholder = { Text("Kosongkan jika ingin tulis manual, atau ketik nama tamu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("recipient_name_input")
                )
            }
            RecipientMode.BLANK -> item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SoftGoldTint),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Mode Kolom Kosong aktif: bagian 'Kepada yang Terhormat' dikosongkan dan hanya berisi garis rapi untuk ditulis tangan saat undangan dicetak.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            RecipientMode.BATCH -> {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newBatchName,
                            onValueChange = { newBatchName = it },
                            label = { Text("Tambah 1 Nama Penerima") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newBatchName.trim()
                                if (clean.isNotBlank()) {
                                    onUpdateProject {
                                        it.copy(batchRecipients = (it.batchRecipients + clean).take(200))
                                    }
                                    newBatchName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bulkPasteText,
                        onValueChange = { bulkPasteText = it },
                        label = { Text("Tempel Banyak Nama Sekaligus (1 baris = 1 nama)") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val lines = bulkPasteText.lines().map { it.trim() }.filter { it.isNotBlank() }
                            if (lines.isNotEmpty()) {
                                onUpdateProject {
                                    it.copy(batchRecipients = (it.batchRecipients + lines).distinct().take(200))
                                }
                                bulkPasteText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tambahkan Semua Baris ke Daftar Undangan")
                    }

                    if (recipientListsState is UiState.Success && recipientListsState.data.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Atau Pilih dari Daftar Penerima Tersimpan:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recipientListsState.data, key = { it.id }) { list ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onApplyRecipientList(list) },
                                    label = { Text("${list.name} (${list.recipients.size})") },
                                    leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }

                items(project.batchRecipients.withIndex().toList(), key = { "${it.index}_${it.value}" }) { (idx, name) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. $name", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                onUpdateProject {
                                    it.copy(batchRecipients = it.batchRecipients.filterIndexed { i, _ -> i != idx })
                                }
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus nama", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Photo / Logo Kop Section
        item {
            Spacer(Modifier.height(6.dp))
            if (project.isDesaOfficialLetter()) {
                Text("Logo Kop Surat Desa", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Secara bawaan memakai Logo Desa Tenggong. Anda dapat menampilkan, menyembunyikan, atau menggantinya dari galeri.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = project.desaShowsKopLogo(),
                        onClick = { onUpdateProject { it.copy(photoPlacement = PhotoPlacement.TOP_BADGE.id) } },
                        label = { Text("Tampilkan Logo Kop") }
                    )
                    FilterChip(
                        selected = !project.desaShowsKopLogo(),
                        onClick = { onUpdateProject { it.copy(photoPlacement = PhotoPlacement.NONE.id) } },
                        label = { Text("Sembunyikan Logo") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (project.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(project.photoUri),
                                contentDescription = "Logo Kustom Desa",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_desa_tenggong),
                                contentDescription = "Logo Desa Tenggong",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (project.photoUri.isBlank()) "Logo Resmi Desa Tenggong" else "Logo Kustom Terpasang",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (project.desaShowsKopLogo()) "Ditampilkan di kiri Kop Surat" else "Sedang disembunyikan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (project.photoUri.isNotBlank()) {
                            IconButton(onClick = { onUpdateProject { it.copy(photoUri = "") } }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Pakai logo Desa Tenggong lagi", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_gallery_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ganti Logo dari Galeri (Opsional)")
                }
            } else {
                Text("Upload Foto (Wajah Asli Terjaga)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Tambahkan foto keluarga, anak, atau almarhum/almarhumah dari galeri atau kamera tanpa mengubah wajah asli.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pick_gallery_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galeri HP")
                    }
                    OutlinedButton(
                        onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val photoFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("take_camera_photo_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kamera")
                    }
                }

                if (project.photoUri.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(project.photoUri),
                                    contentDescription = "Foto terpilih",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Foto Terpasang", style = MaterialTheme.typography.titleMedium)
                                    Text("Atur posisi, bentuk crop & ukuran", style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { onUpdateProject { it.copy(photoUri = "") } }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus foto", tint = MaterialTheme.colorScheme.error)
                                }
                            }

                            Text("Posisi Foto", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PhotoPlacement.entries) { placement ->
                                    FilterChip(
                                        selected = project.photoPlacement == placement.id,
                                        onClick = { onUpdateProject { it.copy(photoPlacement = placement.id) } },
                                        label = { Text(placement.label) }
                                    )
                                }
                            }

                            Text("Bentuk Bingkai Crop", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PhotoShape.entries) { shape ->
                                    FilterChip(
                                        selected = project.photoShape == shape.id,
                                        onClick = { onUpdateProject { it.copy(photoShape = shape.id) } },
                                        label = { Text(shape.label) }
                                    )
                                }
                            }

                            Text("Ukuran Foto (${(project.photoScale * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = project.photoScale.toFloat(),
                                onValueChange = { v -> onUpdateProject { it.copy(photoScale = v.toDouble()) } },
                                valueRange = 0.6f..1.4f
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesignEditorTab(
    project: InvitationProject,
    onUpdateProject: ((InvitationProject) -> InvitationProject) -> Unit,
    onSetPaperSize: (PaperSize) -> Unit,
    onApplyTemplate: (com.example.model.InvitationTemplate) -> Unit,
    onOpenAllTemplates: () -> Unit,
    onOpenPreview: () -> Unit
) {
    val bgSwatches = listOf("#FAF8F3", "#FFFFFF", "#F5EFE0", "#F4F8F5", "#F4F8FC", "#FDF8F6", "#1B4332", "#5A1321", "#13293D")
    val accentSwatches = listOf("#B8860B", "#C59B27", "#1B4332", "#7A1C2E", "#1B4965", "#6F4E23", "#2B2B2B", "#E6C25A")
    val isDesa = project.isDesaOfficialLetter()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live mini preview
        item {
            val previewType = if (isDesa) {
                com.example.render.PreviewPageType.SINGLE
            } else {
                InvitationExportRenderer.resolveSinglePageType(LayoutMode.fromId(project.layoutMode))
            }
            val isWidePreview = !isDesa && (
                previewType == com.example.render.PreviewPageType.TWO_UP_SHEET ||
                    previewType == com.example.render.PreviewPageType.UNIFIED_SIDE_BY_SIDE
                )
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                InvitationCardPreview(
                    project = project,
                    pageType = previewType,
                    modifier = Modifier.fillMaxWidth(if (isWidePreview) 1f else 0.76f)
                )
            }
        }

        if (isDesa) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEBF0F7))
                ) {
                    Text(
                        text = "Format Surat Resmi Pemerintah Desa: kertas putih formal dengan Kop Surat Desa Tenggong, garis ganda, Nomor/Lampiran/Perihal, penerima kiri, jadwal, dan tanda tangan kanan bawah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF162C4E),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            // Layout Mode
            item {
                Text("Format Halaman Undangan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LayoutMode.entries) { mode ->
                        FilterChip(
                            selected = project.layoutMode == mode.id,
                            onClick = { onUpdateProject { it.copy(layoutMode = mode.id) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Paper Size
        item {
            Text("Ukuran Kertas Cetak", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaperSize.entries) { size ->
                    FilterChip(
                        selected = project.paperSize == size.id,
                        onClick = { onSetPaperSize(size) },
                        label = { Text(size.label) }
                    )
                }
            }
            if (project.paperSize == PaperSize.CUSTOM.id) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = project.customWidthMm.toString(),
                        onValueChange = { v ->
                            val num = v.filter { it.isDigit() }.toIntOrNull()
                            if (num != null) onUpdateProject { it.copy(customWidthMm = num.coerceIn(50, 500)) }
                        },
                        label = { Text("Lebar (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = project.customHeightMm.toString(),
                        onValueChange = { v ->
                            val num = v.filter { it.isDigit() }.toIntOrNull()
                            if (num != null) onUpdateProject { it.copy(customHeightMm = num.coerceIn(50, 500)) }
                        },
                        label = { Text("Tinggi (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Template Switcher (Strictly isolated to the active category's folder!)
        item {
            val activeCategory = InvitationCategory.fromId(project.categoryId)
            val targetFolder = activeCategory.folder()
            val folderTemplatesAll = remember(targetFolder) {
                TemplateCatalog.templatesInFolder(targetFolder)
            }
            val quickTemplates = remember(project.categoryId, project.templateId) {
                folderTemplatesAll
                    .sortedWith(
                        compareByDescending<com.example.model.InvitationTemplate> { it.id == project.templateId }
                            .thenByDescending { it.recommendedCategories.contains(activeCategory) }
                    )
                    .take(30)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${targetFolder.shortLabel} (${folderTemplatesAll.size} Desain)",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(onClick = onOpenAllTemplates) {
                    Text("Buka Folder")
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTemplates, key = { it.id }) { tmpl ->
                    FilterChip(
                        selected = project.templateId == tmpl.id,
                        onClick = { onApplyTemplate(tmpl) },
                        label = { Text(tmpl.name) }
                    )
                }
            }
        }

        if (!isDesa) {
            // Colors
            item {
                Text("Warna Latar Undangan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(bgSwatches) { hex ->
                        val selected = project.bgColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, Color.White))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) EmeraldPrimary else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { onUpdateProject { it.copy(bgColorHex = hex) } }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Warna Aksen / Bingkai", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accentSwatches) { hex ->
                        val selected = project.accentColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, ChampagneGold))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) EmeraldPrimary else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { onUpdateProject { it.copy(accentColorHex = hex) } }
                        )
                    }
                }
            }
        }

        // Typography, Size, Frame & Ornaments
        item {
            if (!isDesa) {
                Text("Jenis & Ukuran Huruf", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FontStyleOption.entries) { f ->
                        FilterChip(
                            selected = project.fontStyle == f.id,
                            onClick = { onUpdateProject { it.copy(fontStyle = f.id) } },
                            label = { Text(f.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Text("Skala Huruf: ${(project.fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = project.fontScale.toFloat().coerceIn(0.8f, 1.18f),
                onValueChange = { v -> onUpdateProject { it.copy(fontScale = v.toDouble()) } },
                valueRange = 0.8f..1.18f
            )

            if (!isDesa) {
                Spacer(Modifier.height(8.dp))
                Text("Gaya Bingkai & Ornamen", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FrameStyle.entries) { frame ->
                        FilterChip(
                            selected = project.frameStyle == frame.id,
                            onClick = { onUpdateProject { it.copy(frameStyle = frame.id) } },
                            label = { Text(frame.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrnamentStyle.entries) { orn ->
                        FilterChip(
                            selected = project.ornamentStyle == orn.id,
                            onClick = { onUpdateProject { it.copy(ornamentStyle = orn.id) } },
                            label = { Text(orn.label) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onOpenPreview,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Lihat Desain & Ekspor HD / PDF / DOCX", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
