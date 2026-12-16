package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RecipientList
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.viewmodel.UiState
import java.io.BufferedReader
import java.io.InputStreamReader

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Color
import com.example.firebase.AiRecipientAssistResult
import com.example.ui.theme.SoftGoldTint
import com.example.viewmodel.AiRecipientUiState

@Composable
fun RecipientListsScreen(
    listsState: UiState<List<RecipientList>>,
    aiRecipientState: AiRecipientUiState,
    onAssistRecipients: (instruction: String, existing: List<String>, onResult: (AiRecipientAssistResult) -> Unit) -> Unit,
    onSaveList: (RecipientList, () -> Unit) -> Unit,
    onDeleteList: (String) -> Unit,
    onApplyToCurrentInvitation: (RecipientList) -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingList by remember { mutableStateOf<RecipientList?>(null) }
    var openAiDirectly by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    openAiDirectly = false
                    editingList = RecipientList(
                        name = "",
                        description = "",
                        recipients = listOf("Bapak Ahmad dan Keluarga", "Bapak Budi", "Ibu Siti")
                    )
                },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_recipient_list_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Buat Daftar Penerima")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text("Daftar Penerima Undangan", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Kelola puluhan hingga ratusan nama penerima untuk membuat undangan massal otomatis dalam satu PDF.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    openAiDirectly = true
                    editingList = RecipientList(
                        name = "",
                        description = "",
                        recipients = emptyList()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("recipients_ai_create_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Susun / Rapikan Daftar Tamu dengan AI", maxLines = 1)
            }
            Spacer(Modifier.height(12.dp))

            when (listsState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(listsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val lists = listsState.data
                    if (lists.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(54.dp))
                                Text("Belum Ada Daftar Penerima", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Tambahkan daftar tamu (misal: Warga RT 05 atau Keluarga Besar) untuk cetak massal.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        openAiDirectly = false
                                        editingList = RecipientList(
                                            name = "Daftar Tamu Baru",
                                            recipients = listOf("Bapak Ahmad", "Bapak Budi", "Ibu Siti", "Saudara Andi")
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Buat Daftar Pertama")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(lists, key = { it.id }) { list ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(list.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${list.recipients.size} nama penerima" +
                                                        if (list.description.isNotBlank()) " • ${list.description}" else "",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = {
                                                    clipboard.setText(AnnotatedString(list.recipients.joinToString("\n")))
                                                    onNotify("Daftar '${list.name}' disalin.")
                                                }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin daftar")
                                                }
                                                IconButton(onClick = {
                                                    openAiDirectly = false
                                                    editingList = list
                                                }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit daftar")
                                                }
                                                IconButton(onClick = { onDeleteList(list.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus daftar", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                        Text(
                                            text = list.recipients.take(5).joinToString(", ") +
                                                if (list.recipients.size > 5) ", +${list.recipients.size - 5} lainnya" else "",
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(
                                            onClick = { onApplyToCurrentInvitation(list) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldPrimary,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("Pakai untuk Undangan Massal")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingList?.let { current ->
        RecipientListEditorDialog(
            initial = current,
            aiRecipientState = aiRecipientState,
            focusAiPrompt = openAiDirectly,
            onAssistRecipients = onAssistRecipients,
            onDismiss = { editingList = null },
            onSave = { updated ->
                onSaveList(updated) { editingList = null }
            }
        )
    }
}

@Composable
fun RecipientListEditorDialog(
    initial: RecipientList,
    aiRecipientState: AiRecipientUiState = AiRecipientUiState.Idle,
    focusAiPrompt: Boolean = false,
    onAssistRecipients: (instruction: String, existing: List<String>, onResult: (AiRecipientAssistResult) -> Unit) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit,
    onSave: (RecipientList) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial.name) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var bulkText by remember(initial) { mutableStateOf(initial.recipients.joinToString("\n")) }
    var aiPrompt by remember(initial, focusAiPrompt) {
        mutableStateOf(
            if (focusAiPrompt && initial.recipients.isEmpty()) {
                "Buatkan 15 nama tamu warga RT 03 lengkap dengan sapaan Bapak/Ibu"
            } else ""
        )
    }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val lines = BufferedReader(InputStreamReader(stream)).readLines()
                        .flatMap { it.split(",", ";") }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    val existing = bulkText.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val merged = (existing + lines).distinct().take(200)
                    bulkText = merged.joinToString("\n")
                    importFeedback = "Berhasil mengimpor ${lines.size} nama."
                }
            } catch (e: Exception) {
                importFeedback = "Gagal membaca file: ${e.localizedMessage}"
            }
        }
    }

    val parsedCount = bulkText.lines().count { it.trim().isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Buat Daftar Penerima" else "Edit Daftar Penerima") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftGoldTint)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Asisten AI Daftar Tamu",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1F1B16)
                            )
                        }
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            label = { Text("Instruksi AI (buat atau rapikan daftar)") },
                            placeholder = { Text("Misal: Rapikan sapaan Bapak/Ibu, atau tambahkan 10 tamu...") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("recipient_ai_prompt_input")
                        )
                        Button(
                            onClick = {
                                val existing = bulkText.lines().map { it.trim() }.filter { it.isNotBlank() }
                                onAssistRecipients(aiPrompt, existing) { res ->
                                    if (name.isBlank() && res.suggestedListName.isNotBlank()) {
                                        name = res.suggestedListName
                                    }
                                    bulkText = res.recipients.joinToString("\n")
                                    importFeedback = res.summary
                                }
                            },
                            enabled = aiRecipientState !is AiRecipientUiState.Processing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("recipient_ai_submit_button")
                        ) {
                            if (aiRecipientState is AiRecipientUiState.Processing) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("AI Menyusun...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Susun / Rapikan dengan AI", maxLines = 1)
                            }
                        }
                        if (aiRecipientState is AiRecipientUiState.Error) {
                            Text(
                                text = aiRecipientState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Daftar (misal: Warga RT 05)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Keterangan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("text/plain", "text/csv", "text/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Daftar dari File (.txt / .csv)")
                }
                if (importFeedback != null) {
                    Text(importFeedback.orEmpty(), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
                OutlinedTextField(
                    value = bulkText,
                    onValueChange = { bulkText = it },
                    label = { Text("Daftar Nama (1 baris = 1 penerima, maks. 200)") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Total terdeteksi: $parsedCount penerima",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val names = bulkText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(200)
                    onSave(
                        initial.copy(
                            name = name.trim().ifBlank { "Daftar Tamu" },
                            description = description.trim(),
                            recipients = names
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                )
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
