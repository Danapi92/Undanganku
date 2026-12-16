package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.security.DeveloperProfileConfig
import java.io.File
import kotlin.math.sin

private val PinkGradientStart = Color(0xFFFFE6E6)
private val PinkGradientMid = Color(0xFFFFD1DC)
private val PinkGradientEnd = Color(0xFFFFECF8)
private val PinkBorder = Color(0xFFFFB6C1)
private val PlumText = Color(0xFF8B5F7F)
private val PlumMuted = Color(0xFFA87B8F)
private val InstagramBlue = Color(0xFF88C9F8)
private val WaChannelCoral = Color(0xFFFF8A8A)
private val ContactPinkStart = Color(0xFFFF91A4)
private val ContactPinkEnd = Color(0xFFFF6B93)
private val QrisGoldStart = Color(0xFFC89B3C)
private val QrisRoseEnd = Color(0xFFE56B9A)
private val CloseRed = Color(0xFFFF4757)

@Composable
fun DeveloperProfileDialog(
    config: DeveloperProfileConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showQrisView by remember { mutableStateOf(false) }

    val avatarBitmap = remember(config.avatarBytes) {
        BitmapFactory.decodeByteArray(config.avatarBytes, 0, config.avatarBytes.size)
            ?.asImageBitmap()
    }
    val qrisBitmap = remember(config.qrisBytes) {
        BitmapFactory.decodeByteArray(config.qrisBytes, 0, config.qrisBytes.size)
            ?.asImageBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            CherryBlossomOverlay(modifier = Modifier.fillMaxSize())

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clickable(enabled = false) {}
                    .shadow(16.dp, RoundedCornerShape(20.dp))
                    .border(2.dp, PinkBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(PinkGradientStart, PinkGradientMid, PinkGradientEnd)
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    AnimatedContent(
                        targetState = showQrisView,
                        label = "dp_dialog_switch"
                    ) { isQris ->
                        if (!isQris) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(PinkGradientStart, PinkGradientMid)
                                            )
                                        )
                                        .border(2.5.dp, ContactPinkStart, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarBitmap != null) {
                                        Image(
                                            bitmap = avatarBitmap,
                                            contentDescription = "Foto profil ${config.handle}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = config.handle,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlumText,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = config.subtitle,
                                    fontSize = 13.sp,
                                    color = PlumText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    StatItem(value = config.projects, label = "Projects")
                                    StatItem(value = config.likes, label = "Likes")
                                    StatItem(value = config.comments, label = "Comments")
                                }

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { openExternalUrl(context, config.instagramUrl) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dp_instagram_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = InstagramBlue,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "Instagram",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = { openExternalUrl(context, config.waChannelUrl) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dp_wachannel_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WaChannelCoral,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "Saluran WA",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                GradientPillButton(
                                    text = "Contact me",
                                    gradient = Brush.horizontalGradient(
                                        listOf(ContactPinkStart, ContactPinkEnd)
                                    ),
                                    onClick = { openExternalUrl(context, config.contactUrl) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dp_contact_button")
                                )

                                Spacer(Modifier.height(10.dp))

                                GradientPillButton(
                                    text = "${config.donationTitle} • QRIS",
                                    gradient = Brush.horizontalGradient(
                                        listOf(QrisGoldStart, QrisRoseEnd)
                                    ),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCode2,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = { showQrisView = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dp_qris_button")
                                )

                                Spacer(Modifier.height(14.dp))

                                CloseCircleButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("dp_close_button")
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = ContactPinkEnd,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = config.donationTitle,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PlumText
                                    )
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = config.donationSubtitle,
                                    fontSize = 12.sp,
                                    color = PlumMuted,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, PinkBorder),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        if (qrisBitmap != null) {
                                            Image(
                                                bitmap = qrisBitmap,
                                                contentDescription = "QRIS ${config.qrisMerchant}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 210.dp, max = 300.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "${config.qrisMerchant} • NMID: ${config.qrisNmid}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PlumText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { saveQrisImage(context, config.qrisBytes) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dp_save_qris_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ContactPinkEnd,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Simpan QRIS", fontSize = 12.sp, maxLines = 1)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("NMID QRIS", config.qrisNmid))
                                            Toast.makeText(
                                                context,
                                                "NMID ${config.qrisNmid} berhasil disalin",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dp_copy_nmid_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ContactPinkStart),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = PlumText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Salin NMID",
                                            fontSize = 12.sp,
                                            color = PlumText,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { showQrisView = false },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dp_back_profile_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, PlumText.copy(alpha = 0.5f))
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = null,
                                            tint = PlumText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Kembali ke Profil", color = PlumText, fontSize = 13.sp)
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    CloseCircleButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.testTag("dp_qris_close_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = PlumText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = PlumMuted
        )
    }
}

@Composable
private fun GradientPillButton(
    text: String,
    gradient: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingIcon()
                }
            }
        }
    }
}

@Composable
private fun CloseCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(CloseRed)
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Tutup dialog",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun CherryBlossomOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "cherry_blossom")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blossom_progress"
    )
    Canvas(modifier = modifier) {
        val petalCount = 14
        for (i in 0 until petalCount) {
            val seedX = ((i * 73 + 17) % 100) / 100f
            val yOffset = ((progress + i * 0.09f) % 1f) * size.height
            val sway = sin((progress * 6.28f + i).toDouble()).toFloat() * 28f
            val cx = seedX * size.width + sway
            val cy = yOffset
            val petalSize = 10f + (i % 4) * 3f
            rotate(degrees = (progress * 360f + i * 40f), pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color(0xFFFFB6C1).copy(alpha = 0.55f),
                    topLeft = Offset(cx - petalSize, cy - petalSize * 0.55f),
                    size = androidx.compose.ui.geometry.Size(petalSize * 2f, petalSize * 1.1f)
                )
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Tidak dapat membuka tautan", Toast.LENGTH_SHORT).show()
    }
}

private fun saveQrisImage(context: Context, qrisBytes: ByteArray) {
    runCatching {
        val fileName = "QRIS_Danapi_Store_${System.currentTimeMillis()}.jpg"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/UndanganKita")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore URI null")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(qrisBytes)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            Toast.makeText(context, "QRIS tersimpan di Galeri (Pictures/UndanganKita)", Toast.LENGTH_LONG).show()
        } else {
            val exportDir = File(context.cacheDir, "qris_export").apply { mkdirs() }
            val outFile = File(exportDir, fileName)
            outFile.writeBytes(qrisBytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Simpan / Bagikan QRIS"))
        }
    }.onFailure {
        Toast.makeText(context, "Gagal menyimpan QRIS: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
