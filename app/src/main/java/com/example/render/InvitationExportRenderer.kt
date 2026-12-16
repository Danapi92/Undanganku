package com.example.render

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.FontStyleOption
import com.example.model.FrameStyle
import com.example.model.InvitationProject
import com.example.model.LayoutMode
import com.example.model.OrnamentStyle
import com.example.model.PaperSize
import com.example.model.PhotoPlacement
import com.example.model.PhotoShape
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportResult(
    val uri: Uri,
    val displayPath: String,
    val pageCount: Int
)

object InvitationExportRenderer {

    private fun parseColorInt(hex: String, fallback: Int): Int = try {
        Color.parseColor(hex.trim())
    } catch (_: Exception) {
        fallback
    }

    private fun isDarkColor(color: Int): Boolean {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        return (0.299f * r + 0.587f * g + 0.114f * b) < 0.45f
    }

    private fun resolveDisplayTypeface(context: Context, fontId: String): Typeface {
        val resId = when (FontStyleOption.fromId(fontId)) {
            FontStyleOption.SERIF_ELEGAN -> R.font.playfair_display
            FontStyleOption.CLASSIC_ROYAL -> R.font.cinzel
            FontStyleOption.CORMORANT_SANTUN -> R.font.cormorant_garamond
            FontStyleOption.SANS_MODERN -> R.font.plus_jakarta_sans
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.SERIF
    }

    private fun resolveBodyTypeface(context: Context): Typeface =
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

    private fun resolveArabicTypeface(context: Context): Typeface =
        ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF

    fun pageDimensionsMm(project: InvitationProject, pageType: PreviewPageType): Pair<Int, Int> {
        val size = PaperSize.fromId(project.paperSize)
        val w = if (size == PaperSize.CUSTOM) project.customWidthMm.coerceIn(50, 500) else size.widthMm
        val h = if (size == PaperSize.CUSTOM) project.customHeightMm.coerceIn(50, 500) else size.heightMm
        if (project.isDesaOfficialLetter()) return w to h
        return when (pageType) {
            PreviewPageType.TWO_UP_SHEET -> when (size) {
                PaperSize.A4, PaperSize.A5 -> 297 to 210
                else -> (w * 2).coerceIn(200, 460) to h
            }
            PreviewPageType.UNIFIED_SIDE_BY_SIDE -> (w * 2) to h
            PreviewPageType.UNIFIED_VERTICAL, PreviewPageType.SINGLE -> w to h
        }
    }

    fun pageDimensionsMm(project: InvitationProject, isSideBySide: Boolean): Pair<Int, Int> =
        pageDimensionsMm(
            project,
            if (isSideBySide) PreviewPageType.UNIFIED_SIDE_BY_SIDE else PreviewPageType.UNIFIED_VERTICAL
        )

    private fun mmToPdfPoints(mm: Int): Int = ((mm / 25.4f) * 72f).roundToInt()

    fun resolveSinglePageType(layoutMode: LayoutMode): PreviewPageType = when (layoutMode) {
        LayoutMode.TWO_PAGE -> PreviewPageType.TWO_UP_SHEET
        LayoutMode.SINGLE_PAGE -> PreviewPageType.SINGLE
        LayoutMode.FOLDED -> PreviewPageType.UNIFIED_SIDE_BY_SIDE
    }

    fun renderPageBitmap(
        context: Context,
        project: InvitationProject,
        pageType: PreviewPageType,
        recipientOverride: String? = null,
        secondaryRecipientOverride: String? = null
    ): Bitmap {
        val isWide = !project.isDesaOfficialLetter() &&
            (pageType == PreviewPageType.TWO_UP_SHEET || pageType == PreviewPageType.UNIFIED_SIDE_BY_SIDE)
        val (wMm, hMm) = pageDimensionsMm(project, pageType)
        val widthPx = if (isWide) 2200 else 1440
        val heightPx = ((widthPx.toFloat() / wMm.toFloat()) * hMm.toFloat()).roundToInt().coerceIn(900, 2600)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawInvitationPage(
            context = context,
            canvas = canvas,
            width = widthPx.toFloat(),
            height = heightPx.toFloat(),
            project = project,
            pageType = pageType,
            recipientOverride = recipientOverride,
            secondaryRecipientOverride = secondaryRecipientOverride
        )
        return bitmap
    }

    fun drawInvitationPage(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        project: InvitationProject,
        pageType: PreviewPageType,
        recipientOverride: String?,
        secondaryRecipientOverride: String? = null
    ) {
        if (project.isDesaOfficialLetter()) {
            canvas.drawColor(Color.WHITE)
            val effectiveRecipient = recipientOverride ?: project.recipientName
            val isBlankRecipient = (project.recipientMode == RecipientMode.BLANK.id && recipientOverride == null) ||
                effectiveRecipient.isBlank()
            val customOrDesaLogo = loadPhotoBitmap(context, project.photoUri)
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_logo_desa_tenggong)
            drawDesaOfficialLetter(
                canvas = canvas,
                width = width,
                height = height,
                project = project,
                recipientName = effectiveRecipient,
                isBlankRecipient = isBlankRecipient,
                logoBitmap = customOrDesaLogo
            )
            return
        }

        val template = TemplateCatalog.findById(project.templateId)
        val bgColor = parseColorInt(project.bgColorHex, parseColorInt(template.bgColorHex, 0xFFFAF8F3.toInt()))
        val accentColor = parseColorInt(project.accentColorHex, parseColorInt(template.accentColorHex, 0xFFB8860B.toInt()))
        val secondaryAccentColor = parseColorInt(template.secondaryColorHex, accentColor)
        val textColor = if (isDarkColor(bgColor)) 0xFFFDF8EE.toInt() else parseColorInt(template.textColorHex, 0xFF1F1B16.toInt())
        val secondaryColor = adjustAlpha(textColor, 0.78f)

        val displayTypeface = resolveDisplayTypeface(context, project.fontStyle)
        val bodyTypeface = resolveBodyTypeface(context)
        val arabicTypeface = resolveArabicTypeface(context)

        canvas.drawColor(bgColor)

        val effectiveRecipient = recipientOverride ?: project.recipientName
        val isBlankRecipient = (project.recipientMode == RecipientMode.BLANK.id && recipientOverride == null) ||
            effectiveRecipient.isBlank()
        val fontScale = project.fontScale.toFloat().coerceIn(0.75f, 1.35f)
        val photoBitmap = loadPhotoBitmap(context, project.photoUri)

        when (pageType) {
            PreviewPageType.TWO_UP_SHEET -> {
                val outerPad = width * 0.010f
                val centerGutter = width * 0.018f
                val cardW = (width - outerPad * 2f - centerGutter) * 0.5f
                val cardH = height - outerPad * 2f

                // Left Invitation
                canvas.save()
                canvas.translate(outerPad, outerPad)
                drawUnifiedVerticalSheet(
                    canvas = canvas,
                    width = cardW,
                    height = cardH,
                    project = project,
                    bgColor = bgColor,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    textColor = textColor,
                    secondaryColor = secondaryColor,
                    displayFont = displayTypeface,
                    bodyFont = bodyTypeface,
                    arabicFont = arabicTypeface,
                    scale = fontScale,
                    recipientName = effectiveRecipient,
                    isBlankRecipient = isBlankRecipient,
                    photoBitmap = photoBitmap
                )
                canvas.restore()

                // Center dashed cut guide
                val cutX = width * 0.5f
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(accentColor, 0.42f)
                    strokeWidth = width * 0.0012f
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(width * 0.008f, width * 0.006f), 0f)
                }
                canvas.drawLine(cutX, outerPad * 0.6f, cutX, height - outerPad * 0.6f, cutPaint)

                // Right Invitation (paired batch recipient OR duplicate copy for BLANK/SINGLE)
                val isBatchSheet = project.recipientMode == RecipientMode.BATCH.id && recipientOverride != null
                val rightRecipient = when {
                    isBatchSheet && secondaryRecipientOverride != null -> secondaryRecipientOverride
                    isBatchSheet -> ""
                    else -> effectiveRecipient
                }
                val rightIsBlank = when {
                    isBatchSheet && secondaryRecipientOverride != null -> secondaryRecipientOverride.isBlank()
                    isBatchSheet -> true
                    else -> isBlankRecipient
                }
                canvas.save()
                canvas.translate(outerPad + cardW + centerGutter, outerPad)
                drawUnifiedVerticalSheet(
                    canvas = canvas,
                    width = cardW,
                    height = cardH,
                    project = project,
                    bgColor = bgColor,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    textColor = textColor,
                    secondaryColor = secondaryColor,
                    displayFont = displayTypeface,
                    bodyFont = bodyTypeface,
                    arabicFont = arabicTypeface,
                    scale = fontScale,
                    recipientName = rightRecipient,
                    isBlankRecipient = rightIsBlank,
                    photoBitmap = photoBitmap
                )
                canvas.restore()
            }

            PreviewPageType.UNIFIED_VERTICAL -> {
                drawUnifiedVerticalSheet(
                    canvas = canvas,
                    width = width,
                    height = height,
                    project = project,
                    bgColor = bgColor,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    textColor = textColor,
                    secondaryColor = secondaryColor,
                    displayFont = displayTypeface,
                    bodyFont = bodyTypeface,
                    arabicFont = arabicTypeface,
                    scale = fontScale,
                    recipientName = effectiveRecipient,
                    isBlankRecipient = isBlankRecipient,
                    photoBitmap = photoBitmap
                )
            }

            PreviewPageType.SINGLE -> {
                drawFrameAndOrnaments(
                    canvas = canvas,
                    w = width,
                    h = height,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    frameStyle = FrameStyle.fromId(project.frameStyle),
                    ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle),
                    isSideBySide = false
                )
                val marginX = width * 0.085f
                val marginY = height * 0.075f
                drawSinglePage(
                    canvas, RectF(marginX, marginY, width - marginX, height - marginY),
                    project, bgColor, accentColor, textColor, secondaryColor,
                    displayTypeface, bodyTypeface, arabicTypeface,
                    fontScale, effectiveRecipient, isBlankRecipient, photoBitmap
                )
            }

            PreviewPageType.UNIFIED_SIDE_BY_SIDE -> {
                drawFrameAndOrnaments(
                    canvas = canvas,
                    w = width,
                    h = height,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    frameStyle = FrameStyle.fromId(project.frameStyle),
                    ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle),
                    isSideBySide = true
                )
                val marginX = width * 0.055f
                val marginY = height * 0.075f
                val mid = width * 0.47f
                val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(accentColor, 0.4f)
                    strokeWidth = width * 0.0015f
                }
                canvas.drawLine(mid, marginY, mid, height - marginY, dividerPaint)

                drawSideFrontPanel(
                    canvas, RectF(marginX, marginY, mid - width * 0.025f, height - marginY),
                    project, bgColor, accentColor, textColor, secondaryColor,
                    displayTypeface, bodyTypeface, fontScale * 0.9f, effectiveRecipient, isBlankRecipient, photoBitmap
                )
                drawUnifiedBodyBlock(
                    canvas, RectF(mid + width * 0.025f, marginY, width - marginX, height - marginY),
                    project, accentColor, textColor, secondaryColor,
                    displayTypeface, bodyTypeface, arabicTypeface, fontScale * 0.88f, photoBitmap = null
                )
            }
        }
    }

    private fun drawDesaOfficialLetter(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: InvitationProject,
        recipientName: String,
        isBlankRecipient: Boolean,
        logoBitmap: Bitmap?
    ) {
        val ink = Color.rgb(17, 17, 17)
        val serif = Typeface.SERIF
        val unit = min(width, height)
        val marginX = width * 0.11f
        val marginTop = height * 0.08f
        val contentW = width - marginX * 2f
        val s = project.fontScale.toFloat().coerceIn(0.82f, 1.15f)

        var y = marginTop
        val (kop1, kop2, kop3) = project.desaKopLines()
        val showsLogo = project.desaShowsKopLogo() && logoBitmap != null
        val logoSize = unit * 0.125f

        val kopTextLeft = if (showsLogo) marginX + logoSize + unit * 0.02f else marginX
        val kopTextWidth = width - marginX - kopTextLeft
        var kopTextY = y

        kopTextY += drawWrappedText(
            canvas, kop1.uppercase(), kopTextLeft, kopTextY, kopTextWidth,
            serif, unit * 0.027f * s, ink, Layout.Alignment.ALIGN_CENTER, bold = true
        ) + unit * 0.003f
        kopTextY += drawWrappedText(
            canvas, kop2.uppercase(), kopTextLeft, kopTextY, kopTextWidth,
            serif, unit * 0.026f * s, ink, Layout.Alignment.ALIGN_CENTER, bold = true
        ) + unit * 0.003f
        kopTextY += drawWrappedText(
            canvas, kop3.uppercase(), kopTextLeft, kopTextY, kopTextWidth,
            serif, unit * 0.029f * s, ink, Layout.Alignment.ALIGN_CENTER, bold = true
        ) + unit * 0.004f
        if (project.venueAddress.isNotBlank()) {
            kopTextY += drawWrappedText(
                canvas, project.venueAddress, kopTextLeft, kopTextY, kopTextWidth,
                serif, unit * 0.0195f * s, ink, Layout.Alignment.ALIGN_CENTER
            )
        }

        val kopBottom = maxOf(y + (if (showsLogo) logoSize else 0f), kopTextY)
        if (showsLogo && logoBitmap != null) {
            val logoTop = y + ((kopBottom - y - logoSize).coerceAtLeast(0f)) * 0.5f
            val dest = RectF(marginX, logoTop, marginX + logoSize, logoTop + logoSize)
            canvas.drawBitmap(logoBitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Classic official double Kop divider line
        y = kopBottom + unit * 0.012f
        val thickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = unit * 0.0042f }
        val thinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = unit * 0.0015f }
        canvas.drawLine(marginX, y, width - marginX, y, thickPaint)
        y += unit * 0.006f
        canvas.drawLine(marginX, y, width - marginX, y, thinPaint)
        y += unit * 0.024f

        val textSize = unit * 0.022f * s
        val colonOffset = contentW * 0.14f
        val leftMetaValX = marginX + colonOffset + unit * 0.02f
        val leftMetaValW = contentW * 0.45f
        val cityDate = project.desaCityDate()

        drawWrappedText(
            canvas, cityDate, marginX + contentW * 0.6f, y, contentW * 0.4f,
            serif, textSize, ink, Layout.Alignment.ALIGN_OPPOSITE
        )

        val metaRows = listOf(
            "Nomor" to project.desaLetterNumber(),
            "Lampiran" to project.desaAttachment(),
            "Perihal" to project.subCategory.ifBlank { "Undangan Rapat Koordinasi" }
        )
        metaRows.forEach { (label, valText) ->
            drawWrappedText(canvas, label, marginX, y, colonOffset, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            drawWrappedText(canvas, ":", marginX + colonOffset, y, unit * 0.02f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            val hUsed = drawWrappedText(canvas, valText, leftMetaValX, y, leftMetaValW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            y += maxOf(hUsed, textSize * 1.25f) + unit * 0.004f
        }

        y += unit * 0.026f

        // Left-aligned Recipient Block
        y += drawWrappedText(
            canvas, project.recipientPrefix.ifBlank { "Kepada Yth." },
            marginX, y, contentW * 0.65f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
        ) + unit * 0.005f

        if (isBlankRecipient) {
            y += unit * 0.036f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(ink, 0.72f)
                strokeWidth = unit * 0.0018f
            }
            canvas.drawLine(marginX, y, marginX + contentW * 0.48f, y, linePaint)
            y += unit * 0.012f
        } else {
            y += drawWrappedText(
                canvas, recipientName,
                marginX, y, contentW * 0.65f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL, bold = true
            ) + unit * 0.005f
        }

        y += drawWrappedText(
            canvas, project.recipientSuffix.ifBlank { "Di Tempat" },
            marginX, y, contentW * 0.65f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
        ) + unit * 0.028f

        // Salutation & Body
        if (project.openingGreeting.isNotBlank()) {
            y += drawWrappedText(
                canvas, "      ${project.openingGreeting}",
                marginX, y, contentW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
            ) + unit * 0.008f
        }
        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            y += drawWrappedText(
                canvas, "      $cleanBody",
                marginX, y, contentW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
            ) + unit * 0.022f
        } else {
            y += unit * 0.012f
        }

        // Indented aligned Schedule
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
        val schedX = marginX + contentW * 0.10f
        val schedColonX = schedX + contentW * 0.18f
        val schedValX = schedColonX + unit * 0.025f
        val schedValW = width - marginX - schedValX
        schedRows.forEach { (label, valText) ->
            drawWrappedText(canvas, label, schedX, y, contentW * 0.18f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            drawWrappedText(canvas, ":", schedColonX, y, unit * 0.025f, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            val hUsed = drawWrappedText(canvas, valText, schedValX, y, schedValW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL)
            y += maxOf(hUsed, textSize * 1.25f) + unit * 0.005f
        }

        y += unit * 0.022f
        if (project.prayerText.isNotBlank()) {
            y += drawWrappedText(
                canvas, "      ${project.prayerText}",
                marginX, y, contentW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
            ) + unit * 0.014f
        }
        if (project.closingText.isNotBlank()) {
            y += drawWrappedText(
                canvas, "      ${project.closingText}",
                marginX, y, contentW, serif, textSize, ink, Layout.Alignment.ALIGN_NORMAL
            ) + unit * 0.035f
        }

        // Signature Block (Right-aligned)
        val sigLeft = marginX + contentW * 0.54f
        val sigW = contentW * 0.46f
        val sigY = maxOf(y, height * 0.74f).coerceAtMost(height - marginTop - unit * 0.17f)
        var curSigY = sigY
        curSigY += drawWrappedText(canvas, cityDate, sigLeft, curSigY, sigW, serif, textSize, ink, Layout.Alignment.ALIGN_CENTER) + unit * 0.003f
        curSigY += drawWrappedText(canvas, project.desaSignerTitle(), sigLeft, curSigY, sigW, serif, textSize, ink, Layout.Alignment.ALIGN_CENTER) + unit * 0.09f
        val signerName = project.desaSignerName()
        val paintSig = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.BOLD)
            this.textSize = textSize
            color = ink
            isUnderlineText = true
        }
        val sigLayout = StaticLayout.Builder.obtain(signerName, 0, signerName.length, paintSig, sigW.roundToInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(sigLeft, curSigY)
        sigLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawUnifiedVerticalSheet(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: InvitationProject,
        bgColor: Int,
        accentColor: Int,
        secondaryAccentColor: Int,
        textColor: Int,
        secondaryColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        arabicFont: Typeface,
        scale: Float,
        recipientName: String,
        isBlankRecipient: Boolean,
        photoBitmap: Bitmap?
    ) {
        val outerMargin = width * 0.025f
        val gap = height * 0.014f
        val topRect = RectF(outerMargin, outerMargin, width - outerMargin, height * 0.32f)
        val bottomRect = RectF(outerMargin, topRect.bottom + gap, width - outerMargin, height - outerMargin)

        val frameStyle = FrameStyle.fromId(project.frameStyle)
        val ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle)

        drawPanelFrame(canvas, topRect, accentColor, secondaryAccentColor, frameStyle, ornamentStyle, isTopPanel = true)
        drawPanelFrame(canvas, bottomRect, accentColor, secondaryAccentColor, frameStyle, ornamentStyle, isTopPanel = false)

        val hasPhoto = photoBitmap != null && project.photoPlacement != PhotoPlacement.NONE.id
        val photoInTop = hasPhoto && project.photoPlacement == PhotoPlacement.TOP_BADGE.id
        val photoInBody = hasPhoto && project.photoPlacement != PhotoPlacement.TOP_BADGE.id

        // TOP PANEL CONTENT (Left: Host + Title + Date | Right: Kepada Yth + Recipient Box)
        val padX = topRect.width() * 0.055f
        val padY = topRect.height() * 0.11f
        val innerTop = RectF(topRect.left + padX, topRect.top + padY, topRect.right - padX, topRect.bottom - padY)
        val splitX = innerTop.left + innerTop.width() * 0.47f

        // Top-Left Column
        val leftW = splitX - innerTop.left - innerTop.width() * 0.02f
        val unit = width
        var ly = innerTop.top
        val isWedding = project.isWeddingCoupleLetter()
        ly += drawWrappedText(
            canvas, project.hostFamilyName.ifBlank { "Keluarga Pengundang" },
            innerTop.left, ly, leftW,
            bodyFont, unit * 0.025f * scale,
            if (isWedding) textColor else secondaryColor,
            Layout.Alignment.ALIGN_CENTER,
            bold = isWedding
        ) + unit * 0.004f

        if (isWedding && project.venueAddress.isNotBlank()) {
            ly += drawWrappedText(
                canvas, project.venueAddress,
                innerTop.left, ly, leftW,
                bodyFont, unit * 0.021f * scale, secondaryColor, Layout.Alignment.ALIGN_CENTER
            ) + innerTop.height() * 0.025f
        } else {
            ly += innerTop.height() * 0.03f
        }

        if (photoInTop && photoBitmap != null) {
            val pSize = min(leftW * 0.42f, innerTop.height() * 0.34f) * project.photoScale.toFloat().coerceIn(0.7f, 1.25f)
            drawPhotoBadge(
                canvas, photoBitmap,
                innerTop.left + leftW * 0.5f, ly + pSize * 0.5f,
                pSize, accentColor, PhotoShape.fromId(project.photoShape)
            )
            ly += pSize + innerTop.height() * 0.03f
        } else {
            ly += innerTop.height() * 0.04f
        }

        val coverTitle = project.coverHeadingText()
        val isSingleUndangan = coverTitle == "Undangan"
        val coverTitleSize = when {
            isSingleUndangan -> unit * 0.056f
            coverTitle.length > 22 -> unit * 0.036f
            else -> unit * 0.044f
        }
        ly += drawWrappedText(
            canvas, coverTitle,
            innerTop.left, ly, leftW,
            displayFont, coverTitleSize * scale,
            if (isSingleUndangan) textColor else accentColor,
            Layout.Alignment.ALIGN_CENTER,
            bold = true,
            italic = isSingleUndangan
        ) + innerTop.height() * 0.03f

        drawWrappedText(
            canvas, project.eventDateText,
            innerTop.left, maxOf(ly, innerTop.bottom - unit * 0.045f), leftW,
            if (isWedding) displayFont else bodyFont,
            unit * 0.025f * scale, textColor, Layout.Alignment.ALIGN_CENTER,
            italic = isWedding
        )

        // Top-Right Column: Addressing + Recipient Box (+ optional wedding footnote)
        val rightX = splitX + innerTop.width() * 0.02f
        val rightW = innerTop.right - rightX
        var ry = innerTop.top
        val prefixText = project.recipientPrefix.ifBlank { "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :" }
        ry += drawWrappedText(
            canvas, prefixText,
            rightX, ry, rightW,
            bodyFont, unit * 0.024f * scale, secondaryColor, Layout.Alignment.ALIGN_CENTER, italic = true
        ) + innerTop.height() * 0.04f

        val footnoteReserve = if (isWedding && project.additionalNotes.isNotBlank()) unit * 0.046f else 0f
        val boxBottom = (innerTop.bottom - footnoteReserve).coerceAtLeast(ry + unit * 0.075f)
        val recRect = RectF(rightX, ry, innerTop.right, boxBottom)
        drawCompactRecipientBox(
            canvas, recRect, recipientName, project.recipientSuffix, isBlankRecipient,
            bgColor, accentColor, textColor, displayFont, bodyFont, unit, scale
        )
        if (isWedding && project.additionalNotes.isNotBlank()) {
            drawWrappedText(
                canvas, project.additionalNotes,
                rightX, recRect.bottom + unit * 0.008f, rightW,
                bodyFont, unit * 0.019f * scale, secondaryColor, Layout.Alignment.ALIGN_CENTER, italic = true
            )
        }

        // BOTTOM PANEL CONTENT
        val bPadX = bottomRect.width() * 0.065f
        val bPadY = bottomRect.height() * 0.055f
        val innerBottom = RectF(
            bottomRect.left + bPadX,
            bottomRect.top + bPadY,
            bottomRect.right - bPadX,
            bottomRect.bottom - bPadY
        )
        drawUnifiedBodyBlock(
            canvas, innerBottom, project, accentColor, textColor, secondaryColor,
            displayFont, bodyFont, arabicFont, scale, if (photoInBody) photoBitmap else null
        )
    }

    private fun drawUnifiedBodyBlock(
        canvas: Canvas,
        bounds: RectF,
        project: InvitationProject,
        accentColor: Int,
        textColor: Int,
        secondaryColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        arabicFont: Typeface,
        scale: Float,
        photoBitmap: Bitmap?
    ) {
        val unit = bounds.width()
        val align = Layout.Alignment.ALIGN_CENTER
        val schedLeft = bounds.left + bounds.width() * 0.08f
        val labelW = bounds.width() * 0.24f
        val valX = schedLeft + labelW
        val valW = bounds.right - valX - bounds.width() * 0.04f
        val commaIdx = project.eventDateText.indexOf(',')
        val hasTwoPartners = project.hasTwoPartners()
        val isWedding = project.isWeddingCoupleLetter()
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

        fun measureTotalHeight(s: Float): Float {
            var h = 0f
            if (photoBitmap != null && (project.photoPlacement == PhotoPlacement.INSIDE_HEADER.id || project.photoPlacement == PhotoPlacement.BOTTOM_ACCENT.id)) {
                h += unit * 0.135f * project.photoScale.toFloat().coerceIn(0.7f, 1.2f) + unit * 0.015f
            }
            if (project.arabicOpening.isNotBlank()) {
                h += measureWrappedTextHeight(project.arabicOpening, bounds.width(), arabicFont, unit * 0.048f * s) + unit * 0.012f * s
            }
            if (project.arabicQuote.isNotBlank()) {
                h += measureWrappedTextHeight(project.arabicQuote, bounds.width(), arabicFont, unit * 0.036f * s) + unit * 0.012f * s
            }
            if (project.openingGreeting.isNotBlank()) {
                h += measureWrappedTextHeight(project.openingGreeting, bounds.width(), bodyFont, unit * 0.029f * s, italic = true) + unit * 0.016f * s
            }
            val cleanBody = project.cleanBodyText()
            if (cleanBody.isNotBlank()) {
                h += measureWrappedTextHeight(cleanBody, bounds.width(), bodyFont, unit * 0.028f * s) + unit * 0.02f * s
            }
            if (project.honoredPersonName.isNotBlank()) {
                if (hasTwoPartners) {
                    val p1 = project.couplePartnerOneName()
                    val l1 = project.couplePartnerOneLineage()
                    val p2 = project.couplePartnerTwoName()
                    val l2 = project.couplePartnerTwoLineage()
                    h += measureWrappedTextHeight(p1, bounds.width(), displayFont, unit * 0.044f * s, bold = true, italic = true) + unit * 0.004f * s
                    if (l1.isNotBlank()) {
                        h += measureWrappedTextHeight(l1, bounds.width(), bodyFont, unit * 0.025f * s, italic = true) + unit * 0.004f * s
                    }
                    h += measureWrappedTextHeight("Dengan", bounds.width(), bodyFont, unit * 0.025f * s) + unit * 0.004f * s
                    h += measureWrappedTextHeight(p2, bounds.width(), displayFont, unit * 0.044f * s, bold = true, italic = true) + unit * 0.004f * s
                    if (l2.isNotBlank()) {
                        h += measureWrappedTextHeight(l2, bounds.width(), bodyFont, unit * 0.025f * s, italic = true) + unit * 0.012f * s
                    }
                } else {
                    h += measureWrappedTextHeight(project.honoredPersonName.uppercase(), bounds.width(), displayFont, unit * 0.044f * s, bold = true) + unit * 0.008f * s
                    if (project.binBinti.isNotBlank()) {
                        h += measureWrappedTextHeight(project.binBinti, bounds.width(), bodyFont, unit * 0.026f * s) + unit * 0.014f * s
                    }
                }
            }
            h += unit * 0.01f * s
            h += measureWrappedTextHeight(project.scheduleIntroText(), bounds.width(), bodyFont, unit * 0.026f * s) + unit * 0.01f * s
            schedRows.forEach { (k, v) ->
                val lh = measureWrappedTextHeight(k, labelW, bodyFont, unit * 0.026f * s, bold = true)
                val vh = measureWrappedTextHeight(": $v", valW, bodyFont, unit * 0.026f * s)
                h += maxOf(lh, vh, unit * 0.03f * s) + unit * 0.007f * s
            }
            h += unit * 0.016f * s
            if (project.prayerText.isNotBlank()) {
                h += measureWrappedTextHeight(project.prayerText, bounds.width(), bodyFont, unit * 0.026f * s) + unit * 0.012f * s
            }
            if (!isWedding && project.additionalNotes.isNotBlank()) {
                h += measureWrappedTextHeight("Catatan: ${project.additionalNotes}", bounds.width(), bodyFont, unit * 0.023f * s, italic = true) + unit * 0.01f * s
            }
            if (project.closingText.isNotBlank()) {
                h += measureWrappedTextHeight(project.closingText, bounds.width(), bodyFont, unit * 0.026f * s, italic = true) + unit * 0.016f * s
            }
            h += measureWrappedTextHeight("Hormat kami :", bounds.width(), bodyFont, unit * 0.026f * s) + 4f
            h += measureWrappedTextHeight(project.hostFamilyName.uppercase(), bounds.width(), displayFont, unit * 0.032f * s, bold = true)
            return h
        }

        val needed = measureTotalHeight(scale)
        val fit = if (needed > bounds.height() && needed > 1f) {
            ((bounds.height() / needed) * 0.96f).coerceIn(0.55f, 1.0f)
        } else 1.0f
        val s = scale * fit

        var y = bounds.top

        if (photoBitmap != null && project.photoPlacement == PhotoPlacement.INSIDE_HEADER.id) {
            val photoSize = unit * 0.14f * project.photoScale.toFloat().coerceIn(0.7f, 1.25f) * fit
            drawPhotoBadge(canvas, photoBitmap, bounds.centerX(), y + photoSize * 0.5f, photoSize, accentColor, PhotoShape.fromId(project.photoShape))
            y += photoSize + unit * 0.015f * s
        }

        if (project.arabicOpening.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.arabicOpening, bounds.left, y, bounds.width(),
                arabicFont, unit * 0.048f * s, accentColor, align
            ) + unit * 0.012f * s
        }
        if (project.arabicQuote.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.arabicQuote, bounds.left, y, bounds.width(),
                arabicFont, unit * 0.036f * s, textColor, align
            ) + unit * 0.012f * s
        }
        if (project.openingGreeting.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.openingGreeting, bounds.left, y, bounds.width(),
                bodyFont, unit * 0.029f * s, textColor, align, italic = true
            ) + unit * 0.016f * s
        }
        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            y += drawWrappedText(
                canvas, cleanBody, bounds.left, y, bounds.width(),
                bodyFont, unit * 0.028f * s, textColor, align
            ) + unit * 0.02f * s
        }

        if (project.honoredPersonName.isNotBlank()) {
            if (photoBitmap != null && project.photoPlacement == PhotoPlacement.BOTTOM_ACCENT.id) {
                val photoSize = unit * 0.13f * project.photoScale.toFloat().coerceIn(0.7f, 1.2f) * fit
                drawPhotoBadge(canvas, photoBitmap, bounds.centerX(), y + photoSize * 0.5f, photoSize, accentColor, PhotoShape.fromId(project.photoShape))
                y += photoSize + unit * 0.015f * s
            }
            if (hasTwoPartners) {
                val p1 = project.couplePartnerOneName()
                val l1 = project.couplePartnerOneLineage()
                val p2 = project.couplePartnerTwoName()
                val l2 = project.couplePartnerTwoLineage()
                y += drawWrappedText(
                    canvas, p1, bounds.left, y, bounds.width(),
                    displayFont, unit * 0.044f * s, accentColor, align, bold = true, italic = true
                ) + unit * 0.004f * s
                if (l1.isNotBlank()) {
                    y += drawWrappedText(
                        canvas, l1, bounds.left, y, bounds.width(),
                        bodyFont, unit * 0.025f * s, secondaryColor, align, italic = true
                    ) + unit * 0.004f * s
                }
                y += drawWrappedText(
                    canvas, "Dengan", bounds.left, y, bounds.width(),
                    bodyFont, unit * 0.025f * s, secondaryColor, align
                ) + unit * 0.004f * s
                y += drawWrappedText(
                    canvas, p2, bounds.left, y, bounds.width(),
                    displayFont, unit * 0.044f * s, accentColor, align, bold = true, italic = true
                ) + unit * 0.004f * s
                if (l2.isNotBlank()) {
                    y += drawWrappedText(
                        canvas, l2, bounds.left, y, bounds.width(),
                        bodyFont, unit * 0.025f * s, secondaryColor, align, italic = true
                    ) + unit * 0.012f * s
                }
            } else {
                y += drawWrappedText(
                    canvas, project.honoredPersonName.uppercase(), bounds.left, y, bounds.width(),
                    displayFont, unit * 0.044f * s, accentColor, align, bold = true
                ) + unit * 0.008f * s
                if (project.binBinti.isNotBlank()) {
                    y += drawWrappedText(
                        canvas, project.binBinti, bounds.left, y, bounds.width(),
                        bodyFont, unit * 0.026f * s, secondaryColor, align
                    ) + unit * 0.014f * s
                }
            }
        }

        // Schedule block (clean centered tabular rows)
        y += unit * 0.01f * s
        y += drawWrappedText(
            canvas, project.scheduleIntroText(), bounds.left, y, bounds.width(),
            bodyFont, unit * 0.026f * s, secondaryColor, align
        ) + unit * 0.01f * s

        schedRows.forEach { (k, v) ->
            val lh = drawWrappedText(
                canvas, k, schedLeft, y, labelW,
                bodyFont, unit * 0.026f * s, accentColor, Layout.Alignment.ALIGN_NORMAL, bold = true
            )
            val rowH = drawWrappedText(
                canvas, ": $v", valX, y, valW,
                bodyFont, unit * 0.026f * s, textColor, Layout.Alignment.ALIGN_NORMAL
            )
            y += maxOf(lh, rowH, unit * 0.03f * s) + unit * 0.007f * s
        }

        y += unit * 0.016f * s
        if (project.prayerText.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.prayerText, bounds.left, y, bounds.width(),
                bodyFont, unit * 0.026f * s, textColor, align
            ) + unit * 0.012f * s
        }
        if (!isWedding && project.additionalNotes.isNotBlank()) {
            y += drawWrappedText(
                canvas, "Catatan: ${project.additionalNotes}", bounds.left, y, bounds.width(),
                bodyFont, unit * 0.023f * s, secondaryColor, align, italic = true
            ) + unit * 0.01f * s
        }
        if (project.closingText.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.closingText, bounds.left, y, bounds.width(),
                bodyFont, unit * 0.026f * s, textColor, align, italic = true
            ) + unit * 0.016f * s
        }

        val sigHeight = measureWrappedTextHeight("Hormat kami :", bounds.width(), bodyFont, unit * 0.026f * s) +
            measureWrappedTextHeight(project.hostFamilyName.uppercase(), bounds.width(), displayFont, unit * 0.032f * s, bold = true) + 6f
        val sigY = maxOf(y, bounds.bottom - sigHeight).coerceAtMost(bounds.bottom - sigHeight)
        val h1 = drawWrappedText(
            canvas, "Hormat kami :", bounds.left, sigY, bounds.width(),
            bodyFont, unit * 0.026f * s, secondaryColor, align
        )
        drawWrappedText(
            canvas, project.hostFamilyName.uppercase(), bounds.left, sigY + h1 + 4f, bounds.width(),
            displayFont, unit * 0.032f * s, accentColor, align, bold = true
        )
    }

    private fun drawSideFrontPanel(
        canvas: Canvas,
        bounds: RectF,
        project: InvitationProject,
        bgColor: Int,
        accentColor: Int,
        textColor: Int,
        secondaryColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        scale: Float,
        recipientName: String,
        isBlankRecipient: Boolean,
        photoBitmap: Bitmap?
    ) {
        val unit = bounds.width()
        var y = bounds.top + bounds.height() * 0.04f
        y += drawWrappedText(
            canvas, project.hostFamilyName, bounds.left, y, bounds.width(),
            bodyFont, unit * 0.038f * scale, secondaryColor, Layout.Alignment.ALIGN_CENTER
        ) + unit * 0.025f
        y += drawWrappedText(
            canvas, project.coverHeadingText(), bounds.left, y, bounds.width(),
            displayFont, unit * 0.062f * scale, accentColor, Layout.Alignment.ALIGN_CENTER, bold = true
        ) + unit * 0.03f
        if (photoBitmap != null && project.photoPlacement != PhotoPlacement.NONE.id) {
            val photoSize = unit * 0.28f * project.photoScale.toFloat().coerceIn(0.6f, 1.3f)
            drawPhotoBadge(canvas, photoBitmap, bounds.centerX(), y + photoSize * 0.5f, photoSize, accentColor, PhotoShape.fromId(project.photoShape))
            y += photoSize + unit * 0.03f
        }
        val recH = bounds.height() * 0.28f
        val recRect = RectF(bounds.left + unit * 0.04f, bounds.bottom - recH, bounds.right - unit * 0.04f, bounds.bottom - unit * 0.02f)
        drawCompactRecipientBox(
            canvas, recRect, recipientName, project.recipientSuffix, isBlankRecipient,
            bgColor, accentColor, textColor, displayFont, bodyFont, unit * 1.4f, scale
        )
    }

    private fun drawSinglePage(
        canvas: Canvas,
        bounds: RectF,
        project: InvitationProject,
        bgColor: Int,
        accentColor: Int,
        textColor: Int,
        secondaryColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        arabicFont: Typeface,
        scale: Float,
        recipientName: String,
        isBlankRecipient: Boolean,
        photoBitmap: Bitmap?
    ) {
        val unit = bounds.width()
        val align = resolveAlignment(project.textAlign)
        var y = bounds.top + bounds.height() * 0.02f

        if (project.arabicOpening.isNotBlank()) {
            y += drawWrappedText(
                canvas, project.arabicOpening, bounds.left, y, bounds.width(),
                arabicFont, unit * 0.048f * scale, accentColor, align
            ) + unit * 0.01f
        }
        y += drawWrappedText(
            canvas, project.coverHeadingText(), bounds.left, y, bounds.width(),
            displayFont, unit * 0.052f * scale, textColor, align, bold = true
        ) + unit * 0.01f
        if (project.honoredPersonName.isNotBlank()) {
            val honoredDisplay = if (project.hasTwoPartners()) {
                "${project.couplePartnerOneName()} & ${project.couplePartnerTwoName()}"
            } else {
                "${project.honoredPersonName} ${project.binBinti}".trim()
            }
            y += drawWrappedText(
                canvas, honoredDisplay, bounds.left, y, bounds.width(),
                displayFont, unit * 0.04f * scale, accentColor, align, bold = true
            ) + unit * 0.02f
        }
        if (photoBitmap != null && project.photoPlacement != PhotoPlacement.NONE.id) {
            val photoSize = unit * 0.17f * project.photoScale.toFloat().coerceIn(0.6f, 1.25f)
            drawPhotoBadge(canvas, photoBitmap, bounds.centerX(), y + photoSize * 0.5f, photoSize, accentColor, PhotoShape.fromId(project.photoShape))
            y += photoSize + unit * 0.02f
        }

        val boxW = bounds.width() * 0.88f
        val boxH = bounds.height() * 0.19f
        val boxRect = RectF(bounds.centerX() - boxW * 0.5f, y, bounds.centerX() + boxW * 0.5f, y + boxH)
        drawRecipientBox(
            canvas, boxRect, project.recipientPrefix, recipientName, project.recipientSuffix,
            isBlankRecipient, bgColor, accentColor, textColor, secondaryColor, displayFont, bodyFont, unit, scale * 0.88f
        )
        y = boxRect.bottom + unit * 0.022f

        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            y += drawWrappedText(
                canvas, cleanBody, bounds.left, y, bounds.width(),
                bodyFont, unit * 0.03f * scale, textColor, align
            ) + unit * 0.022f
        }

        val schedPad = unit * 0.024f
        val schedStartY = y
        val agenda = project.normalizedEventAgenda()
        val items = listOfNotNull(
            "Hari/Tgl" to project.eventDateText,
            "Waktu" to project.eventTimeText,
            "Tempat" to "${project.venueName}, ${project.venueAddress}",
            if (agenda.isNotBlank()) "Acara" to agenda else null
        )
        val schedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(bodyFont, Typeface.NORMAL)
            this.textSize = unit * 0.029f * scale
        }
        val maxW = (bounds.width() - schedPad * 2).roundToInt().coerceAtLeast(1)
        var measuredH = schedPad
        items.forEach { (k, v) ->
            val line = "$k : $v"
            val l = StaticLayout.Builder.obtain(line, 0, line.length, schedPaint, maxW)
                .setLineSpacing(0f, 1.15f).setIncludePad(false).build()
            measuredH += l.height + unit * 0.008f
        }
        val schedRect = RectF(bounds.left, schedStartY, bounds.right, schedStartY + measuredH + schedPad * 0.5f)
        val schedFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(accentColor, 0.08f) }
        val schedStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, 0.45f)
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.002f
        }
        canvas.drawRoundRect(schedRect, unit * 0.02f, unit * 0.02f, schedFill)
        canvas.drawRoundRect(schedRect, unit * 0.02f, unit * 0.02f, schedStroke)

        var textY = schedStartY + schedPad
        items.forEach { (k, v) ->
            textY += drawWrappedText(
                canvas, "$k : $v", bounds.left + schedPad, textY, bounds.width() - schedPad * 2,
                bodyFont, unit * 0.029f * scale, textColor, Layout.Alignment.ALIGN_NORMAL
            ) + unit * 0.008f
        }

        if (!project.isWeddingCoupleLetter() && project.additionalNotes.isNotBlank()) {
            drawWrappedText(
                canvas, "Catatan: ${project.additionalNotes}", bounds.left, schedRect.bottom + unit * 0.014f,
                bounds.width(), bodyFont, unit * 0.024f * scale, secondaryColor, align, italic = true
            )
        }

        drawWrappedText(
            canvas, "Hormat kami, ${project.hostFamilyName}", bounds.left, bounds.bottom - unit * 0.055f,
            bounds.width(), displayFont, unit * 0.034f * scale, accentColor, align, bold = true
        )
    }

    private fun drawCompactRecipientBox(
        canvas: Canvas,
        rect: RectF,
        recipientName: String,
        suffix: String,
        isBlankForHandwriting: Boolean,
        bgColor: Int,
        accentColor: Int,
        textColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        unit: Float,
        scale: Float
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkColor(bgColor)) adjustAlpha(Color.WHITE, 0.08f) else adjustAlpha(Color.WHITE, 0.92f)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(textColor, 0.55f)
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.0025f
        }
        val corner = unit * 0.028f
        canvas.drawRoundRect(rect, corner, corner, fillPaint)
        canvas.drawRoundRect(rect, corner, corner, strokePaint)

        if (isBlankForHandwriting) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(textColor, 0.42f)
                strokeWidth = unit * 0.0016f
            }
            val pad = rect.width() * 0.08f
            val bottomLineY = rect.top + rect.height() * 0.60f
            canvas.drawLine(rect.left + pad, bottomLineY, rect.right - pad, bottomLineY, linePaint)
        } else {
            drawWrappedText(
                canvas, recipientName,
                rect.left + 12f, rect.top + rect.height() * 0.2f, rect.width() - 24f,
                displayFont, unit * 0.031f * scale, textColor, Layout.Alignment.ALIGN_CENTER, bold = true
            )
        }

        if (suffix.isNotBlank()) {
            drawWrappedText(
                canvas, suffix,
                rect.left + 12f, rect.bottom - rect.height() * 0.28f, rect.width() - 24f,
                bodyFont, unit * 0.025f * scale, adjustAlpha(textColor, 0.85f), Layout.Alignment.ALIGN_CENTER, italic = true
            )
        }
    }

    private fun drawRecipientBox(
        canvas: Canvas,
        rect: RectF,
        prefix: String,
        recipientName: String,
        suffix: String,
        isBlankForHandwriting: Boolean,
        bgColor: Int,
        accentColor: Int,
        textColor: Int,
        secondaryColor: Int,
        displayFont: Typeface,
        bodyFont: Typeface,
        unit: Float,
        scale: Float
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkColor(bgColor)) adjustAlpha(Color.WHITE, 0.08f) else adjustAlpha(Color.WHITE, 0.88f)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.0035f
        }
        canvas.drawRoundRect(rect, unit * 0.028f, unit * 0.028f, fillPaint)
        canvas.drawRoundRect(rect, unit * 0.028f, unit * 0.028f, strokePaint)

        var y = rect.top + rect.height() * 0.14f
        y += drawWrappedText(
            canvas, prefix.ifBlank { "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :" },
            rect.left + 16f, y, rect.width() - 32f,
            bodyFont, unit * 0.03f * scale, secondaryColor, Layout.Alignment.ALIGN_CENTER
        ) + rect.height() * 0.06f

        if (isBlankForHandwriting) {
            val bottomLineY = rect.centerY() + rect.height() * 0.14f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(accentColor, 0.65f)
                strokeWidth = unit * 0.0022f
            }
            canvas.drawLine(rect.left + rect.width() * 0.12f, bottomLineY, rect.right - rect.width() * 0.12f, bottomLineY, linePaint)
        } else {
            drawWrappedText(
                canvas, recipientName,
                rect.left + 16f, y, rect.width() - 32f,
                displayFont, unit * 0.044f * scale, textColor, Layout.Alignment.ALIGN_CENTER, bold = true
            )
        }

        if (suffix.isNotBlank()) {
            drawWrappedText(
                canvas, suffix,
                rect.left + 16f, rect.bottom - rect.height() * 0.24f, rect.width() - 32f,
                bodyFont, unit * 0.03f * scale, accentColor, Layout.Alignment.ALIGN_CENTER, bold = true
            )
        }
    }

    private fun drawPanelFrame(
        canvas: Canvas,
        rect: RectF,
        accentColor: Int,
        secondaryAccentColor: Int,
        frameStyle: FrameStyle,
        ornamentStyle: OrnamentStyle,
        isTopPanel: Boolean
    ) {
        val pad = min(rect.width(), rect.height()) * 0.025f
        val inner = pad * 1.9f
        val strokeMain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = rect.width() * 0.0032f
        }
        val strokeSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, 0.55f)
            style = Paint.Style.STROKE
            strokeWidth = rect.width() * 0.0016f
        }
        val strokeSec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(secondaryAccentColor, 0.65f)
            style = Paint.Style.STROKE
            strokeWidth = rect.width() * 0.0018f
        }

        val outerR = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
        val innerR = RectF(rect.left + inner, rect.top + inner, rect.right - inner, rect.bottom - inner)
        when (frameStyle) {
            FrameStyle.MODERN_HAIRLINE -> canvas.drawRect(outerR, strokeSoft)
            FrameStyle.STEPPED_BOTANICAL -> {
                val step1 = min(rect.width(), rect.height()) * (if (isTopPanel) 0.11f else 0.065f)
                val notch1 = step1 * 0.36f
                drawCanvasSteppedRect(canvas, outerR, step1, notch1, strokeMain)
                val step2 = step1 * 0.72f
                val notch2 = notch1 * 0.7f
                val insetInner = RectF(
                    rect.left + inner * 0.95f,
                    rect.top + inner * 0.95f,
                    rect.right - inner * 0.95f,
                    rect.bottom - inner * 0.95f
                )
                drawCanvasSteppedRect(canvas, insetInner, step2, notch2, strokeSec)
            }
            FrameStyle.DIAMOND_LATTICE -> {
                canvas.drawRect(outerR, strokeMain)
                canvas.drawRect(innerR, strokeSec)
                val band = (inner - pad) * 0.42f
                val step = min(rect.width(), rect.height()) * 0.08f
                var dx = innerR.left + step * 0.8f
                while (dx < innerR.right - step * 0.5f) {
                    drawCanvasDiamond(canvas, dx, (outerR.top + innerR.top) * 0.5f, band, strokeSec)
                    drawCanvasDiamond(canvas, dx, (outerR.bottom + innerR.bottom) * 0.5f, band, strokeSec)
                    dx += step
                }
            }
            FrameStyle.ARCH_MIHRAB -> {
                canvas.drawRoundRect(outerR, 18f, 18f, strokeMain)
                canvas.drawRoundRect(innerR, 12f, 12f, strokeSoft)
            }
            FrameStyle.MASJID_LANTERN -> {
                val r = min(rect.width(), rect.height()) * 0.08f
                canvas.drawRoundRect(outerR, r, r, strokeMain)
                canvas.drawRect(innerR, strokeSoft)
                val domeW = min(rect.width(), rect.height()) * 0.22f
                val domeH = min(rect.width(), rect.height()) * 0.07f
                val domePath = Path().apply {
                    moveTo(rect.centerX() - domeW * 0.5f, outerR.top)
                    quadTo(rect.centerX(), outerR.top - domeH, rect.centerX() + domeW * 0.5f, outerR.top)
                }
                canvas.drawPath(domePath, strokeMain)
            }
            FrameStyle.DESA_OFFICIAL -> {
                val strokeBold = Paint(strokeMain).apply { strokeWidth = rect.width() * 0.0052f }
                canvas.drawRect(outerR, strokeBold)
                canvas.drawRect(innerR, strokeSoft)
                val ruleY = outerR.top + pad * 2.2f
                canvas.drawLine(innerR.left + pad, ruleY, innerR.right - pad, ruleY, strokeSoft)
            }
            else -> {
                canvas.drawRect(outerR, strokeMain)
                canvas.drawRect(innerR, strokeSoft)
            }
        }

        val cSize = min(rect.width(), rect.height()) * (if (isTopPanel) 0.14f else 0.08f)
        val fillDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val corners = listOf(
            Triple(outerR.left, outerR.top, 1f to 1f),
            Triple(outerR.right, outerR.top, -1f to 1f),
            Triple(outerR.left, outerR.bottom, 1f to -1f),
            Triple(outerR.right, outerR.bottom, -1f to -1f)
        )
        if (frameStyle == FrameStyle.DESA_OFFICIAL) {
            val sq = cSize * 0.26f
            corners.forEach { (px, py, dir) ->
                val x1 = if (dir.first > 0) px else px - sq
                val y1 = if (dir.second > 0) py else py - sq
                canvas.drawRect(x1, y1, x1 + sq, y1 + sq, fillDot)
            }
        } else if (frameStyle != FrameStyle.STEPPED_BOTANICAL && frameStyle != FrameStyle.DIAMOND_LATTICE) {
            corners.forEach { (px, py, dir) ->
                val arcR = RectF(
                    px + (if (dir.first > 0) 2f else -cSize * 0.55f - 2f),
                    py + (if (dir.second > 0) 2f else -cSize * 0.55f - 2f),
                    px + (if (dir.first > 0) cSize * 0.55f + 2f else -2f),
                    py + (if (dir.second > 0) cSize * 0.55f + 2f else -2f)
                )
                canvas.drawArc(arcR, 0f, 360f, false, strokeSoft)
                canvas.drawCircle(px + dir.first * cSize * 0.35f, py + dir.second * cSize * 0.35f, rect.width() * 0.004f, fillDot)
            }
        }
        drawCanvasCornerOrnaments(
            canvas = canvas,
            ornamentStyle = ornamentStyle,
            accentColor = accentColor,
            secondaryAccentColor = secondaryAccentColor,
            bounds = outerR,
            pad = pad
        )
    }

    private fun drawCanvasSteppedRect(
        canvas: Canvas,
        r: RectF,
        step: Float,
        notch: Float,
        paint: Paint
    ) {
        val path = Path().apply {
            moveTo(r.left + step, r.top)
            lineTo(r.right - step, r.top)
            lineTo(r.right - step, r.top + notch)
            lineTo(r.right - notch, r.top + notch)
            lineTo(r.right - notch, r.top + step)
            lineTo(r.right, r.top + step)
            lineTo(r.right, r.bottom - step)
            lineTo(r.right - notch, r.bottom - step)
            lineTo(r.right - notch, r.bottom - notch)
            lineTo(r.right - step, r.bottom - notch)
            lineTo(r.right - step, r.bottom)
            lineTo(r.left + step, r.bottom)
            lineTo(r.left + step, r.bottom - notch)
            lineTo(r.left + notch, r.bottom - notch)
            lineTo(r.left + notch, r.bottom - step)
            lineTo(r.left, r.bottom - step)
            lineTo(r.left, r.top + step)
            lineTo(r.left + notch, r.top + step)
            lineTo(r.left + notch, r.top + notch)
            lineTo(r.left + step, r.top + notch)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawCanvasDiamond(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius, cy)
            lineTo(cx, cy + radius)
            lineTo(cx - radius, cy)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun drawCanvasCornerOrnaments(
        canvas: Canvas,
        ornamentStyle: OrnamentStyle,
        accentColor: Int,
        secondaryAccentColor: Int,
        bounds: RectF,
        pad: Float
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val unit = min(w, h)
        val strokeMain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.004f
        }
        val fillDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }

        when (ornamentStyle) {
            OrnamentStyle.MINIMAL_LINE -> Unit
            OrnamentStyle.KUBAH_MASJID -> {
                val r = unit * 0.032f
                val cx = bounds.centerX()
                val cy = bounds.top + pad * 0.55f
                canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 35f, 250f, false, strokeMain)
                canvas.drawCircle(cx + r * 0.38f, cy, w * 0.004f, fillDot)
            }
            OrnamentStyle.EMBLEM_DESA -> {
                val d = unit * 0.024f
                val cx = bounds.centerX()
                val cy = bounds.top + pad * 0.6f
                drawCanvasDiamond(canvas, cx, cy, d, Paint(strokeMain).apply { color = adjustAlpha(accentColor, 0.65f) })
            }
            OrnamentStyle.FLORAL_WATERCOLOR -> {
                val span = unit * 0.23f
                drawCanvasWatercolorCorner(canvas, bounds.left + pad * 0.6f, bounds.top + pad * 0.6f, 1f, 1f, span, accentColor, secondaryAccentColor)
                drawCanvasWatercolorCorner(canvas, bounds.right - pad * 0.6f, bounds.bottom - pad * 0.6f, -1f, -1f, span, accentColor, secondaryAccentColor)
            }
            OrnamentStyle.LEAF_WREATH -> {
                val span = unit * 0.15f
                val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(secondaryAccentColor, 0.45f) }
                val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(secondaryAccentColor, 0.65f)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.003f
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(accentColor, 0.55f) }
                listOf(
                    Pair(bounds.left + pad * 0.6f to bounds.top + pad * 0.6f, 1f to 1f),
                    Pair(bounds.right - pad * 0.6f to bounds.top + pad * 0.6f, -1f to 1f),
                    Pair(bounds.left + pad * 0.6f to bounds.bottom - pad * 0.6f, 1f to -1f),
                    Pair(bounds.right - pad * 0.6f to bounds.bottom - pad * 0.6f, -1f to -1f)
                ).forEach { (pt, dir) ->
                    val (ox, oy) = pt
                    val (dx, dy) = dir
                    canvas.drawLine(ox, oy, ox + dx * span * 0.9f, oy + dy * span * 0.15f, stemPaint)
                    canvas.drawLine(ox, oy, ox + dx * span * 0.15f, oy + dy * span * 0.9f, stemPaint)
                    listOf(0.34f, 0.60f, 0.84f).forEach { t ->
                        canvas.drawCircle(ox + dx * span * t, oy + dy * span * 0.14f, span * 0.11f, leafPaint)
                        canvas.drawCircle(ox + dx * span * 0.14f, oy + dy * span * t, span * 0.11f, leafPaint)
                    }
                    canvas.drawCircle(ox + dx * span * 0.16f, oy + dy * span * 0.16f, span * 0.14f, dotPaint)
                }
            }
            OrnamentStyle.ARABESQUE_CORNER -> {
                val span = unit * 0.12f
                val outerArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(accentColor, 0.25f)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.0032f
                }
                val innerArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(secondaryAccentColor, 0.4f)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.0025f
                }
                val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = adjustAlpha(secondaryAccentColor, 0.5f)
                    strokeWidth = unit * 0.0028f
                }
                val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(accentColor, 0.62f) }
                listOf(
                    Pair(bounds.left + pad * 0.5f to bounds.top + pad * 0.5f, 1f to 1f),
                    Pair(bounds.right - pad * 0.5f to bounds.top + pad * 0.5f, -1f to 1f),
                    Pair(bounds.left + pad * 0.5f to bounds.bottom - pad * 0.5f, 1f to -1f),
                    Pair(bounds.right - pad * 0.5f to bounds.bottom - pad * 0.5f, -1f to -1f)
                ).forEach { (pt, dir) ->
                    val (ox, oy) = pt
                    val (dx, dy) = dir
                    canvas.drawCircle(ox + dx * span * 0.25f, oy + dy * span * 0.25f, span * 0.45f, outerArcPaint)
                    canvas.drawCircle(ox + dx * span * 0.2f, oy + dy * span * 0.2f, span * 0.26f, innerArcPaint)
                    canvas.drawCircle(ox + dx * span * 0.18f, oy + dy * span * 0.18f, span * 0.11f, centerDot)
                    canvas.drawLine(ox, oy, ox + dx * span * 0.85f, oy + dy * span * 0.18f, tickPaint)
                    canvas.drawLine(ox, oy, ox + dx * span * 0.18f, oy + dy * span * 0.85f, tickPaint)
                }
            }
            else -> {
                canvas.drawCircle(bounds.centerX(), bounds.top + pad * 0.45f, w * 0.004f, strokeMain)
            }
        }
    }

    private fun drawCanvasWatercolorCorner(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        dx: Float,
        dy: Float,
        span: Float,
        flowerColor: Int,
        leafColor: Int
    ) {
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(leafColor, 0.65f)
            style = Paint.Style.STROKE
            strokeWidth = span * 0.025f
            strokeCap = Paint.Cap.ROUND
        }
        val stemH = Path().apply {
            moveTo(ox, oy)
            quadTo(ox + dx * span * 0.55f, oy + dy * span * 0.04f, ox + dx * span * 1.15f, oy + dy * span * 0.16f)
        }
        val stemV = Path().apply {
            moveTo(ox, oy)
            quadTo(ox + dx * span * 0.05f, oy + dy * span * 0.62f, ox + dx * span * 0.14f, oy + dy * span * 1.25f)
        }
        canvas.drawPath(stemH, stemPaint)
        canvas.drawPath(stemV, stemPaint)

        val leafOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(leafColor, 0.36f) }
        val leafInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(leafColor, 0.55f) }
        listOf(
            Triple(ox + dx * span * 0.45f, oy + dy * span * 0.08f, span * 0.11f),
            Triple(ox + dx * span * 0.74f, oy + dy * span * 0.11f, span * 0.10f),
            Triple(ox + dx * span * 0.98f, oy + dy * span * 0.16f, span * 0.08f),
            Triple(ox + dx * span * 0.08f, oy + dy * span * 0.48f, span * 0.11f),
            Triple(ox + dx * span * 0.12f, oy + dy * span * 0.80f, span * 0.10f),
            Triple(ox + dx * span * 0.16f, oy + dy * span * 1.08f, span * 0.08f),
            Triple(ox + dx * span * 0.34f, oy + dy * span * 0.34f, span * 0.12f)
        ).forEach { (lx, ly, lr) ->
            canvas.drawOval(RectF(lx - lr, ly - lr * 0.58f, lx + lr, ly + lr * 0.58f), leafOuter)
            canvas.drawOval(RectF(lx - lr * 0.65f, ly - lr * 0.35f, lx + lr * 0.65f, ly + lr * 0.35f), leafInner)
        }

        val petalOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(flowerColor, 0.32f) }
        val petalInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(flowerColor, 0.22f) }
        val centerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(flowerColor, 0.65f) }
        listOf(
            Triple(ox + dx * span * 0.18f, oy + dy * span * 0.22f, span * 0.19f),
            Triple(ox + dx * span * 0.36f, oy + dy * span * 0.12f, span * 0.12f),
            Triple(ox + dx * span * 0.11f, oy + dy * span * 0.42f, span * 0.11f)
        ).forEach { (cx, cy, bloomR) ->
            for (i in 0 until 5) {
                val angle = (i * 72.0 + 18.0) * Math.PI / 180.0
                val px = cx + (bloomR * 0.55f * kotlin.math.cos(angle)).toFloat()
                val py = cy + (bloomR * 0.55f * kotlin.math.sin(angle)).toFloat()
                canvas.drawCircle(px, py, bloomR * 0.48f, petalOuter)
                canvas.drawCircle(px, py, bloomR * 0.30f, petalInner)
            }
            canvas.drawCircle(cx, cy, bloomR * 0.22f, centerFill)
        }
    }

    private fun drawPhotoBadge(
        canvas: Canvas,
        bitmap: Bitmap,
        cx: Float,
        cy: Float,
        size: Float,
        accentColor: Int,
        shape: PhotoShape
    ) {
        val half = size * 0.5f
        val dest = RectF(cx - half, cy - half, cx + half, cy + half)
        val saveCount = canvas.save()
        val clipPath = Path().apply {
            when (shape) {
                PhotoShape.CIRCLE -> addOval(dest, Path.Direction.CW)
                PhotoShape.ROUNDED -> addRoundRect(dest, size * 0.16f, size * 0.16f, Path.Direction.CW)
                PhotoShape.ARCH -> addRoundRect(
                    dest,
                    floatArrayOf(size * 0.5f, size * 0.5f, size * 0.5f, size * 0.5f, size * 0.1f, size * 0.1f, size * 0.1f, size * 0.1f),
                    Path.Direction.CW
                )
                PhotoShape.SQUARE -> addRect(dest, Path.Direction.CW)
            }
        }
        canvas.clipPath(clipPath)
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val srcRect = if (srcRatio > 1f) {
            val cropW = bitmap.height
            val left = (bitmap.width - cropW) / 2
            android.graphics.Rect(left, 0, left + cropW, bitmap.height)
        } else {
            val cropH = bitmap.width
            val top = (bitmap.height - cropH) / 2
            android.graphics.Rect(0, top, bitmap.width, top + cropH)
        }
        canvas.drawBitmap(bitmap, srcRect, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = size * 0.03f
        }
        canvas.drawPath(clipPath, borderPaint)
    }

    private fun drawFrameAndOrnaments(
        canvas: Canvas,
        w: Float,
        h: Float,
        accentColor: Int,
        secondaryAccentColor: Int,
        frameStyle: FrameStyle,
        ornamentStyle: OrnamentStyle,
        isSideBySide: Boolean
    ) {
        val pad = min(w, h) * 0.032f
        val strokeMain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = min(w, h) * 0.0045f
        }
        val strokeSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, 0.5f)
            style = Paint.Style.STROKE
            strokeWidth = min(w, h) * 0.0022f
        }
        val strokeSec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(secondaryAccentColor, 0.6f)
            style = Paint.Style.STROKE
            strokeWidth = min(w, h) * 0.0024f
        }

        when (frameStyle) {
            FrameStyle.DOUBLE_GOLD -> {
                canvas.drawRect(pad, pad, w - pad, h - pad, strokeMain)
                val inner = pad * 1.55f
                canvas.drawRect(inner, inner, w - inner, h - inner, strokeSoft)
            }
            FrameStyle.STEPPED_BOTANICAL -> {
                val step = min(w, h) * 0.065f
                val notch = step * 0.38f
                drawCanvasSteppedRect(canvas, RectF(pad, pad, w - pad, h - pad), step, notch, strokeMain)
                val inner = pad * 1.6f
                drawCanvasSteppedRect(canvas, RectF(inner, inner, w - inner, h - inner), step * 0.72f, notch * 0.7f, strokeSec)
            }
            FrameStyle.DIAMOND_LATTICE -> {
                canvas.drawRect(pad, pad, w - pad, h - pad, strokeMain)
                val inner = pad * 1.6f
                canvas.drawRect(inner, inner, w - inner, h - inner, strokeSec)
                val step = min(w, h) * 0.06f
                var dx = inner + step * 0.7f
                while (dx < w - inner - step * 0.5f) {
                    drawCanvasDiamond(canvas, dx, (pad + inner) * 0.5f, pad * 0.25f, strokeSec)
                    drawCanvasDiamond(canvas, dx, h - (pad + inner) * 0.5f, pad * 0.25f, strokeSec)
                    dx += step
                }
            }
            FrameStyle.ARCH_MIHRAB -> {
                canvas.drawRoundRect(pad, pad, w - pad, h - pad, w * 0.08f, w * 0.08f, strokeMain)
            }
            FrameStyle.CORNER_FILIGREE -> {
                canvas.drawRect(pad, pad, w - pad, h - pad, strokeMain)
                val c = min(w, h) * 0.08f
                val fillDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
                listOf(
                    Triple(pad, pad, 1f to 1f),
                    Triple(w - pad, pad, -1f to 1f),
                    Triple(pad, h - pad, 1f to -1f),
                    Triple(w - pad, h - pad, -1f to -1f)
                ).forEach { (px, py, dir) ->
                    canvas.drawLine(px, py, px + dir.first * c, py, strokeMain)
                    canvas.drawLine(px, py, px, py + dir.second * c, strokeMain)
                    canvas.drawCircle(px + dir.first * c * 0.45f, py + dir.second * c * 0.45f, min(w, h) * 0.006f, fillDot)
                }
            }
            FrameStyle.MODERN_HAIRLINE -> {
                canvas.drawRect(pad * 1.2f, pad * 1.2f, w - pad * 1.2f, h - pad * 1.2f, strokeSoft)
            }
            FrameStyle.BATIK_BORDER -> {
                canvas.drawRect(pad, pad, w - pad, h - pad, strokeMain)
                val step = min(w, h) * 0.055f
                var x = pad + step
                while (x < w - pad - step * 0.5f) {
                    canvas.drawCircle(x, pad * 1.45f, step * 0.24f, strokeSoft)
                    canvas.drawCircle(x, h - pad * 1.45f, step * 0.24f, strokeSoft)
                    x += step
                }
            }
            FrameStyle.MASJID_LANTERN -> {
                canvas.drawRoundRect(pad, pad, w - pad, h - pad, w * 0.07f, w * 0.07f, strokeMain)
                val inner = pad * 1.6f
                canvas.drawRoundRect(inner, inner, w - inner, h - inner, w * 0.05f, w * 0.05f, strokeSoft)
            }
            FrameStyle.DESA_OFFICIAL -> {
                val strokeBold = Paint(strokeMain).apply { strokeWidth = min(w, h) * 0.0068f }
                canvas.drawRect(pad, pad, w - pad, h - pad, strokeBold)
                val inner = pad * 1.65f
                canvas.drawRect(inner, inner, w - inner, h - inner, strokeSoft)
            }
        }

        if (!isSideBySide) {
            drawCanvasCornerOrnaments(
                canvas = canvas,
                ornamentStyle = ornamentStyle,
                accentColor = accentColor,
                secondaryAccentColor = secondaryAccentColor,
                bounds = RectF(pad, pad, w - pad, h - pad),
                pad = pad
            )
        }
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        typeface: Typeface,
        textSize: Float,
        color: Int,
        alignment: Layout.Alignment,
        bold: Boolean = false,
        italic: Boolean = false
    ): Float {
        if (text.isBlank() || maxWidth <= 10f) return 0f
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, style)
            this.textSize = textSize
            this.color = color
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.roundToInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureWrappedTextHeight(
        text: String,
        maxWidth: Float,
        typeface: Typeface,
        textSize: Float,
        bold: Boolean = false,
        italic: Boolean = false
    ): Float {
        if (text.isBlank() || maxWidth <= 10f) return 0f
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, style)
            this.textSize = textSize
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.roundToInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
    }

    private fun resolveAlignment(align: String): Layout.Alignment = Layout.Alignment.ALIGN_CENTER

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun loadPhotoBitmap(context: Context, uriString: String): Bitmap? {
        if (uriString.isBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun exportImageToGalleryAndCache(
        context: Context,
        project: InvitationProject,
        pageType: PreviewPageType,
        isPng: Boolean,
        recipientOverride: String? = null,
        secondaryRecipientOverride: String? = null
    ): ExportResult {
        val bitmap = renderPageBitmap(
            context = context,
            project = project,
            pageType = pageType,
            recipientOverride = recipientOverride,
            secondaryRecipientOverride = secondaryRecipientOverride
        )
        val ext = if (isPng) "png" else "jpg"
        val mime = if (isPng) "image/png" else "image/jpeg"
        val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "undangan" }
        val fileName = "${safeTitle}_${System.currentTimeMillis()}.$ext"

        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(cacheDir, fileName)
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(format, 96, out)
        }
        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)

        var galleryLabel = "Cache/${shareFile.name}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/UndanganKitaAI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (itemUri != null) {
                resolver.openOutputStream(itemUri)?.use { os ->
                    bitmap.compress(format, 96, os)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                galleryLabel = "Pictures/UndanganKitaAI/$fileName"
            }
        }
        return ExportResult(uri = shareUri, displayPath = galleryLabel, pageCount = 1)
    }

    fun buildPdfDocument(context: Context, project: InvitationProject, recipients: List<String>): PdfDocument {
        val pdf = PdfDocument()
        val layoutMode = LayoutMode.fromId(project.layoutMode)
        val pageType = resolveSinglePageType(layoutMode)
        val (wMm, hMm) = pageDimensionsMm(project, pageType)
        val ptWidth = mmToPdfPoints(wMm)
        val ptHeight = mmToPdfPoints(hMm)
        val isTwoUp = !project.isDesaOfficialLetter() && pageType == PreviewPageType.TWO_UP_SHEET

        val effectiveList: List<String?> = when {
            project.recipientMode == RecipientMode.BATCH.id && recipients.isNotEmpty() -> recipients
            project.recipientMode == RecipientMode.BLANK.id -> listOf(null)
            else -> listOf(project.recipientName)
        }

        var pageNumber = 1
        if (isTwoUp) {
            val pairs = effectiveList.chunked(2)
            pairs.forEach { pair ->
                val pageInfo = PdfDocument.PageInfo.Builder(ptWidth, ptHeight, pageNumber++).create()
                val page = pdf.startPage(pageInfo)
                drawInvitationPage(
                    context = context,
                    canvas = page.canvas,
                    width = ptWidth.toFloat(),
                    height = ptHeight.toFloat(),
                    project = project,
                    pageType = pageType,
                    recipientOverride = pair[0],
                    secondaryRecipientOverride = pair.getOrNull(1)
                )
                pdf.finishPage(page)
            }
        } else {
            effectiveList.forEach { recipient ->
                val pageInfo = PdfDocument.PageInfo.Builder(ptWidth, ptHeight, pageNumber++).create()
                val page = pdf.startPage(pageInfo)
                drawInvitationPage(
                    context = context,
                    canvas = page.canvas,
                    width = ptWidth.toFloat(),
                    height = ptHeight.toFloat(),
                    project = project,
                    pageType = pageType,
                    recipientOverride = recipient
                )
                pdf.finishPage(page)
            }
        }
        return pdf
    }

    fun exportPdf(context: Context, project: InvitationProject): ExportResult {
        val recipients = project.batchRecipients.filter { it.isNotBlank() }
        val pdf = buildPdfDocument(context, project, recipients)
        val pageCount = pdf.pages.size
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "undangan" }
        val fileName = "${safeTitle}_${System.currentTimeMillis()}.pdf"

        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val pdfFile = File(cacheDir, fileName)
        FileOutputStream(pdfFile).use { out ->
            pdf.writeTo(out)
        }

        var displayLocation = "Cache/$fileName"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UndanganKitaAI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val dlUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (dlUri != null) {
                resolver.openOutputStream(dlUri)?.use { os ->
                    pdf.writeTo(os)
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(dlUri, values, null, null)
                displayLocation = "Downloads/UndanganKitaAI/$fileName"
            }
        }
        pdf.close()

        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        return ExportResult(uri = shareUri, displayPath = displayLocation, pageCount = pageCount)
    }

    fun printInvitation(context: Context, project: InvitationProject) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val recipients = project.batchRecipients.filter { it.isNotBlank() }
        val jobName = "Undangan Kita AI - ${project.title}"
        val layoutMode = LayoutMode.fromId(project.layoutMode)
        val pageType = resolveSinglePageType(layoutMode)
        val isTwoUp = !project.isDesaOfficialLetter() && pageType == PreviewPageType.TWO_UP_SHEET

        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val count = if (project.recipientMode == RecipientMode.BATCH.id && recipients.isNotEmpty()) {
                    if (isTwoUp) (recipients.size + 1) / 2 else recipients.size
                } else 1
                val info = PrintDocumentInfo.Builder("${project.title}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(count)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                val pdf = buildPdfDocument(context, project, recipients)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out: OutputStream ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }, null)
    }

    fun buildPlainShareText(project: InvitationProject, recipientOverride: String? = null): String {
        val recipient = recipientOverride ?: project.recipientName
        if (project.isDesaOfficialLetter()) {
            val (kop1, kop2, kop3) = project.desaKopLines()
            return buildString {
                appendLine("*$kop1*")
                appendLine("*$kop2*")
                appendLine("*$kop3*")
                if (project.venueAddress.isNotBlank()) appendLine(project.venueAddress)
                appendLine("==================================")
                appendLine("Nomor    : ${project.desaLetterNumber()}")
                appendLine("Lampiran : ${project.desaAttachment()}")
                appendLine("Perihal  : *${project.subCategory}*")
                appendLine("${project.desaCityDate()}")
                appendLine()
                appendLine(project.recipientPrefix.ifBlank { "Kepada Yth." })
                appendLine(if (recipient.isBlank()) "_________________________" else "*$recipient*")
                if (project.recipientSuffix.isNotBlank()) appendLine(project.recipientSuffix)
                appendLine()
                appendLine(project.openingGreeting)
                val cleanBody = project.cleanBodyText()
                if (cleanBody.isNotBlank()) appendLine(cleanBody)
                appendLine()
                appendLine("Hari/Tanggal : ${project.eventDateText}")
                appendLine("Waktu        : ${project.eventTimeText}")
                appendLine("Tempat       : ${project.venueName}")
                if (project.normalizedEventAgenda().isNotBlank()) {
                    appendLine("Acara        : ${project.normalizedEventAgenda()}")
                }
                if (project.prayerText.isNotBlank()) {
                    appendLine()
                    appendLine(project.prayerText)
                }
                appendLine()
                appendLine(project.closingText)
                appendLine()
                appendLine("${project.desaCityDate()}")
                appendLine("${project.desaSignerTitle()},")
                appendLine("*${project.desaSignerName()}*")
            }
        }
        return buildString {
            if (project.arabicOpening.isNotBlank()) appendLine(project.arabicOpening)
            appendLine("*${project.subCategory.uppercase()}*")
            if (project.honoredPersonName.isNotBlank()) {
                if (project.hasTwoPartners()) {
                    appendLine("*${project.couplePartnerOneName()}* (${project.couplePartnerOneLineage()})")
                    appendLine("Dengan")
                    appendLine("*${project.couplePartnerTwoName()}* (${project.couplePartnerTwoLineage()})")
                } else {
                    appendLine("${project.honoredPersonName} ${project.binBinti}".trim())
                }
            }
            appendLine()
            if (recipient.isBlank()) {
                appendLine(project.recipientPrefix)
                appendLine("_________________________")
            } else {
                appendLine("${project.recipientPrefix} *$recipient*")
            }
            if (project.recipientSuffix.isNotBlank()) appendLine(project.recipientSuffix)
            appendLine()
            appendLine(project.openingGreeting)
            val cleanBody = project.cleanBodyText()
            if (cleanBody.isNotBlank()) appendLine(cleanBody)
            appendLine()
            appendLine("Hari/Tanggal: ${project.eventDateText}")
            appendLine("Waktu: ${project.eventTimeText}")
            appendLine("Tempat: ${project.venueName}")
            if (project.venueAddress.isNotBlank()) appendLine("Alamat: ${project.venueAddress}")
            if (project.normalizedEventAgenda().isNotBlank()) appendLine("Acara: ${project.normalizedEventAgenda()}")
            if (project.prayerText.isNotBlank()) {
                appendLine()
                appendLine(project.prayerText)
            }
            appendLine()
            appendLine(project.closingText)
            appendLine()
            appendLine("Hormat kami,")
            appendLine("*${project.hostFamilyName}*")
        }
    }

    fun shareToWhatsAppOrChooser(context: Context, imageUri: Uri, captionText: String, mimeType: String = "image/png") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, captionText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(sendIntent)
        } catch (_: Exception) {
            sendIntent.setPackage(null)
            val chooser = Intent.createChooser(sendIntent, "Bagikan Undangan").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
