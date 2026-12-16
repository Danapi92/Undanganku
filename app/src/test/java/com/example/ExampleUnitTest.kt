package com.example

import com.example.firebase.AiCompletedInvitationResult
import com.example.firebase.GeminiRestException
import com.example.firebase.InvitationAiService
import com.example.model.InvitationCategory
import com.example.model.InvitationLanguage
import com.example.model.InvitationProject
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.example.model.TemplateStyleGroup
import com.example.model.LayoutMode
import com.example.render.DocxInvitationExporter
import com.example.render.InvitationExportRenderer
import com.example.render.PreviewPageType
import com.example.viewmodel.InvitationViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ExampleUnitTest {
    @Test
    fun `template catalog has 500 unique templates across 8 strictly isolated folders`() {
        val all = TemplateCatalog.templates
        val tahlil = TemplateCatalog.templatesInFolder(TemplateFolder.TAHLIL)
        val walimah = TemplateCatalog.templatesInFolder(TemplateFolder.WALIMATUL_URSY)
        val khitan = TemplateCatalog.templatesInFolder(TemplateFolder.KHITAN_AQIQAH)
        val syukuran = TemplateCatalog.templatesInFolder(TemplateFolder.SYUKURAN)
        val masjid = TemplateCatalog.templatesInFolder(TemplateFolder.MASJID)
        val desa = TemplateCatalog.templatesInFolder(TemplateFolder.DESA)
        val keluarga = TemplateCatalog.templatesInFolder(TemplateFolder.KELUARGA)
        val rapat = TemplateCatalog.templatesInFolder(TemplateFolder.RAPAT_UMUM)

        assertEquals(120, tahlil.size)
        assertEquals(80, walimah.size)
        assertEquals(60, khitan.size)
        assertEquals(60, syukuran.size)
        assertEquals(50, masjid.size)
        assertEquals(40, desa.size)
        assertEquals(50, keluarga.size)
        assertEquals(40, rapat.size)
        assertEquals(500, all.size)

        assertEquals(500, all.map { it.id }.toSet().size)
        assertEquals(500, all.map { it.name }.toSet().size)
        assertEquals(TemplateStyleGroup.entries.toSet(), all.map { it.styleGroup }.toSet())
        assertEquals(InvitationCategory.entries.toSet(), all.flatMap { it.recommendedCategories }.toSet())

        // Verify zero cross-folder category mixing
        assertTrue(tahlil.all { it.recommendedCategories == listOf(InvitationCategory.TAHLIL) })
        assertTrue(walimah.all { it.recommendedCategories == listOf(InvitationCategory.PERNIKAHAN) })
        assertTrue(khitan.all { it.recommendedCategories == listOf(InvitationCategory.KHITAN) })
        assertTrue(syukuran.all { it.recommendedCategories == listOf(InvitationCategory.SYUKURAN) })
        assertTrue(masjid.all { it.recommendedCategories == listOf(InvitationCategory.MASJID) })
        assertTrue(desa.all { it.recommendedCategories == listOf(InvitationCategory.DESA) && it.bgColorHex == "#FFFFFF" })
        assertTrue(keluarga.all { it.recommendedCategories == listOf(InvitationCategory.KELUARGA) })
        assertTrue(rapat.all { tmpl ->
            tmpl.recommendedCategories.all {
                it == InvitationCategory.RAPAT_ORGANISASI || it == InvitationCategory.CUSTOM
            }
        })

        val hexPattern = Regex("^#[0-9A-Fa-f]{6}$")
        all.forEach { tmpl ->
            assertTrue("Bad bg hex on ${tmpl.id}", hexPattern.matches(tmpl.bgColorHex))
            assertTrue("Bad accent hex on ${tmpl.id}", hexPattern.matches(tmpl.accentColorHex))
            assertTrue("Bad secondary hex on ${tmpl.id}", hexPattern.matches(tmpl.secondaryColorHex))
            assertTrue("Bad text hex on ${tmpl.id}", hexPattern.matches(tmpl.textColorHex))
            assertTrue("Blank tagline on ${tmpl.id}", tmpl.tagline.isNotBlank())
        }

        assertEquals(32, TemplateCatalog.promptFlagshipTemplates.size)
        assertTrue(masjid.all { it.styleGroup == TemplateStyleGroup.MASJID_TAKLIM })
        assertTrue(desa.all { it.styleGroup == TemplateStyleGroup.DESA_NUSANTARA })
        assertTrue(walimah.all { it.styleGroup == TemplateStyleGroup.WALIMATUL_URSY })
        assertTrue(walimah.map { it.ornamentStyle }.toSet().size >= 5)
        assertTrue(walimah.map { it.frameStyle }.toSet().size >= 4)

        val masjidProj = TemplateCatalog.buildDefaultProject(InvitationCategory.MASJID, "Pengajian Akbar")
        assertEquals("UNDANGAN\nPENGAJIAN AKBAR", masjidProj.coverHeadingText())
        assertTrue(masjidProj.arabicOpening.isNotBlank())
        assertEquals("Yang InsyaAllah dilaksanakan pada :", masjidProj.scheduleIntroText())
        assertTrue(masjidProj.venueName.contains("Masjid"))
        assertEquals(PreviewPageType.TWO_UP_SHEET, InvitationExportRenderer.resolveSinglePageType(LayoutMode.fromId(masjidProj.layoutMode)))
        assertEquals(297 to 210, InvitationExportRenderer.pageDimensionsMm(masjidProj, PreviewPageType.TWO_UP_SHEET))

        val desaProj = TemplateCatalog.buildDefaultProject(InvitationCategory.DESA, "Undangan Rapat Koordinasi")
        assertTrue(desaProj.isDesaOfficialLetter())
        assertEquals("A4", desaProj.paperSize)
        assertEquals(210 to 297, InvitationExportRenderer.pageDimensionsMm(desaProj, PreviewPageType.SINGLE))
        assertTrue(desaProj.hostFamilyName.contains("KANTOR KEPALA DESA TENGGONG"))
        assertEquals("003/Pem Des/VIII/2027", desaProj.desaLetterNumber())
        assertEquals("-", desaProj.desaAttachment())
        assertTrue(desaProj.venueName.contains("Balai Desa Tenggong"))

        val walimahProj = TemplateCatalog.buildDefaultProject(InvitationCategory.PERNIKAHAN, "Walimatul Ursy")
        assertTrue(walimahProj.isWeddingCoupleLetter())
        assertTrue(walimahProj.hasTwoPartners())
        assertEquals("Undangan", walimahProj.coverHeadingText())
        assertEquals("Dhika Putri A.", walimahProj.couplePartnerOneName())
        assertEquals("M Ikmal Imani R.", walimahProj.couplePartnerTwoName())
        assertTrue(walimahProj.additionalNotes.contains("kesalahan", ignoreCase = true))
        assertEquals("walimatul_ursy_01", walimahProj.templateId)

        val rapatProj = TemplateCatalog.buildDefaultProject(InvitationCategory.RAPAT_ORGANISASI, "Rapat Komite Sekolah")
        assertEquals("", rapatProj.arabicOpening)
        assertEquals("Yang akan diselenggarakan pada :", rapatProj.scheduleIntroText())
        assertEquals(TemplateFolder.RAPAT_UMUM, InvitationCategory.RAPAT_ORGANISASI.folder())

        val ultahProj = TemplateCatalog.buildDefaultProject(InvitationCategory.KELUARGA, "Ulang Tahun Anak")
        assertEquals("", ultahProj.arabicOpening)
        assertEquals("Yang akan diselenggarakan pada :", ultahProj.scheduleIntroText())
        assertEquals(TemplateFolder.KELUARGA, InvitationCategory.KELUARGA.folder())
    }

    @Test
    fun `ai service key routing and error formatting`() {
        assertFalse(InvitationAiService.hasConfiguredApiKey("MY_GEMINI_API_KEY"))
        assertFalse(InvitationAiService.hasConfiguredApiKey(""))
        assertTrue(InvitationAiService.hasConfiguredApiKey("AIzaTestKey12345"))
        assertEquals("AQ.Test123", InvitationAiService.sanitizeApiKey(" \"AQ.Test123\" "))
        assertFalse(InvitationAiService.isVertexExpressKey("AIzaTestKey12345"))
        assertTrue(InvitationAiService.isVertexExpressKey("AQ.Abc123"))

        assertTrue(InvitationAiService.isSchemaUnsupportedError("Unknown name \"responseSchema\" at generationConfig"))
        assertFalse(InvitationAiService.isSchemaUnsupportedError("HTTP 503 Unavailable"))

        val formatted403 = InvitationAiService.formatUserFacingRestError(
            GeminiRestException(403, "Generative Language API has not been used in project 123 or it is disabled.", false)
        )
        assertTrue(formatted403.contains("generativelanguage.googleapis.com"))
        assertTrue(formatted403.contains("aistudio.google.com/apikey"))
    }

    @Test
    fun `docx exporter emits 2-up landscape twin cards in blank mode and pairs batch recipients`() {
        val project = TemplateCatalog.buildDefaultProject(
            InvitationCategory.TAHLIL,
            "Tahlil 100 Hari"
        )
        assertEquals(RecipientMode.BLANK.id, project.recipientMode)
        assertEquals("", project.recipientName)
        assertEquals("UNDANGAN\nTAHLIL", project.coverHeadingText())
        assertEquals("UNDANGAN\nTUNANGAN", InvitationProject(subCategory = "Undangan Tunangan").coverHeadingText())

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = project,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("""w:orient="landscape""""))
        assertEquals(2, Regex("UNDANGAN").findAll(docXml).count())
        assertEquals(2, Regex("TAHLIL").findAll(docXml).count())
        assertEquals(2, Regex("__________________________").findAll(docXml).count())
        assertFalse(docXml.contains("Bapak Ahmad dan Keluarga"))

        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }

        // Batch mode with 3 recipients should emit 2 landscape pages (1 page break) + 1 spare blank line
        val batchProject = project.copy(
            recipientMode = RecipientMode.BATCH.id,
            batchRecipients = listOf("Bpk. Sutrisno", "Bpk. Darmaji", "Ibu Siti Aminah")
        )
        val batchBaos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = batchProject,
            recipients = batchProject.batchRecipients,
            photoJpegBytes = null,
            outputStream = batchBaos
        )
        val batchEntries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(batchBaos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                batchEntries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val batchXml = batchEntries["word/document.xml"]!!
        assertEquals(1, Regex("""w:type="page"""").findAll(batchXml).count())
        assertTrue(batchXml.contains("Bpk. Sutrisno"))
        assertTrue(batchXml.contains("Bpk. Darmaji"))
        assertTrue(batchXml.contains("Ibu Siti Aminah"))
        assertEquals(1, Regex("__________________________").findAll(batchXml).count())
        batchEntries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun `docx exporter generates official Desa Tenggong letter XML`() {
        val desaProject = TemplateCatalog.buildDefaultProject(
            InvitationCategory.DESA,
            "Undangan Rapat Koordinasi"
        )

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = desaProject,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("PEMERINTAH KABUPATEN TULUNGAGUNG"))
        assertTrue(docXml.contains("KANTOR KEPALA DESA TENGGONG"))
        assertTrue(docXml.contains("Nomor"))
        assertTrue(docXml.contains("Lampiran"))
        assertTrue(docXml.contains("Perihal"))
        assertTrue(docXml.contains("Kepada Yth."))
        assertTrue(docXml.contains("Kepala Desa Tenggong"))
        assertEquals(1, Regex("__________________________").findAll(docXml).count())

        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun `docx exporter emits dual couple layout for Walimatul Ursy invitations`() {
        val walimahProject = TemplateCatalog.buildDefaultProject(
            InvitationCategory.PERNIKAHAN,
            "Walimatul Ursy"
        )
        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = walimahProject,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("""w:orient="landscape""""))
        assertTrue(docXml.contains("Dhika Putri A."))
        assertTrue(docXml.contains("Dengan"))
        assertTrue(docXml.contains("M Ikmal Imani R."))
        assertTrue(docXml.contains("Dusun Rame Pilang RT 20 / RW 10"))
        assertEquals(2, Regex("Mohon maaf apabila ada kesalahan").findAll(docXml).count())

        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun `docx exporter emits secular phrasing and additional notes for RAPAT_ORGANISASI invitations`() {
        val rapatProject = TemplateCatalog.buildDefaultProject(
            InvitationCategory.RAPAT_ORGANISASI,
            "Rapat Kerja Kantor"
        ).copy(additionalNotes = "Dresscode: Batik Bebas Rapi")

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = rapatProject,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("Yang akan diselenggarakan pada :"))
        assertFalse(docXml.contains("Yang InsyaAllah dilaksanakan pada :"))
        assertTrue(docXml.contains("Catatan: Dresscode: Batik Bebas Rapi"))

        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun `ai gap detector identifies missing fields and builds completion prompt for acara khitan`() {
        val incomplete = InvitationProject(
            categoryId = InvitationCategory.SYUKURAN.id,
            subCategory = "Syukuran Rumah",
            honoredPersonName = "",
            venueAddress = "",
            prayerText = "",
            additionalNotes = ""
        )
        val gaps = InvitationAiService.detectMissingParts(incomplete)
        val keys = gaps.map { it.fieldKey }.toSet()
        assertTrue(keys.contains("honoredPersonName"))
        assertTrue(keys.contains("venueAddress"))
        assertTrue(keys.contains("prayerText"))
        assertTrue(keys.contains("additionalNotes"))

        val prompt = InvitationAiService.buildCompletionPrompt(
            project = incomplete,
            userInstruction = "Tambahkan acara khitan putra kami Muhammad Rayyan",
            gaps = gaps
        )
        assertTrue(prompt.contains("Tambahkan acara khitan putra kami Muhammad Rayyan"))
        assertTrue(prompt.contains("[honoredPersonName]"))
        assertTrue(prompt.contains("KHITAN"))
    }

    @Test
    fun `ai ViewModel merge switches category safely and enforces folder isolation`() {
        val base = TemplateCatalog.buildDefaultProject(
            InvitationCategory.SYUKURAN,
            "Syukuran Rumah"
        )
        val completed = AiCompletedInvitationResult(
            categoryId = InvitationCategory.KHITAN.id,
            subCategory = "Syukuran & Walimatul Khitan",
            title = "Syukuran & Khitan Rayyan",
            honoredPersonName = "Muhammad Rayyan",
            binBinti = "Putra Bpk. Ahmad & Ibu Sari",
            hostFamilyName = "Kel. Bpk. Ahmad",
            eventDateText = "Minggu, 22 Agustus 2027",
            eventTimeText = "10.00 WIB - Selesai",
            venueName = "Kediaman Bpk. Ahmad",
            venueAddress = "Dusun Pilang RT 02 / RW 01",
            openingGreeting = "Assalamu'alaikum Warahmatullahi Wabarakatuh",
            bodyText = "Dengan memohon rahmat Allah SWT kami mengharap kehadiran Bapak/Ibu pada acara syukuran & walimatul khitan putra kami.",
            prayerText = "Semoga menjadi anak yang sholeh, sehat, dan berbakti.",
            closingText = "Wassalamu'alaikum Warahmatullahi Wabarakatuh",
            additionalNotes = "Mohon doa restu untuk ananda",
            recommendedTemplateId = TemplateCatalog.templatesInFolder(TemplateFolder.KHITAN_AQIQAH).first().id,
            addedSummary = "Menambahkan acara walimatul khitan dan melengkapi alamat."
        )

        val merged = InvitationViewModel.mergeCompletedResult(
            base = base,
            result = completed,
            applyRecommendedTemplate = false
        )
        assertEquals(base.id, merged.id)
        assertEquals(InvitationCategory.KHITAN.id, merged.categoryId)
        assertEquals("Syukuran & Walimatul Khitan", merged.subCategory)
        assertEquals("Muhammad Rayyan", merged.honoredPersonName)
        assertEquals(
            TemplateFolder.KHITAN_AQIQAH,
            TemplateCatalog.findById(merged.templateId).folder
        )
    }

    @Test
    fun `ai quick create prompt includes preferred folder and user instruction`() {
        val quickPrompt = InvitationAiService.buildQuickCreatePrompt(
            userPrompt = "Undangan pengajian akbar Maulid Nabi di Masjid",
            language = InvitationLanguage.ID,
            preferredFolder = TemplateFolder.MASJID
        )
        assertTrue(quickPrompt.contains("MASJID"))
        assertTrue(quickPrompt.contains("Undangan pengajian akbar Maulid Nabi di Masjid"))
    }

    @Test
    fun `eventAgendaText renders Acara row cleanly in Desa and 2-up DOCX without duplicate prefix`() {
        val desaWithAgenda = TemplateCatalog.buildDefaultProject(
            InvitationCategory.DESA,
            "Undangan Rapat Koordinasi"
        ).copy(eventAgendaText = "Acara : kumpulan Desa")
        assertEquals("kumpulan Desa", desaWithAgenda.normalizedEventAgenda())

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = desaWithAgenda,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("Acara"))
        assertTrue(docXml.contains("kumpulan Desa"))
        assertFalse(docXml.contains("Acara : kumpulan Desa"))

        val tahlilWithAgenda = TemplateCatalog.buildDefaultProject(
            InvitationCategory.TAHLIL,
            "Tahlil 100 Hari"
        ).copy(eventAgendaText = "Kirim Doa & Yasinan")
        val cardBaos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = tahlilWithAgenda,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = cardBaos
        )
        val cardEntries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(cardBaos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                cardEntries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val cardXml = cardEntries["word/document.xml"]!!
        assertEquals(2, Regex("Kirim Doa &amp; Yasinan").findAll(cardXml).count())
    }

    @Test
    fun `ai targeted agenda-only instruction preserves existing Desa data and only adds Acara`() {
        val userCmd1 = "hanya tambah acara Misalkan Acara : kumpulan Desa"
        val userCmd2 = "Tambahkan Acara : Kumpulan Desa"
        val broadCmd = "Tambahkan acara khitan putra kami Muhammad Rayyan"

        assertTrue(InvitationAiService.isTargetedAgendaOnlyInstruction(userCmd1))
        assertTrue(InvitationAiService.isTargetedAgendaOnlyInstruction(userCmd2))
        assertFalse(InvitationAiService.isTargetedAgendaOnlyInstruction(broadCmd))

        assertEquals("kumpulan Desa", InvitationAiService.extractAgendaFromInstruction(userCmd1))
        assertEquals("Kumpulan Desa", InvitationAiService.extractAgendaFromInstruction(userCmd2))

        val baseDesa = TemplateCatalog.buildDefaultProject(
            InvitationCategory.DESA,
            "Rapat RT / RW Desa Tenggong"
        )
        // Simulate an unruly LLM response that tried to overwrite dates/city/signer
        val rogueLlmResult = AiCompletedInvitationResult(
            categoryId = InvitationCategory.RAPAT_ORGANISASI.id,
            subCategory = "Rapat Warga",
            title = "Rapat RT 04",
            honoredPersonName = "Pengurus RT 04",
            binBinti = "Kelurahan Sukamaju",
            hostFamilyName = "Pengurus RT 04",
            eventDateText = "Minggu, 12 November 2023",
            eventTimeText = "Pukul 19.30 WIB - Selesai",
            eventAgendaText = "Kumpulan Desa",
            venueName = "Balai Warga RT 04",
            venueAddress = "Kelurahan Sukamaju",
            openingGreeting = "Assalamu'alaikum",
            bodyText = "Isi yang salah diganti AI",
            prayerText = "Doa yang salah diganti AI",
            closingText = "Penutup yang salah diganti AI",
            additionalNotes = "",
            recommendedTemplateId = TemplateCatalog.templatesInFolder(TemplateFolder.RAPAT_UMUM).first().id,
            addedSummary = "Mengubah semuanya"
        )

        val enforced = InvitationAiService.enforceTargetedCompletionRules(
            base = baseDesa,
            result = rogueLlmResult,
            userInstruction = userCmd1
        )
        val merged = InvitationViewModel.mergeCompletedResult(
            base = baseDesa,
            result = enforced,
            applyRecommendedTemplate = true
        )

        // All existing Desa Tenggong fields must remain untouched!
        assertEquals(baseDesa.categoryId, merged.categoryId)
        assertEquals(baseDesa.templateId, merged.templateId)
        assertEquals(baseDesa.hostFamilyName, merged.hostFamilyName)
        assertEquals(baseDesa.eventDateText, merged.eventDateText)
        assertEquals(baseDesa.eventTimeText, merged.eventTimeText)
        assertEquals(baseDesa.venueName, merged.venueName)
        assertEquals(baseDesa.honoredPersonName, merged.honoredPersonName)
        assertEquals(baseDesa.binBinti, merged.binBinti)
        assertEquals(baseDesa.bodyText, merged.bodyText)
        // Only eventAgendaText is added!
        assertEquals("Kumpulan Desa", merged.eventAgendaText)
        assertTrue(merged.toCreateMap("uid_test").containsKey("eventAgendaText"))
        assertTrue(merged.toUpdateMap().containsKey("eventAgendaText"))

        val completionPrompt = InvitationAiService.buildCompletionPrompt(
            project = baseDesa,
            userInstruction = userCmd1,
            gaps = InvitationAiService.detectMissingParts(baseDesa)
        )
        assertTrue(completionPrompt.contains("MODE EDIT MINIMAL AKTIF"))
        assertTrue(completionPrompt.contains("eventAgendaText"))
    }

    @Test
    fun `stripDuplicateScheduleFromBody removes duplicate schedule blocks while preserving clean prose`() {
        val duplicateOnlyBody = """
            Acara tersebut insya Allah akan diselenggarakan pada:
            Hari/Tanggal: Minggu, 27 Desember 2026
            Pukul: 19.30 WIB - Selesai
            Tempat: Kediaman Keluarga Ibu Bintang veri darmayanti
            Alamat: jalane aku ora eroh
        """.trimIndent()
        assertEquals("", InvitationProject.stripDuplicateScheduleFromBody(duplicateOnlyBody))

        val mixedBody = """
            Dengan memohon rahmat dan ridho Allah SWT, kami mengundang Bapak/Ibu pada acara syukuran kami.
            Acara tersebut insya Allah akan diselenggarakan pada:
            Hari/Tanggal: Minggu, 27 Desember 2026
            Pukul: 19.30 WIB - Selesai
            Tempat: Rumah Kami
        """.trimIndent()
        assertEquals(
            "Dengan memohon rahmat dan ridho Allah SWT, kami mengundang Bapak/Ibu pada acara syukuran kami.",
            InvitationProject.stripDuplicateScheduleFromBody(mixedBody)
        )

        val validProse = "Dengan memohon rahmat dan ridho Allah SWT, kami mengundang Bapak/Ibu untuk menghadiri acara syukuran rumah baru kami, yang insyaAllah akan dilaksanakan pada:"
        assertEquals(validProse, InvitationProject.stripDuplicateScheduleFromBody(validProse))
    }

    @Test
    fun `sanitizeGreetingAndBody rescues merged greeting prose when schedule is stripped from body`() {
        val mergedGreeting = "Assalamu'alaikum Wr. Wb. Dengan memohon rahmat dan ridho Allah SWT, kami sekeluarga bermaksud mengundang Bapak/Ibu/Saudara/i dalam acara Syukuran Rumah Baru kami."
        val duplicateBody = """
            Acara tersebut insya Allah akan diselenggarakan pada:
            Hari/Tanggal: Minggu, 27 Desember 2026
            Pukul: 19.30 WIB - Selesai
            Tempat: Kediaman Keluarga Ibu Bintang veri darmayanti
            Alamat: jalane aku ora eroh
        """.trimIndent()

        val (cleanGreeting, cleanBody) = InvitationAiService.sanitizeGreetingAndBody(
            rawGreeting = mergedGreeting,
            rawBody = duplicateBody
        )
        assertEquals("Assalamu'alaikum Wr. Wb.", cleanGreeting)
        assertEquals(
            "Dengan memohon rahmat dan ridho Allah SWT, kami sekeluarga bermaksud mengundang Bapak/Ibu/Saudara/i dalam acara Syukuran Rumah Baru kami.",
            cleanBody
        )

        val (keptGreeting, keptBody) = InvitationAiService.sanitizeGreetingAndBody(
            rawGreeting = "Assalamu'alaikum Warahmatullahi Wabarakatuh",
            rawBody = "Kami mengharap kehadiran Bapak/Ibu sekalian pada acara kami."
        )
        assertEquals("Assalamu'alaikum Warahmatullahi Wabarakatuh", keptGreeting)
        assertEquals("Kami mengharap kehadiran Bapak/Ibu sekalian pada acara kami.", keptBody)
    }

    @Test
    fun `docx exporter strips duplicate schedule lines inside bodyText while keeping main schedule table`() {
        val syukuranWithDuplicateBody = TemplateCatalog.buildDefaultProject(
            InvitationCategory.SYUKURAN,
            "Syukuran Rumah Baru"
        ).copy(
            hostFamilyName = "KELUARGA IBU BINTANG VERI DARMAYANTI",
            honoredPersonName = "KELUARGA IBU BINTANG VERI DARMAYANTI",
            eventDateText = "Minggu, 27 Desember 2026",
            eventTimeText = "19.30 WIB - Selesai",
            venueName = "Kediaman Keluarga Ibu Bintang veri darmayanti",
            venueAddress = "jalane aku ora eroh",
            openingGreeting = "Assalamu'alaikum Wr. Wb.",
            bodyText = """
                Acara tersebut insya Allah akan diselenggarakan pada:
                Hari/Tanggal: Minggu, 27 Desember 2026
                Pukul: 19.30 WIB - Selesai
                Tempat: Kediaman Keluarga Ibu Bintang veri darmayanti
                Alamat: jalane aku ora eroh
            """.trimIndent()
        )

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = syukuranWithDuplicateBody,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val docXml = entries["word/document.xml"]!!
        assertFalse(docXml.contains("Acara tersebut insya Allah"))
        assertFalse(docXml.contains("Pukul: 19.30"))
        assertEquals(2, Regex("19\\.30 WIB - Selesai").findAll(docXml).count())
        assertEquals(2, Regex("jalane aku ora eroh").findAll(docXml).count())
    }
}

