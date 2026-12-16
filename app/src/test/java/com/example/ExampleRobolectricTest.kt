package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.InvitationProject
import com.example.render.DocxInvitationExporter
import com.example.security.DPVault
import com.example.security.TamperDetectedException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Undangan Kita", appName)
    }

    @Test
    fun `encrypted vault loads verified profile and qris`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = DPVault.loadAndVerify(context)
        assertEquals("@Danapiirawan", config.handle)
        assertEquals("https://instagram.com/danapiirawan_", config.instagramUrl)
        assertEquals("https://whatsapp.com/channel/0029Vb7VHq1E50UecQWGpH25", config.waChannelUrl)
        assertEquals("https://wa.me/+6281554752875", config.contactUrl)
        assertEquals("Danapi store", config.qrisMerchant)
        assertEquals("ID1025410832824", config.qrisNmid)
        assertTrue(config.avatarBytes.isNotEmpty())
        assertTrue(config.qrisBytes.isNotEmpty())
    }

    @Test
    fun `tampered encrypted asset throws security exception with warning`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var thrown: TamperDetectedException? = null
        try {
            DPVault.loadAndVerify(context) { path ->
                if (path == "dp_qris.enc") {
                    val original = context.assets.open(path).use { it.readBytes() }
                    original[original.size - 5] = (original[original.size - 5].toInt() xor 0xFF).toByte()
                    original
                } else {
                    null
                }
            }
        } catch (e: TamperDetectedException) {
            thrown = e
        }
        assertTrue(thrown != null)
        assertTrue(thrown!!.message!!.contains("🖕"))
    }

    @Test
    fun `docx exporter creates valid editable Word OOXML with unified panels and batch page break`() {
        val project = InvitationProject(
            title = "Tahlil 100 Hari",
            subCategory = "Tahlil 100 Hari",
            hostFamilyName = "Kel. Bapak Muhammad Patel",
            honoredPersonName = "MUHAMMAD PATEL",
            eventDateText = "Jum'at, 20 Agustus 2024",
            eventTimeText = "19.00 WIB (Ba'da Isya)",
            venueName = "Musholla Al-Ikhlas",
            venueAddress = "Jl. Melati No. 12 & Musholla Al-Ikhlas"
        )
        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = project,
            recipients = listOf("Bapak Ahmad", "Bapak Budi"),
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

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/_rels/document.xml.rels"))
        assertTrue(entries.containsKey("word/styles.xml"))
        val docXml = entries["word/document.xml"]!!
        assertTrue(docXml.contains("MUHAMMAD PATEL"))
        assertTrue(docXml.contains("Bapak Ahmad"))
        assertTrue(docXml.contains("Bapak Budi"))
        assertTrue(docXml.contains("Musholla Al-Ikhlas"))
        assertTrue(docXml.contains("<w:br w:type=\"page\"/>"))

        // Ensure all generated XML files are strictly well-formed
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun `default project starts blank with handwriting lines in docx`() {
        val project = com.example.model.TemplateCatalog.buildDefaultProject(
            com.example.model.InvitationCategory.TAHLIL,
            "Tahlil 100 Hari"
        )
        assertEquals(com.example.model.RecipientMode.BLANK.id, project.recipientMode)
        assertEquals("", project.recipientName)

        val baos = ByteArrayOutputStream()
        DocxInvitationExporter.writeDocxToStream(
            project = project,
            recipients = listOf(null),
            photoJpegBytes = null,
            outputStream = baos
        )
        var docXml = ""
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    docXml = zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        assertEquals(1, Regex("__________________________").findAll(docXml).count())
        assertTrue(!docXml.contains("Bapak Ahmad dan Keluarga"))
    }

    @Test
    fun `ai service validates secrets key and parses gemini rest json`() {
        assertTrue(!com.example.firebase.InvitationAiService.hasConfiguredApiKey("MY_GEMINI_API_KEY"))
        assertTrue(!com.example.firebase.InvitationAiService.hasConfiguredApiKey(""))
        assertTrue(com.example.firebase.InvitationAiService.hasConfiguredApiKey("AIzaTestKey12345"))
        assertTrue(!com.example.firebase.InvitationAiService.isVertexExpressKey("AIzaTestKey12345"))
        assertTrue(com.example.firebase.InvitationAiService.isVertexExpressKey("AQ.Abc123"))

        val project = InvitationProject()
        val reqBody = com.example.firebase.InvitationAiService.buildRestRequestBody("Halo")
        val reqJson = org.json.JSONObject(reqBody)
        assertEquals("application/json", reqJson.getJSONObject("generationConfig").getString("responseMimeType"))
        assertTrue(reqJson.getJSONObject("generationConfig").has("responseSchema"))
        assertTrue(reqBody.contains("recommendedTemplateId"))

        val noSchemaBody = com.example.firebase.InvitationAiService.buildRestRequestBody("Halo", includeResponseSchema = false)
        val noSchemaJson = org.json.JSONObject(noSchemaBody)
        assertTrue(!noSchemaJson.getJSONObject("generationConfig").has("responseSchema"))

        val modelsJson = """
            {
              "models": [
                {"name": "models/text-embedding-004", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.1-flash-tts-preview", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
        """.trimIndent()
        val picked = com.example.firebase.InvitationAiService.pickBestDiscoveredModels(modelsJson)
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash"), picked)

        val mockResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"openingGreeting\":\"Assalamu'alaikum\",\"bodyText\":\"Kami mengundang Bapak/Ibu\",\"prayerText\":\"Semoga berkah\",\"closingText\":\"Wassalamu'alaikum\",\"recommendedTemplateId\":\"islamic_gold_luxury\",\"recommendationReason\":\"Sesuai tema tahlil\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val extracted = com.example.firebase.InvitationAiService.extractTextFromRestResponse(mockResponse)
        val parsed = com.example.firebase.InvitationAiService.parseAiResponseJson(extracted, project)
        assertEquals("Assalamu'alaikum", parsed.openingGreeting)
        assertEquals("islamic_gold_luxury", parsed.recommendedTemplateId)

        val fenced = "```json\n{\"openingGreeting\":\"Sugeng rawuh\",\"bodyText\":\"Ngaturi\",\"prayerText\":\"Mugi berkah\",\"closingText\":\"Matur nuwun\",\"recommendedTemplateId\":\"islamic_gold_luxury\",\"recommendationReason\":\"Pas\"}\n```"
        val parsedFenced = com.example.firebase.InvitationAiService.parseAiResponseJson(fenced, project)
        assertEquals("Sugeng rawuh", parsedFenced.openingGreeting)

        val syukuranBase = com.example.model.TemplateCatalog.buildDefaultProject(
            com.example.model.InvitationCategory.SYUKURAN,
            "Syukuran Rumah"
        )
        val completionJson = """
            {
              "categoryId": "KHITAN",
              "subCategory": "Syukuran & Walimatul Khitan",
              "title": "Syukuran & Khitan Rayyan",
              "honoredPersonName": "Muhammad Rayyan",
              "binBinti": "Putra Bpk. Ahmad & Ibu Sari",
              "hostFamilyName": "Kel. Bpk. Ahmad",
              "eventDateText": "Minggu, 22 Agustus 2027",
              "eventTimeText": "10.00 WIB - Selesai",
              "venueName": "Kediaman Bpk. Ahmad",
              "venueAddress": "Dusun Pilang RT 02 / RW 01",
              "openingGreeting": "Assalamu'alaikum",
              "bodyText": "Kami mengundang Bapak/Ibu pada acara syukuran & khitan putra kami.",
              "prayerText": "Semoga menjadi anak sholeh.",
              "closingText": "Wassalamu'alaikum",
              "additionalNotes": "Mohon doa restu",
              "recommendedTemplateId": "desa_01",
              "addedSummary": "Menambahkan acara walimatul khitan."
            }
        """.trimIndent()
        val parsedComplete = com.example.firebase.InvitationAiService.parseCompletedInvitationJson(completionJson, syukuranBase)
        assertEquals("KHITAN", parsedComplete.categoryId)
        assertEquals(
            com.example.model.TemplateFolder.KHITAN_AQIQAH,
            com.example.model.TemplateCatalog.findById(parsedComplete.recommendedTemplateId).folder
        )
        assertEquals("Menambahkan acara walimatul khitan.", parsedComplete.addedSummary)

        val recipientJson = """
            {
              "suggestedListName": "Warga RT 03",
              "recipients": ["Bapak Ahmad", "Ibu Siti", "Bapak Ahmad", "  ", "Bapak Budi"],
              "summary": "Berhasil merapikan 3 nama tamu."
            }
        """.trimIndent()
        val parsedList = com.example.firebase.InvitationAiService.parseRecipientAssistJson(recipientJson)
        assertEquals("Warga RT 03", parsedList.suggestedListName)
        assertEquals(listOf("Bapak Ahmad", "Ibu Siti", "Bapak Budi"), parsedList.recipients)
    }
}
