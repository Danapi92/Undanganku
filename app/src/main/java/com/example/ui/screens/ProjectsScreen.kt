package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.InvitationProject
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.RecipientMode
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.Color

@Composable
fun ProjectsScreen(
    invitationsState: UiState<List<InvitationProject>>,
    onEditProject: (InvitationProject) -> Unit,
    onPreviewProject: (InvitationProject) -> Unit,
    onDuplicateProject: (InvitationProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCreateFirst: () -> Unit,
    onCreateWithAi: () -> Unit = {},
    onEnhanceProjectWithAi: (InvitationProject) -> Unit = onEditProject
) {
    val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text("Undangan Saya & Riwayat", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Semua proyek undangan tersimpan aman. Edit kembali, lengkapi dengan AI, duplikasi, atau cetak ulang kapan saja.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onCreateWithAi,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("projects_create_with_ai_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buat Undangan Baru dengan AI", maxLines = 1)
        }
        Spacer(Modifier.height(12.dp))

        when (invitationsState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(invitationsState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val projects = invitationsState.data
                if (projects.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(56.dp))
                            Text("Belum Ada Proyek Tersimpan", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Buat undangan pertama Anda dan simpan di sini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onCreateFirst,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.height(48.dp).testTag("projects_create_first_button")
                            ) {
                                Text("Buat Undangan Baru")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(projects, key = { it.id }) { project ->
                            val updatedText = project.updatedAt?.toDate()?.let { dateFormatter.format(it) } ?: "Baru saja"
                            val recipientLabel = when (RecipientMode.fromId(project.recipientMode)) {
                                RecipientMode.BLANK -> "Kolom Kosong (Tulis Tangan)"
                                RecipientMode.BATCH -> "Massal (${project.batchRecipients.size} penerima)"
                                RecipientMode.SINGLE -> project.recipientName.ifBlank { "Penerima Tunggal" }
                            }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = project.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${project.subCategory} • ${project.eventDateText}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { onDuplicateProject(project) }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikasi")
                                            }
                                            IconButton(onClick = { onDeleteProject(project.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(PaperSize.fromId(project.paperSize).id) }
                                        )
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(LayoutMode.fromId(project.layoutMode).label.substringBefore(" ")) }
                                        )
                                        if (project.exportCount > 0) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Ekspor ${project.exportCount}x (${project.lastExportFormat})") }
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Penerima: $recipientLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ChampagneGold
                                    )
                                    Text(
                                        text = "Diperbarui: $updatedText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onEditProject(project) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(0.9f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit", maxLines = 1, softWrap = false)
                                        }
                                        OutlinedButton(
                                            onClick = { onEnhanceProjectWithAi(project) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1.1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = ChampagneGold)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Lengkapi AI", maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = { onPreviewProject(project) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldPrimary,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Cetak", maxLines = 1, softWrap = false)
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
}
