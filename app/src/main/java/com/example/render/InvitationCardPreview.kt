package com.example.render

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.FontStyleOption
import com.example.model.FrameStyle
import com.example.model.InvitationCategory
import com.example.model.InvitationProject
import com.example.model.OrnamentStyle
import com.example.model.PaperSize
import com.example.model.PhotoPlacement
import com.example.model.PhotoShape
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import com.example.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class PreviewPageType {
    TWO_UP_SHEET,
    UNIFIED_VERTICAL,
    SINGLE,
    UNIFIED_SIDE_BY_SIDE
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000L or value) else Color(value)
    } catch (_: Exception) {
        fallback
    }
}

fun isColorDark(color: Color): Boolean {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return luminance < 0.45f
}

fun resolveFontFamily(optionId: String): FontFamily = when (FontStyleOption.fromId(optionId)) {
    FontStyleOption.SERIF_ELEGAN -> PlayfairDisplayFamily
    FontStyleOption.CLASSIC_ROYAL -> CinzelFamily
    FontStyleOption.CORMORANT_SANTUN -> CormorantGaramondFamily
    FontStyleOption.SANS_MODERN -> PlusJakartaSansFamily
}

fun computeAspectRatio(project: InvitationProject, pageType: PreviewPageType): Float {
    if (project.isDesaOfficialLetter()) {
        val size = PaperSize.fromId(project.paperSize)
        val w = if (size == PaperSize.CUSTOM) project.customWidthMm.coerceIn(50, 500) else size.widthMm
        val h = if (size == PaperSize.CUSTOM) project.customHeightMm.coerceIn(50, 500) else size.heightMm
        return (w.toFloat() / h.toFloat()).coerceIn(0.62f, 0.85f)
    }
    val (wMm, hMm) = InvitationExportRenderer.pageDimensionsMm(project, pageType)
    val raw = wMm.toFloat() / hMm.toFloat()
    return when (pageType) {
        PreviewPageType.TWO_UP_SHEET, PreviewPageType.UNIFIED_SIDE_BY_SIDE -> raw.coerceIn(1.25f, 1.75f)
        PreviewPageType.UNIFIED_VERTICAL, PreviewPageType.SINGLE -> raw.coerceIn(0.62f, 0.85f)
    }
}

@Composable
fun InvitationCardPreview(
    project: InvitationProject,
    pageType: PreviewPageType,
    recipientOverride: String? = null,
    secondaryRecipientOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val template = TemplateCatalog.findById(project.templateId)
    val bgColor = parseHexColor(project.bgColorHex, parseHexColor(template.bgColorHex, Color(0xFFFAF8F3)))
    val accentColor = parseHexColor(project.accentColorHex, parseHexColor(template.accentColorHex, Color(0xFFB8860B)))
    val secondaryAccentColor = parseHexColor(template.secondaryColorHex, accentColor)
    val textColor = if (isColorDark(bgColor)) Color(0xFFFDF8EE) else parseHexColor(template.textColorHex, Color(0xFF1F1B16))
    val secondaryText = textColor.copy(alpha = 0.78f)
    val displayFont = resolveFontFamily(project.fontStyle)
    val bodyFont = PlusJakartaSansFamily
    val isDesaLetter = project.isDesaOfficialLetter()
    val ratio = computeAspectRatio(project, pageType)

    val effectiveRecipient = recipientOverride ?: project.recipientName
    val isBlankRecipient = (project.recipientMode == RecipientMode.BLANK.id && recipientOverride == null) ||
        effectiveRecipient.isBlank()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDesaLetter) Color.White else bgColor)
            .border(1.dp, if (isDesaLetter) Color(0xFFD5D8DC) else accentColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .testTag("invitation_card_${pageType.name.lowercase()}")
    ) {
        if (isDesaLetter) {
            DesaOfficialLetterPreview(
                project = project,
                effectiveRecipient = effectiveRecipient,
                isBlankRecipient = isBlankRecipient
            )
            return@Box
        }
        when (pageType) {
            PreviewPageType.TWO_UP_SHEET -> {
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
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        UnifiedTwoPanelPreview(
                            project = project,
                            bgColor = bgColor,
                            accentColor = accentColor,
                            secondaryAccentColor = secondaryAccentColor,
                            textColor = textColor,
                            secondaryText = secondaryText,
                            displayFont = displayFont,
                            bodyFont = bodyFont,
                            effectiveRecipient = effectiveRecipient,
                            isBlankRecipient = isBlankRecipient
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                    ) {
                        val cx = size.width * 0.5f
                        drawLine(
                            color = accentColor.copy(alpha = 0.42f),
                            start = Offset(cx, 6f),
                            end = Offset(cx, size.height - 6f),
                            strokeWidth = 1.2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        UnifiedTwoPanelPreview(
                            project = project,
                            bgColor = bgColor,
                            accentColor = accentColor,
                            secondaryAccentColor = secondaryAccentColor,
                            textColor = textColor,
                            secondaryText = secondaryText,
                            displayFont = displayFont,
                            bodyFont = bodyFont,
                            effectiveRecipient = rightRecipient,
                            isBlankRecipient = rightIsBlank
                        )
                    }
                }
            }

            PreviewPageType.UNIFIED_VERTICAL -> {
                UnifiedTwoPanelPreview(
                    project = project,
                    bgColor = bgColor,
                    accentColor = accentColor,
                    secondaryAccentColor = secondaryAccentColor,
                    textColor = textColor,
                    secondaryText = secondaryText,
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    effectiveRecipient = effectiveRecipient,
                    isBlankRecipient = isBlankRecipient
                )
            }

            PreviewPageType.SINGLE -> {
                InvitationFrameAndOrnamentsCanvas(
                    accentColor = accentColor,
                    secondaryColor = secondaryAccentColor,
                    frameStyle = FrameStyle.fromId(project.frameStyle),
                    ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle),
                    isSideBySide = false,
                    modifier = Modifier.fillMaxSize()
                )
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val scaleFactor = (maxWidth.value / 320f).coerceIn(0.65f, 1.3f) *
                        project.fontScale.toFloat().coerceIn(0.75f, 1.4f)
                    val contentAlign = resolveComposeAlign(project.textAlign)
                    val columnAlign = resolveColumnAlign(project.textAlign)
                    SinglePageContent(
                        project = project,
                        accentColor = accentColor,
                        textColor = textColor,
                        secondaryText = secondaryText,
                        bgColor = bgColor,
                        displayFont = displayFont,
                        bodyFont = bodyFont,
                        scale = scaleFactor,
                        textAlign = contentAlign,
                        horizontalAlignment = columnAlign,
                        effectiveRecipient = effectiveRecipient,
                        isBlankRecipient = isBlankRecipient
                    )
                }
            }

            PreviewPageType.UNIFIED_SIDE_BY_SIDE -> {
                InvitationFrameAndOrnamentsCanvas(
                    accentColor = accentColor,
                    secondaryColor = secondaryAccentColor,
                    frameStyle = FrameStyle.fromId(project.frameStyle),
                    ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle),
                    isSideBySide = true,
                    modifier = Modifier.fillMaxSize()
                )
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    val scaleFactor = (maxWidth.value / 500f).coerceIn(0.55f, 1.15f) *
                        project.fontScale.toFloat().coerceIn(0.75f, 1.35f)
                    val contentAlign = resolveComposeAlign(project.textAlign)
                    val columnAlign = resolveColumnAlign(project.textAlign)
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left panel: Host, Title, Photo & Recipient Box
                        Box(
                            modifier = Modifier
                                .weight(0.92f)
                                .fillMaxHeight()
                                .padding(end = 8.dp)
                        ) {
                            SideFrontPanelContent(
                                project = project,
                                bgColor = bgColor,
                                accentColor = accentColor,
                                textColor = textColor,
                                secondaryText = secondaryText,
                                displayFont = displayFont,
                                bodyFont = bodyFont,
                                scale = scaleFactor,
                                effectiveRecipient = effectiveRecipient,
                                isBlankRecipient = isBlankRecipient
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(accentColor.copy(alpha = 0.4f))
                        )
                        // Right panel: Complete Invitation Body + Schedule
                        Box(
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight()
                                .padding(start = 8.dp)
                        ) {
                            UnifiedBodyPanelContent(
                                project = project,
                                accentColor = accentColor,
                                textColor = textColor,
                                secondaryText = secondaryText,
                                displayFont = displayFont,
                                bodyFont = bodyFont,
                                scale = scaleFactor * 0.92f,
                                textAlign = contentAlign,
                                horizontalAlignment = columnAlign,
                                showPhotoInBody = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedTwoPanelPreview(
    project: InvitationProject,
    bgColor: Color,
    accentColor: Color,
    secondaryAccentColor: Color,
    textColor: Color,
    secondaryText: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    effectiveRecipient: String,
    isBlankRecipient: Boolean
) {
    val frameStyle = FrameStyle.fromId(project.frameStyle)
    val ornamentStyle = OrnamentStyle.fromId(project.ornamentStyle)
    val contentAlign = resolveComposeAlign(project.textAlign)
    val columnAlign = resolveColumnAlign(project.textAlign)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val uiScale = (maxWidth.value / 330f).coerceIn(0.42f, 1.28f)
        val outerPad = (6f * uiScale).dp
        val panelGap = (5f * uiScale).dp
        val baseScale = uiScale * project.fontScale.toFloat().coerceIn(0.78f, 1.18f)
        val coupleBonus = if (project.hasTwoPartners()) 75 else 0
        val bodyChars = project.cleanBodyText().length + project.prayerText.length +
            project.closingText.length + project.venueAddress.length + project.arabicQuote.length + coupleBonus
        val densityFit = when {
            bodyChars > 560 -> 0.74f
            bodyChars > 440 -> 0.80f
            bodyChars > 340 -> 0.87f
            bodyChars > 260 -> 0.93f
            else -> 1.0f
        }
        val scaleFactor = baseScale * densityFit
        val hasPhoto = project.photoUri.isNotBlank() && project.photoPlacement != PhotoPlacement.NONE.id
        val photoInTop = hasPhoto && project.photoPlacement == PhotoPlacement.TOP_BADGE.id
        val photoInBody = hasPhoto && project.photoPlacement != PhotoPlacement.TOP_BADGE.id

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPad),
            verticalArrangement = Arrangement.spacedBy(panelGap)
        ) {
            // TOP PANEL (~31% height): Host + Heading + Date on Left | Recipient Box on Right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.31f)
            ) {
                PanelOrnamentCanvas(
                    accentColor = accentColor,
                    secondaryColor = secondaryAccentColor,
                    frameStyle = frameStyle,
                    ornamentStyle = ornamentStyle,
                    isTopPanel = true,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = (13f * uiScale).coerceAtLeast(8f).dp,
                            vertical = (8f * uiScale).coerceAtLeast(5f).dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((7f * uiScale).dp)
                ) {
                    // Top-Left Column: Host, Title, Date (+ optional top photo)
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = project.hostFamilyName.ifBlank { "Keluarga Pengundang" },
                                fontFamily = bodyFont,
                                fontWeight = if (project.hasTwoPartners()) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = (7.4f * scaleFactor).sp,
                                lineHeight = (9.2f * scaleFactor).sp,
                                color = if (project.hasTwoPartners()) textColor else secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (project.isWeddingCoupleLetter() && project.venueAddress.isNotBlank()) {
                                Text(
                                    text = project.venueAddress,
                                    fontFamily = bodyFont,
                                    fontSize = (6.3f * scaleFactor).sp,
                                    lineHeight = (8.0f * scaleFactor).sp,
                                    color = secondaryText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (photoInTop) {
                            InvitationPhotoBadge(
                                photoUri = project.photoUri,
                                shape = PhotoShape.fromId(project.photoShape),
                                accentColor = accentColor,
                                sizeDp = (32f * scaleFactor * project.photoScale.toFloat().coerceIn(0.7f, 1.25f)).dp
                            )
                        }
                        val coverTitle = project.coverHeadingText()
                        val isSingleUndanganWord = coverTitle == "Undangan"
                        Text(
                            text = coverTitle,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = if (isSingleUndanganWord) FontStyle.Italic else FontStyle.Normal,
                            fontSize = ((when {
                                isSingleUndanganWord -> 16.5f
                                coverTitle.length > 22 -> 10.6f
                                else -> 12.4f
                            }) * scaleFactor).sp,
                            lineHeight = ((when {
                                isSingleUndanganWord -> 18.5f
                                coverTitle.length > 22 -> 12.8f
                                else -> 14.8f
                            }) * scaleFactor).sp,
                            color = if (isSingleUndanganWord) textColor else accentColor,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = project.eventDateText,
                            fontFamily = if (project.isWeddingCoupleLetter()) displayFont else bodyFont,
                            fontStyle = if (project.isWeddingCoupleLetter()) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = FontWeight.Medium,
                            fontSize = (7.6f * scaleFactor).sp,
                            lineHeight = (9.6f * scaleFactor).sp,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Top-Right Column: Addressing + Rounded Recipient Box (+ optional wedding footnote)
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = project.recipientPrefix.ifBlank { "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :" },
                            fontFamily = bodyFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = (7.2f * scaleFactor).sp,
                            lineHeight = (9.0f * scaleFactor).sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height((3.0f * uiScale).dp))
                        CompactRecipientBox(
                            recipientName = effectiveRecipient,
                            suffix = project.recipientSuffix,
                            isBlankForHandwriting = isBlankRecipient,
                            bgColor = bgColor,
                            accentColor = accentColor,
                            textColor = textColor,
                            displayFont = displayFont,
                            bodyFont = bodyFont,
                            scale = scaleFactor
                        )
                        if (project.isWeddingCoupleLetter() && project.additionalNotes.isNotBlank()) {
                            Spacer(Modifier.height((2.0f * uiScale).dp))
                            Text(
                                text = project.additionalNotes,
                                fontFamily = bodyFont,
                                fontStyle = FontStyle.Italic,
                                fontSize = (5.6f * scaleFactor).sp,
                                lineHeight = (7.0f * scaleFactor).sp,
                                color = secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // BOTTOM PANEL (~69% height): Basmalah + Greeting + Body + Honored Name/Couple + Schedule + Closing + Hormat Kami
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.69f)
            ) {
                PanelOrnamentCanvas(
                    accentColor = accentColor,
                    secondaryColor = secondaryAccentColor,
                    frameStyle = frameStyle,
                    ornamentStyle = ornamentStyle,
                    isTopPanel = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = (17f * uiScale).coerceAtLeast(10f).dp,
                            vertical = (10f * uiScale).coerceAtLeast(6f).dp
                        )
                ) {
                    UnifiedBodyPanelContent(
                        project = project,
                        accentColor = accentColor,
                        textColor = textColor,
                        secondaryText = secondaryText,
                        displayFont = displayFont,
                        bodyFont = bodyFont,
                        scale = scaleFactor,
                        textAlign = contentAlign,
                        horizontalAlignment = columnAlign,
                        showPhotoInBody = photoInBody
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedBodyPanelContent(
    project: InvitationProject,
    accentColor: Color,
    textColor: Color,
    secondaryText: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float,
    textAlign: TextAlign,
    horizontalAlignment: Alignment.Horizontal,
    showPhotoInBody: Boolean
) {
    val category = InvitationCategory.fromId(project.categoryId)
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Arabic Basmalah & Opening Greeting & Body Text
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = horizontalAlignment
        ) {
            if (showPhotoInBody && project.photoPlacement == PhotoPlacement.INSIDE_HEADER.id) {
                InvitationPhotoBadge(
                    photoUri = project.photoUri,
                    shape = PhotoShape.fromId(project.photoShape),
                    accentColor = accentColor,
                    sizeDp = (38f * scale * project.photoScale.toFloat().coerceIn(0.7f, 1.25f)).dp
                )
                Spacer(Modifier.height((2f * scale).coerceAtLeast(1f).dp))
            }
            if (project.arabicOpening.isNotBlank()) {
                Text(
                    text = project.arabicOpening,
                    fontFamily = AmiriArabicFamily,
                    fontSize = (13.2f * scale).sp,
                    lineHeight = (16.5f * scale).sp,
                    color = accentColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (project.arabicQuote.isNotBlank()) {
                Text(
                    text = project.arabicQuote,
                    fontFamily = AmiriArabicFamily,
                    fontSize = (10.2f * scale).sp,
                    lineHeight = (13.0f * scale).sp,
                    color = textColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (project.openingGreeting.isNotBlank()) {
                Text(
                    text = project.openingGreeting,
                    fontFamily = bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = (8.0f * scale).sp,
                    lineHeight = (10.2f * scale).sp,
                    color = textColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val cleanBody = project.cleanBodyText()
            if (cleanBody.isNotBlank()) {
                Spacer(Modifier.height((2f * scale).coerceAtLeast(0.8f).dp))
                Text(
                    text = cleanBody,
                    fontFamily = bodyFont,
                    fontSize = (7.6f * scale).sp,
                    lineHeight = (9.8f * scale).sp,
                    color = textColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Highlighted Honored Person Name (or Dual Wedding Couple) + Optional Side Photo
        if (project.honoredPersonName.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (showPhotoInBody && project.photoPlacement == PhotoPlacement.BOTTOM_ACCENT.id) {
                    InvitationPhotoBadge(
                        photoUri = project.photoUri,
                        shape = PhotoShape.fromId(project.photoShape),
                        accentColor = accentColor,
                        sizeDp = (32f * scale * project.photoScale.toFloat().coerceIn(0.7f, 1.2f)).dp
                    )
                    Spacer(Modifier.width((6f * scale).coerceAtLeast(3f).dp))
                }
                if (project.hasTwoPartners()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = project.couplePartnerOneName(),
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = (11.6f * scale).sp,
                            lineHeight = (13.6f * scale).sp,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                        if (project.couplePartnerOneLineage().isNotBlank()) {
                            Text(
                                text = project.couplePartnerOneLineage(),
                                fontFamily = bodyFont,
                                fontStyle = FontStyle.Italic,
                                fontSize = (6.8f * scale).sp,
                                lineHeight = (8.6f * scale).sp,
                                color = secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "Dengan",
                            fontFamily = bodyFont,
                            fontSize = (6.8f * scale).sp,
                            lineHeight = (8.6f * scale).sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = (1f * scale).coerceAtLeast(0.5f).dp)
                        )
                        Text(
                            text = project.couplePartnerTwoName(),
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = (11.6f * scale).sp,
                            lineHeight = (13.6f * scale).sp,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                        if (project.couplePartnerTwoLineage().isNotBlank()) {
                            Text(
                                text = project.couplePartnerTwoLineage(),
                                fontFamily = bodyFont,
                                fontStyle = FontStyle.Italic,
                                fontSize = (6.8f * scale).sp,
                                lineHeight = (8.6f * scale).sp,
                                color = secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = project.honoredPersonName.uppercase(),
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (11.6f * scale).sp,
                            lineHeight = (13.8f * scale).sp,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                        if (project.binBinti.isNotBlank()) {
                            Text(
                                text = project.binBinti,
                                fontFamily = bodyFont,
                                fontSize = (7.1f * scale).sp,
                                lineHeight = (9.0f * scale).sp,
                                color = secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Clean Aligned Schedule Block (InsyaAllah dilaksanakan pada:)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = (5f * scale).coerceAtLeast(2f).dp),
            verticalArrangement = Arrangement.spacedBy((1f * scale).coerceAtLeast(0.5f).dp)
        ) {
            Text(
                text = project.scheduleIntroText(),
                fontFamily = bodyFont,
                fontSize = (7.4f * scale).sp,
                lineHeight = (9.4f * scale).sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            val (dayName, dateOnly) = splitDayAndDate(project.eventDateText)
            if (project.hasTwoPartners() && dayName.isNotEmpty()) {
                ScheduleLine("Hari", dayName, accentColor, textColor, bodyFont, scale * 0.87f)
                ScheduleLine("Tanggal", dateOnly, accentColor, textColor, bodyFont, scale * 0.87f)
                ScheduleLine("Pukul", project.eventTimeText, accentColor, textColor, bodyFont, scale * 0.87f)
                val placeValue = listOf(project.venueName, project.venueAddress).filter { it.isNotBlank() }.joinToString(", ")
                ScheduleLine("Tempat", placeValue, accentColor, textColor, bodyFont, scale * 0.87f)
                if (project.normalizedEventAgenda().isNotBlank()) {
                    ScheduleLine("Acara", project.normalizedEventAgenda(), accentColor, textColor, bodyFont, scale * 0.87f)
                }
            } else {
                ScheduleLine("Hari / Tanggal", project.eventDateText, accentColor, textColor, bodyFont, scale * 0.89f)
                ScheduleLine("Waktu", project.eventTimeText, accentColor, textColor, bodyFont, scale * 0.89f)
                ScheduleLine("Tempat", project.venueName, accentColor, textColor, bodyFont, scale * 0.89f)
                if (project.venueAddress.isNotBlank()) {
                    ScheduleLine("Alamat", project.venueAddress, accentColor, textColor, bodyFont, scale * 0.89f)
                }
                if (project.normalizedEventAgenda().isNotBlank()) {
                    ScheduleLine("Acara", project.normalizedEventAgenda(), accentColor, textColor, bodyFont, scale * 0.89f)
                }
            }
        }

        // Closing Prayer, Wassalam & Signature
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = horizontalAlignment
        ) {
            if (project.prayerText.isNotBlank()) {
                Text(
                    text = project.prayerText,
                    fontFamily = bodyFont,
                    fontSize = (7.0f * scale).sp,
                    lineHeight = (9.0f * scale).sp,
                    color = textColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!project.isWeddingCoupleLetter() && project.additionalNotes.isNotBlank()) {
                Spacer(Modifier.height((1.8f * scale).coerceAtLeast(0.6f).dp))
                Text(
                    text = "Catatan: ${project.additionalNotes}",
                    fontFamily = bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = (6.6f * scale).sp,
                    lineHeight = (8.4f * scale).sp,
                    color = secondaryText,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (project.closingText.isNotBlank()) {
                Spacer(Modifier.height((2f * scale).coerceAtLeast(0.8f).dp))
                Text(
                    text = project.closingText,
                    fontFamily = bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = (7.1f * scale).sp,
                    lineHeight = (9.1f * scale).sp,
                    color = textColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height((2f * scale).coerceAtLeast(0.8f).dp))
            Text(
                text = "Hormat kami :",
                fontFamily = bodyFont,
                fontSize = (7.1f * scale).sp,
                lineHeight = (9.0f * scale).sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = project.hostFamilyName.uppercase(),
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = (8.8f * scale).sp,
                lineHeight = (10.6f * scale).sp,
                color = accentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SideFrontPanelContent(
    project: InvitationProject,
    bgColor: Color,
    accentColor: Color,
    textColor: Color,
    secondaryText: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float,
    effectiveRecipient: String,
    isBlankRecipient: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = project.hostFamilyName,
                fontFamily = bodyFont,
                fontSize = (8f * scale).sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = project.coverHeadingText(),
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = (13.5f * scale).sp,
                lineHeight = (16.0f * scale).sp,
                color = accentColor,
                textAlign = TextAlign.Center
            )
            if (project.photoUri.isNotBlank() && project.photoPlacement != PhotoPlacement.NONE.id) {
                Spacer(Modifier.height(6.dp))
                InvitationPhotoBadge(
                    photoUri = project.photoUri,
                    shape = PhotoShape.fromId(project.photoShape),
                    accentColor = accentColor,
                    sizeDp = (46f * scale * project.photoScale.toFloat().coerceIn(0.6f, 1.3f)).dp
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = project.recipientPrefix.ifBlank { "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :" },
                fontFamily = bodyFont,
                fontStyle = FontStyle.Italic,
                fontSize = (7.5f * scale).sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            CompactRecipientBox(
                recipientName = effectiveRecipient,
                suffix = project.recipientSuffix,
                isBlankForHandwriting = isBlankRecipient,
                bgColor = bgColor,
                accentColor = accentColor,
                textColor = textColor,
                displayFont = displayFont,
                bodyFont = bodyFont,
                scale = scale
            )
        }
    }
}

@Composable
private fun SinglePageContent(
    project: InvitationProject,
    accentColor: Color,
    textColor: Color,
    secondaryText: Color,
    bgColor: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float,
    textAlign: TextAlign,
    horizontalAlignment: Alignment.Horizontal,
    effectiveRecipient: String,
    isBlankRecipient: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = horizontalAlignment
        ) {
            if (project.arabicOpening.isNotBlank()) {
                Text(
                    text = project.arabicOpening,
                    fontFamily = AmiriArabicFamily,
                    fontSize = (12.5f * scale).sp,
                    color = accentColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = project.coverHeadingText(),
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = (14.5f * scale).sp,
                lineHeight = (17.0f * scale).sp,
                color = textColor,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth()
            )
            if (project.honoredPersonName.isNotBlank()) {
                val honoredDisplay = if (project.hasTwoPartners()) {
                    "${project.couplePartnerOneName()} & ${project.couplePartnerTwoName()}"
                } else {
                    "${project.honoredPersonName} ${project.binBinti}".trim()
                }
                Text(
                    text = honoredDisplay,
                    fontFamily = displayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (10.5f * scale).sp,
                    color = accentColor,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (project.photoUri.isNotBlank() && project.photoPlacement != PhotoPlacement.NONE.id) {
            InvitationPhotoBadge(
                photoUri = project.photoUri,
                shape = PhotoShape.fromId(project.photoShape),
                accentColor = accentColor,
                sizeDp = (40f * scale * project.photoScale.toFloat().coerceIn(0.6f, 1.3f)).dp
            )
        }

        RecipientBox(
            prefix = project.recipientPrefix,
            recipientName = effectiveRecipient,
            suffix = project.recipientSuffix,
            isBlankForHandwriting = isBlankRecipient,
            accentColor = accentColor,
            textColor = textColor,
            secondaryText = secondaryText,
            bgColor = bgColor,
            displayFont = displayFont,
            bodyFont = bodyFont,
            scale = scale * 0.85f
        )

        val cleanBody = project.cleanBodyText()
        if (cleanBody.isNotBlank()) {
            Text(
                text = cleanBody,
                fontFamily = bodyFont,
                fontSize = (7.9f * scale).sp,
                lineHeight = (10.2f * scale).sp,
                color = textColor,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(accentColor.copy(alpha = 0.08f))
                .border(0.7.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            ScheduleLine("Hari/Tgl", project.eventDateText, accentColor, textColor, bodyFont, scale * 0.88f)
            ScheduleLine("Waktu", project.eventTimeText, accentColor, textColor, bodyFont, scale * 0.88f)
            ScheduleLine("Tempat", "${project.venueName}, ${project.venueAddress}", accentColor, textColor, bodyFont, scale * 0.88f)
            if (project.normalizedEventAgenda().isNotBlank()) {
                ScheduleLine("Acara", project.normalizedEventAgenda(), accentColor, textColor, bodyFont, scale * 0.88f)
            }
        }

        if (!project.isWeddingCoupleLetter() && project.additionalNotes.isNotBlank()) {
            Text(
                text = "Catatan: ${project.additionalNotes}",
                fontFamily = bodyFont,
                fontStyle = FontStyle.Italic,
                fontSize = (7.0f * scale).sp,
                lineHeight = (9.0f * scale).sp,
                color = secondaryText,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = "Hormat kami, ${project.hostFamilyName}",
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (9f * scale).sp,
            color = accentColor,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactRecipientBox(
    recipientName: String,
    suffix: String,
    isBlankForHandwriting: Boolean,
    bgColor: Color,
    accentColor: Color,
    textColor: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float
) {
    val boxBg = if (isColorDark(bgColor)) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.92f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape((10f * scale).coerceAtLeast(4f).dp))
            .background(boxBg)
            .border((0.9f * scale).coerceIn(0.6f, 1.2f).dp, textColor.copy(alpha = 0.45f), RoundedCornerShape((10f * scale).coerceAtLeast(4f).dp))
            .padding(horizontal = (7f * scale).coerceAtLeast(3f).dp, vertical = (5.5f * scale).coerceAtLeast(2.5f).dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isBlankForHandwriting) {
            Spacer(Modifier.height((20f * scale).coerceAtLeast(7f).dp))
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.9f),
                thickness = (0.85f * scale).coerceIn(0.55f, 1f).dp,
                color = textColor.copy(alpha = 0.42f)
            )
            Spacer(Modifier.height((3f * scale).coerceAtLeast(1.5f).dp))
        } else {
            Text(
                text = recipientName,
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = (9.4f * scale).sp,
                lineHeight = (11.6f * scale).sp,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (suffix.isNotBlank()) {
            Spacer(Modifier.height((2.5f * scale).coerceAtLeast(1f).dp))
            Text(
                text = suffix,
                fontFamily = bodyFont,
                fontStyle = FontStyle.Italic,
                fontSize = (7.4f * scale).sp,
                lineHeight = (9.2f * scale).sp,
                color = textColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun RecipientBox(
    prefix: String,
    recipientName: String,
    suffix: String,
    isBlankForHandwriting: Boolean,
    accentColor: Color,
    textColor: Color,
    secondaryText: Color,
    bgColor: Color,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float
) {
    val boxBg = if (isColorDark(bgColor)) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.85f)
    Column(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .clip(RoundedCornerShape(10.dp))
            .background(boxBg)
            .border(1.2.dp, accentColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = prefix.ifBlank { "Kepada Yth. Bapak/Ibu/Saudara/i:" },
            fontFamily = bodyFont,
            fontSize = (8.8f * scale).sp,
            color = secondaryText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        if (isBlankForHandwriting) {
            Spacer(Modifier.height(22.dp))
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.85f),
                thickness = 0.95.dp,
                color = accentColor.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(4.dp))
        } else {
            Text(
                text = recipientName,
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = (13f * scale).sp,
                lineHeight = (16f * scale).sp,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (suffix.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = suffix,
                fontFamily = bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = (8.8f * scale).sp,
                color = accentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScheduleLine(
    label: String,
    value: String,
    accentColor: Color,
    textColor: Color,
    bodyFont: FontFamily,
    scale: Float
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (7.6f * scale).sp,
            lineHeight = (9.6f * scale).sp,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.width((62f * scale).dp)
        )
        Text(
            text = ": ",
            fontFamily = bodyFont,
            fontSize = (7.6f * scale).sp,
            lineHeight = (9.6f * scale).sp,
            color = accentColor
        )
        Text(
            text = value,
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (7.6f * scale).sp,
            lineHeight = (9.6f * scale).sp,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InvitationPhotoBadge(
    photoUri: String,
    shape: PhotoShape,
    accentColor: Color,
    sizeDp: Dp
) {
    val clipShape = when (shape) {
        PhotoShape.CIRCLE -> CircleShape
        PhotoShape.ROUNDED -> RoundedCornerShape(10.dp)
        PhotoShape.ARCH -> RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        PhotoShape.SQUARE -> RoundedCornerShape(4.dp)
    }
    AsyncImage(
        model = Uri.parse(photoUri),
        contentDescription = "Foto Undangan",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(sizeDp)
            .clip(clipShape)
            .border(1.3.dp, accentColor, clipShape)
    )
}

@Composable
internal fun PanelOrnamentCanvas(
    accentColor: Color,
    frameStyle: FrameStyle,
    ornamentStyle: OrnamentStyle,
    isTopPanel: Boolean,
    modifier: Modifier = Modifier,
    secondaryColor: Color = accentColor
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = min(w, h) * 0.03f
        val inner = pad * 1.9f

        // Outer & inner panel border matching the classic 2-panel-on-1-sheet aesthetic
        when (frameStyle) {
            FrameStyle.MODERN_HAIRLINE -> {
                drawRect(
                    color = accentColor.copy(alpha = 0.65f),
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 1.4f)
                )
            }
            FrameStyle.STEPPED_BOTANICAL -> {
                val step1 = min(w, h) * (if (isTopPanel) 0.11f else 0.065f)
                val notch1 = step1 * 0.36f
                drawSteppedRectFrame(
                    left = pad,
                    top = pad,
                    right = w - pad,
                    bottom = h - pad,
                    step = step1,
                    notch = notch1,
                    color = accentColor.copy(alpha = 0.85f),
                    strokeWidth = 1.6f
                )
                val step2 = step1 * 0.72f
                val notch2 = notch1 * 0.7f
                drawSteppedRectFrame(
                    left = inner * 0.95f,
                    top = inner * 0.95f,
                    right = w - inner * 0.95f,
                    bottom = h - inner * 0.95f,
                    step = step2,
                    notch = notch2,
                    color = secondaryColor.copy(alpha = 0.65f),
                    strokeWidth = 1.0f
                )
            }
            FrameStyle.DIAMOND_LATTICE -> {
                drawRect(
                    color = accentColor.copy(alpha = 0.85f),
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 1.8f)
                )
                drawRect(
                    color = secondaryColor.copy(alpha = 0.55f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    style = Stroke(width = 1.0f)
                )
                val band = (inner - pad) * 0.42f
                val step = min(w, h) * 0.08f
                var dx = inner + step * 0.8f
                while (dx < w - inner - step * 0.5f) {
                    drawDiamondMarker(Offset(dx, (pad + inner) * 0.5f), band, secondaryColor.copy(alpha = 0.45f))
                    drawDiamondMarker(Offset(dx, h - (pad + inner) * 0.5f), band, secondaryColor.copy(alpha = 0.45f))
                    dx += step
                }
            }
            FrameStyle.ARCH_MIHRAB -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2f)
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 1f)
                )
            }
            FrameStyle.MASJID_LANTERN -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    cornerRadius = CornerRadius(min(w, h) * 0.08f, min(w, h) * 0.08f),
                    style = Stroke(width = 2.4f)
                )
                drawRect(
                    color = accentColor.copy(alpha = 0.5f),
                    topLeft = Offset(inner * 1.15f, inner * 1.15f),
                    size = Size(w - inner * 2.3f, h - inner * 2.3f),
                    style = Stroke(width = 1.1f)
                )
                // Mosque arch silhouette accent on top center
                val domeW = min(w, h) * 0.22f
                val domeH = min(w, h) * 0.07f
                val domePath = Path().apply {
                    moveTo(w * 0.5f - domeW * 0.5f, pad)
                    quadraticTo(w * 0.5f, pad - domeH, w * 0.5f + domeW * 0.5f, pad)
                }
                drawPath(domePath, color = accentColor, style = Stroke(width = 2f))
            }
            FrameStyle.DESA_OFFICIAL -> {
                // Clean institutional outer thick band + inner formal hairline (no swirl filigree feel)
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 3.2f)
                )
                drawRect(
                    color = accentColor.copy(alpha = 0.65f),
                    topLeft = Offset(inner * 1.1f, inner * 1.1f),
                    size = Size(w - inner * 2.2f, h - inner * 2.2f),
                    style = Stroke(width = 1.2f)
                )
                // Top letterhead divider rule inside the panel
                val barY = pad + (inner - pad) * 2.4f
                drawLine(
                    color = accentColor.copy(alpha = 0.45f),
                    start = Offset(inner * 1.8f, barY),
                    end = Offset(w - inner * 1.8f, barY),
                    strokeWidth = 1.4f
                )
            }
            else -> {
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 2f)
                )
                drawRect(
                    color = accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    style = Stroke(width = 1f)
                )
            }
        }

        // Corner accents tailored to frame style
        val cSize = min(w, h) * (if (isTopPanel) 0.14f else 0.08f)
        val corners = listOf(
            Offset(pad, pad) to Pair(1f, 1f),
            Offset(w - pad, pad) to Pair(-1f, 1f),
            Offset(pad, h - pad) to Pair(1f, -1f),
            Offset(w - pad, h - pad) to Pair(-1f, -1f)
        )
        if (frameStyle == FrameStyle.DESA_OFFICIAL) {
            val sq = cSize * 0.28f
            corners.forEach { (pt, dir) ->
                drawRect(
                    color = accentColor,
                    topLeft = Offset(
                        pt.x + (if (dir.first > 0) 0f else -sq),
                        pt.y + (if (dir.second > 0) 0f else -sq)
                    ),
                    size = Size(sq, sq)
                )
            }
        } else if (frameStyle != FrameStyle.STEPPED_BOTANICAL && frameStyle != FrameStyle.DIAMOND_LATTICE) {
            corners.forEach { (pt, dir) ->
                drawArc(
                    color = accentColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(
                        pt.x + (if (dir.first > 0) 2f else -cSize * 0.55f - 2f),
                        pt.y + (if (dir.second > 0) 2f else -cSize * 0.55f - 2f)
                    ),
                    size = Size(cSize * 0.55f, cSize * 0.55f),
                    style = Stroke(1.3f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.7f),
                    radius = 2.6f,
                    center = Offset(pt.x + dir.first * cSize * 0.38f, pt.y + dir.second * cSize * 0.38f)
                )
            }
        }

        if (ornamentStyle != OrnamentStyle.MINIMAL_LINE) {
            drawCornerOrnaments(ornamentStyle, accentColor, secondaryColor, w, h, pad)
        }
    }
}

@Composable
private fun InvitationFrameAndOrnamentsCanvas(
    accentColor: Color,
    secondaryColor: Color,
    frameStyle: FrameStyle,
    ornamentStyle: OrnamentStyle,
    isSideBySide: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = min(w, h) * 0.032f

        when (frameStyle) {
            FrameStyle.DOUBLE_GOLD -> {
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 2.2f)
                )
                val inner = pad * 1.55f
                drawRect(
                    color = accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    style = Stroke(width = 1.1f)
                )
            }
            FrameStyle.STEPPED_BOTANICAL -> {
                val step = min(w, h) * 0.065f
                val notch = step * 0.38f
                drawSteppedRectFrame(
                    left = pad,
                    top = pad,
                    right = w - pad,
                    bottom = h - pad,
                    step = step,
                    notch = notch,
                    color = accentColor.copy(alpha = 0.85f),
                    strokeWidth = 1.8f
                )
                val inner = pad * 1.6f
                drawSteppedRectFrame(
                    left = inner,
                    top = inner,
                    right = w - inner,
                    bottom = h - inner,
                    step = step * 0.72f,
                    notch = notch * 0.7f,
                    color = secondaryColor.copy(alpha = 0.65f),
                    strokeWidth = 1.1f
                )
            }
            FrameStyle.DIAMOND_LATTICE -> {
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 2.0f)
                )
                val inner = pad * 1.6f
                drawRect(
                    color = secondaryColor.copy(alpha = 0.55f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    style = Stroke(width = 1.1f)
                )
                val step = min(w, h) * 0.06f
                var dx = inner + step * 0.7f
                while (dx < w - inner - step * 0.5f) {
                    drawDiamondMarker(Offset(dx, (pad + inner) * 0.5f), pad * 0.25f, secondaryColor.copy(alpha = 0.42f))
                    drawDiamondMarker(Offset(dx, h - (pad + inner) * 0.5f), pad * 0.25f, secondaryColor.copy(alpha = 0.42f))
                    dx += step
                }
            }
            FrameStyle.ARCH_MIHRAB -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = Stroke(width = 2.2f)
                )
            }
            FrameStyle.CORNER_FILIGREE -> {
                drawRect(
                    color = accentColor.copy(alpha = 0.75f),
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 1.8f)
                )
                val cSize = min(w, h) * 0.08f
                val corners = listOf(
                    Offset(pad, pad) to Pair(1f, 1f),
                    Offset(w - pad, pad) to Pair(-1f, 1f),
                    Offset(pad, h - pad) to Pair(1f, -1f),
                    Offset(w - pad, h - pad) to Pair(-1f, -1f)
                )
                corners.forEach { (pt, dir) ->
                    drawLine(accentColor, pt, Offset(pt.x + dir.first * cSize, pt.y), strokeWidth = 3f)
                    drawLine(accentColor, pt, Offset(pt.x, pt.y + dir.second * cSize), strokeWidth = 3f)
                    drawCircle(accentColor, radius = 3.5f, center = Offset(pt.x + dir.first * cSize * 0.45f, pt.y + dir.second * cSize * 0.45f))
                }
            }
            FrameStyle.MODERN_HAIRLINE -> {
                drawRect(
                    color = accentColor.copy(alpha = 0.45f),
                    topLeft = Offset(pad * 1.2f, pad * 1.2f),
                    size = Size(w - pad * 2.4f, h - pad * 2.4f),
                    style = Stroke(width = 1.2f)
                )
            }
            FrameStyle.BATIK_BORDER -> {
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 2.4f)
                )
                val step = min(w, h) * 0.055f
                var x = pad + step
                while (x < w - pad - step * 0.5f) {
                    drawCircle(accentColor.copy(alpha = 0.28f), radius = step * 0.25f, center = Offset(x, pad * 1.45f), style = Stroke(1f))
                    drawCircle(accentColor.copy(alpha = 0.28f), radius = step * 0.25f, center = Offset(x, h - pad * 1.45f), style = Stroke(1f))
                    x += step
                }
            }
            FrameStyle.MASJID_LANTERN -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                    style = Stroke(width = 2.4f)
                )
                val inner = pad * 1.6f
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.5f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = Stroke(width = 1.2f)
                )
            }
            FrameStyle.DESA_OFFICIAL -> {
                drawRect(
                    color = accentColor,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2, h - pad * 2),
                    style = Stroke(width = 3.2f)
                )
                val inner = pad * 1.65f
                drawRect(
                    color = accentColor.copy(alpha = 0.65f),
                    topLeft = Offset(inner, inner),
                    size = Size(w - inner * 2, h - inner * 2),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        if (!isSideBySide) {
            drawCornerOrnaments(ornamentStyle, accentColor, secondaryColor, w, h, pad)
        }
    }
}

private fun DrawScope.drawSteppedRectFrame(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    step: Float,
    notch: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        // Start near top-left after corner step
        moveTo(left + step, top)
        lineTo(right - step, top)
        // Top-right stepped corner
        lineTo(right - step, top + notch)
        lineTo(right - notch, top + notch)
        lineTo(right - notch, top + step)
        lineTo(right, top + step)
        lineTo(right, bottom - step)
        // Bottom-right stepped corner
        lineTo(right - notch, bottom - step)
        lineTo(right - notch, bottom - notch)
        lineTo(right - step, bottom - notch)
        lineTo(right - step, bottom)
        lineTo(left + step, bottom)
        // Bottom-left stepped corner
        lineTo(left + step, bottom - notch)
        lineTo(left + notch, bottom - notch)
        lineTo(left + notch, bottom - step)
        lineTo(left, bottom - step)
        lineTo(left, top + step)
        // Top-left stepped corner
        lineTo(left + notch, top + step)
        lineTo(left + notch, top + notch)
        lineTo(left + step, top + notch)
        close()
    }
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawDiamondMarker(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(p, color = color, style = Stroke(width = 1f))
}

private fun DrawScope.drawCornerOrnaments(
    style: OrnamentStyle,
    color: Color,
    secondaryColor: Color,
    w: Float,
    h: Float,
    pad: Float
) {
    val r = min(w, h) * 0.045f
    when (style) {
        OrnamentStyle.GEOMETRIC_STAR -> {
            drawIslamicStar(Offset(w * 0.5f, pad * 1.55f), r * 0.55f, color.copy(alpha = 0.55f))
            drawIslamicStar(Offset(w * 0.5f, h - pad * 1.55f), r * 0.55f, secondaryColor.copy(alpha = 0.55f))
        }
        OrnamentStyle.ROYAL_CREST -> {
            drawCircle(color.copy(alpha = 0.35f), r * 0.65f, Offset(w * 0.5f, pad * 1.55f), style = Stroke(1.3f))
            drawCircle(secondaryColor.copy(alpha = 0.65f), r * 0.25f, Offset(w * 0.5f, pad * 1.55f))
        }
        OrnamentStyle.FLORAL_WATERCOLOR -> {
            val branchSpan = min(w, h) * 0.24f
            // Diagonal botanical clusters (Top-Left and Bottom-Right) like classic wedding invitations
            drawWatercolorFloralCorner(
                origin = Offset(pad * 1.4f, pad * 1.4f),
                dirX = 1f,
                dirY = 1f,
                span = branchSpan,
                flowerColor = color,
                leafColor = secondaryColor
            )
            drawWatercolorFloralCorner(
                origin = Offset(w - pad * 1.4f, h - pad * 1.4f),
                dirX = -1f,
                dirY = -1f,
                span = branchSpan,
                flowerColor = color,
                leafColor = secondaryColor
            )
        }
        OrnamentStyle.LEAF_WREATH -> {
            val span = min(w, h) * 0.16f
            listOf(
                Triple(Offset(pad * 1.45f, pad * 1.45f), 1f, 1f),
                Triple(Offset(w - pad * 1.45f, pad * 1.45f), -1f, 1f),
                Triple(Offset(pad * 1.45f, h - pad * 1.45f), 1f, -1f),
                Triple(Offset(w - pad * 1.45f, h - pad * 1.45f), -1f, -1f)
            ).forEach { (pt, dx, dy) ->
                drawBotanicalSprig(pt, dx, dy, span, color, secondaryColor)
            }
        }
        OrnamentStyle.ARABESQUE_CORNER -> {
            val span = min(w, h) * 0.12f
            listOf(
                Triple(Offset(pad * 1.3f, pad * 1.3f), 1f, 1f),
                Triple(Offset(w - pad * 1.3f, pad * 1.3f), -1f, 1f),
                Triple(Offset(pad * 1.3f, h - pad * 1.3f), 1f, -1f),
                Triple(Offset(w - pad * 1.3f, h - pad * 1.3f), -1f, -1f)
            ).forEach { (pt, dx, dy) ->
                drawCircle(color.copy(alpha = 0.22f), radius = span * 0.46f, center = Offset(pt.x + dx * span * 0.25f, pt.y + dy * span * 0.25f), style = Stroke(1.3f))
                drawCircle(secondaryColor.copy(alpha = 0.35f), radius = span * 0.26f, center = Offset(pt.x + dx * span * 0.2f, pt.y + dy * span * 0.2f), style = Stroke(1.1f))
                drawCircle(color.copy(alpha = 0.6f), radius = span * 0.11f, center = Offset(pt.x + dx * span * 0.18f, pt.y + dy * span * 0.18f))
                drawLine(secondaryColor.copy(alpha = 0.45f), pt, Offset(pt.x + dx * span * 0.85f, pt.y + dy * span * 0.18f), strokeWidth = 1.2f)
                drawLine(secondaryColor.copy(alpha = 0.45f), pt, Offset(pt.x + dx * span * 0.18f, pt.y + dy * span * 0.85f), strokeWidth = 1.2f)
            }
        }
        OrnamentStyle.FLORAL_CORNER -> {
            val pts = listOf(
                Offset(pad * 1.7f, pad * 1.7f),
                Offset(w - pad * 1.7f, pad * 1.7f),
                Offset(pad * 1.7f, h - pad * 1.7f),
                Offset(w - pad * 1.7f, h - pad * 1.7f)
            )
            pts.forEach { c ->
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * Math.PI / 180.0
                    val px = c.x + (r * 0.45f * cos(angle)).toFloat()
                    val py = c.y + (r * 0.45f * sin(angle)).toFloat()
                    drawCircle(color.copy(alpha = 0.32f), radius = r * 0.22f, center = Offset(px, py))
                }
                drawCircle(secondaryColor.copy(alpha = 0.55f), radius = r * 0.14f, center = c)
            }
        }
        OrnamentStyle.BATIK_KAWUNG -> {
            val pts = listOf(
                Offset(pad * 1.8f, pad * 1.8f),
                Offset(w - pad * 1.8f, pad * 1.8f),
                Offset(pad * 1.8f, h - pad * 1.8f),
                Offset(w - pad * 1.8f, h - pad * 1.8f)
            )
            pts.forEach { c ->
                drawCircle(color.copy(alpha = 0.38f), radius = r * 0.42f, center = c, style = Stroke(1.2f))
                drawCircle(secondaryColor.copy(alpha = 0.52f), radius = r * 0.16f, center = c)
            }
        }
        OrnamentStyle.ISLAMIC_ARCH -> {
            drawLine(
                color = color.copy(alpha = 0.45f),
                start = Offset(w * 0.38f, pad * 1.55f),
                end = Offset(w * 0.62f, pad * 1.55f),
                strokeWidth = 1.5f,
                cap = StrokeCap.Round
            )
        }
        OrnamentStyle.KUBAH_MASJID -> {
            val cx = w * 0.5f
            val cy = pad * 1.5f
            drawArc(
                color = color.copy(alpha = 0.85f),
                startAngle = 35f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f),
                size = Size(r * 0.9f, r * 0.9f),
                style = Stroke(1.8f, cap = StrokeCap.Round)
            )
            drawCircle(color.copy(alpha = 0.7f), radius = r * 0.14f, center = Offset(cx + r * 0.18f, cy))
        }
        OrnamentStyle.EMBLEM_DESA -> {
            val cx = w * 0.5f
            val cy = pad * 1.5f
            val d = r * 0.5f
            val diamond = Path().apply {
                moveTo(cx, cy - d)
                lineTo(cx + d, cy)
                lineTo(cx, cy + d)
                lineTo(cx - d, cy)
                close()
            }
            drawPath(diamond, color = color.copy(alpha = 0.7f), style = Stroke(1.4f))
            drawLine(
                color = color.copy(alpha = 0.45f),
                start = Offset(w * 0.25f, cy),
                end = Offset(cx - d * 1.6f, cy),
                strokeWidth = 1.3f
            )
            drawLine(
                color = color.copy(alpha = 0.45f),
                start = Offset(cx + d * 1.6f, cy),
                end = Offset(w * 0.75f, cy),
                strokeWidth = 1.3f
            )
        }
        OrnamentStyle.MINIMAL_LINE -> Unit
    }
}

private fun DrawScope.drawWatercolorFloralCorner(
    origin: Offset,
    dirX: Float,
    dirY: Float,
    span: Float,
    flowerColor: Color,
    leafColor: Color
) {
    // 1. Curved botanical stems extending along horizontal & vertical margins
    val hEnd = Offset(origin.x + dirX * span * 1.15f, origin.y + dirY * span * 0.16f)
    val vEnd = Offset(origin.x + dirX * span * 0.14f, origin.y + dirY * span * 1.25f)
    val stemH = Path().apply {
        moveTo(origin.x, origin.y)
        quadraticTo(
            origin.x + dirX * span * 0.55f,
            origin.y + dirY * span * 0.04f,
            hEnd.x,
            hEnd.y
        )
    }
    val stemV = Path().apply {
        moveTo(origin.x, origin.y)
        quadraticTo(
            origin.x + dirX * span * 0.05f,
            origin.y + dirY * span * 0.62f,
            vEnd.x,
            vEnd.y
        )
    }
    drawPath(stemH, color = leafColor.copy(alpha = 0.65f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
    drawPath(stemV, color = leafColor.copy(alpha = 0.65f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))

    // 2. Foliage leaves along both stems
    val leafCenters = listOf(
        Offset(origin.x + dirX * span * 0.45f, origin.y + dirY * span * 0.08f) to (span * 0.11f),
        Offset(origin.x + dirX * span * 0.74f, origin.y + dirY * span * 0.11f) to (span * 0.10f),
        Offset(origin.x + dirX * span * 0.98f, origin.y + dirY * span * 0.16f) to (span * 0.08f),
        Offset(origin.x + dirX * span * 0.08f, origin.y + dirY * span * 0.48f) to (span * 0.11f),
        Offset(origin.x + dirX * span * 0.12f, origin.y + dirY * span * 0.80f) to (span * 0.10f),
        Offset(origin.x + dirX * span * 0.16f, origin.y + dirY * span * 1.08f) to (span * 0.08f),
        Offset(origin.x + dirX * span * 0.34f, origin.y + dirY * span * 0.34f) to (span * 0.12f)
    )
    leafCenters.forEach { (pt, leafR) ->
        drawOval(
            color = leafColor.copy(alpha = 0.36f),
            topLeft = Offset(pt.x - leafR, pt.y - leafR * 0.58f),
            size = Size(leafR * 2f, leafR * 1.16f)
        )
        drawOval(
            color = leafColor.copy(alpha = 0.55f),
            topLeft = Offset(pt.x - leafR * 0.65f, pt.y - leafR * 0.35f),
            size = Size(leafR * 1.3f, leafR * 0.7f)
        )
    }

    // 3. Layered watercolor floral blooms in the corner
    val blooms = listOf(
        Offset(origin.x + dirX * span * 0.18f, origin.y + dirY * span * 0.22f) to (span * 0.19f),
        Offset(origin.x + dirX * span * 0.36f, origin.y + dirY * span * 0.12f) to (span * 0.12f),
        Offset(origin.x + dirX * span * 0.11f, origin.y + dirY * span * 0.42f) to (span * 0.11f)
    )
    blooms.forEach { (center, bloomR) ->
        for (i in 0 until 5) {
            val angle = (i * 72.0 + 18.0) * Math.PI / 180.0
            val px = center.x + (bloomR * 0.55f * cos(angle)).toFloat()
            val py = center.y + (bloomR * 0.55f * sin(angle)).toFloat()
            drawCircle(
                color = flowerColor.copy(alpha = 0.32f),
                radius = bloomR * 0.48f,
                center = Offset(px, py)
            )
            drawCircle(
                color = flowerColor.copy(alpha = 0.22f),
                radius = bloomR * 0.30f,
                center = Offset(px, py)
            )
        }
        drawCircle(color = flowerColor.copy(alpha = 0.65f), radius = bloomR * 0.22f, center = center)
    }
}

private fun DrawScope.drawBotanicalSprig(
    origin: Offset,
    dirX: Float,
    dirY: Float,
    span: Float,
    accentColor: Color,
    leafColor: Color
) {
    val tipX = origin.x + dirX * span * 0.9f
    val tipY = origin.y + dirY * span * 0.15f
    drawLine(
        color = leafColor.copy(alpha = 0.6f),
        start = origin,
        end = Offset(tipX, tipY),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = leafColor.copy(alpha = 0.6f),
        start = origin,
        end = Offset(origin.x + dirX * span * 0.15f, origin.y + dirY * span * 0.9f),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
    listOf(0.32f, 0.58f, 0.82f).forEach { t ->
        drawCircle(
            color = leafColor.copy(alpha = 0.38f),
            radius = span * 0.11f,
            center = Offset(origin.x + dirX * span * t, origin.y + dirY * span * 0.14f)
        )
        drawCircle(
            color = leafColor.copy(alpha = 0.38f),
            radius = span * 0.11f,
            center = Offset(origin.x + dirX * span * 0.14f, origin.y + dirY * span * t)
        )
    }
    drawCircle(
        color = accentColor.copy(alpha = 0.52f),
        radius = span * 0.14f,
        center = Offset(origin.x + dirX * span * 0.16f, origin.y + dirY * span * 0.16f)
    )
}

private fun DrawScope.drawIslamicStar(center: Offset, radius: Float, color: Color) {
    val half = radius * 0.72f
    drawRect(
        color = color,
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(half * 2, half * 2),
        style = Stroke(1.2f)
    )
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color = color, style = Stroke(1.2f))
}

private fun splitDayAndDate(dateText: String): Pair<String, String> {
    val idx = dateText.indexOf(',')
    return if (idx in 1 until dateText.length - 1) {
        dateText.substring(0, idx).trim() to dateText.substring(idx + 1).trim()
    } else {
        "" to dateText.trim()
    }
}

@Composable
private fun DesaOfficialLetterPreview(
    project: InvitationProject,
    effectiveRecipient: String,
    isBlankRecipient: Boolean
) {
    val (kop1, kop2, kop3) = project.desaKopLines()
    val letterNumber = project.desaLetterNumber()
    val attachment = project.desaAttachment()
    val cityDate = project.desaCityDate()
    val signerTitle = project.desaSignerTitle()
    val signerName = project.desaSignerName()
    val (dayName, dateOnly) = splitDayAndDate(project.eventDateText)
    val ink = Color(0xFF111111)
    val serifFont = FontFamily.Serif

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        val base = (maxWidth.value / 330f).coerceIn(0.62f, 1.35f) *
            project.fontScale.toFloat().coerceIn(0.8f, 1.15f)
        val densityFit = if ((project.cleanBodyText().length + project.prayerText.length + project.closingText.length) > 480) 0.88f else 1.0f
        val s = base * densityFit

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. KOP SURAT + Double Rule
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (project.desaShowsKopLogo()) {
                        val logoSize = (42f * s).dp
                        if (project.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(project.photoUri),
                                contentDescription = "Logo Pemerintah Desa",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(logoSize)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_desa_tenggong),
                                contentDescription = "Logo Desa Tenggong",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(logoSize)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = kop1.uppercase(),
                            fontFamily = serifFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (9.0f * s).sp,
                            lineHeight = (10.5f * s).sp,
                            color = ink,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = kop2.uppercase(),
                            fontFamily = serifFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (8.8f * s).sp,
                            lineHeight = (10.3f * s).sp,
                            color = ink,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = kop3.uppercase(),
                            fontFamily = serifFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (9.6f * s).sp,
                            lineHeight = (11.2f * s).sp,
                            color = ink,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (project.venueAddress.isNotBlank()) {
                            Text(
                                text = project.venueAddress,
                                fontFamily = serifFont,
                                fontSize = (6.6f * s).sp,
                                lineHeight = (8.2f * s).sp,
                                color = ink,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(ink))
                Spacer(Modifier.height(1.2.dp))
                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ink))
            }

            // 2. Nomor / Lampiran / Perihal + CityDate on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.35f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    DesaColonRow("Nomor", letterNumber, ink, serifFont, s)
                    DesaColonRow("Lampiran", attachment, ink, serifFont, s)
                    DesaColonRow("Perihal", project.subCategory.ifBlank { "Undangan Rapat Koordinasi" }, ink, serifFont, s, boldValue = false)
                }
                Text(
                    text = cityDate,
                    fontFamily = serifFont,
                    fontSize = (7.2f * s).sp,
                    color = ink,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3. Recipient Block (Left aligned, clean official letter style)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = project.recipientPrefix.ifBlank { "Kepada Yth." },
                    fontFamily = serifFont,
                    fontSize = (7.2f * s).sp,
                    lineHeight = (9.2f * s).sp,
                    color = ink
                )
                if (isBlankRecipient) {
                    Spacer(Modifier.height((10f * s).dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.48f)
                            .height(0.8.dp)
                            .background(ink.copy(alpha = 0.7f))
                    )
                    Spacer(Modifier.height(2.dp))
                } else {
                    Text(
                        text = effectiveRecipient,
                        fontFamily = serifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (7.4f * s).sp,
                        lineHeight = (9.4f * s).sp,
                        color = ink
                    )
                }
                Text(
                    text = project.recipientSuffix.ifBlank { "Di Tempat" },
                    fontFamily = serifFont,
                    fontSize = (7.2f * s).sp,
                    color = ink
                )
            }

            // 4. Salutation + Body
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (project.openingGreeting.isNotBlank()) {
                    Text(
                        text = "      ${project.openingGreeting}",
                        fontFamily = serifFont,
                        fontSize = (7.2f * s).sp,
                        lineHeight = (9.5f * s).sp,
                        color = ink
                    )
                }
                val cleanBody = project.cleanBodyText()
                if (cleanBody.isNotBlank()) {
                    Text(
                        text = "      $cleanBody",
                        fontFamily = serifFont,
                        fontSize = (7.1f * s).sp,
                        lineHeight = (9.6f * s).sp,
                        color = ink
                    )
                }
            }

            // 5. Aligned Schedule Table
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (14f * s).dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (dayName.isNotEmpty()) {
                    DesaColonRow("Hari", dayName, ink, serifFont, s)
                    DesaColonRow("Tanggal", dateOnly, ink, serifFont, s)
                } else {
                    DesaColonRow("Hari / Tanggal", project.eventDateText, ink, serifFont, s)
                }
                DesaColonRow("Waktu", project.eventTimeText, ink, serifFont, s)
                DesaColonRow("Tempat", project.venueName, ink, serifFont, s)
                if (project.normalizedEventAgenda().isNotBlank()) {
                    DesaColonRow("Acara", project.normalizedEventAgenda(), ink, serifFont, s)
                }
            }

            // 6. Coordination note + Closing
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (project.prayerText.isNotBlank()) {
                    Text(
                        text = "      ${project.prayerText}",
                        fontFamily = serifFont,
                        fontSize = (7.0f * s).sp,
                        lineHeight = (9.3f * s).sp,
                        color = ink
                    )
                }
                if (project.closingText.isNotBlank()) {
                    Text(
                        text = "      ${project.closingText}",
                        fontFamily = serifFont,
                        fontSize = (7.0f * s).sp,
                        lineHeight = (9.3f * s).sp,
                        color = ink
                    )
                }
            }

            // 7. Bottom-Right Signature
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.46f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = cityDate,
                        fontFamily = serifFont,
                        fontSize = (7.1f * s).sp,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = signerTitle,
                        fontFamily = serifFont,
                        fontSize = (7.1f * s).sp,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(Modifier.height((22f * s).dp))
                    Text(
                        text = signerName,
                        fontFamily = serifFont,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        fontSize = (7.4f * s).sp,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DesaColonRow(
    label: String,
    value: String,
    ink: Color,
    font: FontFamily,
    s: Float,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontFamily = font,
            fontSize = (7.1f * s).sp,
            lineHeight = (9.2f * s).sp,
            color = ink,
            modifier = Modifier.width((46f * s).dp)
        )
        Text(
            text = ": ",
            fontFamily = font,
            fontSize = (7.1f * s).sp,
            lineHeight = (9.2f * s).sp,
            color = ink
        )
        Text(
            text = value,
            fontFamily = font,
            fontWeight = if (boldValue) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = (7.1f * s).sp,
            lineHeight = (9.2f * s).sp,
            color = ink,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun resolveComposeAlign(textAlign: String): TextAlign = TextAlign.Center

private fun resolveColumnAlign(textAlign: String): Alignment.Horizontal = Alignment.CenterHorizontally
