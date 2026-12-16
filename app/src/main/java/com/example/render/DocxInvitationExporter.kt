package com.example.render

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.InvitationProject
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.PhotoPlacement
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Generates an editable Microsoft Word (.docx) OOXML package natively on Android.
 * Every text field, schedule table, and recipient box renders as real editable Word paragraphs/tables
 * arranged in the unified 1-sheet layout so users can edit and print without page splitting.
 */
object DocxInvitationExporter {

    private const val DOCX_MIME =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    fun exportDocx(context: Context, project: InvitationProject): ExportResult {
        val recipients = project.batchRecipients.filter { it.isNotBlank() }
        val effectiveList: List<String?> = when {
            project.recipientMode == RecipientMode.BATCH.id && recipients.isNotEmpty() -> recipients
            project.recipientMode == RecipientMode.BLANK.id -> listOf(null)
            else -> listOf(project.recipientName)
        }

        val photoJpegBytes = if (project.isDesaOfficialLetter()) {
            loadDesaLogoAsJpeg(context, project)
        } else {
            loadPhotoAsJpeg(context, project)
        }

        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "undangan" }
        val fileName = "${safeTitle}_${System.currentTimeMillis()}.docx"
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(cacheDir, fileName)

        FileOutputStream(outFile).use { fos ->
            writeDocxToStream(project, effectiveList, photoJpegBytes, fos)
        }

        var displayLocation = "Cache/$fileName"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, DOCX_MIME)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UndanganKitaAI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val dlUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (dlUri != null) {
                resolver.openOutputStream(dlUri)?.use { os ->
                    outFile.inputStream().use { it.copyTo(os) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(dlUri, values, null, null)
                displayLocation = "Downloads/UndanganKitaAI/$fileName"
            }
        }

        val layoutMode = LayoutMode.fromId(project.layoutMode)
        val isTwoUp = !project.isDesaOfficialLetter() && layoutMode == LayoutMode.TWO_PAGE
        val pageCount = if (isTwoUp) effectiveList.chunked(2).size else effectiveList.size

        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        return ExportResult(uri = shareUri, displayPath = displayLocation, pageCount = pageCount)
    }

    fun writeDocxToStream(
        project: InvitationProject,
        recipients: List<String?>,
        photoJpegBytes: ByteArray?,
        outputStream: OutputStream
    ) {
        ZipOutputStream(outputStream).use { zip ->
            addZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(photoJpegBytes != null))
            addZipEntry(zip, "_rels/.rels", buildRootRelsXml())
            addZipEntry(zip, "word/_rels/document.xml.rels", buildDocumentRelsXml(photoJpegBytes != null))
            addZipEntry(zip, "word/styles.xml", buildStylesXml())
            addZipEntry(zip, "word/document.xml", buildDocumentXml(project, recipients, photoJpegBytes != null))
            if (photoJpegBytes != null) {
                zip.putNextEntry(ZipEntry("word/media/photo1.jpg"))
                zip.write(photoJpegBytes)
                zip.closeEntry()
            }
        }
    }

    private fun addZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun loadDesaLogoAsJpeg(context: Context, project: InvitationProject): ByteArray? {
        if (!project.desaShowsKopLogo()) return null
        val custom = loadPhotoAsJpeg(context, project)
        if (custom != null) return custom
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_logo_desa_tenggong) ?: return null
            ByteArrayOutputStream().use { baos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
                baos.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun loadPhotoAsJpeg(context: Context, project: InvitationProject): ByteArray? {
        if (project.photoUri.isBlank() || project.photoPlacement == PhotoPlacement.NONE.id) return null
        val bmp = InvitationExportRenderer.loadPhotoBitmap(context, project.photoUri) ?: return null
        return try {
            val maxDim = 540
            val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).roundToInt().coerceAtLeast(1),
                    (bmp.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else bmp
            ByteArrayOutputStream().use { baos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                baos.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildContentTypesXml(hasPhoto: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        if (hasPhoto) {
            append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
        }
        append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>""")
        append("""</Relationships>""")
    }

    private fun buildDocumentRelsXml(hasPhoto: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        if (hasPhoto) {
            append("""<Relationship Id="rIdPhoto1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/photo1.jpg"/>""")
        }
        append("""</Relationships>""")
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Georgia" w:hAnsi="Georgia" w:cs="Traditional Arabic"/>
        <w:sz w:val="20"/>
        <w:szCs w:val="20"/>
      </w:rPr>
    </w:rPrDefault>
    <w:pPrDefault>
      <w:pPr>
        <w:spacing w:after="40" w:line="250" w:lineRule="auto"/>
      </w:pPr>
    </w:pPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
  </w:style>
</w:styles>"""

    private fun buildDocumentXml(
        project: InvitationProject,
        recipients: List<String?>,
        hasPhoto: Boolean
    ): String {
        val template = TemplateCatalog.findById(project.templateId)
        val accentHex = normalizeWordHex(project.accentColorHex, normalizeWordHex(template.accentColorHex, "B8860B"))
        val bgHex = normalizeWordHex(project.bgColorHex, normalizeWordHex(template.bgColorHex, "FFFFFF"))
        val isDarkBg = isHexDark(bgHex)
        val textHex = if (isDarkBg) "FDF8EE" else normalizeWordHex(template.textColorHex, "1F1B16")

        val layoutMode = LayoutMode.fromId(project.layoutMode)
        val isTwoUp = !project.isDesaOfficialLetter() && layoutMode == LayoutMode.TWO_PAGE
        val isLandscape = !project.isDesaOfficialLetter() && (isTwoUp || layoutMode == LayoutMode.FOLDED)
        val size = PaperSize.fromId(project.paperSize)
        val baseWMm = if (size == PaperSize.CUSTOM) project.customWidthMm.coerceIn(50, 500) else size.widthMm
        val baseHMm = if (size == PaperSize.CUSTOM) project.customHeightMm.coerceIn(50, 500) else size.heightMm
        val (wMm, hMm) = when {
            isTwoUp && (size == PaperSize.A4 || size == PaperSize.A5) -> 297 to 210
            isLandscape -> (baseWMm * 2).coerceIn(200, 460) to baseHMm
            else -> baseWMm to baseHMm
        }

        val pgW = (wMm * 56.6929f).roundToInt()
        val pgH = (hMm * 56.6929f).roundToInt()
        val marginSide = if (isTwoUp) 300 else 480
        val marginTB = if (isTwoUp) 280 else 380
        val contentTwips = (pgW - marginSide * 2).coerceAtLeast(4000)

        val wordAlign = "center"
        var docPrCounter = 1
        fun nextDocPrId(): Int = docPrCounter++

        val scale = project.fontScale.toFloat().coerceIn(0.8f, 1.25f)
        fun hp(pt: Float): Int = ((pt * scale) * 2f).roundToInt().coerceIn(14, 56)

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """)
            append("""xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """)
            append("""xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """)
            append("""xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """)
            append("""xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
            append("<w:body>")

            if (isTwoUp) {
                val gutterW = 240
                val cardColW = ((contentTwips - gutterW) / 2).coerceAtLeast(3200)
                val cardInnerW = (cardColW - 40).coerceAtLeast(3000)
                val pairs = recipients.chunked(2)

                pairs.forEachIndexed { idx, pair ->
                    if (idx > 0) {
                        append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                    }

                    val leftOverride = pair[0]
                    val leftRecipient = leftOverride ?: project.recipientName
                    val leftIsBlank = (project.recipientMode == RecipientMode.BLANK.id && leftOverride == null) ||
                        leftRecipient.isBlank()

                    val isBatchSheet = project.recipientMode == RecipientMode.BATCH.id && leftOverride != null
                    val rightOverride = pair.getOrNull(1)
                    val rightRecipient = when {
                        isBatchSheet && rightOverride != null -> rightOverride
                        isBatchSheet -> ""
                        else -> leftRecipient
                    }
                    val rightIsBlank = when {
                        isBatchSheet && rightOverride != null -> rightOverride.isBlank()
                        isBatchSheet -> true
                        else -> leftIsBlank
                    }

                    // 2-Up Outer Borderless Table: [ Left Card | Cut Gutter | Right Card ]
                    append("<w:tbl>")
                    append(borderlessTableProperties(contentTwips, centerAlign = true))
                    append("<w:tblGrid><w:gridCol w:w=\"$cardColW\"/><w:gridCol w:w=\"$gutterW\"/><w:gridCol w:w=\"$cardColW\"/></w:tblGrid>")
                    append("<w:tr>")

                    append("<w:tc>")
                    append(cellProperties(cardColW, null, padTop = 0, padBottom = 0, padLR = 10, vAlign = "top"))
                    append(
                        buildUnifiedCardXml(
                            project = project,
                            effectiveRecipient = leftRecipient,
                            isBlank = leftIsBlank,
                            hasPhoto = hasPhoto,
                            cardTwips = cardInnerW,
                            accentHex = accentHex,
                            bgHex = bgHex,
                            textHex = textHex,
                            isDarkBg = isDarkBg,
                            wordAlign = wordAlign,
                            compactMode = true,
                            hp = ::hp,
                            nextDocPrId = ::nextDocPrId
                        )
                    )
                    append("""<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="20" w:lineRule="exact"/></w:pPr></w:p>""")
                    append("</w:tc>")

                    append("<w:tc>")
                    append(cellProperties(gutterW, null, padTop = 0, padBottom = 0, padLR = 0, vAlign = "center"))
                    append("""<w:p><w:pPr><w:spacing w:before="0" w:after="0"/></w:pPr></w:p>""")
                    append("</w:tc>")

                    append("<w:tc>")
                    append(cellProperties(cardColW, null, padTop = 0, padBottom = 0, padLR = 10, vAlign = "top"))
                    append(
                        buildUnifiedCardXml(
                            project = project,
                            effectiveRecipient = rightRecipient,
                            isBlank = rightIsBlank,
                            hasPhoto = hasPhoto,
                            cardTwips = cardInnerW,
                            accentHex = accentHex,
                            bgHex = bgHex,
                            textHex = textHex,
                            isDarkBg = isDarkBg,
                            wordAlign = wordAlign,
                            compactMode = true,
                            hp = ::hp,
                            nextDocPrId = ::nextDocPrId
                        )
                    )
                    append("""<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="20" w:lineRule="exact"/></w:pPr></w:p>""")
                    append("</w:tc>")

                    append("</w:tr></w:tbl>")
                }
            } else {
                recipients.forEachIndexed { idx, recipientOverride ->
                    if (idx > 0) {
                        append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                    }

                    val effectiveRecipient = recipientOverride ?: project.recipientName
                    val isBlank = (project.recipientMode == RecipientMode.BLANK.id && recipientOverride == null) ||
                        effectiveRecipient.isBlank()

                    if (project.isDesaOfficialLetter()) {
                        append(
                            buildDesaOfficialDocxPage(
                                project = project,
                                effectiveRecipient = effectiveRecipient,
                                isBlank = isBlank,
                                hasLogo = hasPhoto,
                                contentTwips = contentTwips,
                                hp = ::hp,
                                nextDocPrId = ::nextDocPrId
                            )
                        )
                        return@forEachIndexed
                    }

                    append(
                        buildUnifiedCardXml(
                            project = project,
                            effectiveRecipient = effectiveRecipient,
                            isBlank = isBlank,
                            hasPhoto = hasPhoto,
                            cardTwips = contentTwips,
                            accentHex = accentHex,
                            bgHex = bgHex,
                            textHex = textHex,
                            isDarkBg = isDarkBg,
                            wordAlign = wordAlign,
                            compactMode = false,
                            hp = ::hp,
                            nextDocPrId = ::nextDocPrId
                        )
                    )
                }
            }

            // Document Page Size & Margins
            val orientAttr = if (isLandscape) """ w:orient="landscape"""" else ""
            append("<w:sectPr>")
            append("""<w:pgSz w:w="$pgW" w:h="$pgH"$orientAttr/>""")
            append("""<w:pgMar w:top="$marginTB" w:right="$marginSide" w:bottom="$marginTB" w:left="$marginSide" w:header="200" w:footer="200" w:gutter="0"/>""")
            append("</w:sectPr>")
            append("</w:body></w:document>")
        }
    }

    private fun buildUnifiedCardXml(
        project: InvitationProject,
        effectiveRecipient: String,
        isBlank: Boolean,
        hasPhoto: Boolean,
        cardTwips: Int,
        accentHex: String,
        bgHex: String,
        textHex: String,
        isDarkBg: Boolean,
        wordAlign: String,
        compactMode: Boolean,
        hp: (Float) -> Int,
        nextDocPrId: () -> Int
    ): String = buildString {
        val k = if (compactMode) 0.90f else 1.0f
        val leftColW = (cardTwips * 0.48f).roundToInt()
        val rightColW = cardTwips - leftColW

        // TOP PANEL TABLE (Host + Title + Date on Left | Kepada Yth + Recipient Box on Right)
        append("<w:tbl>")
        append(tableProperties(cardTwips, accentHex, bgHex, borderSz = 12))
        append("<w:tblGrid><w:gridCol w:w=\"$leftColW\"/><w:gridCol w:w=\"$rightColW\"/></w:tblGrid>")
        append("<w:tr>")

        val isWedding = project.isWeddingCoupleLetter()
        val coverTitle = project.coverHeadingText()
        val isSingleUndangan = coverTitle == "Undangan"

        // Top-Left Cell
        append("<w:tc>")
        append(cellProperties(leftColW, bgHex, padTop = 100, padBottom = 100, padLR = 120, vAlign = "center"))
        append(paragraph(project.hostFamilyName, "center", if (isWedding) textHex else textHex, hp(9.0f * k), bold = isWedding, spaceAfter = if (isWedding && project.venueAddress.isNotBlank()) 10 else 40))
        if (isWedding && project.venueAddress.isNotBlank()) {
            append(paragraph(project.venueAddress, "center", textHex, hp(7.8f * k), bold = false, spaceAfter = 40))
        }
        if (hasPhoto && project.photoPlacement == PhotoPlacement.TOP_BADGE.id) {
            append(inlinePhotoParagraph(cxEmu = 560000L, cyEmu = 560000L, docPrId = nextDocPrId()))
        }
        append(paragraph(coverTitle, "center", if (isSingleUndangan) textHex else accentHex, hp(if (isSingleUndangan) 16.5f * k else 14.0f * k), bold = true, italic = isSingleUndangan, spaceAfter = 40))
        append(paragraph(project.eventDateText, "center", textHex, hp(9.0f * k), italic = isWedding, spaceAfter = 10))
        append("</w:tc>")

        // Top-Right Cell (Kepada Yth + Boxed Recipient + optional wedding footnote)
        append("<w:tc>")
        append(cellProperties(rightColW, bgHex, padTop = 100, padBottom = 100, padLR = 120, vAlign = "center"))
        append(
            paragraph(
                project.recipientPrefix.ifBlank { "Kepada yang Terhormat Bapak/Ibu/Saudara/i :" },
                "center", textHex, hp(8.5f * k), italic = true, spaceAfter = 50
            )
        )
        val boxW = (rightColW - 280).coerceAtLeast(1600)
        val boxBg = if (isDarkBg) "263B32" else "FFFFFF"
        val lineHex = if (isDarkBg) "CCCCCC" else "777777"
        append("<w:tbl>")
        append(tableProperties(boxW, accentHex, boxBg, borderSz = 8, centerAlign = true))
        append("<w:tblGrid><w:gridCol w:w=\"$boxW\"/></w:tblGrid>")
        append("<w:tr><w:tc>")
        append(cellProperties(boxW, boxBg, padTop = 210, padBottom = 80, padLR = 90, vAlign = "bottom"))
        if (isBlank) {
            append(paragraph("__________________________", "center", lineHex, hp(9.0f * k), spaceAfter = 35))
        } else {
            append(
                paragraph(
                    effectiveRecipient,
                    "center", textHex, hp(10.8f * k), bold = true, spaceAfter = 40
                )
            )
        }
        if (project.recipientSuffix.isNotBlank()) {
            append(paragraph(project.recipientSuffix, "center", accentHex, hp(8.5f * k), italic = true, spaceAfter = 10))
        }
        append("</w:tc></w:tr></w:tbl>")
        if (isWedding && project.additionalNotes.isNotBlank()) {
            append(paragraph(project.additionalNotes, "center", textHex, hp(7.2f * k), italic = true, spaceAfter = 10))
        } else {
            append("""<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="20" w:lineRule="exact"/></w:pPr></w:p>""")
        }
        append("</w:tc>")

        append("</w:tr></w:tbl>")

        // Small gap between Top & Bottom framed panels
        append("""<w:p><w:pPr><w:spacing w:before="30" w:after="30" w:line="90" w:lineRule="exact"/></w:pPr></w:p>""")

        // BOTTOM PANEL TABLE
        append("<w:tbl>")
        append(tableProperties(cardTwips, accentHex, bgHex, borderSz = 12))
        append("<w:tblGrid><w:gridCol w:w=\"$cardTwips\"/></w:tblGrid>")
        append("<w:tr><w:tc>")
        append(cellProperties(cardTwips, bgHex, padTop = 130, padBottom = 130, padLR = 180, vAlign = "top"))

        if (hasPhoto && project.photoPlacement == PhotoPlacement.INSIDE_HEADER.id) {
            append(inlinePhotoParagraph(cxEmu = 600000L, cyEmu = 600000L, docPrId = nextDocPrId()))
        }
        if (project.arabicOpening.isNotBlank()) {
            append(paragraph(project.arabicOpening, wordAlign, accentHex, hp(14.0f * k), bold = false, spaceAfter = 30, rtl = true))
        }
        if (project.arabicQuote.isNotBlank()) {
            append(paragraph(project.arabicQuote, wordAlign, textHex, hp(11.2f * k), spaceAfter = 40, rtl = true))
        }
        if (project.openingGreeting.isNotBlank()) {
            append(paragraph(project.openingGreeting, wordAlign, textHex, hp(9.4f * k), italic = true, spaceAfter = 55))
        }
        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            append(paragraph(cleanBody, wordAlign, textHex, hp(9.4f * k), spaceAfter = 70))
        }

        val hasTwoPartners = project.hasTwoPartners()
        if (project.honoredPersonName.isNotBlank()) {
            if (hasPhoto && project.photoPlacement == PhotoPlacement.BOTTOM_ACCENT.id) {
                append(inlinePhotoParagraph(cxEmu = 560000L, cyEmu = 560000L, docPrId = nextDocPrId()))
            }
            if (hasTwoPartners) {
                append(paragraph(project.couplePartnerOneName(), "center", accentHex, hp(13.0f * k), bold = true, italic = true, spaceAfter = 10))
                if (project.couplePartnerOneLineage().isNotBlank()) {
                    append(paragraph(project.couplePartnerOneLineage(), "center", textHex, hp(8.6f * k), italic = true, spaceAfter = 15))
                }
                append(paragraph("Dengan", "center", textHex, hp(8.6f * k), spaceAfter = 15))
                append(paragraph(project.couplePartnerTwoName(), "center", accentHex, hp(13.0f * k), bold = true, italic = true, spaceAfter = 10))
                if (project.couplePartnerTwoLineage().isNotBlank()) {
                    append(paragraph(project.couplePartnerTwoLineage(), "center", textHex, hp(8.6f * k), italic = true, spaceAfter = 55))
                }
            } else {
                append(paragraph(project.honoredPersonName.uppercase(), "center", accentHex, hp(13.0f * k), bold = true, spaceAfter = 20))
                if (project.binBinti.isNotBlank()) {
                    append(paragraph(project.binBinti, "center", textHex, hp(9.0f * k), spaceAfter = 65))
                }
            }
        }

        append(paragraph(project.scheduleIntroText(), "center", textHex, hp(9.0f * k), spaceAfter = 45))

        val schedTotal = (cardTwips - 720).coerceAtLeast(2600)
        val schedLabelW = (schedTotal * 0.28f).roundToInt()
        val schedColonW = 200
        val schedValW = schedTotal - schedLabelW - schedColonW
        append("<w:tbl>")
        append(borderlessTableProperties(schedTotal, centerAlign = true))
        append("<w:tblGrid><w:gridCol w:w=\"$schedLabelW\"/><w:gridCol w:w=\"$schedColonW\"/><w:gridCol w:w=\"$schedValW\"/></w:tblGrid>")
        val commaIdx = project.eventDateText.indexOf(',')
        val agenda = project.normalizedEventAgenda()
        val schedRows = if (hasTwoPartners && commaIdx in 1 until project.eventDateText.length - 1) {
            val placeVal = listOf(project.venueName, project.venueAddress).filter { it.isNotBlank() }.joinToString(", ")
            listOfNotNull(
                "Hari" to project.eventDateText.substring(0, commaIdx).trim(),
                "Tanggal" to project.eventDateText.substring(commaIdx + 1).trim(),
                "Pukul" to project.eventTimeText,
                "Tempat" to placeVal,
                if (agenda.isNotBlank()) "Acara" to agenda else null
            )
        } else {
            listOfNotNull(
                "Hari / Tanggal" to project.eventDateText,
                "Waktu" to project.eventTimeText,
                "Tempat" to project.venueName,
                if (project.venueAddress.isNotBlank()) "Alamat" to project.venueAddress else null,
                if (agenda.isNotBlank()) "Acara" to agenda else null
            )
        }
        schedRows.forEach { (label, value) ->
            append("<w:tr>")
            append("<w:tc>${cellProperties(schedLabelW, null, padTop = 20, padBottom = 20, padLR = 40)}")
            append(paragraph(label, "left", accentHex, hp(9.0f * k), bold = true, spaceAfter = 8))
            append("</w:tc>")
            append("<w:tc>${cellProperties(schedColonW, null, padTop = 20, padBottom = 20, padLR = 10)}")
            append(paragraph(":", "center", accentHex, hp(9.0f * k), bold = true, spaceAfter = 8))
            append("</w:tc>")
            append("<w:tc>${cellProperties(schedValW, null, padTop = 20, padBottom = 20, padLR = 40)}")
            append(paragraph(value, "left", textHex, hp(9.0f * k), spaceAfter = 8))
            append("</w:tc>")
            append("</w:tr>")
        }
        append("</w:tbl>")

        append("""<w:p><w:pPr><w:spacing w:before="30" w:after="30" w:line="60" w:lineRule="exact"/></w:pPr></w:p>""")
        if (project.prayerText.isNotBlank()) {
            append(paragraph(project.prayerText, wordAlign, textHex, hp(9.0f * k), spaceAfter = 55))
        }
        if (project.closingText.isNotBlank()) {
            append(paragraph(project.closingText, wordAlign, textHex, hp(9.0f * k), italic = true, spaceAfter = 60))
        }
        if (!isWedding && project.additionalNotes.isNotBlank()) {
            append(paragraph("Catatan: ${project.additionalNotes}", wordAlign, textHex, hp(8.2f * k), spaceAfter = 55))
        }
        append(paragraph("Hormat kami :", "center", textHex, hp(9.0f * k), spaceAfter = 20))
        append(paragraph(project.hostFamilyName.uppercase(), "center", accentHex, hp(10.8f * k), bold = true, spaceAfter = 15))

        append("</w:tc></w:tr></w:tbl>")
    }

    private fun tableProperties(
        widthTwips: Int,
        borderHex: String,
        bgHex: String?,
        borderSz: Int,
        centerAlign: Boolean = true
    ): String = buildString {
        append("<w:tblPr>")
        append("""<w:tblW w:w="$widthTwips" w:type="dxa"/>""")
        if (centerAlign) append("""<w:jc w:val="center"/>""")
        append("<w:tblBorders>")
        listOf("top", "left", "bottom", "right").forEach { side ->
            append("""<w:$side w:val="single" w:sz="$borderSz" w:space="0" w:color="$borderHex"/>""")
        }
        append("""<w:insideH w:val="none"/><w:insideV w:val="none"/>""")
        append("</w:tblBorders>")
        if (!bgHex.isNullOrBlank()) {
            append("""<w:shd w:val="clear" w:color="auto" w:fill="$bgHex"/>""")
        }
        append("</w:tblPr>")
    }

    private fun borderlessTableProperties(widthTwips: Int, centerAlign: Boolean): String = buildString {
        append("<w:tblPr>")
        append("""<w:tblW w:w="$widthTwips" w:type="dxa"/>""")
        if (centerAlign) append("""<w:jc w:val="center"/>""")
        append("<w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { side ->
            append("""<w:$side w:val="none"/>""")
        }
        append("</w:tblBorders></w:tblPr>")
    }

    private fun cellProperties(
        widthTwips: Int,
        bgHex: String?,
        padTop: Int,
        padBottom: Int,
        padLR: Int,
        vAlign: String = "top"
    ): String = buildString {
        append("<w:tcPr>")
        append("""<w:tcW w:w="$widthTwips" w:type="dxa"/>""")
        append("""<w:vAlign w:val="$vAlign"/>""")
        append("<w:tcMar>")
        append("""<w:top w:w="$padTop" w:type="dxa"/>""")
        append("""<w:left w:w="$padLR" w:type="dxa"/>""")
        append("""<w:bottom w:w="$padBottom" w:type="dxa"/>""")
        append("""<w:right w:w="$padLR" w:type="dxa"/>""")
        append("</w:tcMar>")
        if (!bgHex.isNullOrBlank()) {
            append("""<w:shd w:val="clear" w:color="auto" w:fill="$bgHex"/>""")
        }
        append("</w:tcPr>")
    }

    private fun buildDesaOfficialDocxPage(
        project: InvitationProject,
        effectiveRecipient: String,
        isBlank: Boolean,
        hasLogo: Boolean,
        contentTwips: Int,
        hp: (Float) -> Int,
        nextDocPrId: () -> Int
    ): String = buildString {
        val ink = "111111"
        val (kop1, kop2, kop3) = project.desaKopLines()
        val logoColW = if (hasLogo) 1350 else 0
        val kopTextColW = contentTwips - logoColW

        // 1. Official Kop Surat table with double bottom rule
        append("<w:tbl>")
        append("<w:tblPr>")
        append("""<w:tblW w:w="$contentTwips" w:type="dxa"/>""")
        append("""<w:jc w:val="center"/>""")
        append("<w:tblBorders>")
        append("""<w:top w:val="none"/><w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>""")
        append("""<w:bottom w:val="double" w:sz="12" w:space="0" w:color="$ink"/>""")
        append("</w:tblBorders></w:tblPr>")
        if (hasLogo) {
            append("<w:tblGrid><w:gridCol w:w=\"$logoColW\"/><w:gridCol w:w=\"$kopTextColW\"/></w:tblGrid>")
        } else {
            append("<w:tblGrid><w:gridCol w:w=\"$contentTwips\"/></w:tblGrid>")
        }
        append("<w:tr>")
        if (hasLogo) {
            append("<w:tc>${cellProperties(logoColW, null, padTop = 40, padBottom = 100, padLR = 60, vAlign = "center")}")
            append(inlinePhotoParagraph(cxEmu = 820000L, cyEmu = 820000L, rectShape = true, docPrId = nextDocPrId()))
            append("</w:tc>")
        }
        append("<w:tc>${cellProperties(kopTextColW, null, padTop = 40, padBottom = 100, padLR = 80, vAlign = "center")}")
        append(paragraph(kop1.uppercase(), "center", ink, hp(12.5f), bold = true, spaceAfter = 15))
        append(paragraph(kop2.uppercase(), "center", ink, hp(12.0f), bold = true, spaceAfter = 15))
        append(paragraph(kop3.uppercase(), "center", ink, hp(13.5f), bold = true, spaceAfter = 25))
        if (project.venueAddress.isNotBlank()) {
            append(paragraph(project.venueAddress, "center", ink, hp(9.0f), spaceAfter = 20))
        }
        append("</w:tc></w:tr></w:tbl>")

        append("""<w:p><w:pPr><w:spacing w:before="80" w:after="60"/></w:pPr></w:p>""")

        // 2. Metadata: Nomor / Lampiran / Perihal on Left | City & Date on Right
        val metaLabelW = 1250
        val metaColonW = 200
        val metaRightW = (contentTwips * 0.36f).roundToInt()
        val metaValW = contentTwips - metaLabelW - metaColonW - metaRightW
        append("<w:tbl>")
        append(borderlessTableProperties(contentTwips, centerAlign = true))
        append("<w:tblGrid><w:gridCol w:w=\"$metaLabelW\"/><w:gridCol w:w=\"$metaColonW\"/><w:gridCol w:w=\"$metaValW\"/><w:gridCol w:w=\"$metaRightW\"/></w:tblGrid>")
        val metaRows = listOf(
            Triple("Nomor", project.desaLetterNumber(), project.desaCityDate()),
            Triple("Lampiran", project.desaAttachment(), ""),
            Triple("Perihal", project.subCategory.ifBlank { "Undangan Rapat Koordinasi" }, "")
        )
        metaRows.forEach { (label, valText, rightText) ->
            append("<w:tr>")
            append("<w:tc>${cellProperties(metaLabelW, null, padTop = 20, padBottom = 20, padLR = 20)}")
            append(paragraph(label, "left", ink, hp(10.5f), spaceAfter = 10))
            append("</w:tc>")
            append("<w:tc>${cellProperties(metaColonW, null, padTop = 20, padBottom = 20, padLR = 10)}")
            append(paragraph(":", "center", ink, hp(10.5f), spaceAfter = 10))
            append("</w:tc>")
            append("<w:tc>${cellProperties(metaValW, null, padTop = 20, padBottom = 20, padLR = 20)}")
            append(paragraph(valText, "left", ink, hp(10.5f), spaceAfter = 10))
            append("</w:tc>")
            append("<w:tc>${cellProperties(metaRightW, null, padTop = 20, padBottom = 20, padLR = 20)}")
            append(paragraph(rightText, "right", ink, hp(10.5f), spaceAfter = 10))
            append("</w:tc>")
            append("</w:tr>")
        }
        append("</w:tbl>")

        append("""<w:p><w:pPr><w:spacing w:before="80" w:after="60"/></w:pPr></w:p>""")

        // 3. Recipient Block (Left-aligned)
        append(paragraph(project.recipientPrefix.ifBlank { "Kepada Yth." }, "left", ink, hp(10.5f), spaceAfter = 30))
        if (isBlank) {
            append(paragraph("", "left", ink, hp(10.5f), spaceAfter = 40))
            append(paragraph("__________________________", "left", ink, hp(10.5f), spaceAfter = 30))
        } else {
            append(paragraph(effectiveRecipient, "left", ink, hp(10.5f), bold = true, spaceAfter = 30))
        }
        append(paragraph(project.recipientSuffix.ifBlank { "Di Tempat" }, "left", ink, hp(10.5f), spaceAfter = 120))

        // 4. Salutation & Body
        if (project.openingGreeting.isNotBlank()) {
            append(paragraph("        ${project.openingGreeting}", "left", ink, hp(10.5f), spaceAfter = 50))
        }
        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            append(paragraph("        $cleanBody", "both", ink, hp(10.5f), spaceAfter = 100))
        }

        // 5. Indented Aligned Schedule Table
        val indentW = 700
        val sLabelW = 1400
        val sColonW = 220
        val sValW = (contentTwips - indentW - sLabelW - sColonW).coerceAtLeast(2400)
        val commaIdx = project.eventDateText.indexOf(',')
        val agenda = project.normalizedEventAgenda()
        val schedRows = (if (commaIdx in 1 until project.eventDateText.length - 1) {
            listOf(
                "Hari" to project.eventDateText.substring(0, commaIdx).trim(),
                "Tanggal" to project.eventDateText.substring(commaIdx + 1).trim(),
                "Waktu" to project.eventTimeText,
                "Tempat" to project.venueName
            )
        } else {
            listOf(
                "Hari / Tanggal" to project.eventDateText,
                "Waktu" to project.eventTimeText,
                "Tempat" to project.venueName
            )
        }) + listOfNotNull(if (agenda.isNotBlank()) "Acara" to agenda else null)
        append("<w:tbl>")
        append(borderlessTableProperties(contentTwips, centerAlign = true))
        append("<w:tblGrid><w:gridCol w:w=\"$indentW\"/><w:gridCol w:w=\"$sLabelW\"/><w:gridCol w:w=\"$sColonW\"/><w:gridCol w:w=\"$sValW\"/></w:tblGrid>")
        schedRows.forEach { (label, valText) ->
            append("<w:tr>")
            append("<w:tc>${cellProperties(indentW, null, padTop = 20, padBottom = 20, padLR = 10)}${paragraph("", "left", ink, hp(10.5f), spaceAfter = 5)}</w:tc>")
            append("<w:tc>${cellProperties(sLabelW, null, padTop = 20, padBottom = 20, padLR = 20)}${paragraph(label, "left", ink, hp(10.5f), spaceAfter = 5)}</w:tc>")
            append("<w:tc>${cellProperties(sColonW, null, padTop = 20, padBottom = 20, padLR = 10)}${paragraph(":", "center", ink, hp(10.5f), spaceAfter = 5)}</w:tc>")
            append("<w:tc>${cellProperties(sValW, null, padTop = 20, padBottom = 20, padLR = 20)}${paragraph(valText, "left", ink, hp(10.5f), spaceAfter = 5)}</w:tc>")
            append("</w:tr>")
        }
        append("</w:tbl>")

        append("""<w:p><w:pPr><w:spacing w:before="80" w:after="60"/></w:pPr></w:p>""")
        if (project.prayerText.isNotBlank()) {
            append(paragraph("        ${project.prayerText}", "both", ink, hp(10.5f), spaceAfter = 70))
        }
        if (project.closingText.isNotBlank()) {
            append(paragraph("        ${project.closingText}", "both", ink, hp(10.5f), spaceAfter = 140))
        }

        // 6. Signature Block on Bottom-Right
        val sigLeftSpacer = (contentTwips * 0.56f).roundToInt()
        val sigBoxW = contentTwips - sigLeftSpacer
        append("<w:tbl>")
        append(borderlessTableProperties(contentTwips, centerAlign = true))
        append("<w:tblGrid><w:gridCol w:w=\"$sigLeftSpacer\"/><w:gridCol w:w=\"$sigBoxW\"/></w:tblGrid>")
        append("<w:tr>")
        append("<w:tc>${cellProperties(sigLeftSpacer, null, padTop = 20, padBottom = 20, padLR = 20)}${paragraph("", "left", ink, hp(10f), spaceAfter = 10)}</w:tc>")
        append("<w:tc>${cellProperties(sigBoxW, null, padTop = 20, padBottom = 20, padLR = 40)}")
        append(paragraph(project.desaCityDate(), "center", ink, hp(10.5f), spaceAfter = 15))
        append(paragraph(project.desaSignerTitle(), "center", ink, hp(10.5f), spaceAfter = 240))
        append(paragraph("", "center", ink, hp(10.5f), spaceAfter = 180))
        append(paragraph(project.desaSignerName(), "center", ink, hp(10.8f), bold = true, underline = true, spaceAfter = 10))
        append("</w:tc></w:tr></w:tbl>")
    }

    private fun paragraph(
        text: String,
        align: String,
        colorHex: String,
        halfPoints: Int,
        bold: Boolean = false,
        italic: Boolean = false,
        underline: Boolean = false,
        spaceAfter: Int = 40,
        rtl: Boolean = false
    ): String {
        val lines = text.split('\n')
        return buildString {
            append("<w:p><w:pPr>")
            append("""<w:jc w:val="$align"/>""")
            if (rtl) append("<w:bidi/>")
            append("""<w:spacing w:before="0" w:after="$spaceAfter" w:line="240" w:lineRule="auto"/>""")
            append("</w:pPr><w:r><w:rPr>")
            if (bold) append("<w:b/>")
            if (italic) append("<w:i/>")
            if (underline) append("""<w:u w:val="single"/>""")
            if (rtl) append("<w:rtl/>")
            append("""<w:color w:val="$colorHex"/>""")
            append("""<w:sz w:val="$halfPoints"/><w:szCs w:val="$halfPoints"/>""")
            append("</w:rPr>")
            lines.forEachIndexed { idx, line ->
                if (idx > 0) append("<w:br/>")
                append("""<w:t xml:space="preserve">${escapeXml(line)}</w:t>""")
            }
            append("</w:r></w:p>")
        }
    }

    private fun inlinePhotoParagraph(
        cxEmu: Long,
        cyEmu: Long,
        rectShape: Boolean = false,
        docPrId: Int = 1
    ): String {
        val shape = if (rectShape) "rect" else "ellipse"
        return """
<w:p>
  <w:pPr><w:jc w:val="center"/><w:spacing w:before="30" w:after="40"/></w:pPr>
  <w:r>
    <w:drawing>
      <wp:inline distT="0" distB="0" distL="0" distR="0">
        <wp:extent cx="$cxEmu" cy="$cyEmu"/>
        <wp:docPr id="$docPrId" name="FotoUndangan$docPrId"/>
        <wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect="1"/></wp:cNvGraphicFramePr>
        <a:graphic>
          <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
            <pic:pic>
              <pic:nvPicPr>
                <pic:cNvPr id="$docPrId" name="photo$docPrId.jpg"/>
                <pic:cNvPicPr/>
              </pic:nvPicPr>
              <pic:blipFill>
                <a:blip r:embed="rIdPhoto1"/>
                <a:stretch><a:fillRect/></a:stretch>
              </pic:blipFill>
              <pic:spPr>
                <a:xfrm><a:off x="0" y="0"/><a:ext cx="$cxEmu" cy="$cyEmu"/></a:xfrm>
                <a:prstGeom prst="$shape"><a:avLst/></a:prstGeom>
              </pic:spPr>
            </pic:pic>
          </a:graphicData>
        </a:graphic>
      </wp:inline>
    </w:drawing>
  </w:r>
</w:p>""".trim()
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    val code = ch.code
                    if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                        append(ch)
                    }
                }
            }
        }
    }

    private fun normalizeWordHex(hex: String, fallback: String): String {
        val clean = hex.trim().removePrefix("#").uppercase()
        return when {
            clean.length == 6 && clean.all { it in "0123456789ABCDEF" } -> clean
            clean.length == 8 && clean.all { it in "0123456789ABCDEF" } -> clean.substring(2)
            else -> fallback
        }
    }

    private fun isHexDark(hex6: String): Boolean = try {
        val r = hex6.substring(0, 2).toInt(16) / 255f
        val g = hex6.substring(2, 4).toInt(16) / 255f
        val b = hex6.substring(4, 6).toInt(16) / 255f
        (0.299f * r + 0.587f * g + 0.114f * b) < 0.45f
    } catch (_: Exception) {
        false
    }
}
