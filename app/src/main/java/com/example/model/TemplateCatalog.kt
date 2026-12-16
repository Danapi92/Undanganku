package com.example.model

private data class TemplateSeed(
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
    val folder: TemplateFolder
) {
    fun toTemplate() = InvitationTemplate(
        id = id,
        name = name,
        styleGroup = styleGroup,
        recommendedCategories = recommendedCategories,
        bgColorHex = bgColorHex,
        accentColorHex = accentColorHex,
        secondaryColorHex = secondaryColorHex,
        textColorHex = textColorHex,
        ornamentStyle = ornamentStyle,
        frameStyle = frameStyle,
        fontStyle = fontStyle,
        tagline = tagline,
        folder = folder
    )
}

private data class FolderBatchSpec(
    val group: TemplateStyleGroup,
    val idPrefix: String,
    val folder: TemplateFolder,
    val categories: List<InvitationCategory>,
    val names: List<String>,
    val palettes: List<Array<String>>, // [bg, accent, secondary, text]
    val ornaments: List<OrnamentStyle>,
    val frames: List<FrameStyle>,
    val fonts: List<FontStyleOption>,
    val taglines: List<String>
)

object TemplateCatalog {

    private val flagshipTemplates: List<InvitationTemplate> = listOf(
        // === FOLDER TAHLIL (14 Flagships) ===
        InvitationTemplate(
            id = "islamic_gold_luxury",
            name = "Nurani Emas Klasik",
            styleGroup = TemplateStyleGroup.ISLAMIC_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FAF8F3",
            accentColorHex = "#B8860B",
            secondaryColorHex = "#1B4332",
            textColorHex = "#1F1B16",
            ornamentStyle = OrnamentStyle.ISLAMIC_ARCH,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Putih gading & foil emas khidmat untuk tahlil",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "islamic_gold_mihrab",
            name = "Mihrab Kencana",
            styleGroup = TemplateStyleGroup.ISLAMIC_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FFFDF8",
            accentColorHex = "#C59B27",
            secondaryColorHex = "#4A3728",
            textColorHex = "#241D15",
            ornamentStyle = OrnamentStyle.ISLAMIC_ARCH,
            frameStyle = FrameStyle.ARCH_MIHRAB,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Bingkai kubah mihrab emas khidmat",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "islamic_gold_medallion",
            name = "Mahkota Doa",
            styleGroup = TemplateStyleGroup.ISLAMIC_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#F7F2E7",
            accentColorHex = "#9F7408",
            secondaryColorHex = "#2C3E2D",
            textColorHex = "#211B13",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Medalion sakral & ukir sudut acara doa",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "white_gold_serene",
            name = "Suci Putih Emas",
            styleGroup = TemplateStyleGroup.WHITE_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FFFFFF",
            accentColorHex = "#C2992A",
            secondaryColorHex = "#5A534A",
            textColorHex = "#1D1B18",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Bersih, tenang, penuh hormat & hemat tinta",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "white_gold_frame",
            name = "Aksara Putih Mulia",
            styleGroup = TemplateStyleGroup.WHITE_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FCFAF5",
            accentColorHex = "#B3881F",
            secondaryColorHex = "#344E41",
            textColorHex = "#1C1A17",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Bingkai ganda putih & emas tahlil & haul",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "calligraphy_khat_ivory",
            name = "Khat Tsuluts Gading",
            styleGroup = TemplateStyleGroup.ARABIC_CALLIGRAPHY,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FBF7EE",
            accentColorHex = "#A67C00",
            secondaryColorHex = "#1E4D3B",
            textColorHex = "#1F1A14",
            ornamentStyle = OrnamentStyle.ISLAMIC_ARCH,
            frameStyle = FrameStyle.ARCH_MIHRAB,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Kaligrafi Arab menawan & khidmat",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "calligraphy_andalusia",
            name = "Andalusia Mulia",
            styleGroup = TemplateStyleGroup.ARABIC_CALLIGRAPHY,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#F9F4E8",
            accentColorHex = "#8C6500",
            secondaryColorHex = "#254E46",
            textColorHex = "#201911",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Nuansa khat islami klasik tahlil",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "calligraphy_madinah",
            name = "Madinah Putih Zamrud",
            styleGroup = TemplateStyleGroup.ARABIC_CALLIGRAPHY,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FFFFFF",
            accentColorHex = "#1B4332",
            secondaryColorHex = "#C9A227",
            textColorHex = "#18241E",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.ARCH_MIHRAB,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Kaligrafi zamrud & aksen emas",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "islamic_geo_star",
            name = "Bintang Rub El Hizb",
            styleGroup = TemplateStyleGroup.ISLAMIC_GEOMETRIC,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FAF6EC",
            accentColorHex = "#AA7F12",
            secondaryColorHex = "#1D4E4E",
            textColorHex = "#1C1A15",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Geometris islami presisi untuk yasinan & tahlil",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "islamic_geo_ivory",
            name = "Arabesque Ivory",
            styleGroup = TemplateStyleGroup.ISLAMIC_GEOMETRIC,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FFFDF9",
            accentColorHex = "#8C6D1F",
            secondaryColorHex = "#3A5A40",
            textColorHex = "#1F1B16",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.ARCH_MIHRAB,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Ringan cetak & tajam dibaca",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "emerald_gold_royal",
            name = "Raudhah Emerald",
            styleGroup = TemplateStyleGroup.EMERALD_GOLD,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#1B4332",
            accentColorHex = "#E6C25A",
            secondaryColorHex = "#F5EFE2",
            textColorHex = "#FAF8F3",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Latar zamrud mewah teks emas",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "cream_vintage_1000",
            name = "Krem Khidmat 1000 Hari",
            styleGroup = TemplateStyleGroup.CREAM_VINTAGE,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#F5EFE0",
            accentColorHex = "#8B6914",
            secondaryColorHex = "#5C472A",
            textColorHex = "#2A2116",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Krem hangat formal & berwibawa",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "cream_vintage_parchment",
            name = "Lontar Klasik",
            styleGroup = TemplateStyleGroup.CREAM_VINTAGE,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#F3EBD8",
            accentColorHex = "#7A5410",
            secondaryColorHex = "#3E2F1C",
            textColorHex = "#241B10",
            ornamentStyle = OrnamentStyle.BATIK_KAWUNG,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Kertas krem klasik berbingkai",
            folder = TemplateFolder.TAHLIL
        ),
        InvitationTemplate(
            id = "batik_nusantara_sogan",
            name = "Batik Sogan Solo",
            styleGroup = TemplateStyleGroup.BATIK_INDONESIA,
            recommendedCategories = listOf(InvitationCategory.TAHLIL),
            bgColorHex = "#FAF5EA",
            accentColorHex = "#6F4E23",
            secondaryColorHex = "#C59B27",
            textColorHex = "#281D11",
            ornamentStyle = OrnamentStyle.BATIK_KAWUNG,
            frameStyle = FrameStyle.BATIK_BORDER,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Motif kawung sogan klasik Jawa",
            folder = TemplateFolder.TAHLIL
        ),

        // === FOLDER KHITAN & AQIQAH (5 Flagships) ===
        InvitationTemplate(
            id = "blue_silver_khitan",
            name = "Safir Ceria Elegan",
            styleGroup = TemplateStyleGroup.BLUE_SILVER,
            recommendedCategories = listOf(InvitationCategory.KHITAN),
            bgColorHex = "#F4F8FC",
            accentColorHex = "#1B4965",
            secondaryColorHex = "#62B6CB",
            textColorHex = "#122938",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.SANS_MODERN,
            tagline = "Biru cerah & silver elegan untuk khitan",
            folder = TemplateFolder.KHITAN_AQIQAH
        ),
        InvitationTemplate(
            id = "blue_silver_royal",
            name = "Biru Langit Perak",
            styleGroup = TemplateStyleGroup.BLUE_SILVER,
            recommendedCategories = listOf(InvitationCategory.KHITAN),
            bgColorHex = "#F8FAFC",
            accentColorHex = "#274C77",
            secondaryColorHex = "#8B8C89",
            textColorHex = "#16263A",
            ornamentStyle = OrnamentStyle.ISLAMIC_ARCH,
            frameStyle = FrameStyle.ARCH_MIHRAB,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Bingkai biru navy & perak walimatul khitan",
            folder = TemplateFolder.KHITAN_AQIQAH
        ),
        InvitationTemplate(
            id = "islamic_geo_qibla",
            name = "Qibla Safir Emas",
            styleGroup = TemplateStyleGroup.ISLAMIC_GEOMETRIC,
            recommendedCategories = listOf(InvitationCategory.KHITAN),
            bgColorHex = "#F7F9FC",
            accentColorHex = "#1D4E89",
            secondaryColorHex = "#C29B2E",
            textColorHex = "#142238",
            ornamentStyle = OrnamentStyle.GEOMETRIC_STAR,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Geometris biru safir & emas",
            folder = TemplateFolder.KHITAN_AQIQAH
        ),
        InvitationTemplate(
            id = "maroon_gold_velvet",
            name = "Beludru Keraton",
            styleGroup = TemplateStyleGroup.MAROON_GOLD,
            recommendedCategories = listOf(InvitationCategory.KHITAN),
            bgColorHex = "#5A1321",
            accentColorHex = "#E5C158",
            secondaryColorHex = "#FAF0E6",
            textColorHex = "#FDF8F3",
            ornamentStyle = OrnamentStyle.BATIK_KAWUNG,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Marun gelap mewah & foil emas",
            folder = TemplateFolder.KHITAN_AQIQAH
        ),
        InvitationTemplate(
            id = "batik_nusantara_emerald",
            name = "Batik Mega Mendung",
            styleGroup = TemplateStyleGroup.BATIK_INDONESIA,
            recommendedCategories = listOf(InvitationCategory.KHITAN),
            bgColorHex = "#F4F7FA",
            accentColorHex = "#1E4A7A",
            secondaryColorHex = "#B8860B",
            textColorHex = "#142436",
            ornamentStyle = OrnamentStyle.BATIK_KAWUNG,
            frameStyle = FrameStyle.BATIK_BORDER,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Batik biru cerah Nusantara",
            folder = TemplateFolder.KHITAN_AQIQAH
        ),

        // === FOLDER SYUKURAN & HAJI (6 Flagships) ===
        InvitationTemplate(
            id = "emerald_gold_syukuran",
            name = "Zamrud Barokah",
            styleGroup = TemplateStyleGroup.EMERALD_GOLD,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#F4F8F5",
            accentColorHex = "#1B4332",
            secondaryColorHex = "#C9A227",
            textColorHex = "#12261C",
            ornamentStyle = OrnamentStyle.ISLAMIC_ARCH,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Hijau zamrud berpadu emas untuk syukuran",
            folder = TemplateFolder.SYUKURAN
        ),
        InvitationTemplate(
            id = "emerald_gold_olive",
            name = "Zaitun Harmoni",
            styleGroup = TemplateStyleGroup.EMERALD_GOLD,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#F7FAF6",
            accentColorHex = "#2D6A4F",
            secondaryColorHex = "#B8860B",
            textColorHex = "#162A20",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Nuansa teduh & penuh rasa syukur",
            folder = TemplateFolder.SYUKURAN
        ),
        InvitationTemplate(
            id = "cream_vintage_sepia",
            name = "Kencana Heritage",
            styleGroup = TemplateStyleGroup.CREAM_VINTAGE,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#F8F3E8",
            accentColorHex = "#9A7024",
            secondaryColorHex = "#6A5640",
            textColorHex = "#272017",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Klasik rapi mudah dibaca",
            folder = TemplateFolder.SYUKURAN
        ),
        InvitationTemplate(
            id = "maroon_gold_ivory",
            name = "Delima Gading",
            styleGroup = TemplateStyleGroup.MAROON_GOLD,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#FFFBF9",
            accentColorHex = "#8B2635",
            secondaryColorHex = "#B8860B",
            textColorHex = "#291418",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Gading lembut beraksen marun",
            folder = TemplateFolder.SYUKURAN
        ),
        InvitationTemplate(
            id = "batik_nusantara_parang",
            name = "Batik Parang Kencana",
            styleGroup = TemplateStyleGroup.BATIK_INDONESIA,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#FDF9F0",
            accentColorHex = "#583A18",
            secondaryColorHex = "#B8860B",
            textColorHex = "#24190D",
            ornamentStyle = OrnamentStyle.BATIK_KAWUNG,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Adat Jawa elegan & berwibawa",
            folder = TemplateFolder.SYUKURAN
        ),
        InvitationTemplate(
            id = "classic_floral_gold",
            name = "Kemuning Emas",
            styleGroup = TemplateStyleGroup.CLASSIC_FLORAL,
            recommendedCategories = listOf(InvitationCategory.SYUKURAN),
            bgColorHex = "#FEFDF8",
            accentColorHex = "#A37B1C",
            secondaryColorHex = "#4B684E",
            textColorHex = "#231E15",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Bunga sudut emas penuh berkah",
            folder = TemplateFolder.SYUKURAN
        ),

        // === FOLDER ULTAH, WISUDA & KELUARGA (7 Flagships) ===
        InvitationTemplate(
            id = "floral_elegant_jasmine",
            name = "Melati Putih Suci",
            styleGroup = TemplateStyleGroup.FLORAL_ELEGANT,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#FCF9F4",
            accentColorHex = "#9E7B42",
            secondaryColorHex = "#4E6E58",
            textColorHex = "#26211B",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Rangkaian melati & daun zaitun acara keluarga",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "floral_elegant_sage",
            name = "Botani Sage Emas",
            styleGroup = TemplateStyleGroup.FLORAL_ELEGANT,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#F7F9F5",
            accentColorHex = "#4F6F52",
            secondaryColorHex = "#B8860B",
            textColorHex = "#1C261E",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Segar, alami, dan berkelas",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "floral_elegant_rose",
            name = "Mawar Champagne",
            styleGroup = TemplateStyleGroup.FLORAL_ELEGANT,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#FDF7F5",
            accentColorHex = "#9E626A",
            secondaryColorHex = "#B8860B",
            textColorHex = "#2C1E20",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Hangat kekeluargaan untuk ultah & reuni",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "white_gold_editorial",
            name = "Sakinah Ivory",
            styleGroup = TemplateStyleGroup.WHITE_GOLD,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#FDFCF9",
            accentColorHex = "#B58D2D",
            secondaryColorHex = "#7B6D5D",
            textColorHex = "#221E1A",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.CORNER_FILIGREE,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Editorial putih krem halus untuk wisuda",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "modern_minimal_sand",
            name = "Sandstone Kontemporer",
            styleGroup = TemplateStyleGroup.MODERN_MINIMAL,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#F8F6F2",
            accentColorHex = "#7E6747",
            secondaryColorHex = "#2E2A25",
            textColorHex = "#201D19",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.SANS_MODERN,
            tagline = "Minimalis estetik acara masa kini",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "classic_floral_peony",
            name = "Sekar Peony Klasik",
            styleGroup = TemplateStyleGroup.CLASSIC_FLORAL,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#FCF9F6",
            accentColorHex = "#8B5E66",
            secondaryColorHex = "#5E7153",
            textColorHex = "#271F21",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Bunga klasik lembut & elegan",
            folder = TemplateFolder.KELUARGA
        ),
        InvitationTemplate(
            id = "classic_floral_lavender",
            name = "Anggrek Lembayung",
            styleGroup = TemplateStyleGroup.CLASSIC_FLORAL,
            recommendedCategories = listOf(InvitationCategory.KELUARGA),
            bgColorHex = "#FAF8FC",
            accentColorHex = "#5D4B7A",
            secondaryColorHex = "#B8860B",
            textColorHex = "#211B2B",
            ornamentStyle = OrnamentStyle.FLORAL_CORNER,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.CORMORANT_SANTUN,
            tagline = "Anggrek klasik lembut & ramah",
            folder = TemplateFolder.KELUARGA
        ),

        // === FOLDER RAPAT, KOMUNITAS & CUSTOM (4 Flagships) ===
        InvitationTemplate(
            id = "modern_minimal_ivory",
            name = "Mulia Monogram",
            styleGroup = TemplateStyleGroup.MODERN_MINIMAL,
            recommendedCategories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
            bgColorHex = "#FCFBFA",
            accentColorHex = "#997A2D",
            secondaryColorHex = "#4A4A48",
            textColorHex = "#1B1B1A",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.SERIF_ELEGAN,
            tagline = "Bersih modern dengan aksen emas serbaguna",
            folder = TemplateFolder.RAPAT_UMUM
        ),
        InvitationTemplate(
            id = "modern_minimal_clean",
            name = "Arsitek Putih Bersih",
            styleGroup = TemplateStyleGroup.MODERN_MINIMAL,
            recommendedCategories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
            bgColorHex = "#FFFFFF",
            accentColorHex = "#2B2B2B",
            secondaryColorHex = "#B8860B",
            textColorHex = "#181818",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.SANS_MODERN,
            tagline = "Tipografi tegas & modern untuk rapat",
            folder = TemplateFolder.RAPAT_UMUM
        ),
        InvitationTemplate(
            id = "blue_silver_midnight",
            name = "Samudera Perak",
            styleGroup = TemplateStyleGroup.BLUE_SILVER,
            recommendedCategories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
            bgColorHex = "#13293D",
            accentColorHex = "#D8E2DC",
            secondaryColorHex = "#8ECAE6",
            textColorHex = "#F8FAFC",
            ornamentStyle = OrnamentStyle.MINIMAL_LINE,
            frameStyle = FrameStyle.MODERN_HAIRLINE,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Biru malam mewah teks perak seminar",
            folder = TemplateFolder.RAPAT_UMUM
        ),
        InvitationTemplate(
            id = "maroon_gold_royal",
            name = "Maharaja Maroon Emas",
            styleGroup = TemplateStyleGroup.MAROON_GOLD,
            recommendedCategories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
            bgColorHex = "#FDF8F6",
            accentColorHex = "#7A1C2E",
            secondaryColorHex = "#C59B27",
            textColorHex = "#2B1117",
            ornamentStyle = OrnamentStyle.ROYAL_CREST,
            frameStyle = FrameStyle.DOUBLE_GOLD,
            fontStyle = FontStyleOption.CLASSIC_ROYAL,
            tagline = "Anggun merah marun & emas acara resmi",
            folder = TemplateFolder.RAPAT_UMUM
        )
    )

    private fun generateBatch(specs: List<FolderBatchSpec>): List<InvitationTemplate> {
        val result = mutableListOf<InvitationTemplate>()
        specs.forEach { spec ->
            spec.names.forEachIndexed { idx, name ->
                val palette = spec.palettes[idx % spec.palettes.size]
                val num = (idx + 1).toString().padStart(2, '0')
                result.add(
                    TemplateSeed(
                        id = "${spec.idPrefix}_$num",
                        name = name,
                        styleGroup = spec.group,
                        recommendedCategories = spec.categories,
                        bgColorHex = palette[0],
                        accentColorHex = palette[1],
                        secondaryColorHex = palette[2],
                        textColorHex = palette[3],
                        ornamentStyle = spec.ornaments[idx % spec.ornaments.size],
                        frameStyle = spec.frames[(idx + idx / 3) % spec.frames.size],
                        fontStyle = spec.fonts[idx % spec.fonts.size],
                        tagline = spec.taglines[idx % spec.taglines.size],
                        folder = spec.folder
                    ).toTemplate()
                )
            }
        }
        return result
    }

    // 1. TAHLIL: 14 flagship + 106 generated = 120 templates
    private fun buildTahlilGenerated(): List<InvitationTemplate> {
        val tahlilPalettes = listOf(
            arrayOf("#FCF9F2", "#B68A1E", "#1F4B3C", "#201B14"),
            arrayOf("#FFFDF7", "#9C7310", "#3D3122", "#1B1610"),
            arrayOf("#F8F3E6", "#C29422", "#284B3E", "#221C14"),
            arrayOf("#FFFFFF", "#B88C24", "#554D42", "#1A1815"),
            arrayOf("#F5EFE0", "#8B6914", "#5C472A", "#2A2116"),
            arrayOf("#F4F8F5", "#1B4332", "#C9A227", "#12261C"),
            arrayOf("#FAF5EA", "#6F4E23", "#C59B27", "#281D11"),
            arrayOf("#1B2B24", "#E6C15A", "#D9D2C5", "#FAF7F0")
        )
        return generateBatch(
            listOf(
                FolderBatchSpec(
                    group = TemplateStyleGroup.ISLAMIC_GOLD,
                    idPrefix = "tahlil_gold",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Sinar Kencana", "Lazuardi Emas", "Kubah Baitullah", "Fajar Madinah",
                        "Serambi Mekah", "Cahaya Istighfar", "Qolbun Salim", "Istana Barokah",
                        "Mustika Emas", "Muara Rahmat", "Safinah Gading", "Anugerah Subuh",
                        "Harmoni Thoyyibah", "Mutiara Nabawi", "Tahlil Khidmat 3 Hari",
                        "Tahlil Khidmat 7 Hari", "Tahlil 40 Hari Mulia"
                    ),
                    palettes = tahlilPalettes,
                    ornaments = listOf(OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.ROYAL_CREST, OrnamentStyle.GEOMETRIC_STAR),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.ARCH_MIHRAB, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Gading hangat berbingkai foil emas untuk tahlil",
                        "Nuansa khidmat dengan mahkota lengkung doa",
                        "Kesan agung dan rapi saat dicetak 2-up"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.WHITE_GOLD,
                    idPrefix = "tahlil_white",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Embunsari Putih", "Kertas Mutiara", "Garis Kencana", "Sinar Alabaster",
                        "Salju Champagne", "Bingkai Suci", "Putih Purnama", "Aksara Tenang",
                        "Gading Halus", "Klasik Alif", "Kanvas Mulia", "Surya Putih",
                        "Benang Emas", "Seri Khidmat", "Putih Hemat Tinta", "Yasinan Tenang"
                    ),
                    palettes = listOf(
                        arrayOf("#FFFFFF", "#B88C24", "#554D42", "#1A1815"),
                        arrayOf("#FDFDFB", "#9E781E", "#3B4A3F", "#1D1B17"),
                        arrayOf("#FAF9F6", "#C49A30", "#6B5F52", "#211E19"),
                        arrayOf("#F9F8F5", "#8B6914", "#4A443C", "#181614")
                    ),
                    ornaments = listOf(OrnamentStyle.MINIMAL_LINE, OrnamentStyle.GEOMETRIC_STAR, OrnamentStyle.ISLAMIC_ARCH),
                    frames = listOf(FrameStyle.MODERN_HAIRLINE, FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CORMORANT_SANTUN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Minimalis putih bersih hemat tinta fotokopi",
                        "Garis emas tipis berwibawa dan jelas dibaca",
                        "Tata letak lapang nyaman bagi jamaah lansia"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.ARABIC_CALLIGRAPHY,
                    idPrefix = "tahlil_khat",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Naskhi Kencana", "Diwani Nusantara", "Kufi Emas", "Riqah Alabaster",
                        "Hijaz Mulia", "Qalam Harmoni", "Cordoba Zamrud", "Makkah Putih",
                        "Al-Fath Gading", "Salsabila Khat", "Minaret Agung", "Tasbih Emas",
                        "Basmalah Klasik", "Hidayah Khat", "Istirja Syahdu", "Khat Tahlil Agung"
                    ),
                    palettes = tahlilPalettes,
                    ornaments = listOf(OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.ROYAL_CREST, OrnamentStyle.GEOMETRIC_STAR),
                    frames = listOf(FrameStyle.ARCH_MIHRAB, FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.CLASSIC_ROYAL, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Menonjolkan kaligrafi Basmalah & Istirja syahdu",
                        "Bingkai mihrab selaras suasana tahlil & haul",
                        "Kaligrafi islami tegas dan anggun"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.ISLAMIC_GEOMETRIC,
                    idPrefix = "tahlil_geo",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Bintang Al-Quds", "Mozaik Samarkand", "Kisi Alhambra", "Prisma Cahaya",
                        "Bintang Damaskus", "Heksagon Safir", "Mandala Kencana", "Girih Ivory",
                        "Zellij Zamrud", "Oktagon Emas", "Pola Isfahan", "Lentera Geometri",
                        "Bintang Cordova", "Simetri Mulia", "Doa Pendak Klasik"
                    ),
                    palettes = tahlilPalettes,
                    ornaments = listOf(OrnamentStyle.GEOMETRIC_STAR, OrnamentStyle.ISLAMIC_ARCH),
                    frames = listOf(FrameStyle.CORNER_FILIGREE, FrameStyle.DOUBLE_GOLD, FrameStyle.DIAMOND_LATTICE),
                    fonts = listOf(FontStyleOption.CLASSIC_ROYAL, FontStyleOption.SERIF_ELEGAN),
                    taglines = listOf(
                        "Pola bintang simetris islami presisi",
                        "Klasik terstruktur rapi untuk cetak massal",
                        "Estetika geometri islami khidmat"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.EMERALD_GOLD,
                    idPrefix = "tahlil_emerald",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Raudhah Putih", "Daun Salam Emas", "Zamrud Istiqomah", "Khatulistiwa Hijau",
                        "Pucuk Palma", "Taman Syurga", "Hijau Lumut Mulia", "Sutra Emerald",
                        "Malahayati Zamrud", "Giok Nusantara", "Bintang Zamrud", "Serambi Hijau",
                        "Berkah Zaitun", "Mahkota Emerald", "Istighosah Hijau"
                    ),
                    palettes = listOf(
                        arrayOf("#F4F8F5", "#1B4332", "#C9A227", "#12261C"),
                        arrayOf("#F7FAF7", "#24553F", "#B8860B", "#172A20"),
                        arrayOf("#173B2C", "#E8C563", "#DDE7DF", "#FBF9F2"),
                        arrayOf("#FAFBF9", "#2D6A4F", "#A67C00", "#17251E")
                    ),
                    ornaments = listOf(OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.ROYAL_CREST),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.ARCH_MIHRAB, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Kesejukan hijau zamrud & emas berkilau",
                        "Teduh dipandang, kontras tinggi saat dicetak",
                        "Elegansi islami untuk tahlil & yasinan"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.CREAM_VINTAGE,
                    idPrefix = "tahlil_cream",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Pustaka Krem", "Gading Tempo Dulu", "Krem Santun", "Sepia Kenangan",
                        "Naskah Klasik", "Serat Kayu Manis", "Surya Krem", "Kenanga Vintage",
                        "Kertas Perkamen", "Kopi Susu Emas", "Klasik 100 Hari", "Warisan Keluarga",
                        "Cokelat Sand", "Krem Bangsawan", "Krem Haul Akbar"
                    ),
                    palettes = listOf(
                        arrayOf("#F5EFE0", "#8B6914", "#5C472A", "#2A2116"),
                        arrayOf("#F7F1E3", "#7A5512", "#4B3B28", "#231B12"),
                        arrayOf("#F3EAD5", "#6E4B16", "#8C6D32", "#261D13"),
                        arrayOf("#FAF4E6", "#9A7024", "#5C4933", "#251E15")
                    ),
                    ornaments = listOf(OrnamentStyle.ROYAL_CREST, OrnamentStyle.MINIMAL_LINE, OrnamentStyle.BATIK_KAWUNG),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE, FrameStyle.BATIK_BORDER),
                    fonts = listOf(FontStyleOption.CORMORANT_SANTUN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Nuansa kertas krem klasik penuh takzim",
                        "Hangat & bersahaja untuk undangan doa",
                        "Nyaman dibaca segala usia"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.BATIK_INDONESIA,
                    idPrefix = "tahlil_batik",
                    folder = TemplateFolder.TAHLIL,
                    categories = listOf(InvitationCategory.TAHLIL),
                    names = listOf(
                        "Kawung Keraton", "Truntum Asih", "Sekar Jagad", "Sido Luhur",
                        "Wahyu Tumurun", "Parang Rusak Halus", "Lereng Kencana", "Batik Lasem",
                        "Batik Cirebonan", "Batik Pekalongan", "Grompol Jogja", "Sogan Mataram"
                    ),
                    palettes = listOf(
                        arrayOf("#FAF5EA", "#6F4E23", "#C59B27", "#281D11"),
                        arrayOf("#FDF9F0", "#583A18", "#B8860B", "#24190D"),
                        arrayOf("#F7F3EA", "#7A4B22", "#3B5249", "#241910"),
                        arrayOf("#FBF6EE", "#633D18", "#A87C28", "#22170C")
                    ),
                    ornaments = listOf(OrnamentStyle.BATIK_KAWUNG, OrnamentStyle.ROYAL_CREST),
                    frames = listOf(FrameStyle.BATIK_BORDER, FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Kearifan motif batik Nusantara autentik",
                        "Adat Jawa santun pas untuk ulem Bahasa Jawa",
                        "Bingkai batik klasik siap cetak"
                    )
                )
            )
        )
    }

    // 2. WALIMATUL URSY: 80 templates (30 existing + 50 new = 80)
    private fun buildWalimatulUrsyTemplates(): List<InvitationTemplate> {
        val specs = listOf(
            // 01-30 preserved IDs
            "Biru Botani Bertingkat" to "Bingkai bertingkat & corak bunga biru botani klasik",
            "Sage Daun Zaitun" to "Corak sulur daun zaitun segar berbingkai sudut bertingkat",
            "Mawar Debu Romantis" to "Corak bunga mawar dusty rose lembut dengan bingkai klasik",
            "Burgundy Sulur Emas" to "Aksen merah marun elegan berpadu sulur daun dan foil emas",
            "Lavender Kelopak Halus" to "Corak bunga lavender manis di sudut bingkai bertingkat",
            "Champagne Mutiara" to "Latar gading hangat dengan corak mawar champagne berkilau",
            "Teal Pelangi Botani" to "Perpaduan bunga pirus & daun hijau tua berbingkai geometris",
            "Terakota Senja Bunga" to "Corak kelopak terakota hangat & bingkai ukir sudut",
            "Navy Foil Kencana" to "Biru dongker bersih dengan corak mandala & garis bertingkat",
            "Kawung Pengantin Emas" to "Corak batik kawung pengantin berpadu bingkai klasik Jawa",
            "Sido Mukti Walimah" to "Sentuhan motif Jawa sogan berbingkai kisi geometris rapi",
            "Blush Sakura Pengantin" to "Corak sakura merah muda lembut untuk akad & resepsi",
            "Zamrud Daun Palem" to "Nuansa hijau zamrud tenang dengan corak daun simetris",
            "Mozaik Andalusia Nikah" to "Corak bintang delapan sudut islami & bingkai mihrab",
            "Plum Anggrek Mewah" to "Corak anggrek ungu plum elegan di sudut bingkai bertingkat",
            "Gading Ukiran Klasik" to "Putih gading berpadu ukiran sudut mandala & garis ganda",
            "Pirus Mandala Asih" to "Corak mandala pirus lembut dan bingkai modern bertingkat",
            "Cokelat Sogan Keraton" to "Nuansa cokelat keraton dengan corak bunga klasik emas",
            "Persik Mekar Harmoni" to "Corak bunga persik hangat & daun hijau muda menyegarkan",
            "Biru Langit Melati" to "Corak melati biru langit lembut & bingkai sudut bertingkat",
            "Beludru Merah Walimah" to "Latar merah marun gelap mewah dengan corak bunga emas",
            "Malam Zamrud Kencana" to "Latar hijau zamrud gelap elegan beraksen sulur keemasan",
            "Indigo Malam Perak" to "Biru indigo malam berpadu corak bunga perak menawan",
            "Putih Salju Kenanga" to "Putih bersih hemat tinta dengan corak kenanga diagonal",
            "Zaitun Bingkai Kisi" to "Hijau zaitun muda dengan bingkai kisi geometris elegan",
            "Mawar Putih Serasi" to "Corak bunga sudut putih abu dengan bingkai bertingkat rapi",
            "Krem Sulur Abadi" to "Kertas krem klasik berhias sulur daun dan bingkai ukir",
            "Safir Ukir Sudut" to "Biru safir berpadu corak ukir mandala & garis ganda emas",
            "Dahlia Merah Jambu" to "Corak bunga dahlia cerah lembut & daun zaitun segar",
            "Surya Emas Sakinah" to "Putih tulang bercahaya emas dengan bingkai sudut bertingkat",
            // 31-80 new wedding templates
            "Melati Akad Suci" to "Putih bersih berhias rangkaian melati sudut untuk akad nikah",
            "Sakinah Mawaddah Emas" to "Corak mandala emas lembut penuh keberkahan pernikahan",
            "Mekar Tulip Ivory" to "Corak bunga tulip gading lembut berbingkai ganda emas",
            "Anggun Peony Ros" to "Nuansa merah muda peony romantis untuk resepsi keluarga",
            "Batik Truntum Pengantin" to "Motif batik pengantin Jawa klasik berpadu bingkai bertingkat",
            "Bunga Kamboja Bali" to "Corak kelopak putih emas ber bingkai sudut simetris",
            "Safir Akademia Nikah" to "Biru safir tua elegan dengan aksen daun zaitun emas",
            "Mint Daun Eucalyptus" to "Warna hijau mint sejuk berhias sulur daun eucalyptus",
            "Klasik Keraton Jogja" to "Nuansa sogan cokelat keraton dan ukiran pengantin klasik",
            "Salju Berlian Akad" to "Putih berlian dengan kisi geometris tajam dan rapi",
            "Bunga Teratai Senja" to "Corak bunga teratai merah muda hangat & bingkai emas",
            "Hijau Giok Walimah" to "Hijau giok lembut dengan ukiran arabesque di keempat sudut",
            "Mawar Marun Klasik" to "Kombinasi marun elegan & kelopak mawar bernuansa mewah",
            "Biru Toska Botani" to "Toska cerah berpadu bunga sudut diagonal yang menawan",
            "Lembayung Violet Nikah" to "Ungu violet halus ber bingkai sudut ukir bertingkat",
            "Gading Pita Emas" to "Putih gading dengan aksen pita emas & tipografi klasik",
            "Klasik Sunda Siger" to "Putih perak berhias mahkota ukiran khas pengantin",
            "Mawar Karang Putih" to "Coral lembut berpadu daun sage dengan bingkai hairline",
            "Cendana Hangat Asih" to "Krem kayu cendana hangat dengan sulur daun keemasan",
            "Bintang Samudra Nikah" to "Biru laut dalam dengan corak bintang delapan sudut emas",
            "Kenanga Putih Berseri" to "Desain ringan cetak hemat tinta untuk tamu undangan banyak",
            "Ratu Anggrek Emas" to "Anggrek ungu tua dengan foil emas yang berwibawa",
            "Kisi Mawar Ivory" to "Bingkai kisi berlian membingkai corak mawar sudut",
            "Pasir Pantai Harmoni" to "Warna pasir lembut berpadu daun palem & tulisan miring",
            "Klasik Betawi Kencana" to "Merah cerah elegan beraksen ukiran keemasan",
            "Putih Mutiara Ngunduh" to "Khusus acara ngunduh mantu bernuansa putih mutiara",
            "Daun Zaitun Tunangan" to "Manis dan ringkas untuk acara lamaran & tunangan",
            "Mawar Krem Nostalgia" to "Nuansa klasik tahun 90-an yang hangat dan akrab",
            "Pirus Bunga Kertas" to "Corak bunga pirus pastel dengan bingkai garis ganda",
            "Zamrud Ukiran Mihrab" to "Lengkung mihrab hijau zamrud untuk walimah islami",
            "Amber Senja Romantis" to "Kuning amber lembut & cokelat tua klasik elegan",
            "Bunga Lili Lembah" to "Putih bersih dengan corak lili sudut yang menenangkan",
            "Batik Semen Rama" to "Motif batik klasik penuh filosofi kesetiaan pasangan",
            "Perak Bulan Sabit" to "Abu perak mengilap dengan ornamen islami modern",
            "Marun Anggrek Malam" to "Gelap marun berpadu aksen bunga emas eksklusif",
            "Hijau Lumut Botanical" to "Hijau lumut tenang & daun zaitun berbingkai bertingkat",
            "Biru Denim Santun" to "Biru keabuan modern santun mudah dibaca semua tamu",
            "Mawar Salju Pastel" to "Merah muda pucat & putih bersih untuk cetak foto",
            "Kencana Agung Walimah" to "Emas klasik berkilau untuk resepsi besar keluarga",
            "Melati Sunda Putih" to "Putih tulang lembut berhias melati gantung elegan",
            "Tanjung Emas Nusantara" to "Perpaduan motif nusantara & huruf klasik serif",
            "Sulur Pagi Sejuk" to "Sulur daun pagi berwarna hijau muda & biru laut",
            "Safir Geometris Akad" to "Bingkai kisi safir rapi untuk jadwal akad dan resepsi",
            "Cokelat Kopi Klasik" to "Cokelat hangat elegan & krem gading lembut",
            "Dahlia Ungu Muda" to "Ungu muda pastel manis dengan sudut ukiran lembut",
            "Mutiara Timur Tengah" to "Ornamentasi arabesque klasik & bingkai ganda emas",
            "Sakura Putih Pagi" to "Putih cerah dengan sentuhan kelopak sakura di dua sudut",
            "Zaitun Emas Krama" to "Pas untuk undangan walimah berbahasa Jawa Krama",
            "Indigo Bunga Kencana" to "Biru indigo kontras tinggi & teks putih keemasan",
            "Abadi Sakinah Putih" to "Desain final putih bersih berwibawa siap cetak 2-up"
        )
        val palettes = listOf(
            arrayOf("#FFFFFF", "#3E5673", "#5A7D6B", "#1E242B"),
            arrayOf("#F7FAF7", "#486B53", "#8FA876", "#1C2920"),
            arrayOf("#FDF8F8", "#9D5B67", "#6D836D", "#2B1C1F"),
            arrayOf("#FCF6F5", "#7B1E2E", "#B68D40", "#2A1216"),
            arrayOf("#FAF8FD", "#6B5B8D", "#78927B", "#221D2E"),
            arrayOf("#FCF9F2", "#B2862D", "#6F7D63", "#241E15"),
            arrayOf("#F4FAF9", "#1E6B70", "#B58B3B", "#142A2C"),
            arrayOf("#FDF7F3", "#A44E36", "#5F785A", "#2A1B16"),
            arrayOf("#F6F8FC", "#1C355E", "#A68232", "#132036"),
            arrayOf("#FAF5EC", "#704B20", "#C1952B", "#261B0F"),
            arrayOf("#FCF7EE", "#5B3D1A", "#4D6957", "#24190E"),
            arrayOf("#FFF8FA", "#B56576", "#6D8B74", "#2D1B20"),
            arrayOf("#F5F9F6", "#1F5740", "#B68E2E", "#14261E"),
            arrayOf("#FAF7F0", "#214E4E", "#B98D28", "#182424"),
            arrayOf("#FAF6FA", "#69385C", "#B48D3C", "#271723"),
            arrayOf("#FFFDF8", "#9C7521", "#4A5D4E", "#211C15"),
            arrayOf("#F5FAFA", "#2B6E75", "#768D6E", "#182B2D"),
            arrayOf("#F7F2E9", "#69451F", "#B5882A", "#251A10"),
            arrayOf("#FFF9F5", "#C06C4E", "#658268", "#2B1E19"),
            arrayOf("#F5FAFE", "#3A6EA5", "#5D8770", "#172738"),
            arrayOf("#4D1320", "#E8C362", "#B7D1B9", "#FDF8F4"),
            arrayOf("#153428", "#E6C25A", "#A8CDB8", "#F9FBF7"),
            arrayOf("#17253B", "#D8E2EE", "#8DB4AD", "#F8FAFD"),
            arrayOf("#FFFFFF", "#4E5F6E", "#7A8D7B", "#1F2429")
        )
        val ornaments = listOf(
            OrnamentStyle.FLORAL_WATERCOLOR,
            OrnamentStyle.LEAF_WREATH,
            OrnamentStyle.FLORAL_WATERCOLOR,
            OrnamentStyle.ARABESQUE_CORNER,
            OrnamentStyle.FLORAL_CORNER,
            OrnamentStyle.LEAF_WREATH,
            OrnamentStyle.FLORAL_WATERCOLOR,
            OrnamentStyle.ARABESQUE_CORNER,
            OrnamentStyle.GEOMETRIC_STAR,
            OrnamentStyle.BATIK_KAWUNG
        )
        val frames = listOf(
            FrameStyle.STEPPED_BOTANICAL,
            FrameStyle.STEPPED_BOTANICAL,
            FrameStyle.CORNER_FILIGREE,
            FrameStyle.DIAMOND_LATTICE,
            FrameStyle.DOUBLE_GOLD,
            FrameStyle.STEPPED_BOTANICAL,
            FrameStyle.ARCH_MIHRAB,
            FrameStyle.DIAMOND_LATTICE,
            FrameStyle.BATIK_BORDER,
            FrameStyle.MODERN_HAIRLINE
        )
        val fonts = listOf(
            FontStyleOption.CORMORANT_SANTUN,
            FontStyleOption.SERIF_ELEGAN,
            FontStyleOption.CLASSIC_ROYAL,
            FontStyleOption.SANS_MODERN
        )

        return specs.mapIndexed { idx, (name, tagline) ->
            val palette = palettes[idx % palettes.size]
            val num = (idx + 1).toString().padStart(2, '0')
            TemplateSeed(
                id = "walimatul_ursy_$num",
                name = name,
                styleGroup = TemplateStyleGroup.WALIMATUL_URSY,
                recommendedCategories = listOf(InvitationCategory.PERNIKAHAN),
                bgColorHex = palette[0],
                accentColorHex = palette[1],
                secondaryColorHex = palette[2],
                textColorHex = palette[3],
                ornamentStyle = ornaments[idx % ornaments.size],
                frameStyle = frames[idx % frames.size],
                fontStyle = fonts[idx % fonts.size],
                tagline = tagline,
                folder = TemplateFolder.WALIMATUL_URSY
            ).toTemplate()
        }
    }

    // 3. KHITAN & AQIQAH: 5 flagship + 55 generated = 60 templates
    private fun buildKhitanGenerated(): List<InvitationTemplate> {
        val khitanPalettes = listOf(
            arrayOf("#F4F8FC", "#1B4965", "#62B6CB", "#122938"),
            arrayOf("#F8FAFC", "#274C77", "#8B8C89", "#16263A"),
            arrayOf("#EEF6FB", "#16507D", "#C29B2E", "#12273B"),
            arrayOf("#F4F9F7", "#1C6B5A", "#D4A338", "#132924"),
            arrayOf("#FFFDF7", "#235789", "#C59B27", "#162436"),
            arrayOf("#F7F5FC", "#4B3B8A", "#72A8C9", "#1D1736"),
            arrayOf("#FBF8F3", "#8E5B24", "#2B6A7A", "#241910"),
            arrayOf("#FFFFFF", "#1E4B7A", "#6892B0", "#142333")
        )
        return generateBatch(
            listOf(
                FolderBatchSpec(
                    group = TemplateStyleGroup.KHITAN_CERIA,
                    idPrefix = "khitan_ceria",
                    folder = TemplateFolder.KHITAN_AQIQAH,
                    categories = listOf(InvitationCategory.KHITAN),
                    names = listOf(
                        "Jagoan Sholeh Safir", "Mahkota Walimatul Khitan", "Cahaya Aqiqah Putra",
                        "Pelangi Aqiqah Putri", "Bintang Putra Sholeh", "Awan Biru Khitan",
                        "Pita Emas Aqiqah", "Senyum Ananda Mulia", "Tunas Islam Ceria",
                        "Lentera Khitanan Muda", "Doa Bayi Mubarok", "Marhabanan Putih Emas",
                        "Lumbung Doa Ananda", "Ceria Biru Toska", "Mahkota Kecil Nusantara",
                        "Balon Perak Khitan", "Safir Putra Harapan", "Permata Aqiqah Indah",
                        "Mentari Pagi Khitan", "Kubah Mini Biru", "Serambi Ananda Emas",
                        "Harmoni Aqiqah Suci", "Purnama Anak Sholeh", "Putra Keraton Biru",
                        "Tasyakuran Bayi Suci", "Fajar Khitan Mubarok", "Cahaya Bintang Kecil",
                        "Surya Anak Bangsa", "Pelita Keluarga Sholeh", "Bintang Zamrud Khitan"
                    ),
                    palettes = khitanPalettes,
                    ornaments = listOf(OrnamentStyle.GEOMETRIC_STAR, OrnamentStyle.ROYAL_CREST, OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.LEAF_WREATH),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE, FrameStyle.ARCH_MIHRAB, FrameStyle.MODERN_HAIRLINE),
                    fonts = listOf(FontStyleOption.SANS_MODERN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Segar, islami & ceria untuk khitan dan aqiqah",
                        "Pas untuk foto anak tercinta di halaman depan",
                        "Desain bersih siap cetak 2-up lanskap"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.BLUE_SILVER,
                    idPrefix = "khitan_blue",
                    folder = TemplateFolder.KHITAN_AQIQAH,
                    categories = listOf(InvitationCategory.KHITAN),
                    names = listOf(
                        "Biru Laut Perak Khitan", "Safir Muda Aqiqah", "Langit Syawal Putra",
                        "Malam Bintang Kecil", "Nilam Perak Ananda", "Samudra Biru Ceria",
                        "Es & Silver Khitan", "Biru Keraton Muda", "Surya Samudra Putra",
                        "Safir Klasik Khitan", "Awan Perak Aqiqah", "Royal Navy Putra",
                        "Biru Damai Ananda", "Kristal Biru Emas", "Ombak Pirus Khitan",
                        "Langit Cerah Syukuran", "Biru Zamrud Anak", "Lembayung Perak Khitan",
                        "Garis Silver Ananda", "Kisi Biru Khitan", "Bunga Biru Aqiqah",
                        "Batik Biru Putra", "Putih Biru Hemat Tinta", "Aksara Safir Khitan",
                        "Mutiara Biru Aqiqah"
                    ),
                    palettes = khitanPalettes,
                    ornaments = listOf(OrnamentStyle.GEOMETRIC_STAR, OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.BATIK_KAWUNG),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.DIAMOND_LATTICE, FrameStyle.BATIK_BORDER),
                    fonts = listOf(FontStyleOption.SANS_MODERN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Biru elegan & perak segar pilihan favorit orang tua",
                        "Kombinasi biru sejuk & bingkai rapi untuk aqiqah",
                        "Kontras tajam mudah dibaca tamu undangan"
                    )
                )
            )
        )
    }

    // 4. SYUKURAN & HAJI: 6 flagship + 54 generated = 60 templates
    private fun buildSyukuranGenerated(): List<InvitationTemplate> {
        val syukuranPalettes = listOf(
            arrayOf("#F4F8F5", "#1B4332", "#C9A227", "#12261C"),
            arrayOf("#FCF9F2", "#9A7024", "#2D6A4F", "#211B13"),
            arrayOf("#FFFDF8", "#B5861E", "#405945", "#1D1B16"),
            arrayOf("#FBF7EE", "#1E4D3B", "#B8860B", "#18241D"),
            arrayOf("#FAF5EC", "#704B20", "#C1952B", "#261B0F"),
            arrayOf("#FFFBF9", "#8B2635", "#B8860B", "#291418"),
            arrayOf("#F7FAF6", "#355E4B", "#A67C21", "#18261E"),
            arrayOf("#FFFFFF", "#2C5E45", "#B8860B", "#1B241E")
        )
        return generateBatch(
            listOf(
                FolderBatchSpec(
                    group = TemplateStyleGroup.SYUKURAN_BERKAH,
                    idPrefix = "syukuran_berkah",
                    folder = TemplateFolder.SYUKURAN,
                    categories = listOf(InvitationCategory.SYUKURAN),
                    names = listOf(
                        "Walimatussafar Haji Mulia", "Baitullah Putih Emas", "Syukuran Rumah Baru",
                        "Berkah Umroh Mabrur", "Rezeki Panen Raya", "Mitoni Tujuh Bulanan",
                        "Selamatan Usaha Baru", "Syukuran Jabatan Baru", "Kencana Rumah Idaman",
                        "Madinah Walimatussafar", "Ka'bah Emas Syukuran", "Bunga Zaitun Syukur",
                        "Pelita Berkah Keluarga", "Sakinah Rumah Barokah", "Arafah Putih Zamrud",
                        "Krem Selamatan Jawa", "Cahaya Nikmat Allah", "Tumpeng Kencana Syukur",
                        "Mina Hijau Emas", "Shafa Marwah Ivory", "Pintu Rezeki Usaha",
                        "Surya Syukuran Panen", "Lentera Haji Mabrur", "Mahkota Syukur Suci",
                        "Gading Selamatan Luhur", "Melati Mitoni Lembut", "Batik Syukuran Agung",
                        "Serambi Haji Nusantara", "Embun Pagi Berkah", "Rizqi Halal Emas"
                    ),
                    palettes = syukuranPalettes,
                    ornaments = listOf(OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.ROYAL_CREST, OrnamentStyle.FLORAL_CORNER, OrnamentStyle.BATIK_KAWUNG),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.ARCH_MIHRAB, FrameStyle.CORNER_FILIGREE, FrameStyle.BATIK_BORDER),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Anggun penuh rasa syukur untuk rumah baru, haji & usaha",
                        "Bernuansa islami teduh pas untuk walimatussafar",
                        "Rapi dan sopan siap dibagikan ke kerabat & tetangga"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.EMERALD_GOLD,
                    idPrefix = "syukuran_emerald",
                    folder = TemplateFolder.SYUKURAN,
                    categories = listOf(InvitationCategory.SYUKURAN),
                    names = listOf(
                        "Zamrud Rumah Baru", "Haji Mabrur Emerald", "Umroh Suci Zamrud",
                        "Daun Palma Syukuran", "Giok Selamatan Desa", "Taman Berkah Hijau",
                        "Hijau Zaitun Mubarok", "Kencana Zamrud Usaha", "Putih Zamrud Hemat Tinta",
                        "Sulur Emas Syukuran", "Kubah Hijau Walimatussafar", "Batik Zamrud Panen",
                        "Sutra Hijau Keluarga", "Cahaya Raudhah Syukur", "Gading Zamrud Mitoni",
                        "Bintang Syukur Emas", "Krem Zaitun Hangat", "Mawar Emas Syukuran",
                        "Seruni Berkah Pagi", "Lontar Syukuran Jawa", "Anggrek Emas Selamatan",
                        "Mahkota Hijau Mulia", "Sogan Syukuran Agung", "Harmoni Berkah Utama"
                    ),
                    palettes = syukuranPalettes,
                    ornaments = listOf(OrnamentStyle.ISLAMIC_ARCH, OrnamentStyle.LEAF_WREATH, OrnamentStyle.FLORAL_WATERCOLOR),
                    frames = listOf(FrameStyle.STEPPED_BOTANICAL, FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SERIF_ELEGAN, FontStyleOption.CORMORANT_SANTUN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Perpaduan hijau zamrud dan emas berkarakter barokah",
                        "Elegan dan mudah dicetak di berbagai ukuran kertas",
                        "Pas untuk selamatan keluarga & tetangga"
                    )
                )
            )
        )
    }

    // 5. MASJID: 50 templates (24 existing IDs + 26 new = 50)
    private fun buildMasjidTemplates(): List<InvitationTemplate> {
        val names = listOf(
            // 01-24 preserved IDs
            "Kubah Nabawi Taklim",
            "Masjid Jami' Haramain",
            "Lentera Pengajian Akbar",
            "Raudah Maulid Nabi",
            "Menara Quba Sejuk",
            "Mimbar Isra Mi'raj",
            "Takmir Al-Ikhlas Resmi",
            "Safar Kajian Subuh",
            "Nuzulul Qur'an Indigo",
            "Pesantren Salaf Klasik",
            "Serambi Masjid Jati",
            "Malam Tarawih Mubarok",
            "Majelis Dzikir Firdaus",
            "Ukhuwah Santunan Yatim",
            "Halal Bihalal Masjid",
            "Remaja Masjid Dinamis",
            "Khutbah Istighosah Akbar",
            "Kubah Zaitun Harmoni",
            "Pelataran Masjid Agung",
            "Tabligh Malam Jum'at",
            "Musholla Nurul Huda",
            "Syiar Ramadhan Mulia",
            "Tadabbur Pagi Zamzam",
            "BaituIlmi Taklim Modern",
            // 25-50 new Masjid templates
            "Kubah Al-Aqsha Agung",
            "Majelis Sholawat Nariyah",
            "Taklim Ahad Pagi",
            "Kajian Tafsir Al-Qur'an",
            "Buka Bersama Jamaah",
            "Rapat Pleno Takmir DKM",
            "Pengajian Ibu-Ibu Muslimat",
            "Khotmil Qur'an Masjid",
            "Lailatul Qadar Mubarok",
            "Idul Adha & Qurban Masjid",
            "Halal Bihalal Musholla",
            "Peringatan Muharram Masjid",
            "Safari Dakwah Kecamatan",
            "Pengajian Rutin Malam Selasa",
            "Majelis Ratib & Maulid",
            "Mimbar Jum'at Agung",
            "Kajian Fiqih Ibadah",
            "Taman Pendidikan Al-Qur'an",
            "Santunan Dhuafa & Yatim",
            "I'tikaf Sepuluh Malam Akhir",
            "Pengajian Akbar Lapangan",
            "Silaturahmi Imam & Marbot",
            "Musyawarah Pembangunan Masjid",
            "Gema Takbir & Syiar",
            "Majelis Ilmu Putih Emas",
            "Masjid Raya Nusantara"
        )
        val palettes = listOf(
            arrayOf("#F8FAF6", "#0D5C43", "#C79B2D", "#12261E"),
            arrayOf("#0D362B", "#E6C25A", "#B9DFCF", "#F7FBF8"),
            arrayOf("#FBF8EF", "#145A4A", "#9B7124", "#1B241E"),
            arrayOf("#EEF5FA", "#124578", "#C89B2E", "#122336"),
            arrayOf("#15243C", "#F0C869", "#98B8DC", "#F5F8FC"),
            arrayOf("#F7F3E9", "#784C1C", "#1E5942", "#261A0D"),
            arrayOf("#F1F8F5", "#1A6B54", "#8A6D2E", "#112921"),
            arrayOf("#FFFDF7", "#2A573C", "#B88A1E", "#1D241E"),
            arrayOf("#1C3B31", "#DFBC5B", "#A7D3C0", "#F8FAF7"),
            arrayOf("#F4F6FA", "#1D446E", "#A67C21", "#142233"),
            arrayOf("#F9F5EC", "#4E6A28", "#A87B22", "#1F2417"),
            arrayOf("#1B2D48", "#E3BA58", "#B5CBE5", "#F7F9FC")
        )
        val ornaments = listOf(
            OrnamentStyle.KUBAH_MASJID,
            OrnamentStyle.ISLAMIC_ARCH,
            OrnamentStyle.GEOMETRIC_STAR,
            OrnamentStyle.KUBAH_MASJID
        )
        val frames = listOf(
            FrameStyle.MASJID_LANTERN,
            FrameStyle.ARCH_MIHRAB,
            FrameStyle.MASJID_LANTERN,
            FrameStyle.CORNER_FILIGREE
        )
        val fonts = listOf(
            FontStyleOption.CLASSIC_ROYAL,
            FontStyleOption.SERIF_ELEGAN,
            FontStyleOption.CORMORANT_SANTUN,
            FontStyleOption.SANS_MODERN
        )
        val taglines = listOf(
            "Siluet kubah masjid khidmat untuk pengajian & majelis taklim",
            "Bernuansa hijau Nabawi dan aksen lentera keislaman",
            "Rapi dan wibawa untuk undangan resmi takmir / DKM masjid",
            "Cocok untuk Tabligh Akbar, Maulid, Isra Mi'raj & buka bersama",
            "Kontras jelas dan hemat tinta saat dicetak untuk jamaah",
            "Harmoni kaligrafi dan lengkung kubah masjid yang tenang"
        )

        return names.mapIndexed { idx, name ->
            val palette = palettes[idx % palettes.size]
            val num = (idx + 1).toString().padStart(2, '0')
            TemplateSeed(
                id = "masjid_khusus_$num",
                name = name,
                styleGroup = TemplateStyleGroup.MASJID_TAKLIM,
                recommendedCategories = listOf(InvitationCategory.MASJID),
                bgColorHex = palette[0],
                accentColorHex = palette[1],
                secondaryColorHex = palette[2],
                textColorHex = palette[3],
                ornamentStyle = ornaments[idx % ornaments.size],
                frameStyle = frames[(idx + idx / 4) % frames.size],
                fontStyle = fonts[idx % fonts.size],
                tagline = taglines[idx % taglines.size],
                folder = TemplateFolder.MASJID
            ).toTemplate()
        }
    }

    // 6. DESA: 40 templates (24 existing IDs + 16 new = 40)
    private fun buildDesaTemplates(): List<InvitationTemplate> {
        val specs = listOf(
            // 01-24 preserved IDs
            "Surat Rapat Koordinasi Desa" to "Kop surat resmi Pemerintah Desa untuk rapat koordinasi",
            "Surat Musyawarah Desa (Musdes)" to "Format surat resmi A4 putih untuk agenda Musyawarah Desa",
            "Surat Rapat Ketua RT & RW" to "Undangan resmi perangkat & ketua RT/RW se-Desa",
            "Surat Kerja Bakti Lingkungan" to "Edaran resmi kerja bakti & gotong royong warga desa",
            "Surat Panitia HUT RI 17 Agustus" to "Surat undangan resmi peringatan kemerdekaan tingkat desa",
            "Surat Bersih Desa & Sedekah Bumi" to "Kop surat resmi selamatan & tradisi bersih desa",
            "Surat Musrenbangdes Resmi" to "Surat resmi perencanaan pembangunan tahunan tingkat desa",
            "Surat Pertemuan PKK & Posyandu" to "Surat dinas undangan kader PKK, Posyandu & kesehatan desa",
            "Surat Rapat Karang Taruna" to "Undangan resmi rapat kepemudaan & panitia kegiatan desa",
            "Surat Sosialisasi Bantuan Warga" to "Surat pemberitahuan resmi penyaluran program sosial desa",
            "Surat Rapat Badan Permusyawaratan" to "Format resmi rapat koordinasi BPD & Kepala Desa",
            "Surat Evaluasi Kinerja Perangkat" to "Surat resmi rapat internal perangkat & kepala dusun",
            "Surat Pembentukan Panitia Desa" to "Undangan resmi pembentukan panitia kegiatan kemasyarakatan",
            "Surat Rapat Ketahanan Pangan" to "Surat resmi pembahasan program pertanian & lumbung desa",
            "Surat Pembagian Insentif RT/RW" to "Format resmi koordinasi pengkajian desa & insentif RT/RW",
            "Surat Pengelolaan BUMDes" to "Surat resmi rapat anggota & pengurus badan usaha desa",
            "Surat Forum Anak & Pendidikan" to "Undangan resmi musyawarah pendidikan & PAUD desa",
            "Surat Koordinasi Keamanan Warga" to "Surat resmi rapat Linmas & siskamling lingkungan desa",
            "Surat Peringatan Hari Santri Desa" to "Surat undangan resmi kegiatan keagamaan & hari besar desa",
            "Surat Evaluasi Kesehatan & Stunting" to "Undangan resmi rapat konvergensi layanan warga desa",
            "Surat Rembug Stunting & Gizi" to "Surat dinas resmi pertemuan lintas sektor Desa",
            "Surat Rapat Pengurus Koperasi Desa" to "Format surat resmi A4 putih untuk rapat koperasi warga",
            "Surat Malam Tirakatan Warga" to "Undangan resmi malam tirakatan kemerdekaan tingkat dusun",
            "Surat Edaran Resmi Kepala Desa" to "Format surat pengumuman & undangan umum Kepala Desa",
            // 25-40 new Desa templates
            "Surat Musyawarah Dusun (Musdus)" to "Surat resmi musyawarah warga tingkat dusun dan RT",
            "Surat Pembentukan Linmas Desa" to "Surat undangan resmi pelatihan & koordinasi Linmas",
            "Surat Penyaluran BLT Dana Desa" to "Surat resmi undangan penerima manfaat bantuan desa",
            "Surat Rapat LPMD & Pembangunan" to "Surat resmi rapat Lembaga Pemberdayaan Masyarakat Desa",
            "Surat Pertemuan Kelompok Tani" to "Undangan resmi pembinaan Gapoktan & irigasi desa",
            "Surat Sosialisasi Pajak Bumi (PBB)" to "Surat resmi himbauan & koordinasi PBB warga desa",
            "Surat Pemilihan Ketua RT / RW" to "Format resmi undangan pemilihan pengurus RT/RW",
            "Surat Pelatihan UMKM & Warga" to "Surat undangan resmi pelatihan keterampilan warga desa",
            "Surat Rapat Panitia Qurban Desa" to "Undangan resmi koordinasi panitia hari besar tingkat desa",
            "Surat Pemutakhiran Data Penduduk" to "Surat resmi verifikasi & pendataan keluarga desa",
            "Surat Pembinaan Lansia & Posbindu" to "Surat resmi kegiatan kesehatan lansia tingkat desa",
            "Surat Jalan Sehat & Lomba Desa" to "Surat undangan resmi semarak kegiatan warga desa",
            "Surat Koordinasi Pengairan Sawah" to "Undangan resmi rapat Dharma Tirta & pengairan desa",
            "Surat Peringatan Hari Jadi Desa" to "Surat resmi panitia tasyakuran hari jadi desa",
            "Surat Rapat Evaluasi APBDes" to "Surat resmi pembahasan anggaran pendapatan & belanja desa",
            "Surat Rapat Lintas Tokoh Masyarakat" to "Undangan resmi silaturahmi tokoh agama & tokoh masyarakat"
        )

        return specs.mapIndexed { idx, (name, tagline) ->
            val num = (idx + 1).toString().padStart(2, '0')
            TemplateSeed(
                id = "desa_khusus_$num",
                name = name,
                styleGroup = TemplateStyleGroup.DESA_NUSANTARA,
                recommendedCategories = listOf(InvitationCategory.DESA),
                bgColorHex = "#FFFFFF",
                accentColorHex = "#111111",
                secondaryColorHex = "#1B365D",
                textColorHex = "#111111",
                ornamentStyle = OrnamentStyle.EMBLEM_DESA,
                frameStyle = FrameStyle.DESA_OFFICIAL,
                fontStyle = if (idx % 2 == 0) FontStyleOption.SERIF_ELEGAN else FontStyleOption.CLASSIC_ROYAL,
                tagline = tagline,
                folder = TemplateFolder.DESA
            ).toTemplate()
        }
    }

    // 7. KELUARGA (Ultah, Wisuda, Reuni, Arisan): 7 flagship + 43 generated = 50 templates
    private fun buildKeluargaGenerated(): List<InvitationTemplate> {
        val keluargaPalettes = listOf(
            arrayOf("#FCF9F5", "#8D6A46", "#4F6F52", "#25201A"),
            arrayOf("#F8FAF6", "#4B6D52", "#B8860B", "#1C261D"),
            arrayOf("#FDF7F6", "#9D5F68", "#B68D40", "#2A1E20"),
            arrayOf("#FFF9F0", "#C86D3B", "#3E6B7E", "#261B15"),
            arrayOf("#F5FAFE", "#2B6CB0", "#D69E2E", "#1A293D"),
            arrayOf("#FAF5FD", "#6B46C1", "#D69E2E", "#24193B"),
            arrayOf("#FFF5F7", "#B83280", "#4A7C59", "#2B1421"),
            arrayOf("#FFFFFF", "#4A5568", "#C6932C", "#1A202C")
        )
        return generateBatch(
            listOf(
                FolderBatchSpec(
                    group = TemplateStyleGroup.KELUARGA_ULTAH,
                    idPrefix = "keluarga_ultah",
                    folder = TemplateFolder.KELUARGA,
                    categories = listOf(InvitationCategory.KELUARGA),
                    names = listOf(
                        "Pesta Ultah Pelangi", "Balon Biru Ulang Tahun", "Mawar Manis Ultah",
                        "Syukuran Wisuda Toga", "Emas Lulusan Terbaik", "Reuni Akbar Putih Biru",
                        "Kopi Hangat Reuni Alumni", "Arisan Cantik Pastel", "Halal Bihalal Trah Agung",
                        "Grand Opening Toko Baru", "Peresmian Rumah Impian", "Taman Lili Keluarga",
                        "Sakura Ivory Keluarga", "Daun Zaitun Reuni", "Seruni Pagi Ultah",
                        "Gardenia Emas Wisuda", "Kamboja Suci Keluarga", "Tulip Pastel Ultah",
                        "Teratai Gading Arisan", "Bouquet Champagne Reuni", "Mekar Abadi Keluarga",
                        "Eucalyptus Lembut Wisuda", "Camelia Murni Keluarga", "Flamboyan Hangat Ultah",
                        "Magnolia Elegan Reuni"
                    ),
                    palettes = keluargaPalettes,
                    ornaments = listOf(OrnamentStyle.FLORAL_WATERCOLOR, OrnamentStyle.LEAF_WREATH, OrnamentStyle.FLORAL_CORNER, OrnamentStyle.MINIMAL_LINE),
                    frames = listOf(FrameStyle.STEPPED_BOTANICAL, FrameStyle.MODERN_HAIRLINE, FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE),
                    fonts = listOf(FontStyleOption.SANS_MODERN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CORMORANT_SANTUN),
                    taglines = listOf(
                        "Hangat & ceria untuk ulang tahun, wisuda & reuni",
                        "Cocok dicetak dengan foto anak atau foto keluarga",
                        "Tampilan ramah dan akrab untuk kerabat & sahabat"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.CLASSIC_FLORAL,
                    idPrefix = "keluarga_floral",
                    folder = TemplateFolder.KELUARGA,
                    categories = listOf(InvitationCategory.KELUARGA),
                    names = listOf(
                        "Melati Keraton Keluarga", "Anyelir Emas Ultah", "Kantil Putih Reuni",
                        "Dahlia Hangat Arisan", "Cempaka Kuning Keluarga", "Seroja Damai Wisuda",
                        "Bougenville Halus Ultah", "Mawar Gading Reuni", "Sakura Senja Keluarga",
                        "Rangkai Puspa Arisan", "Taman Kenanga Keluarga", "Sedap Malam Reuni",
                        "Puspa Lestari Wisuda", "Bintang Ultah Anak", "Mentari Wisuda Sarjana",
                        "Keluarga Bahagia Cream", "Pesta Kebun Sage", "Silaturahmi Akbar Putih"
                    ),
                    palettes = keluargaPalettes,
                    ornaments = listOf(OrnamentStyle.FLORAL_CORNER, OrnamentStyle.LEAF_WREATH, OrnamentStyle.ARABESQUE_CORNER),
                    frames = listOf(FrameStyle.DOUBLE_GOLD, FrameStyle.CORNER_FILIGREE, FrameStyle.MODERN_HAIRLINE),
                    fonts = listOf(FontStyleOption.CORMORANT_SANTUN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.SANS_MODERN),
                    taglines = listOf(
                        "Sentuhan bunga klasik lembut & ramah",
                        "Harmonis untuk acara keluarga, arisan & reuni",
                        "Detail floral sudut yang menawan"
                    )
                )
            )
        )
    }

    // 8. RAPAT, KOMUNITAS & CUSTOM: 4 flagship + 36 generated = 40 templates
    private fun buildRapatGenerated(): List<InvitationTemplate> {
        val rapatPalettes = listOf(
            arrayOf("#FFFFFF", "#1B365D", "#8C6D2E", "#141D2B"),
            arrayOf("#F8FAFC", "#2B2B2B", "#B8860B", "#181818"),
            arrayOf("#F4F7FA", "#1E4E79", "#5C7C99", "#132436"),
            arrayOf("#F9F8F6", "#4A3F35", "#9E7C38", "#1F1C18"),
            arrayOf("#F4F8F5", "#1F513F", "#B58E26", "#15261F"),
            arrayOf("#FAF7F2", "#6F1D2C", "#B68D40", "#261216"),
            arrayOf("#1E2430", "#E2C375", "#9FB2C9", "#F7F9FC"),
            arrayOf("#FFFFFF", "#374151", "#2563EB", "#111827")
        )
        return generateBatch(
            listOf(
                FolderBatchSpec(
                    group = TemplateStyleGroup.RAPAT_RESMI,
                    idPrefix = "rapat_resmi",
                    folder = TemplateFolder.RAPAT_UMUM,
                    categories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
                    names = listOf(
                        "Rapat Resmi Korporat", "Komite Sekolah Putih", "Forum Warga RT / RW",
                        "Seminar Nasional Navy", "Workshop Kreatif Modern", "Rapat Kerja Organisasi",
                        "Gathering Komunitas Pagi", "Buka Bersama Paguyuban", "Konferensi Eksekutif",
                        "Pertemuan Wali Murid", "Rapat Panitia Acara", "Diskusi Publik Minimalis",
                        "Undangan Resmi Lembaga", "Sarasehan Warga Bersih", "Simposium Akademik",
                        "Sosialisasi Program Kerja", "Temu Bisnis Kencana", "Rapat Koperasi Anggota",
                        "Briefing Proyek Terpadu", "Undangan Serbaguna Pro"
                    ),
                    palettes = rapatPalettes,
                    ornaments = listOf(OrnamentStyle.MINIMAL_LINE, OrnamentStyle.ROYAL_CREST, OrnamentStyle.GEOMETRIC_STAR),
                    frames = listOf(FrameStyle.MODERN_HAIRLINE, FrameStyle.DOUBLE_GOLD, FrameStyle.DIAMOND_LATTICE),
                    fonts = listOf(FontStyleOption.SANS_MODERN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Tegas, rapi & profesional untuk rapat kantor, sekolah & warga",
                        "Hemat tinta dengan tata letak jadwal super jelas",
                        "Fleksibel dipakai untuk segala jenis acara komunitas"
                    )
                ),
                FolderBatchSpec(
                    group = TemplateStyleGroup.MODERN_MINIMAL,
                    idPrefix = "rapat_modern",
                    folder = TemplateFolder.RAPAT_UMUM,
                    categories = listOf(InvitationCategory.RAPAT_ORGANISASI, InvitationCategory.CUSTOM),
                    names = listOf(
                        "Garis Lurus Studio", "Putih Studio Pro", "Abu Mutiara Resmi",
                        "Monokrom Santun", "Batu Pasir Modern", "Tipografi Bersih",
                        "Kanvas Kontemporer", "Krem Modern Rapat", "Grafit Elegan",
                        "Putih Minimalis Custom", "Simpel Eksekutif", "Garis Halus Resmi",
                        "Nuansa Nordic Rapat", "Arsitektur Emas Custom", "Papan Tulis Seminar",
                        "Biru Profesional Custom"
                    ),
                    palettes = rapatPalettes,
                    ornaments = listOf(OrnamentStyle.MINIMAL_LINE, OrnamentStyle.ROYAL_CREST),
                    frames = listOf(FrameStyle.MODERN_HAIRLINE, FrameStyle.DOUBLE_GOLD),
                    fonts = listOf(FontStyleOption.SANS_MODERN, FontStyleOption.SERIF_ELEGAN, FontStyleOption.CLASSIC_ROYAL),
                    taglines = listOf(
                        "Modern bersih tanpa ornamen berlebihan",
                        "Fokus pada kejelasan agenda, tempat & waktu acara",
                        "Cocok untuk rapat, seminar, sekolah & acara custom bebas"
                    )
                )
            )
        )
    }

    val templates: List<InvitationTemplate> by lazy {
        val tahlil = flagshipTemplates.filter { it.folder == TemplateFolder.TAHLIL } + buildTahlilGenerated()
        val walimah = buildWalimatulUrsyTemplates()
        val khitan = flagshipTemplates.filter { it.folder == TemplateFolder.KHITAN_AQIQAH } + buildKhitanGenerated()
        val syukuran = flagshipTemplates.filter { it.folder == TemplateFolder.SYUKURAN } + buildSyukuranGenerated()
        val masjid = buildMasjidTemplates()
        val desa = buildDesaTemplates()
        val keluarga = flagshipTemplates.filter { it.folder == TemplateFolder.KELUARGA } + buildKeluargaGenerated()
        val rapat = flagshipTemplates.filter { it.folder == TemplateFolder.RAPAT_UMUM } + buildRapatGenerated()

        check(tahlil.size == 120) { "Expected 120 TAHLIL templates, found ${tahlil.size}" }
        check(walimah.size == 80) { "Expected 80 WALIMATUL_URSY templates, found ${walimah.size}" }
        check(khitan.size == 60) { "Expected 60 KHITAN_AQIQAH templates, found ${khitan.size}" }
        check(syukuran.size == 60) { "Expected 60 SYUKURAN templates, found ${syukuran.size}" }
        check(masjid.size == 50) { "Expected 50 MASJID templates, found ${masjid.size}" }
        check(desa.size == 40) { "Expected 40 DESA templates, found ${desa.size}" }
        check(keluarga.size == 50) { "Expected 50 KELUARGA templates, found ${keluarga.size}" }
        check(rapat.size == 40) { "Expected 40 RAPAT_UMUM templates, found ${rapat.size}" }

        val combined = tahlil + walimah + khitan + syukuran + masjid + desa + keluarga + rapat
        check(combined.size == 500) { "Expected 500 total templates, found ${combined.size}" }
        combined
    }

    fun templatesInFolder(folder: TemplateFolder): List<InvitationTemplate> =
        templates.filter { it.folder == folder }

    val promptFlagshipTemplates: List<InvitationTemplate>
        get() = TemplateFolder.entries.flatMap { folder ->
            templatesInFolder(folder).take(4)
        }

    fun findById(id: String): InvitationTemplate =
        templates.firstOrNull { it.id == id } ?: templates.first()

    fun defaultTemplateForCategory(category: InvitationCategory): InvitationTemplate = when (category) {
        InvitationCategory.TAHLIL -> findById("islamic_gold_luxury")
        InvitationCategory.PERNIKAHAN -> findById("walimatul_ursy_01")
        InvitationCategory.KHITAN -> findById("blue_silver_khitan")
        InvitationCategory.SYUKURAN -> findById("emerald_gold_syukuran")
        InvitationCategory.MASJID -> findById("masjid_khusus_01")
        InvitationCategory.DESA -> findById("desa_khusus_01")
        InvitationCategory.KELUARGA -> findById("floral_elegant_jasmine")
        InvitationCategory.RAPAT_ORGANISASI -> findById("modern_minimal_clean")
        InvitationCategory.CUSTOM -> findById("modern_minimal_ivory")
    }

    fun buildDefaultProject(
        category: InvitationCategory,
        subCategory: String = category.subCategories.first(),
        template: InvitationTemplate = defaultTemplateForCategory(category),
        language: InvitationLanguage = InvitationLanguage.ID
    ): InvitationProject {
        val isTahlil = category == InvitationCategory.TAHLIL
        val isMasjid = category == InvitationCategory.MASJID
        val isDesa = category == InvitationCategory.DESA
        val isWedding = category == InvitationCategory.PERNIKAHAN
        val isKhitan = category == InvitationCategory.KHITAN
        val isSyukuran = category == InvitationCategory.SYUKURAN
        val isKeluarga = category == InvitationCategory.KELUARGA
        val isRapat = category == InvitationCategory.RAPAT_ORGANISASI
        val isJavanese = language == InvitationLanguage.JV
        val subLower = subCategory.lowercase()

        val isAqiqahSub = isKhitan && ("aqiqah" in subLower || "kelahiran" in subLower || "marhaban" in subLower)
        val isHajiSub = isSyukuran && ("haji" in subLower || "umroh" in subLower || "walimatussafar" in subLower)
        val isUltahSub = isKeluarga && ("ulang tahun" in subLower || "ultah" in subLower)
        val isWisudaSub = isKeluarga && ("wisuda" in subLower || "kelulusan" in subLower)
        val isReuniOrArisan = isKeluarga && ("reuni" in subLower || "arisan" in subLower)

        val title = when (category) {
            InvitationCategory.TAHLIL -> "$subCategory Alm. Bpk. H. Ahmad"
            InvitationCategory.PERNIKAHAN -> "$subCategory Dhika & Ikmal"
            InvitationCategory.KHITAN -> if (isAqiqahSub) "$subCategory Ananda Fatimah Az-Zahra" else "$subCategory Ananda Muhammad Rayyan"
            InvitationCategory.SYUKURAN -> if (isHajiSub) "$subCategory Bpk. H. Hendra & Ibu" else "$subCategory Keluarga Besar"
            InvitationCategory.MASJID -> "$subCategory Masjid Jami' Al-Ikhlas"
            InvitationCategory.DESA -> "$subCategory Desa Tenggong"
            InvitationCategory.KELUARGA -> when {
                isUltahSub -> "$subCategory Ananda Nayla"
                isWisudaSub -> "$subCategory Rizky Pratama, S.Kom."
                else -> "$subCategory Keluarga Besar"
            }
            InvitationCategory.RAPAT_ORGANISASI -> "$subCategory"
            InvitationCategory.CUSTOM -> "Undangan Acara Khusus"
        }

        val honoredName = when (category) {
            InvitationCategory.TAHLIL -> "H. Ahmad Suryadi"
            InvitationCategory.PERNIKAHAN -> "Dhika Putri A.\nM Ikmal Imani R."
            InvitationCategory.KHITAN -> if (isAqiqahSub) "Ananda Fatimah Az-Zahra" else "Ananda Muhammad Rayyan Pratama"
            InvitationCategory.SYUKURAN -> "Keluarga Bpk. Hendra Wijaya"
            InvitationCategory.MASJID -> "KH. Ahmad Fauzi, M.Ag."
            InvitationCategory.DESA -> "H. Ahmad Sutrisno"
            InvitationCategory.KELUARGA -> when {
                isUltahSub -> "Nayla Putri Ramadhani"
                isWisudaSub -> "Rizky Pratama, S.Kom."
                isReuniOrArisan -> "Teman & Keluarga Besar"
                else -> "Keluarga Besar Ibu Hj. Siti Aminah"
            }
            InvitationCategory.RAPAT_ORGANISASI -> subCategory
            InvitationCategory.CUSTOM -> "Panitia & Keluarga Besar"
        }

        val binBinti = when (category) {
            InvitationCategory.TAHLIL -> "Bin H. Abdul Karim"
            InvitationCategory.PERNIKAHAN -> "Putri Bpk. H. Karimun\nPutra Bpk. H. Slamet Santoso"
            InvitationCategory.KHITAN -> if (isAqiqahSub) "Putri Bpk. Budi Santoso & Ibu Dewi" else "Putra Bpk. Budi Santoso & Ibu Dewi"
            InvitationCategory.MASJID -> "Penceramah / Mubaligh Pengajian"
            InvitationCategory.DESA -> "Kepala Desa Tenggong"
            InvitationCategory.KELUARGA -> when {
                isUltahSub -> "Yang Ke-7 Tahun • Putra/Putri Bpk. Andi"
                isWisudaSub -> "Fakultas Ilmu Komputer"
                else -> ""
            }
            InvitationCategory.RAPAT_ORGANISASI -> "Agenda Koordinasi & Musyawarah"
            else -> ""
        }

        val tahlilDay = when {
            isTahlil -> subCategory.removePrefix("Tahlil ").ifBlank { subCategory }
            isDesa -> "003/Pem Des/VIII/2027"
            else -> ""
        }

        val arabicOpen = when {
            isTahlil || isSyukuran || isKhitan || isWedding || isMasjid -> "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ"
            isDesa -> "-"
            else -> ""
        }

        val arabicQuote = when {
            isTahlil -> "إِنَّا لِلّٰهِ وَإِنَّا إِلَيْهِ رَاجِعُوْنَ"
            isDesa -> "Tenggong, 20 Agustus 2027"
            else -> ""
        }

        val greeting = when {
            isDesa && isJavanese -> "Kanthi hormat,"
            isDesa -> "Dengan hormat,"
            isJavanese && (isTahlil || isMasjid || isSyukuran || isKhitan || isWedding) ->
                "Assalamu'alaikum Warahmatullahi Wabarakatuh. Nuwun sewu kanthi kurmat,"
            isTahlil || isMasjid || isSyukuran || isKhitan || isWedding ->
                "Assalamu'alaikum Warahmatullahi Wabarakatuh"
            isJavanese -> "Nuwun sewu kanthi hormat,"
            else -> "Dengan Hormat,"
        }

        val body = defaultBodyText(category, subCategory, honoredName, binBinti, language)
        val prayer = defaultPrayerText(category, language, subCategory)
        val closing = when {
            isDesa && isJavanese ->
                "Mekaten serat ulem punika kawula aturaken, awit kawigatosan saha rawuhipun Bapak/Ibu kawula aturaken agunging panuwun."
            isDesa ->
                "Demikian surat undangan ini kami sampaikan, kami berharap Bapak/Ibu dapat hadir tepat pada waktunya. Atas perhatian dan kehadirannya kami ucapkan terima kasih."
            isWedding && isJavanese ->
                "Awit rawuhipun panjenengan sedaya kawula ngaturaken agunging panuwun. Wassalamu'alaikum Warahmatullahi Wabarakatuh"
            isWedding ->
                "Atas kehadirannya kami menghaturkan terima kasih.\nWassalamu'alaikum Warahmatullahi Wabarakatuh"
            isJavanese && (isTahlil || isMasjid || isSyukuran || isKhitan) ->
                "Mekaten serat ulem punika, awit kawigatosan saha rawuhipun kawula aturaken agunging panuwun. Wassalamu'alaikum Wr. Wb."
            isTahlil || isMasjid || isSyukuran || isKhitan ->
                "Merupakan suatu kehormatan dan kebahagiaan bagi kami apabila Bapak/Ibu/Saudara/i berkenan hadir. Atas perhatian dan kehadirannya kami ucapkan terima kasih. Wassalamu'alaikum Warahmatullahi Wabarakatuh."
            isJavanese ->
                "Awit rawuhipun Bapak/Ibu/Sederek sedaya, kawula ngaturaken agunging panuwun."
            else ->
                "Besar harapan kami atas kehadiran Bapak/Ibu/Saudara/i sekalian. Atas perhatian dan waktunya, kami ucapkan terima kasih."
        }

        val hostName = when {
            isTahlil -> "Keluarga Besar Alm. H. Ahmad Suryadi"
            isMasjid -> "Takmir Masjid Jami' Al-Ikhlas"
            isDesa -> "PEMERINTAH KABUPATEN TULUNGAGUNG\nKECAMATAN REJOTANGAN\nKANTOR KEPALA DESA TENGGONG"
            isWedding -> "Kel. Bpk. H. Karimun / Aris Munandar"
            isKhitan -> "Kel. Bpk. Budi Santoso & Ibu Dewi"
            isKeluarga && isUltahSub -> "Kel. Bpk. Andi & Ibu Sinta"
            isRapat -> "Pengurus & Panitia Kegiatan"
            else -> "Keluarga Bpk. Hendra Wijaya"
        }

        val venue = when {
            isMasjid -> "Masjid Jami' Al-Ikhlas"
            isDesa -> "Aula Balai Desa Tenggong"
            isWedding -> "Kediaman Bapak H. Karimun"
            isRapat -> "Aula Pertemuan Utama"
            else -> "Kediaman Keluarga"
        }

        val address = when {
            isMasjid -> "Kompleks Masjid Al-Ikhlas, Jl. Kauman No. 08"
            isDesa -> "Jl. Raya Desa Tenggong Kec. Rejotangan Kab. Tulungagung"
            isWedding -> "Dusun Rame Pilang RT 20 / RW 10"
            isRapat -> "Jl. Merdeka Barat No. 15"
            else -> "Jl. Melati Indah No. 12, Yogyakarta"
        }

        val defaultPaper = if (isDesa) PaperSize.A4 else PaperSize.A5
        val defaultLayout = if (isDesa) LayoutMode.SINGLE_PAGE else LayoutMode.TWO_PAGE
        val defaultPrefix = when {
            isDesa && isJavanese -> "Katur Dhumateng"
            isDesa -> "Kepada Yth."
            isWedding && isJavanese -> "Katur Dhumateng\nBapak/Ibu/Sederek"
            isWedding -> "Kepada Yth,\nBapak/Saudara"
            isJavanese -> "Katur Dhumateng\nBapak/Ibu/Sederek :"
            else -> "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :"
        }

        return InvitationProject(
            title = title,
            categoryId = category.id,
            subCategory = subCategory,
            templateId = template.id,
            layoutMode = defaultLayout.id,
            language = language.id,
            paperSize = defaultPaper.id,
            customWidthMm = defaultPaper.widthMm,
            customHeightMm = defaultPaper.heightMm,
            recipientMode = RecipientMode.BLANK.id,
            recipientName = "",
            recipientPrefix = defaultPrefix,
            recipientSuffix = if (isJavanese) "Wonten Ing Dalem" else "Di Tempat",
            hostFamilyName = hostName,
            honoredPersonName = honoredName,
            binBinti = binBinti,
            tahlilDayLabel = tahlilDay,
            eventDateText = if (isDesa) "Sabtu, 21 Agustus 2027" else "Jumat, 20 Agustus 2027",
            eventTimeText = when {
                isTahlil -> "19.00 WIB - Selesai"
                isMasjid -> "19.30 WIB (Ba'da Isya) - Selesai"
                isDesa -> "Pukul 08.00 WIB s/d Selesai"
                isWedding -> "19.00 WIB (Ba'da Isya)"
                isRapat -> "09.00 WIB - Selesai"
                else -> "10.00 WIB - Selesai"
            },
            venueName = venue,
            venueAddress = address,
            arabicOpening = arabicOpen,
            arabicQuote = arabicQuote,
            openingGreeting = greeting,
            bodyText = body,
            prayerText = prayer,
            closingText = closing,
            additionalNotes = if (isWedding) "Mohon maaf apabila ada kesalahan dalam penulisan nama & gelar" else "",
            bgColorHex = if (isDesa) "#FFFFFF" else template.bgColorHex,
            accentColorHex = if (isDesa) "#111111" else template.accentColorHex,
            fontStyle = template.fontStyle.id,
            fontScale = 1.0,
            ornamentStyle = template.ornamentStyle.id,
            frameStyle = template.frameStyle.id,
            textAlign = if (isDesa) "LEFT" else "CENTER"
        )
    }

    fun defaultBodyText(
        category: InvitationCategory,
        subCategory: String,
        honoredName: String,
        binBinti: String,
        language: InvitationLanguage
    ): String {
        val displayCouple = honoredName.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" & ")
        val lineage = if (binBinti.isNotBlank() && !binBinti.contains('\n')) " ($binBinti)" else ""
        val subLower = subCategory.lowercase()
        val isAqiqah = "aqiqah" in subLower || "kelahiran" in subLower || "marhaban" in subLower
        val isHaji = "haji" in subLower || "umroh" in subLower || "walimatussafar" in subLower
        val isUltah = "ulang tahun" in subLower || "ultah" in subLower
        val isWisuda = "wisuda" in subLower || "kelulusan" in subLower

        return if (language == InvitationLanguage.JV) {
            when (category) {
                InvitationCategory.TAHLIL ->
                    "Kanthi nyuwun rahmat saha ridho Gusti Allah SWT, kawula ngaturi rawuhipun Bapak/Ibu/Sederek wonten ing acara $subCategory kagem almarhum/almarhumah $honoredName$lineage, ingkang insyaAllah badhe kalaksanani ing:"
                InvitationCategory.SYUKURAN ->
                    if (isHaji) {
                        "Kanthi muji syukur dhumateng Gusti Allah SWT, kawula nyuwun rawuh saha donga pangestu Bapak/Ibu/Sederek wonten ing acara $subCategory, ingkang badhe kalaksanani ing:"
                    } else {
                        "Kanthi muji syukur dhumateng ngarsanipun Gusti Allah SWT, kawula nyuwun rawuhipun Bapak/Ibu/Sederek wonten ing acara $subCategory ingkang badhe kalaksanani ing:"
                    }
                InvitationCategory.KHITAN ->
                    if (isAqiqah) {
                        "Kanthi muji syukur dhumateng Allah SWT, kawula ngaturi rawuh Bapak/Ibu/Sederek wonten ing tasyakuran $subCategory putra-putri kawula $honoredName$lineage, ingkang badhe kalaksanani ing:"
                    } else {
                        "Kanthi nyuwun berkah saha ridho Allah SWT, kawula ngaturi rawuh Bapak/Ibu/Sederek wonten ing tasyakuran $subCategory putra kawula $honoredName$lineage, ingkang badhe kalaksanani ing:"
                    }
                InvitationCategory.PERNIKAHAN ->
                    "Kanthi nyuwun rahmat lan ridho Allah SWT, kawula ngaturi rawuh kanthi kurmat dhumateng Bapak/Ibu/Sederek wonten ing acara $subCategory putra-putri kawula :"
                InvitationCategory.MASJID ->
                    "Kanthi nyuwun rahmat saha hidayahipun Allah SWT, Takmir Masjid ngaturi rawuhipun Bapak/Ibu/Sederek jamaah wonten ing acara $subCategory ingkang badhe diisi dening $honoredName, wonten ing:"
                InvitationCategory.DESA ->
                    "Sesambetan kaliyan wontenipun agenda $subCategory ingkang kedah dipun rembag sesarengan wonten ing Desa Tenggong, kanthi hormat kawula ngaturi rawuhipun Bapak/Ibu wonten ing :"
                InvitationCategory.KELUARGA ->
                    "Kanthi raos bingah saha hormat, kawula ngaturi rawuh Bapak/Ibu/Sederek saha kanca sedaya wonten ing acara $subCategory ingkang badhe kalaksanani ing:"
                InvitationCategory.RAPAT_ORGANISASI ->
                    "Kanthi hormat, sesambetan kaliyan agenda $subCategory, kawula ngaturi rawuh Bapak/Ibu/Sederek supados saged rembag sesarengan wonten ing:"
                else ->
                    "Kanthi hormat, kawula ngaturi rawuh Bapak/Ibu/Sederek wonten ing acara $subCategory ingkang badhe kalaksanani ing:"
            }
        } else {
            when (category) {
                InvitationCategory.TAHLIL ->
                    "Dengan memohon rahmat dan ridho Allah SWT, kami bermaksud mengundang Bapak/Ibu/Saudara/i untuk menghadiri acara $subCategory guna mendoakan Almarhum/Almarhumah $honoredName$lineage, yang insyaAllah akan dilaksanakan pada:"
                InvitationCategory.SYUKURAN ->
                    if (isHaji) {
                        "Dengan memohon rahmat dan ridho Allah SWT, kami mengundang Bapak/Ibu/Saudara/i untuk menghadiri acara $subCategory serta memohon doa keselamatan dan kelancaran ibadah, yang akan dilaksanakan pada:"
                    } else {
                        "Dengan memanjatkan puji syukur ke hadirat Allah SWT atas limpahan rahmat dan karunia-Nya, kami mengundang Bapak/Ibu/Saudara/i untuk berkenan hadir dalam acara $subCategory, yang akan diselenggarakan pada:"
                    }
                InvitationCategory.KHITAN ->
                    if (isAqiqah) {
                        "Dengan memanjatkan puji syukur ke hadirat Allah SWT, kami mengundang Bapak/Ibu/Saudara/i untuk menghadiri acara $subCategory anak kami tercinta $honoredName$lineage, yang insyaAllah akan dilaksanakan pada:"
                    } else {
                        "Dengan memohon rahmat dan ridho Allah SWT, kami bermaksud menyelenggarakan $subCategory putra kami tercinta $honoredName$lineage. Kehadiran serta doa restu Bapak/Ibu/Saudara/i sangat kami harapkan pada:"
                    }
                InvitationCategory.PERNIKAHAN ->
                    if (honoredName.contains('\n')) {
                        "Dengan memohon rahmat dan ridho Allah SWT. Kami mengharap dengan hormat atas kehadiran bapak/saudara dalam acara $subCategory putra-putri kami :"
                    } else {
                        "Dengan memohon rahmat dan ridho Allah SWT, kami bermaksud menyelenggarakan acara $subCategory $displayCouple. Merupakan kebahagiaan bagi kami apabila Bapak/Ibu/Saudara/i berkenan hadir pada:"
                    }
                InvitationCategory.MASJID ->
                    "Dalam rangka mempererat ukhuwah islamiyah dan menambah ilmu agama, kami Pengurus Takmir Masjid mengundang seluruh Bapak/Ibu/Saudara/i jamaah untuk menghadiri acara $subCategory bersama $honoredName, yang insyaAllah akan dilaksanakan pada:"
                InvitationCategory.DESA ->
                    "Sehubungan dengan adanya agenda $subCategory yang harus dimusyawarahkan bersama di Desa Tenggong, maka dengan ini kami mengundang Bapak/Ibu untuk hadir pada :"
                InvitationCategory.KELUARGA -> when {
                    isUltah -> "Dengan penuh rasa syukur dan kebahagiaan, kami mengundang Bapak/Ibu/Saudara/i serta sahabat sekalian untuk merayakan acara $subCategory $honoredName, yang akan diselenggarakan pada:"
                    isWisuda -> "Dengan penuh rasa syukur dan bangga, kami mengundang Bapak/Ibu/Saudara/i untuk hadir dalam acara $subCategory $honoredName, yang akan dilaksanakan pada:"
                    else -> "Dalam rangka mempererat tali silaturahmi dan kebersamaan, kami mengundang Bapak/Ibu/Saudara/i untuk hadir dalam acara $subCategory, yang akan dilaksanakan pada:"
                }
                InvitationCategory.RAPAT_ORGANISASI ->
                    "Sehubungan dengan agenda penting organisasi/lembaga terkait $subCategory, kami mengundang Bapak/Ibu/Saudara/i untuk hadir dalam pertemuan yang akan dilaksanakan pada:"
                else ->
                    "Dengan hormat, kami mengundang Bapak/Ibu/Saudara/i untuk berkenan hadir dalam acara $subCategory yang akan diselenggarakan pada:"
            }
        }
    }

    fun defaultPrayerText(
        category: InvitationCategory,
        language: InvitationLanguage,
        subCategory: String = ""
    ): String {
        val subLower = subCategory.lowercase()
        val isAqiqah = "aqiqah" in subLower || "kelahiran" in subLower || "marhaban" in subLower
        val isHaji = "haji" in subLower || "umroh" in subLower || "walimatussafar" in subLower

        return when (category) {
            InvitationCategory.TAHLIL -> if (language == InvitationLanguage.JV) {
                "Mugi-mugi sedaya amal kesaenanipun katampi dening Allah SWT, dipun apunten sedaya kalepatanipun, lan dipun paringi panggenan ingkang mulya wonten ngarsa-Nipun. Aamiin Ya Rabbal 'Alamin."
            } else {
                "Semoga Allah SWT menerima segala amal ibadahnya, mengampuni segala khilaf dan dosanya, melapangkan alam kuburnya, serta menempatkannya di tempat terbaik di sisi-Nya. Aamiin Ya Rabbal 'Alamin."
            }
            InvitationCategory.KHITAN ->
                if (isAqiqah) {
                    "Semoga anak kami tumbuh menjadi anak yang sholeh/sholehah, sehat, cerdas, dan berbakti kepada kedua orang tua serta berguna bagi agama dan bangsa. Aamiin."
                } else {
                    "Semoga putra kami tumbuh menjadi anak yang sholeh, berbakti kepada orang tua, berguna bagi agama, nusa, dan bangsa. Aamiin."
                }
            InvitationCategory.PERNIKAHAN -> if (language == InvitationLanguage.JV) {
                "Mugi-mugi dados kulawarga ingkang sakinah, mawaddah, warahmah, saha pinaringan rahmat saking Gusti Allah SWT. Aamiin."
            } else {
                "Merupakan suatu kehormatan dan kebahagiaan bagi kami apabila Bapak/Ibu/Saudara/i berkenan hadir untuk memberikan doa restu. Semoga menjadi keluarga sakinah, mawaddah, warahmah."
            }
            InvitationCategory.SYUKURAN ->
                if (isHaji) {
                    "Semoga diberikan kesehatan, keselamatan selama perjalanan hingga kembali ke tanah air dengan predikat haji/umroh yang mabrur. Aamiin."
                } else {
                    "Semoga Allah SWT senantiasa melimpahkan keberkahan, kesehatan, keselamatan, dan kelancaran rezeki bagi kita semua. Aamiin."
                }
            InvitationCategory.MASJID -> if (language == InvitationLanguage.JV) {
                "Mugi-mugi rawuh lan niat suci kita sedaya dados amal jariyah saha mimbuhi keberkahan kangge jamaah lan kemakmuran masjid. Aamiin Ya Rabbal 'Alamin."
            } else {
                "Semoga kehadiran Bapak/Ibu/Saudara/i menjadi amal jariyah, membawa keberkahan ilmu, serta mempererat persaudaraan umat di lingkungan masjid kita. Aamiin Ya Rabbal 'Alamin."
            }
            InvitationCategory.DESA -> if (language == InvitationLanguage.JV) {
                "Mugi-mugi sedaya kagiyatan lumampah kanthi lancar, Bapak/Ibu dipun suwun rawuh tepat ing wekdalipun."
            } else {
                "Demi kelancaran acara tersebut diharapkan Bapak/Ibu/Saudara/i dapat hadir tepat pada waktunya."
            }
            InvitationCategory.KELUARGA ->
                "Kehadiran dan doa restu Anda merupakan kebahagiaan tersendiri bagi keluarga kami."
            InvitationCategory.RAPAT_ORGANISASI ->
                "Mengingat pentingnya agenda pembahasan ini, dimohon Bapak/Ibu/Saudara/i dapat hadir tepat pada waktunya."
            else -> ""
        }
    }
}
