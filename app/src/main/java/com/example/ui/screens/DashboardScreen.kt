package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.InvitationCategory
import com.example.model.InvitationProject
import com.example.model.InvitationTemplate
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.example.model.TemplateStyleGroup
import com.example.render.PanelOrnamentCanvas
import com.example.render.isColorDark
import com.example.render.parseHexColor
import com.example.render.resolveFontFamily
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SoftGoldTint
import com.example.viewmodel.UiState

data class QuickMenuAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: InvitationCategory,
    val defaultSubCategory: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    invitationsState: UiState<List<InvitationProject>>,
    favoriteIds: Set<String>,
    onCreateInvitation: (InvitationCategory, String, InvitationTemplate?) -> Unit,
    onOpenAiQuickCreate: (initialPrompt: String) -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenTemplates: (onlyFavorites: Boolean, initialFolder: TemplateFolder?) -> Unit,
    onOpenRecipients: () -> Unit,
    onOpenProjects: () -> Unit,
    onEditProject: (InvitationProject) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var showAllCategoriesSheet by remember { mutableStateOf(false) }

    val quickMenus = remember {
        listOf(
            QuickMenuAction("Pengajian Masjid", "Pengajian akbar, Maulid, DKM", Icons.Rounded.Mosque, InvitationCategory.MASJID, "Pengajian Akbar"),
            QuickMenuAction("Surat Undangan Desa", "Kop resmi Desa Tenggong A4", Icons.Rounded.AccountBalance, InvitationCategory.DESA, "Undangan Rapat Koordinasi"),
            QuickMenuAction("Undangan Tahlil", "3, 7, 40, 100, 1000 Hari, Haul", Icons.Rounded.Mosque, InvitationCategory.TAHLIL, "Tahlil 100 Hari"),
            QuickMenuAction("Undangan Syukuran", "Rumah baru, haji/umroh, mitoni", Icons.Rounded.HomeWork, InvitationCategory.SYUKURAN, "Syukuran Rumah Baru"),
            QuickMenuAction("Undangan Khitan", "Walimatul khitan & pesta", Icons.Rounded.Celebration, InvitationCategory.KHITAN, "Walimatul Khitan"),
            QuickMenuAction("Walimatul Ursy", "Akad nikah, resepsi & tunangan", Icons.Rounded.Favorite, InvitationCategory.PERNIKAHAN, "Walimatul Ursy"),
            QuickMenuAction("Undangan Aqiqah", "Kelahiran & syukuran anak", Icons.Rounded.ChildCare, InvitationCategory.KHITAN, "Aqiqah"),
            QuickMenuAction("Ultah & Keluarga", "Ulang tahun, wisuda, reuni", Icons.Rounded.Cake, InvitationCategory.KELUARGA, "Ulang Tahun"),
            QuickMenuAction("Rapat & Komunitas", "Rapat RT, sekolah, kantor", Icons.Rounded.Groups, InvitationCategory.RAPAT_ORGANISASI, "Rapat Warga / Paguyuban"),
            QuickMenuAction("Undangan Custom", "Bebas buat acara apa saja", Icons.Rounded.EventNote, InvitationCategory.CUSTOM, "Acara Khusus / Custom")
        )
    }

    val tahlilMilestones = listOf("Tahlil 3 Hari", "Tahlil 7 Hari", "Tahlil 40 Hari", "Tahlil 100 Hari", "Tahlil 1000 Hari", "Haul", "Yasinan")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "Banner Undangan Kita AI",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xF2FAF8F3),
                                        Color(0xDDF6EED7),
                                        Color(0x55FAF8F3)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(EmeraldPrimary)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFF5E19C),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "AI Design • Siap Cetak",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Buat Undangan Elegan\ndalam Hitungan Detik",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF1F1B16)
                        )
                        Text(
                            text = "Isi nama & tanggal, AI menyusun kata & desain lengkap dengan kotak penerima.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4A4137),
                            modifier = Modifier.fillMaxWidth(0.78f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAllCategoriesSheet = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_new_invitation_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buat Baru", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { onOpenAiQuickCreate("") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_hero_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buat Pakai AI", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // 1.5 AI Instant Creator & Missing-Part Fixer Card
        item {
            val aiQuickPrompts = remember {
                listOf(
                    "Acara Khitan" to "Undangan walimatul khitan putra kami hari Minggu jam 10.00 WIB di rumah",
                    "Tahlil 100 Hari" to "Undangan tahlil 100 hari malam Jumat ba'da Isya",
                    "Pengajian Masjid" to "Undangan pengajian akbar Masjid Nurul Huda peringatan Maulid Nabi",
                    "Surat Desa" to "Surat resmi rapat koordinasi perangkat Desa Tenggong hari Sabtu"
                )
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftGoldTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                            Text(
                                text = "Asisten AI Instan",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF1F1B16),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { onOpenAiQuickCreate("") },
                            modifier = Modifier.testTag("dashboard_ai_card_button")
                        ) {
                            Text("Ketik Bebas", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Kurang acara khitan, tahlil, rapat, atau belum sempat ngetik? Ketuk contoh di bawah atau ketik bebas, AI langsung membuatkan undangannya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A4137)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(aiQuickPrompts) { (label, prompt) ->
                            FilterChip(
                                selected = false,
                                onClick = { onOpenAiQuickCreate(prompt) },
                                label = { Text(label, color = Color(0xFF1F1B16)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Tahlil Shortcut Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pintasan Cepat Tahlil & Doa",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tahlilMilestones) { milestone ->
                        FilterChip(
                            selected = false,
                            onClick = { onCreateInvitation(InvitationCategory.TAHLIL, milestone, null) },
                            label = { Text(milestone) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Mosque, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }
        }

        // 2.5 Dedicated Isolated Template Folders (8 Folders = 500 Templates)
        item {
            val allTemplates = remember { TemplateCatalog.templates }
            val folderCounts = remember(allTemplates) {
                allTemplates.groupingBy { it.folder }.eachCount()
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Folder Template Khusus (${allTemplates.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onOpenTemplates(false, TemplateFolder.TAHLIL) }) {
                        Text("Buka Semua")
                    }
                }
                TemplateFolder.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { folder ->
                            val count = folderCounts[folder] ?: 0
                            val (icon, accent, container) = when (folder) {
                                TemplateFolder.TAHLIL -> Triple(Icons.Rounded.Mosque, Color(0xFF6B4C1E), Color(0xFFF6EFE2))
                                TemplateFolder.WALIMATUL_URSY -> Triple(Icons.Rounded.Favorite, Color(0xFF7A1C2E), Color(0xFFF9ECEF))
                                TemplateFolder.KHITAN_AQIQAH -> Triple(Icons.Rounded.ChildCare, Color(0xFF0E6E78), Color(0xFFE7F5F7))
                                TemplateFolder.SYUKURAN -> Triple(Icons.Rounded.HomeWork, Color(0xFF8C5319), Color(0xFFFAF0E4))
                                TemplateFolder.MASJID -> Triple(Icons.Rounded.Mosque, EmeraldPrimary, Color(0xFFEAF4EE))
                                TemplateFolder.DESA -> Triple(Icons.Rounded.AccountBalance, Color(0xFF1B365D), Color(0xFFEBF0F7))
                                TemplateFolder.KELUARGA -> Triple(Icons.Rounded.Cake, Color(0xFF9E3B63), Color(0xFFFAECF2))
                                TemplateFolder.RAPAT_UMUM -> Triple(Icons.Rounded.Groups, Color(0xFF2D4C6E), Color(0xFFEEF3F8))
                            }
                            SpecialFolderCard(
                                title = folder.shortLabel,
                                subtitle = if (folder == TemplateFolder.DESA) "$count surat Kop Desa" else "$count desain terpisah",
                                icon = icon,
                                accentColor = accent,
                                containerColor = container,
                                onClick = { onOpenTemplates(false, folder) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_folder_${folder.id.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 3. Main Menu Grid (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Menu Kategori Utama",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { showAllCategoriesSheet = true }) {
                        Text("Semua Kategori")
                    }
                }

                quickMenus.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            CategoryQuickCard(
                                action = item,
                                onClick = { onCreateInvitation(item.category, item.defaultSubCategory, null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Utility shortcuts row: Daftar Penerima, Template Favorit, Undangan Saya, Semua Kategori
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UtilityQuickTile(
                        title = "Daftar Penerima",
                        subtitle = "Undangan massal",
                        icon = Icons.Rounded.Groups,
                        onClick = onOpenRecipients,
                        modifier = Modifier.weight(1f).testTag("dashboard_recipients_button")
                    )
                    UtilityQuickTile(
                        title = "Template Favorit",
                        subtitle = "${favoriteIds.size} tersimpan",
                        icon = Icons.Rounded.Favorite,
                        onClick = { onOpenTemplates(true, null) },
                        modifier = Modifier.weight(1f).testTag("dashboard_favorites_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UtilityQuickTile(
                        title = "Undangan Saya",
                        subtitle = "Proyek & riwayat",
                        icon = Icons.Rounded.FolderSpecial,
                        onClick = onOpenProjects,
                        modifier = Modifier.weight(1f).testTag("dashboard_projects_button")
                    )
                    UtilityQuickTile(
                        title = "Semua Kategori",
                        subtitle = "50+ jenis acara",
                        icon = Icons.Rounded.GridView,
                        onClick = { showAllCategoriesSheet = true },
                        modifier = Modifier.weight(1f).testTag("dashboard_all_categories_button")
                    )
                }
            }
        }

        // 4. Showcase Template Cards (Representative template per folder)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val allTemplates = remember { TemplateCatalog.templates }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inspirasi Desain Pilihan",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onOpenTemplates(false, TemplateFolder.TAHLIL) }) {
                        Text("Lihat ${allTemplates.size} Template")
                    }
                }
                val showcaseTemplates = remember(allTemplates) {
                    TemplateFolder.entries.mapNotNull { folder ->
                        allTemplates.firstOrNull { it.folder == folder }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(showcaseTemplates.distinctBy { it.id }, key = { it.id }) { template ->
                        DashboardTemplateMiniCard(
                            template = template,
                            isFavorite = favoriteIds.contains(template.id),
                            onToggleFavorite = { onToggleFavorite(template.id) },
                            onUseTemplate = {
                                val cat = template.recommendedCategories.firstOrNull() ?: InvitationCategory.TAHLIL
                                onCreateInvitation(cat, cat.subCategories.first(), template)
                            }
                        )
                    }
                }
            }
        }

        // 5. Recent Projects
        if (invitationsState is UiState.Success && invitationsState.data.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lanjutkan Proyek Terakhir",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(onClick = onOpenProjects) {
                            Text("Semua")
                        }
                    }
                    invitationsState.data.take(3).forEach { proj ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditProject(proj) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${proj.subCategory} • ${proj.eventDateText}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Buka proyek",
                                    tint = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllCategoriesSheet) {
        ModalBottomSheet(onDismissRequest = { showAllCategoriesSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pilih Kategori & Jenis Acara",
                    style = MaterialTheme.typography.headlineMedium
                )
                LazyColumn(
                    modifier = Modifier.height(440.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(InvitationCategory.entries) { cat ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.titleMedium)
                                Text(cat.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(cat.subCategories) { sub ->
                                        OutlinedButton(
                                            onClick = {
                                                showAllCategoriesSheet = false
                                                onCreateInvitation(cat, sub, null)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(sub, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CategoryQuickCard(
    action: QuickMenuAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftGoldTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.title,
                    tint = ChampagneGold
                )
            }
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = action.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UtilityQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = title, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SpecialFolderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF3E3A35),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DashboardTemplateMiniCard(
    template: InvitationTemplate,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onUseTemplate: () -> Unit
) {
    val bg = parseHexColor(template.bgColorHex, Color(0xFFFAF8F3))
    val accent = parseHexColor(template.accentColorHex, ChampagneGold)
    val secondary = parseHexColor(template.secondaryColorHex, accent)
    val ink = if (isColorDark(bg)) Color(0xFFFDF8EE) else parseHexColor(template.textColorHex, Color(0xFF1F1B16))
    val displayFont = remember(template.fontStyle) { resolveFontFamily(template.fontStyle.id) }
    val miniHeading = when (template.folder) {
        TemplateFolder.TAHLIL -> "UNDANGAN\nTAHLIL"
        TemplateFolder.WALIMATUL_URSY -> "Undangan\nWalimah"
        TemplateFolder.KHITAN_AQIQAH -> "WALIMATUL\nKHITAN"
        TemplateFolder.SYUKURAN -> "UNDANGAN\nSYUKURAN"
        TemplateFolder.MASJID -> "PENGAJIAN\nMASJID"
        TemplateFolder.DESA -> "UNDANGAN\nMUSDES"
        TemplateFolder.KELUARGA -> "UNDANGAN\nKELUARGA"
        TemplateFolder.RAPAT_UMUM -> "UNDANGAN\nRAPAT"
    }
    val usesArabicHeader = when (template.folder) {
        TemplateFolder.TAHLIL,
        TemplateFolder.WALIMATUL_URSY,
        TemplateFolder.KHITAN_AQIQAH,
        TemplateFolder.SYUKURAN,
        TemplateFolder.MASJID -> true
        TemplateFolder.DESA,
        TemplateFolder.KELUARGA,
        TemplateFolder.RAPAT_UMUM -> false
    }
    val miniHeaderText = when (template.folder) {
        TemplateFolder.DESA -> "PEMERINTAH DESA"
        TemplateFolder.KELUARGA -> "ACARA SPESIAL"
        TemplateFolder.RAPAT_UMUM -> "RESMI & KOMUNITAS"
        else -> "بِسْمِ اللّٰهِ"
    }

    Card(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onUseTemplate),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .background(bg)
            ) {
                PanelOrnamentCanvas(
                    accentColor = accent,
                    secondaryColor = secondary,
                    frameStyle = template.frameStyle,
                    ornamentStyle = template.ornamentStyle,
                    isTopPanel = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = miniHeaderText,
                        fontFamily = if (usesArabicHeader) AmiriArabicFamily else displayFont,
                        fontSize = if (usesArabicHeader) 11.sp else 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = miniHeading,
                        fontFamily = displayFont,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        color = ink,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .border(0.9.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Kepada Yth.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ink
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (isFavorite) Color(0xFFB3261E) else accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.folder.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
