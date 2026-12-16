package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.InvitationAiService
import com.example.model.InvitationProject
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SoftGoldTint
import com.example.viewmodel.AiAssistUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiCompleteMissingSheet(
    project: InvitationProject,
    aiAssistState: AiAssistUiState,
    onSubmit: (instruction: String, applyRecommendedTemplate: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var instruction by remember(project.id) { mutableStateOf("") }
    var applyTemplate by remember { mutableStateOf(false) }

    val detectedGaps = remember(project) { InvitationAiService.detectMissingParts(project) }
    val requiredGaps = remember(detectedGaps) { detectedGaps.filter { !it.isOptional } }

    val quickSuggestions = remember {
        listOf(
            "Tambahkan Acara : Kumpulan Desa",
            "Tambahkan acara khitan",
            "Tambahkan turut mengundang",
            "Lengkapi semua kekurangan yang ada",
            "Tambahkan doa & catatan penting",
            "Tambahkan acara tasyakuran & ramah tamah",
            "Perhalus bahasa lebih santun"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                Column {
                    Text(
                        text = "AI Cek & Tambah Kekurangan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "AI memeriksa bagian yang kosong atau menambahkan acara/detail yang kurang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live gap audit box
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (requiredGaps.isEmpty()) Color(0xFFEAF4EE) else SoftGoldTint
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (requiredGaps.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (requiredGaps.isEmpty()) EmeraldPrimary else Color(0xFF8C5319),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (requiredGaps.isEmpty()) {
                                "Kolom utama sudah terisi (${detectedGaps.size} catatan opsional)"
                            } else {
                                "Terdeteksi ${requiredGaps.size} bagian masih kurang:"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF1F1B16)
                        )
                    }
                    if (detectedGaps.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            detectedGaps.take(6).forEach { gap ->
                                Text(
                                    text = "• ${gap.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF3F352B)
                                )
                            }
                        }
                    }
                }
            }

            Text("Pilih Cepat atau Ketik Kekurangan:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickSuggestions) { chipText ->
                    FilterChip(
                        selected = instruction.equals(chipText, ignoreCase = true),
                        onClick = { instruction = chipText },
                        label = { Text(chipText) }
                    )
                }
            }

            OutlinedTextField(
                value = instruction,
                onValueChange = { instruction = it },
                label = { Text("Kurang apa? (misal: Tambahkan Acara : Kumpulan Desa)") },
                placeholder = {
                    Text("Contoh: Tambahkan acara saja: kumpulan Desa (AI tidak mengubah tanggal/tempat lain)")
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_missing_instruction_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sesuaikan desain template jika kategori berubah",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = applyTemplate,
                    onCheckedChange = { applyTemplate = it }
                )
            }

            when (aiAssistState) {
                is AiAssistUiState.Success -> Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF4EE))
                ) {
                    Text(
                        text = "Selesai: ${aiAssistState.result.addedSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF144534),
                        modifier = Modifier.padding(12.dp)
                    )
                }
                is AiAssistUiState.Error -> Text(
                    text = aiAssistState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp)
                ) {
                    Text("Tutup", maxLines = 1)
                }
                Button(
                    onClick = { onSubmit(instruction, applyTemplate) },
                    enabled = aiAssistState !is AiAssistUiState.Processing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("ai_complete_submit_button")
                ) {
                    if (aiAssistState is AiAssistUiState.Processing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Melengkapi...", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambahkan dengan AI", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiQuickCreateSheet(
    title: String = "Buat Undangan Otomatis dengan AI",
    subtitle: String = "Ceritakan acara Anda (misal acara khitan, tahlil, rapat RT, nikah, atau pengajian). AI otomatis memilih folder, template, dan melengkapi seluruh teksnya.",
    initialPrompt: String = "",
    aiAssistState: AiAssistUiState,
    onSubmit: (prompt: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var promptText by remember(initialPrompt) { mutableStateOf(initialPrompt) }

    val starterPrompts = remember {
        listOf(
            "Undangan walimatul khitan putra kami Muhammad Rayyan hari Minggu 10.00 WIB di rumah",
            "Undangan tahlil 100 hari Alm. H. Ahmad malam Jumat ba'da Isya",
            "Undangan pengajian akbar Masjid Nurul Huda peringatan Maulid Nabi",
            "Surat resmi rapat koordinasi karang taruna Desa Tenggong hari Sabtu",
            "Undangan ulang tahun anak ke-5 Zahra tema ceria hari Sabtu sore",
            "Undangan rapat warga RT 04 membahas kerja bakti dan iuran warga"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Contoh Cepat (Ketuk untuk pakai):", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(starterPrompts) { sample ->
                    FilterChip(
                        selected = promptText == sample,
                        onClick = { promptText = sample },
                        label = {
                            Text(
                                text = sample.take(36) + if (sample.length > 36) "..." else ""
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("Ceritakan undangan yang ingin dibuat") },
                placeholder = {
                    Text("Contoh: Undangan khitan anak saya Ahmad hari Minggu jam 09.00 di Jl. Melati No. 5")
                },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_quick_create_input")
            )

            if (aiAssistState is AiAssistUiState.Error) {
                Text(
                    text = aiAssistState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = { onSubmit(promptText) },
                enabled = promptText.isNotBlank() && aiAssistState !is AiAssistUiState.Processing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ai_quick_create_submit_button")
            ) {
                if (aiAssistState is AiAssistUiState.Processing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("AI Sedang Membuat Undangan...", maxLines = 1)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buatkan Undangan Lengkap dengan AI", maxLines = 1)
                }
            }
        }
    }
}
