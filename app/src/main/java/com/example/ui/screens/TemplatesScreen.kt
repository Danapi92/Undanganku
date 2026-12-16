package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.InvitationCategory
import com.example.model.InvitationTemplate
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.example.model.TemplateStyleGroup
import com.example.render.InvitationCardPreview
import com.example.render.PanelOrnamentCanvas
import com.example.render.PreviewPageType
import com.example.render.isColorDark
import com.example.render.parseHexColor
import com.example.render.resolveFontFamily
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary

private enum class TemplateToneFilter(val label: String) {
    ALL("Semua Nuansa"),
    LIGHT("Terang (Siap Cetak)"),
    DARK("Gelap Mewah")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplatesScreen(
    favoriteIds: Set<String>,
    initialOnlyFavorites: Boolean = false,
    initialFolder: TemplateFolder? = null,
    onToggleFavorite: (String) -> Unit,
    onSelectTemplate: (InvitationTemplate) -> Unit,
    onOpenAiTemplatePicker: (TemplateFolder) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember(initialFolder) {
        mutableStateOf(initialFolder ?: TemplateFolder.TAHLIL)
    }
    var selectedCategory by remember { mutableStateOf<InvitationCategory?>(null) }
    var selectedStyleGroup by remember { mutableStateOf<TemplateStyleGroup?>(null) }
    var selectedTone by remember { mutableStateOf(TemplateToneFilter.ALL) }
    var onlyFavorites by remember(initialOnlyFavorites) { mutableStateOf(initialOnlyFavorites) }
    var previewTemplate by remember { mutableStateOf<InvitationTemplate?>(null) }

    val allTemplates = remember { TemplateCatalog.templates }
    val folderCounts = remember(allTemplates) {
        allTemplates.groupingBy { it.folder }.eachCount()
    }
    val folderTemplates = remember(selectedFolder, allTemplates) {
        allTemplates.filter { it.folder == selectedFolder }
    }
    val groupCounts = remember(folderTemplates) {
        folderTemplates.groupingBy { it.styleGroup }.eachCount()
    }
    val availableStyleGroups = remember(folderTemplates) {
        TemplateStyleGroup.entries.filter { g -> folderTemplates.any { it.styleGroup == g } }
    }
    val allowedCategories = remember(selectedFolder) {
        when (selectedFolder) {
            TemplateFolder.RAPAT_UMUM -> listOf(
                InvitationCategory.RAPAT_ORGANISASI,
                InvitationCategory.CUSTOM
            )
            else -> emptyList()
        }
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedCategory != null ||
        selectedStyleGroup != null ||
        selectedTone != TemplateToneFilter.ALL ||
        onlyFavorites

    val filteredTemplates = remember(
        searchQuery,
        selectedFolder,
        selectedCategory,
        selectedStyleGroup,
        selectedTone,
        onlyFavorites,
        favoriteIds
    ) {
        val q = searchQuery.trim()
        folderTemplates.filter { template ->
            val matchesFav = !onlyFavorites || favoriteIds.contains(template.id)
            val matchesCat = selectedCategory == null || template.recommendedCategories.contains(selectedCategory)
            val matchesGroup = selectedStyleGroup == null || template.styleGroup == selectedStyleGroup
            val isDarkBg = isColorDark(parseHexColor(template.bgColorHex, Color(0xFFFAF8F3)))
            val matchesTone = when {
                selectedFolder == TemplateFolder.DESA -> true
                selectedTone == TemplateToneFilter.ALL -> true
                selectedTone == TemplateToneFilter.LIGHT -> !isDarkBg
                else -> isDarkBg
            }
            val matchesQuery = q.isEmpty() ||
                template.name.contains(q, ignoreCase = true) ||
                template.folder.label.contains(q, ignoreCase = true) ||
                template.styleGroup.label.contains(q, ignoreCase = true) ||
                template.tagline.contains(q, ignoreCase = true) ||
                template.ornamentStyle.label.contains(q, ignoreCase = true) ||
                template.frameStyle.label.contains(q, ignoreCase = true) ||
                template.fontStyle.label.contains(q, ignoreCase = true) ||
                template.recommendedCategories.any {
                    it.label.contains(q, ignoreCase = true) || it.shortLabel.contains(q, ignoreCase = true)
                }
            matchesFav && matchesCat && matchesGroup && matchesTone && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedFolder.label} (${folderTemplates.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onOpenAiTemplatePicker(selectedFolder) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("templates_ai_pick_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Pilihkan", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
            }

            // Strictly Isolated 8 Folders Strip (500 Unique Templates, zero cross-category mixing)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TemplateFolder.entries, key = { it.id }) { folder ->
                    val (icon, accent) = when (folder) {
                        TemplateFolder.TAHLIL -> Icons.Rounded.Mosque to Color(0xFF6B4C1E)
                        TemplateFolder.WALIMATUL_URSY -> Icons.Rounded.Favorite to Color(0xFF7A1C2E)
                        TemplateFolder.KHITAN_AQIQAH -> Icons.Rounded.ChildCare to Color(0xFF0E6E78)
                        TemplateFolder.SYUKURAN -> Icons.Rounded.HomeWork to Color(0xFF8C5319)
                        TemplateFolder.MASJID -> Icons.Rounded.Mosque to EmeraldPrimary
                        TemplateFolder.DESA -> Icons.Rounded.AccountBalance to Color(0xFF1B365D)
                        TemplateFolder.KELUARGA -> Icons.Rounded.Cake to Color(0xFF9E3B63)
                        TemplateFolder.RAPAT_UMUM -> Icons.Rounded.Groups to Color(0xFF2D4C6E)
                    }
                    FolderPillCard(
                        title = folder.shortLabel,
                        count = folderCounts[folder] ?: 0,
                        selected = selectedFolder == folder,
                        icon = icon,
                        accent = accent,
                        onClick = {
                            selectedFolder = folder
                            selectedStyleGroup = null
                            selectedCategory = null
                            selectedTone = TemplateToneFilter.ALL
                        },
                        modifier = Modifier.testTag("folder_tab_${folder.id.lowercase()}")
                    )
                }
            }

            val (bannerBg, bannerFg, bannerText) = when (selectedFolder) {
                TemplateFolder.TAHLIL -> Triple(
                    Color(0xFFF6EFE2),
                    Color(0xFF4F3814),
                    "Folder Khusus Tahlil & Doa (120 Desain): Khidmat untuk Tahlil 3-1000 Hari, Pendak, Haul, Yasinan & Istighosah."
                )
                TemplateFolder.WALIMATUL_URSY -> Triple(
                    Color(0xFFF9ECEF),
                    Color(0xFF5D1422),
                    "Folder Khusus Walimatul Ursy (80 Desain): Akad nikah, resepsi, ngunduh mantu & tunangan bercorak bunga & klasik."
                )
                TemplateFolder.KHITAN_AQIQAH -> Triple(
                    Color(0xFFE7F5F7),
                    Color(0xFF0B4E56),
                    "Folder Khusus Khitan & Aqiqah (60 Desain): Walimatul khitan, pesta khitan anak, aqiqah & tasyakuran kelahiran."
                )
                TemplateFolder.SYUKURAN -> Triple(
                    Color(0xFFFAF0E4),
                    Color(0xFF63390E),
                    "Folder Khusus Syukuran & Haji (60 Desain): Rumah baru, walimatussafar haji/umroh, usaha baru, panen & mitoni."
                )
                TemplateFolder.MASJID -> Triple(
                    Color(0xFFE9F4ED),
                    Color(0xFF144534),
                    "Folder Khusus Masjid (50 Desain): Motif kubah & lentera taklim untuk Pengajian Akbar, Maulid, Isra Mi'raj & Rapat DKM."
                )
                TemplateFolder.DESA -> Triple(
                    Color(0xFFEBF0F7),
                    Color(0xFF162C4E),
                    "Folder Khusus Desa (40 Desain): Surat Undangan Resmi Pemerintah Desa Tenggong dengan Kop, Nomor, Perihal & TTD."
                )
                TemplateFolder.KELUARGA -> Triple(
                    Color(0xFFFAECF2),
                    Color(0xFF6B2442),
                    "Folder Ultah, Wisuda & Keluarga (50 Desain): Ulang tahun anak/dewasa, wisuda, reuni alumni, arisan & peresmian."
                )
                TemplateFolder.RAPAT_UMUM -> Triple(
                    Color(0xFFEEF3F8),
                    Color(0xFF1E3650),
                    "Folder Rapat, Komunitas & Custom (40 Desain): Rapat RT/warga, komite sekolah, rapat kantor, seminar & custom bebas."
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bannerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = bannerFg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        when (selectedFolder) {
                            TemplateFolder.TAHLIL -> "Cari tahlil: 40 Hari, 100 Hari, Haul, Batik, Emas..."
                            TemplateFolder.WALIMATUL_URSY -> "Cari corak walimah: Sakura, Mawar, Sage, Emas, Batik..."
                            TemplateFolder.KHITAN_AQIQAH -> "Cari khitan & aqiqah: Biru, Toska, Mint, Klasik..."
                            TemplateFolder.SYUKURAN -> "Cari syukuran: Haji, Umroh, Rumah Baru, Mitoni..."
                            TemplateFolder.MASJID -> "Cari undangan masjid: Pengajian, Maulid, DKM..."
                            TemplateFolder.DESA -> "Cari surat desa: Rapat, Musdes, RT/RW, HUT RI..."
                            TemplateFolder.KELUARGA -> "Cari acara keluarga: Ultah, Wisuda, Reuni, Arisan..."
                            TemplateFolder.RAPAT_UMUM -> "Cari rapat & custom: Sekolah, Kantor, Seminar, Warga..."
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_search_input")
            )

            // Row 1: Category + Favorites (Strictly scoped to active folder!)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !onlyFavorites && selectedCategory == null,
                        onClick = {
                            onlyFavorites = false
                            selectedCategory = null
                        },
                        label = { Text("Semua (${folderTemplates.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = !onlyFavorites },
                        label = { Text("Favorit (${folderTemplates.count { favoriteIds.contains(it.id) }})") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
                items(allowedCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.shortLabel) }
                    )
                }
            }

            // Row 2: Tone + Style Groups inside active folder (hidden for DESA since DESA is always official white letter)
            if (selectedFolder != TemplateFolder.DESA) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TemplateToneFilter.entries) { tone ->
                        if (tone != TemplateToneFilter.ALL || selectedTone != TemplateToneFilter.ALL) {
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = {
                                    selectedTone = if (selectedTone == tone) TemplateToneFilter.ALL else tone
                                },
                                label = { Text(tone.label) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                    if (availableStyleGroups.size > 1) {
                        item {
                            FilterChip(
                                selected = selectedStyleGroup == null,
                                onClick = { selectedStyleGroup = null },
                                label = { Text("Semua Gaya (${availableStyleGroups.size})") }
                            )
                        }
                        items(availableStyleGroups) { group ->
                            val count = groupCounts[group] ?: 0
                            FilterChip(
                                selected = selectedStyleGroup == group,
                                onClick = {
                                    selectedStyleGroup = if (selectedStyleGroup == group) null else group
                                },
                                label = { Text("${group.label} ($count)") }
                            )
                        }
                    }
                }
            }

            // Live results counter + Reset button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menampilkan ${filteredTemplates.size} dari ${folderTemplates.size} desain (${selectedFolder.shortLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasActiveFilter) {
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedCategory = null
                            selectedStyleGroup = null
                            selectedTone = TemplateToneFilter.ALL
                            onlyFavorites = false
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("template_reset_filters_button")
                    ) {
                        Text("Reset Filter")
                    }
                }
            }
        }

        if (filteredTemplates.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (onlyFavorites) {
                            "Belum ada template favorit di ${selectedFolder.label}. Ketuk ikon hati pada template untuk menyimpannya."
                        } else {
                            "Tidak ada template yang cocok dengan pencarian ini di ${selectedFolder.label}."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (hasActiveFilter) {
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedCategory = null
                                selectedStyleGroup = null
                                selectedTone = TemplateToneFilter.ALL
                                onlyFavorites = false
                            }
                        ) {
                            Text("Tampilkan Semua ${folderTemplates.size} Template")
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 166.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredTemplates, key = { it.id }) { template ->
                    TemplateGridCard(
                        template = template,
                        isFavorite = favoriteIds.contains(template.id),
                        onToggleFavorite = { onToggleFavorite(template.id) },
                        onPreview = { previewTemplate = template },
                        onUse = { onSelectTemplate(template) }
                    )
                }
            }
        }
    }

    previewTemplate?.let { tmpl ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val primaryCat = remember(tmpl, selectedCategory) {
            selectedCategory?.takeIf { tmpl.recommendedCategories.contains(it) }
                ?: tmpl.recommendedCategories.firstOrNull()
                ?: InvitationCategory.TAHLIL
        }
        val sampleProject = remember(tmpl, primaryCat) {
            TemplateCatalog.buildDefaultProject(
                category = primaryCat,
                subCategory = primaryCat.subCategories.first(),
                template = tmpl
            )
        }
        val isFav = favoriteIds.contains(tmpl.id)

        ModalBottomSheet(
            onDismissRequest = { previewTemplate = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tmpl.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tmpl.folder.label} • ${tmpl.tagline}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(tmpl.id) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favoritkan template",
                            tint = if (isFav) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = {}, label = { Text(tmpl.folder.shortLabel) })
                    AssistChip(onClick = {}, label = { Text(tmpl.frameStyle.label) })
                    AssistChip(onClick = {}, label = { Text(tmpl.ornamentStyle.label) })
                    AssistChip(onClick = {}, label = { Text(tmpl.fontStyle.label) })
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentAlignment = Alignment.Center
                ) {
                    InvitationCardPreview(
                        project = sampleProject,
                        pageType = PreviewPageType.UNIFIED_VERTICAL,
                        modifier = Modifier.fillMaxWidth(0.84f)
                    )
                }

                Button(
                    onClick = {
                        previewTemplate = null
                        onSelectTemplate(tmpl)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("template_preview_use_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pakai Template Ini", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun FolderPillCard(
    title: String,
    count: Int,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) Color.White else accent,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$count desain",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TemplateGridCard(
    template: InvitationTemplate,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPreview: () -> Unit,
    onUse: () -> Unit
) {
    val bg = parseHexColor(template.bgColorHex, Color(0xFFFAF8F3))
    val accent = parseHexColor(template.accentColorHex, ChampagneGold)
    val secondary = parseHexColor(template.secondaryColorHex, EmeraldPrimary)
    val ink = if (isColorDark(bg)) Color(0xFFFDF8EE) else parseHexColor(template.textColorHex, Color(0xFF1F1B16))
    val displayFont = remember(template.fontStyle) { resolveFontFamily(template.fontStyle.id) }
    val primaryCategory = template.recommendedCategories.firstOrNull() ?: InvitationCategory.TAHLIL
    val coverSampleTitle = remember(template.folder, primaryCategory) {
        when (template.folder) {
            TemplateFolder.TAHLIL -> "UNDANGAN\nTAHLIL"
            TemplateFolder.WALIMATUL_URSY -> "Undangan\nWalimatul Ursy"
            TemplateFolder.KHITAN_AQIQAH -> "WALIMATUL\nKHITAN"
            TemplateFolder.SYUKURAN -> "UNDANGAN\nSYUKURAN"
            TemplateFolder.MASJID -> "PENGAJIAN\nMASJID"
            TemplateFolder.DESA -> "UNDANGAN\nMUSDES"
            TemplateFolder.KELUARGA -> "UNDANGAN\nKELUARGA"
            TemplateFolder.RAPAT_UMUM -> when (primaryCategory) {
                InvitationCategory.RAPAT_ORGANISASI -> "UNDANGAN\nRAPAT"
                else -> "UNDANGAN\nACARA"
            }
        }
    }
    val usesArabicHeader = remember(template.folder) {
        when (template.folder) {
            TemplateFolder.TAHLIL,
            TemplateFolder.WALIMATUL_URSY,
            TemplateFolder.KHITAN_AQIQAH,
            TemplateFolder.SYUKURAN,
            TemplateFolder.MASJID -> true
            TemplateFolder.DESA,
            TemplateFolder.KELUARGA,
            TemplateFolder.RAPAT_UMUM -> false
        }
    }
    val topHeaderLabel = remember(template.folder) {
        when (template.folder) {
            TemplateFolder.DESA -> "PEMERINTAH DESA"
            TemplateFolder.MASJID -> "TAKMIR MASJID • بِسْمِ اللّٰهِ"
            TemplateFolder.KELUARGA -> "ACARA SPESIAL"
            TemplateFolder.RAPAT_UMUM -> "UNDANGAN RESMI"
            else -> "بِسْمِ اللّٰهِ"
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("template_card_${template.id}")
    ) {
        Column {
            if (template.folder == TemplateFolder.DESA) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(154.dp)
                        .background(Color.White)
                        .border(0.8.dp, Color(0xFFD5D8DC))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_logo_desa_tenggong),
                                    contentDescription = "Logo Desa Tenggong",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PEMERINTAH KAB. TULUNGAGUNG",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 6.2.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111111),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "KANTOR KEPALA DESA TENGGONG",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 6.8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF111111),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(Color(0xFF111111)))
                            Spacer(Modifier.height(1.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(Color(0xFF111111)))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                            Text(
                                text = "Nomor   : 003/Pem Des/VIII/2027",
                                fontFamily = FontFamily.Serif,
                                fontSize = 6.2.sp,
                                color = Color(0xFF111111),
                                maxLines = 1
                            )
                            Text(
                                text = "Perihal : ${template.name.removePrefix("Surat ")}",
                                fontFamily = FontFamily.Serif,
                                fontSize = 6.4.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Kepada Yth. ___________",
                                fontFamily = FontFamily.Serif,
                                fontSize = 6.4.sp,
                                color = Color(0xFF111111),
                                maxLines = 1
                            )
                            Text(
                                text = "Dengan hormat, mengharap kehadiran pada:",
                                fontFamily = FontFamily.Serif,
                                fontSize = 6.0.sp,
                                color = Color(0xFF333333),
                                maxLines = 1
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Kepala Desa Tenggong",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 5.8.sp,
                                    color = Color(0xFF111111)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tanda Tangan",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 5.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline,
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favoritkan template",
                            tint = if (isFavorite) Color(0xFFB3261E) else Color(0xFF1B365D),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(154.dp)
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = topHeaderLabel,
                            fontFamily = if (usesArabicHeader) AmiriArabicFamily else displayFont,
                            fontSize = if (template.folder == TemplateFolder.TAHLIL || template.folder == TemplateFolder.WALIMATUL_URSY || template.folder == TemplateFolder.KHITAN_AQIQAH || template.folder == TemplateFolder.SYUKURAN) 11.sp else 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = coverSampleTitle,
                            fontFamily = displayFont,
                            fontSize = 13.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .border(0.9.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Kepada Yth.",
                                    fontSize = 8.sp,
                                    color = ink.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.8f)
                                        .height(0.8.dp)
                                        .background(ink.copy(alpha = 0.45f))
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(0.5.dp, Color.White, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(secondary)
                        )
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favoritkan template",
                            tint = if (isFavorite) Color(0xFFB3261E) else accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${template.folder.shortLabel} • ${template.styleGroup.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Pratinjau ${template.name}",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onUse,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Pakai", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
