package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class InvitationCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val subCategories: List<String>
) {
    TAHLIL(
        id = "TAHLIL",
        label = "Keagamaan & Tahlil",
        shortLabel = "Tahlil & Doa",
        description = "Tahlil 3-1000 hari, Pendak, Haul, Yasinan, Istighosah",
        subCategories = listOf(
            "Tahlil 3 Hari",
            "Tahlil 7 Hari",
            "Tahlil 40 Hari",
            "Tahlil 100 Hari",
            "Tahlil 1000 Hari",
            "Pendak 1 / 2",
            "Haul",
            "Doa Bersama",
            "Yasinan",
            "Istighosah",
            "Peringatan Meninggal Dunia"
        )
    ),
    PERNIKAHAN(
        id = "PERNIKAHAN",
        label = "Walimatul Ursy & Pernikahan",
        shortLabel = "Walimatul Ursy",
        description = "Walimatul ursy, akad nikah, resepsi, ngunduh mantu, tunangan",
        subCategories = listOf(
            "Walimatul Ursy",
            "Akad Nikah",
            "Resepsi Pernikahan",
            "Ngunduh Mantu",
            "Undangan Tunangan",
            "Pernikahan"
        )
    ),
    KHITAN(
        id = "KHITAN",
        label = "Khitan & Aqiqah",
        shortLabel = "Khitan & Aqiqah",
        description = "Walimatul khitan, khitanan anak, aqiqah & tasyakuran kelahiran",
        subCategories = listOf(
            "Walimatul Khitan",
            "Khitanan Anak",
            "Syukuran Khitan",
            "Undangan Pesta Khitan",
            "Aqiqah",
            "Tasyakuran Kelahiran Anak",
            "Marhabanan Bayi"
        )
    ),
    SYUKURAN(
        id = "SYUKURAN",
        label = "Syukuran & Selamatan",
        shortLabel = "Syukuran & Haji",
        description = "Rumah baru, walimatussafar haji/umroh, usaha, panen, mitoni",
        subCategories = listOf(
            "Syukuran Rumah Baru",
            "Walimatussafar Haji",
            "Syukuran Umroh",
            "Syukuran Usaha Baru",
            "Syukuran Panen",
            "Mitoni / 7 Bulanan",
            "Syukuran Kenaikan Jabatan",
            "Syukuran Keluarga"
        )
    ),
    MASJID(
        id = "MASJID",
        label = "Masjid & Pengajian",
        shortLabel = "Masjid",
        description = "Pengajian akbar, majelis taklim, Maulid, Isra Mi'raj, rapat DKM, buka bersama",
        subCategories = listOf(
            "Pengajian Akbar",
            "Pengajian Rutin",
            "Peringatan Maulid Nabi",
            "Peringatan Isra Mi'raj",
            "Halal Bihalal Masjid",
            "Rapat Takmir / DKM",
            "Buka Puasa Bersama",
            "Kajian Subuh / Tarawih",
            "Peringatan Nuzulul Qur'an",
            "Santunan Anak Yatim"
        )
    ),
    DESA(
        id = "DESA",
        label = "Surat Undangan Desa",
        shortLabel = "Undangan Desa",
        description = "Surat resmi Kop Pemerintah Desa: Rapat Koordinasi, Musdes, RT/RW, Kerja Bakti",
        subCategories = listOf(
            "Undangan Rapat Koordinasi",
            "Musyawarah Desa",
            "Rapat RT / RW",
            "Kerja Bakti Desa",
            "Peringatan HUT RI 17 Agustus",
            "Bersih Desa / Sedekah Bumi",
            "Rapat Karang Taruna",
            "Posyandu / PKK Desa",
            "Musrenbangdes",
            "Sosialisasi Warga"
        )
    ),
    KELUARGA(
        id = "KELUARGA",
        label = "Ulang Tahun, Wisuda & Keluarga",
        shortLabel = "Ultah & Keluarga",
        description = "Ulang tahun anak/dewasa, wisuda, reuni, arisan, halal bihalal keluarga",
        subCategories = listOf(
            "Ulang Tahun Anak",
            "Ulang Tahun",
            "Syukuran Wisuda",
            "Reuni Keluarga",
            "Reuni Alumni",
            "Arisan Keluarga",
            "Halal Bihalal Keluarga",
            "Peresmian Rumah",
            "Peresmian Usaha"
        )
    ),
    RAPAT_ORGANISASI(
        id = "RAPAT_ORGANISASI",
        label = "Rapat, Sekolah & Komunitas",
        shortLabel = "Rapat & Komunitas",
        description = "Rapat warga/RT, komite sekolah, rapat kantor, seminar & gathering komunitas",
        subCategories = listOf(
            "Rapat Warga / Paguyuban",
            "Rapat Komite Sekolah",
            "Rapat Kerja Kantor",
            "Undangan Seminar / Workshop",
            "Buka Bersama Komunitas",
            "Gathering / Pertemuan Rutin"
        )
    ),
    CUSTOM(
        id = "CUSTOM",
        label = "Undangan Custom / Bebas",
        shortLabel = "Custom Bebas",
        description = "Bebas buat undangan untuk acara apa saja sesuai kebutuhan Anda",
        subCategories = listOf("Acara Khusus / Custom")
    );

    fun folder(): TemplateFolder = when (this) {
        TAHLIL -> TemplateFolder.TAHLIL
        PERNIKAHAN -> TemplateFolder.WALIMATUL_URSY
        KHITAN -> TemplateFolder.KHITAN_AQIQAH
        SYUKURAN -> TemplateFolder.SYUKURAN
        MASJID -> TemplateFolder.MASJID
        DESA -> TemplateFolder.DESA
        KELUARGA -> TemplateFolder.KELUARGA
        RAPAT_ORGANISASI, CUSTOM -> TemplateFolder.RAPAT_UMUM
    }

    companion object {
        fun fromId(id: String): InvitationCategory =
            entries.firstOrNull { it.id == id } ?: TAHLIL
    }
}

enum class TemplateFolder(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    TAHLIL(
        id = "TAHLIL",
        label = "Folder Tahlil & Doa",
        shortLabel = "Tahlil & Doa",
        subtitle = "120 desain khidmat khusus tahlil 3-1000 hari, pendak, haul & yasinan"
    ),
    WALIMATUL_URSY(
        id = "WALIMATUL_URSY",
        label = "Folder Walimatul Ursy",
        shortLabel = "Walimatul Ursy",
        subtitle = "80 desain undangan nikah, akad, resepsi & tunangan bercorak elegan"
    ),
    KHITAN_AQIQAH(
        id = "KHITAN_AQIQAH",
        label = "Folder Khitan & Aqiqah",
        shortLabel = "Khitan & Aqiqah",
        subtitle = "60 desain khusus walimatul khitan, pesta khitan, aqiqah & kelahiran"
    ),
    SYUKURAN(
        id = "SYUKURAN",
        label = "Folder Syukuran & Haji",
        shortLabel = "Syukuran & Haji",
        subtitle = "60 desain syukuran rumah baru, haji/umroh, usaha, panen & mitoni"
    ),
    MASJID(
        id = "MASJID",
        label = "Folder Khusus Masjid",
        shortLabel = "Masjid & Pengajian",
        subtitle = "50 desain pengajian akbar, Maulid, Isra Mi'raj, tarawih & rapat DKM"
    ),
    DESA(
        id = "DESA",
        label = "Folder Khusus Desa",
        shortLabel = "Resmi Desa",
        subtitle = "40 format surat resmi Kop Desa: musdes, rapat RT/RW, kerja bakti & HUT RI"
    ),
    KELUARGA(
        id = "KELUARGA",
        label = "Folder Ultah, Wisuda & Keluarga",
        shortLabel = "Ultah & Keluarga",
        subtitle = "50 desain ceria & hangat untuk ultah, wisuda, reuni, arisan & peresmian"
    ),
    RAPAT_UMUM(
        id = "RAPAT_UMUM",
        label = "Folder Rapat, Komunitas & Custom",
        shortLabel = "Rapat & Custom",
        subtitle = "40 desain bersih & profesional untuk rapat kantor, sekolah, seminar & custom"
    )
}

enum class LayoutMode(val id: String, val label: String, val subtitle: String) {
    TWO_PAGE("TWO_PAGE", "2 Undangan Selembar (Siap Print)", "2 undangan utuh kiri & kanan pada 1 kertas lanskap siap potong"),
    SINGLE_PAGE("SINGLE_PAGE", "1 Bingkai Ringkas", "Semua informasi dalam 1 bingkai penuh siap cetak"),
    FOLDED("FOLDED", "2 Panel Berdampingan", "Panel kiri penerima & kanan isi dalam 1 lembar lanskap");

    companion object {
        fun fromId(id: String): LayoutMode = entries.firstOrNull { it.id == id } ?: TWO_PAGE
    }
}

enum class InvitationLanguage(val id: String, val label: String) {
    ID("ID", "Bahasa Indonesia"),
    JV("JV", "Bahasa Jawa (Krama)");

    companion object {
        fun fromId(id: String): InvitationLanguage = entries.firstOrNull { it.id == id } ?: ID
    }
}

enum class PaperSize(
    val id: String,
    val label: String,
    val widthMm: Int,
    val heightMm: Int
) {
    A4("A4", "A4 (210 × 297 mm)", 210, 297),
    A5("A5", "A5 (148 × 210 mm)", 148, 210),
    A6("A6", "A6 (105 × 148 mm)", 105, 148),
    CARD("CARD", "Kartu Undangan (150 × 210 mm)", 150, 210),
    CUSTOM("CUSTOM", "Ukuran Custom", 160, 220);

    companion object {
        fun fromId(id: String): PaperSize = entries.firstOrNull { it.id == id } ?: A5
    }
}

enum class RecipientMode(val id: String, val label: String, val description: String) {
    BLANK("BLANK", "Kosong (Garis Tulis Manual)", "Cetak kotak penerima kosong hanya bergaris untuk ditulis tangan saat print"),
    SINGLE("SINGLE", "Nama Penerima Tunggal", "Ketik nama penerima langsung di undangan"),
    BATCH("BATCH", "Undangan Massal (Banyak Nama)", "Buat otomatis puluhan/ratusan undangan beda nama");

    companion object {
        fun fromId(id: String): RecipientMode = entries.firstOrNull { it.id == id } ?: BLANK
    }
}

enum class TemplateStyleGroup(val label: String) {
    ISLAMIC_GOLD("Islamic Gold Luxury"),
    WHITE_GOLD("Minimalis Putih Emas"),
    ARABIC_CALLIGRAPHY("Motif Kaligrafi Arab"),
    FLORAL_ELEGANT("Floral Elegan"),
    ISLAMIC_GEOMETRIC("Motif Islami Geometris"),
    EMERALD_GOLD("Hijau Emerald Gold"),
    CREAM_VINTAGE("Cream Vintage"),
    MODERN_MINIMAL("Modern Minimalis"),
    BLUE_SILVER("Biru Silver"),
    MAROON_GOLD("Maroon Gold"),
    BATIK_INDONESIA("Motif Batik Indonesia"),
    CLASSIC_FLORAL("Motif Bunga Klasik"),
    MASJID_TAKLIM("Masjid & Majelis Taklim"),
    DESA_NUSANTARA("Resmi Desa & Nusantara"),
    WALIMATUL_URSY("Walimatul Ursy & Nikah"),
    KHITAN_CERIA("Khitan & Aqiqah"),
    SYUKURAN_BERKAH("Syukuran & Walimatussafar"),
    KELUARGA_ULTAH("Ulang Tahun, Wisuda & Keluarga"),
    RAPAT_RESMI("Rapat, Sekolah & Komunitas")
}

enum class OrnamentStyle(val id: String, val label: String) {
    ISLAMIC_ARCH("ISLAMIC_ARCH", "Kubah & Lengkung Islami"),
    GEOMETRIC_STAR("GEOMETRIC_STAR", "Bintang Geometris 8 Sudut"),
    FLORAL_CORNER("FLORAL_CORNER", "Ornamen Bunga Sudut"),
    FLORAL_WATERCOLOR("FLORAL_WATERCOLOR", "Corak Bunga Sudut Diagonal"),
    LEAF_WREATH("LEAF_WREATH", "Corak Sulur Daun Simetris"),
    ARABESQUE_CORNER("ARABESQUE_CORNER", "Corak Ukir Mandala & Mawar"),
    BATIK_KAWUNG("BATIK_KAWUNG", "Motif Batik Nusantara"),
    MINIMAL_LINE("MINIMAL_LINE", "Garis Klasik Minimalis"),
    ROYAL_CREST("ROYAL_CREST", "Medalion Mahkota Emas"),
    KUBAH_MASJID("KUBAH_MASJID", "Kubah & Bulan Sabit Masjid"),
    EMBLEM_DESA("EMBLEM_DESA", "Lencana Resmi Lembaga / Desa");

    companion object {
        fun fromId(id: String): OrnamentStyle = entries.firstOrNull { it.id == id } ?: ISLAMIC_ARCH
    }
}

enum class FrameStyle(val id: String, val label: String) {
    DOUBLE_GOLD("DOUBLE_GOLD", "Bingkai Ganda Emas"),
    STEPPED_BOTANICAL("STEPPED_BOTANICAL", "Bingkai Sudut Bertingkat"),
    DIAMOND_LATTICE("DIAMOND_LATTICE", "Bingkai Kisi Geometris"),
    ARCH_MIHRAB("ARCH_MIHRAB", "Bingkai Mihrab Elegan"),
    CORNER_FILIGREE("CORNER_FILIGREE", "Bingkai Sudut Ukir"),
    MODERN_HAIRLINE("MODERN_HAIRLINE", "Garis Tipis Modern"),
    BATIK_BORDER("BATIK_BORDER", "Bingkai Batik Klasik"),
    MASJID_LANTERN("MASJID_LANTERN", "Bingkai Kubah & Lentera"),
    DESA_OFFICIAL("DESA_OFFICIAL", "Bingkai Resmi Balai Desa");

    companion object {
        fun fromId(id: String): FrameStyle = entries.firstOrNull { it.id == id } ?: DOUBLE_GOLD
    }
}

enum class FontStyleOption(val id: String, val label: String) {
    SERIF_ELEGAN("SERIF_ELEGAN", "Playfair Elegan"),
    CLASSIC_ROYAL("CLASSIC_ROYAL", "Cinzel Royal"),
    CORMORANT_SANTUN("CORMORANT_SANTUN", "Cormorant Klasik"),
    SANS_MODERN("SANS_MODERN", "Plus Jakarta Modern");

    companion object {
        fun fromId(id: String): FontStyleOption = entries.firstOrNull { it.id == id } ?: SERIF_ELEGAN
    }
}

enum class PhotoPlacement(val id: String, val label: String) {
    TOP_BADGE("TOP_BADGE", "Atas Judul"),
    INSIDE_HEADER("INSIDE_HEADER", "Halaman Isi Atas"),
    BOTTOM_ACCENT("BOTTOM_ACCENT", "Samping Detail Acara"),
    NONE("NONE", "Sembunyikan Foto");

    companion object {
        fun fromId(id: String): PhotoPlacement = entries.firstOrNull { it.id == id } ?: TOP_BADGE
    }
}

enum class PhotoShape(val id: String, val label: String) {
    CIRCLE("CIRCLE", "Lingkaran"),
    ROUNDED("ROUNDED", "Sudut Melengkung"),
    ARCH("ARCH", "Kubah Melengkung"),
    SQUARE("SQUARE", "Kotak Klasik");

    companion object {
        fun fromId(id: String): PhotoShape = entries.firstOrNull { it.id == id } ?: CIRCLE
    }
}

data class InvitationTemplate(
    val id: String,
    val name: String,
    val styleGroup: TemplateStyleGroup,
    val recommendedCategories: List<InvitationCategory>,
    val bgColorHex: String,
    val accentColorHex: String,
    val secondaryColorHex: String,
    val textColorHex: String,
    val ornamentStyle: OrnamentStyle,
    val frameStyle: FrameStyle,
    val fontStyle: FontStyleOption,
    val tagline: String,
    val folder: TemplateFolder = TemplateFolder.TAHLIL
)

@Keep
@IgnoreExtraProperties
data class InvitationProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Undangan Baru",
    val categoryId: String = InvitationCategory.TAHLIL.id,
    val subCategory: String = "Tahlil 100 Hari",
    val templateId: String = "islamic_gold_luxury",
    val layoutMode: String = LayoutMode.TWO_PAGE.id,
    val language: String = InvitationLanguage.ID.id,
    val paperSize: String = PaperSize.A5.id,
    val customWidthMm: Int = 148,
    val customHeightMm: Int = 210,
    val recipientMode: String = RecipientMode.BLANK.id,
    val recipientName: String = "",
    val recipientPrefix: String = "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :",
    val recipientSuffix: String = "Di Tempat",
    val hostFamilyName: String = "Keluarga Besar Alm. H. Ahmad",
    val honoredPersonName: String = "H. Ahmad Suryadi",
    val binBinti: String = "Bin H. Abdul Karim",
    val tahlilDayLabel: String = "100 Hari",
    val eventDateText: String = "Jumat, 20 Agustus 2027",
    val eventTimeText: String = "19.00 WIB - Selesai",
    val eventAgendaText: String = "",
    val venueName: String = "Kediaman Keluarga",
    val venueAddress: String = "Jl. Melati No. 12, Yogyakarta",
    val arabicOpening: String = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
    val arabicQuote: String = "إِنَّا لِلّٰهِ وَإِنَّا إِلَيْهِ رَاجِعُوْنَ",
    val openingGreeting: String = "Assalamu'alaikum Warahmatullahi Wabarakatuh",
    val bodyText: String = "",
    val prayerText: String = "",
    val closingText: String = "Wassalamu'alaikum Warahmatullahi Wabarakatuh",
    val additionalNotes: String = "",
    val bgColorHex: String = "#FAF8F3",
    val accentColorHex: String = "#B8860B",
    val fontStyle: String = FontStyleOption.SERIF_ELEGAN.id,
    val fontScale: Double = 1.0,
    val ornamentStyle: String = OrnamentStyle.ISLAMIC_ARCH.id,
    val frameStyle: String = FrameStyle.DOUBLE_GOLD.id,
    val textAlign: String = "CENTER",
    val photoUri: String = "",
    val photoPlacement: String = PhotoPlacement.TOP_BADGE.id,
    val photoScale: Double = 1.0,
    val photoShape: String = PhotoShape.CIRCLE.id,
    val batchRecipients: List<String> = emptyList(),
    val exportCount: Int = 0,
    val lastExportFormat: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun isDesaOfficialLetter(): Boolean = categoryId == InvitationCategory.DESA.id

    @Exclude
    fun desaKopLines(): Triple<String, String, String> {
        val raw = hostFamilyName.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val l1 = raw.getOrNull(0) ?: "PEMERINTAH KABUPATEN TULUNGAGUNG"
        val l2 = raw.getOrNull(1) ?: "KECAMATAN REJOTANGAN"
        val l3 = raw.getOrNull(2) ?: "KANTOR KEPALA DESA TENGGONG"
        return Triple(l1, l2, l3)
    }

    @Exclude
    fun withDesaKopLines(l1: String, l2: String, l3: String): InvitationProject =
        copy(
            hostFamilyName = listOf(l1.trim(), l2.trim(), l3.trim())
                .filter { it.isNotEmpty() }
                .joinToString("\n")
                .take(150)
        )

    @Exclude
    fun desaLetterNumber(): String = tahlilDayLabel.ifBlank { "003/Pem Des/VIII/2027" }

    @Exclude
    fun desaAttachment(): String = arabicOpening.ifBlank { "-" }

    @Exclude
    fun desaCityDate(): String = arabicQuote.ifBlank { "Tenggong, 20 Agustus 2027" }

    @Exclude
    fun desaSignerTitle(): String = binBinti.ifBlank { "Kepala Desa Tenggong" }

    @Exclude
    fun desaSignerName(): String = honoredPersonName.ifBlank { "Kepala Desa Tenggong" }

    @Exclude
    fun desaShowsKopLogo(): Boolean = photoPlacement != PhotoPlacement.NONE.id

    @Exclude
    fun isWeddingCoupleLetter(): Boolean = categoryId == InvitationCategory.PERNIKAHAN.id

    @Exclude
    fun couplePartnerOneName(): String =
        honoredPersonName.lines().getOrNull(0)?.trim().orEmpty()

    @Exclude
    fun couplePartnerTwoName(): String =
        honoredPersonName.lines().getOrNull(1)?.trim().orEmpty()

    @Exclude
    fun couplePartnerOneLineage(): String =
        binBinti.lines().getOrNull(0)?.trim().orEmpty()

    @Exclude
    fun couplePartnerTwoLineage(): String =
        binBinti.lines().getOrNull(1)?.trim().orEmpty()

    @Exclude
    fun hasTwoPartners(): Boolean =
        isWeddingCoupleLetter() && couplePartnerTwoName().isNotBlank()

    @Exclude
    fun withCoupleDetails(
        partner1: String,
        lineage1: String,
        partner2: String,
        lineage2: String
    ): InvitationProject {
        val cleanP1 = partner1.replace('\n', ' ')
        val cleanP2 = partner2.replace('\n', ' ')
        val cleanL1 = lineage1.replace('\n', ' ')
        val cleanL2 = lineage2.replace('\n', ' ')
        return copy(
            honoredPersonName = "$cleanP1\n$cleanP2".take(150),
            binBinti = "$cleanL1\n$cleanL2".take(100)
        )
    }

    @Exclude
    fun coverHeadingText(): String {
        val raw = subCategory.trim().ifEmpty { title.trim().ifEmpty { "Acara" } }
        val lower = raw.lowercase()
        return when {
            isWeddingCoupleLetter() && lower == "walimatul ursy" -> "Undangan"
            "tahlil" in lower -> "UNDANGAN\nTAHLIL"
            lower.startsWith("undangan ") -> {
                val rest = raw.substring("undangan ".length).trim()
                if (rest.isEmpty()) "UNDANGAN" else "UNDANGAN\n${rest.uppercase()}"
            }
            " / " in raw && raw.length > 20 -> "UNDANGAN\n${raw.substringBefore(" / ").trim().uppercase()}"
            else -> "UNDANGAN\n${raw.uppercase()}"
        }
    }

    @Exclude
    fun scheduleIntroText(): String {
        val isJv = language == InvitationLanguage.JV.id
        return if (arabicOpening.isNotBlank()) {
            if (isJv) "Ingkang insyaAllah badhe kalaksanani ing :" else "Yang InsyaAllah dilaksanakan pada :"
        } else {
            if (isJv) "Ingkang badhe kalaksanani ing :" else "Yang akan diselenggarakan pada :"
        }
    }

    @Exclude
    fun normalizedEventAgenda(): String =
        eventAgendaText.trim()
            .replace(Regex("^(?:acara|agenda)\\s*:\\s*", RegexOption.IGNORE_CASE), "")
            .trim()

    @Exclude
    fun cleanBodyText(): String = stripDuplicateScheduleFromBody(bodyText)

    companion object {
        private val SCHEDULE_KEY_LINE_REGEX = Regex(
            "^\\s*(?:hari(?:\\s*/\\s*(?:tanggal|tgl))?|tanggal|tgl|waktu|pukul|jam|tempat|lokasi|alamat|acara|agenda)\\s*:\\s*.+$",
            RegexOption.IGNORE_CASE
        )

        private val SCHEDULE_INTRO_ONLY_LINE_REGEX = Regex(
            "^\\s*(?:(?:acara|kegiatan|pertemuan|rapat)\\s+(?:tersebut|ini)\\s+(?:insya\\s*allah\\s+)?(?:akan\\s+)?di(?:selenggarakan|laksanakan)|(?:yang\\s+)?(?:insya\\s*allah|akan)\\s+di(?:selenggarakan|laksanakan)|adapun\\s+(?:waktu|jadwal|pelaksanaan)(?:nya)?|jadwal\\s+acara|detail\\s+acara)(?:\\s+(?:pada|sebagai\\s+berikut))?\\s*:?\\s*$",
            RegexOption.IGNORE_CASE
        )

        private val DATE_TIME_PLACE_LINE_REGEX = Regex(
            "^\\s*(?:hari(?:\\s*/\\s*(?:tanggal|tgl))?|tanggal|tgl|waktu|pukul|jam|tempat|lokasi|alamat)\\s*:",
            RegexOption.IGNORE_CASE
        )

        fun stripDuplicateScheduleFromBody(rawBody: String): String {
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty()) return ""
            val lines = trimmed.lines()
            val keyIndices = lines.indices.filter { SCHEDULE_KEY_LINE_REGEX.matches(lines[it]) }
            val dateTimePlaceCount = keyIndices.count { DATE_TIME_PLACE_LINE_REGEX.containsMatchIn(lines[it]) }
            if (keyIndices.size < 2 || dateTimePlaceCount == 0) {
                return trimmed
            }

            val removeSet = keyIndices.toMutableSet()
            for (idx in keyIndices) {
                var prev = idx - 1
                while (prev >= 0 && lines[prev].isBlank()) {
                    prev--
                }
                if (prev >= 0 && SCHEDULE_INTRO_ONLY_LINE_REGEX.matches(lines[prev])) {
                    removeSet.add(prev)
                }
            }

            val kept = lines.filterIndexed { index, _ -> index !in removeSet }
            return kept.joinToString("\n")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "title" to title.trim().ifEmpty { subCategory }.take(120),
        "categoryId" to categoryId.take(60),
        "subCategory" to subCategory.ifEmpty { "Undangan" }.take(80),
        "templateId" to templateId.take(60),
        "layoutMode" to layoutMode,
        "language" to language,
        "paperSize" to paperSize,
        "customWidthMm" to customWidthMm.coerceIn(50, 500),
        "customHeightMm" to customHeightMm.coerceIn(50, 500),
        "recipientMode" to recipientMode,
        "recipientName" to recipientName.take(150),
        "recipientPrefix" to recipientPrefix.take(80),
        "recipientSuffix" to recipientSuffix.take(80),
        "hostFamilyName" to hostFamilyName.take(150),
        "honoredPersonName" to honoredPersonName.take(150),
        "binBinti" to binBinti.take(100),
        "tahlilDayLabel" to tahlilDayLabel.take(60),
        "eventDateText" to eventDateText.take(100),
        "eventTimeText" to eventTimeText.take(80),
        "eventAgendaText" to normalizedEventAgenda().take(200),
        "venueName" to venueName.take(150),
        "venueAddress" to venueAddress.take(300),
        "arabicOpening" to arabicOpening.take(300),
        "arabicQuote" to arabicQuote.take(400),
        "openingGreeting" to openingGreeting.take(250),
        "bodyText" to bodyText.take(2000),
        "prayerText" to prayerText.take(1500),
        "closingText" to closingText.take(500),
        "additionalNotes" to additionalNotes.take(500),
        "bgColorHex" to bgColorHex.take(16),
        "accentColorHex" to accentColorHex.take(16),
        "fontStyle" to fontStyle.take(40),
        "fontScale" to fontScale.coerceIn(0.5, 2.0),
        "ornamentStyle" to ornamentStyle.take(40),
        "frameStyle" to frameStyle.take(40),
        "textAlign" to textAlign.take(20),
        "photoUri" to photoUri.take(1000),
        "photoPlacement" to photoPlacement.take(30),
        "photoScale" to photoScale.coerceIn(0.4, 2.5),
        "photoShape" to photoShape.take(30),
        "batchRecipients" to batchRecipients.take(200).map { it.take(120) },
        "exportCount" to exportCount.coerceIn(0, 100000),
        "lastExportFormat" to lastExportFormat.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().ifEmpty { subCategory }.take(120),
        "categoryId" to categoryId.take(60),
        "subCategory" to subCategory.ifEmpty { "Undangan" }.take(80),
        "templateId" to templateId.take(60),
        "layoutMode" to layoutMode,
        "language" to language,
        "paperSize" to paperSize,
        "customWidthMm" to customWidthMm.coerceIn(50, 500),
        "customHeightMm" to customHeightMm.coerceIn(50, 500),
        "recipientMode" to recipientMode,
        "recipientName" to recipientName.take(150),
        "recipientPrefix" to recipientPrefix.take(80),
        "recipientSuffix" to recipientSuffix.take(80),
        "hostFamilyName" to hostFamilyName.take(150),
        "honoredPersonName" to honoredPersonName.take(150),
        "binBinti" to binBinti.take(100),
        "tahlilDayLabel" to tahlilDayLabel.take(60),
        "eventDateText" to eventDateText.take(100),
        "eventTimeText" to eventTimeText.take(80),
        "eventAgendaText" to normalizedEventAgenda().take(200),
        "venueName" to venueName.take(150),
        "venueAddress" to venueAddress.take(300),
        "arabicOpening" to arabicOpening.take(300),
        "arabicQuote" to arabicQuote.take(400),
        "openingGreeting" to openingGreeting.take(250),
        "bodyText" to bodyText.take(2000),
        "prayerText" to prayerText.take(1500),
        "closingText" to closingText.take(500),
        "additionalNotes" to additionalNotes.take(500),
        "bgColorHex" to bgColorHex.take(16),
        "accentColorHex" to accentColorHex.take(16),
        "fontStyle" to fontStyle.take(40),
        "fontScale" to fontScale.coerceIn(0.5, 2.0),
        "ornamentStyle" to ornamentStyle.take(40),
        "frameStyle" to frameStyle.take(40),
        "textAlign" to textAlign.take(20),
        "photoUri" to photoUri.take(1000),
        "photoPlacement" to photoPlacement.take(30),
        "photoScale" to photoScale.coerceIn(0.4, 2.5),
        "photoShape" to photoShape.take(30),
        "batchRecipients" to batchRecipients.take(200).map { it.take(120) },
        "exportCount" to exportCount.coerceIn(0, 100000),
        "lastExportFormat" to lastExportFormat.take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class RecipientList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val recipients: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val templateId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
