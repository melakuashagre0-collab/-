package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.AnnouncementEntity
import com.example.ui.AnnouncementMediaDownloadState
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.util.VoiceHelper
import com.example.util.WordDocHelper
import com.example.util.rememberFileExists
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AnnouncementPhotoAttachment(
    announcement: AnnouncementEntity,
    downloadState: AnnouncementMediaDownloadState?,
    thumbnailHeightDp: Int = 200,
    onDownloadPhoto: () -> Unit,
    onOpenLocalPhoto: (String) -> Unit
) {
    val hasPhoto = !announcement.imageUrl.isNullOrBlank() || !announcement.localImagePath.isNullOrBlank()
    if (!hasPhoto) return
    val lang = LocalAppLanguage.current

    val localImagePath = announcement.localImagePath
    val localFileExists = rememberFileExists(localImagePath, minBytes = 50L)
    val isDownloading = downloadState?.isDownloading == true
    val progress = downloadState?.progressPercent ?: 0

    if (localFileExists && !localImagePath.isNullOrBlank()) {
        val context = LocalContext.current
        val imageRequest = remember(localImagePath) {
            ImageRequest.Builder(context)
                .data(File(localImagePath))
                .crossfade(false)
                .build()
        }
        // Downloaded & ready offline: render reliably from local java.io.File
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF1F5F9),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenLocalPhoto(localImagePath) }
                .testTag("announcement_photo_ready_${announcement.id}")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "ማስታወቂያ ፎቶ",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbnailHeightDp.dp)
                )

                Surface(
                    shape = RoundedCornerShape(topStart = 8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lang.pick("ለማጉላት ይንኩ (ክፈት)", "Tap to zoom (Open)"),
                            color = Color.White,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    } else {
        // Not downloaded yet: show photo attachment box + Download button on the side (1%-100%)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("announcement_photo_download_card_${announcement.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF3C7),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "ፎቶ",
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = lang.pick("🖼️ የማስታወቂያ ፎቶ ተያይዟል", "🖼️ Announcement Photo Attached"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isDownloading) {
                                    lang.pick("በማውረድ ላይ... $progress%", "Downloading... $progress%")
                                } else {
                                    lang.pick("ፎቶውን ለማየት Download ይንኩ", "Tap Download to view photo")
                                },
                                fontSize = 11.sp,
                                color = if (isDownloading) Color(0xFFD97706) else SchoolMuted,
                                fontWeight = if (isDownloading) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (isDownloading) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { (progress.coerceIn(1, 100)) / 100f },
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color(0xFFD97706)
                                )
                                Text(
                                    text = "$progress%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onDownloadPhoto,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("download_photo_btn_${announcement.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "ፎቶ አውርድ",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Download",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { (progress.coerceIn(1, 100)) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFD97706),
                        trackColor = Color(0xFFFDE68A)
                    )
                }
            }
        }
    }
}

@Composable
fun AnnouncementWordDocAttachment(
    announcement: AnnouncementEntity,
    downloadState: AnnouncementMediaDownloadState?,
    onDownloadWord: () -> Unit,
    onOpenWith: (filePath: String, displayFileName: String) -> Unit
) {
    val hasWord = !announcement.wordDocUrl.isNullOrBlank() ||
        !announcement.localWordPath.isNullOrBlank() ||
        !announcement.wordFileName.isNullOrBlank()
    if (!hasWord) return

    val lang = LocalAppLanguage.current
    val displayName = announcement.wordFileName?.takeIf { it.isNotBlank() } ?: "document.docx"
    val extBadge = remember(displayName) { WordDocHelper.getExtensionLabel(displayName) }
    val localWordPath = announcement.localWordPath
    val localFileExists = rememberFileExists(localWordPath, minBytes = 1L)
    val isDownloading = downloadState?.isDownloading == true
    val progress = downloadState?.progressPercent ?: 0

    val wordBlue = Color(0xFF1D4ED8)
    val wordBlueDark = Color(0xFF1E3A8A)
    val cardBg = if (localFileExists) Color(0xFFF0FDF4) else Color(0xFFEFF6FF)
    val cardBorder = if (localFileExists) Color(0xFF16A34A).copy(alpha = 0.5f) else wordBlue.copy(alpha = 0.35f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("announcement_word_card_${announcement.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (localFileExists) Color(0xFFDCFCE7) else Color(0xFFDBEAFE),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Word ፋይል",
                            tint = if (localFileExists) Color(0xFF15803D) else wordBlue,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = wordBlue
                        ) {
                            Text(
                                text = extBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (!announcement.wordFileSize.isNullOrBlank()) {
                            Text(
                                text = announcement.wordFileSize,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = wordBlueDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("announcement_word_filename_${announcement.id}")
                    )

                    Text(
                        text = when {
                            isDownloading -> lang.pick("በማውረድ ላይ... $progress%", "Downloading... $progress%")
                            localFileExists -> lang.pick("✅ ወርዷል — በፈለጉት መተግበሪያ ይክፈቱ", "✅ Downloaded — Open with any app")
                            else -> lang.pick("ፋይሉን ለመክፈት መጀመሪያ Download ይንኩ", "Tap Download to save file")
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isDownloading || localFileExists) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isDownloading -> wordBlue
                            localFileExists -> Color(0xFF15803D)
                            else -> SchoolMuted
                        }
                    )
                }
            }

            if (isDownloading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (progress.coerceIn(1, 100)) / 100f },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = wordBlue,
                        trackColor = Color(0xFFDBEAFE)
                    )
                    Text(
                        text = "$progress%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = wordBlueDark
                    )
                }
            } else if (localFileExists && !localWordPath.isNullOrBlank()) {
                Button(
                    onClick = { onOpenWith(localWordPath, displayName) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_with_word_btn_${announcement.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open with",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open with",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Button(
                    onClick = onDownloadWord,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = wordBlue),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("download_word_btn_${announcement.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Word ፋይል አውርድ",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lang.pick("Download ($displayName)", "Download"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Interactive Audio Waveform SeekBar (የድምፅ Wave) supporting both tap and drag
 * so listeners can jump directly to any second in the voice message.
 */
@Composable
fun VoiceWaveformSeekBar(
    bars: List<Float>,
    progressFraction: Float,
    currentSeconds: Int,
    totalSeconds: Int,
    enabled: Boolean = true,
    activeColor: Color = SchoolPrimary,
    inactiveColor: Color = Color(0xFF94A3B8).copy(alpha = 0.45f),
    modifier: Modifier = Modifier,
    onSeekFraction: (Float) -> Unit
) {
    val safeBars = if (bars.isEmpty()) VoiceHelper.defaultPlaceholderWave(42) else bars
    val clampedProgress = progressFraction.coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(enabled, safeBars.size) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 0.99f)
                            onSeekFraction(frac)
                        }
                    }
                }
                .pointerInput(enabled, safeBars.size) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 0.99f)
                            onSeekFraction(frac)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = safeBars.size
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.58f).coerceIn(3f, 9f)
                val centerY = size.height / 2f
                val maxBarHeight = size.height * 0.86f
                val activeCutoffX = clampedProgress * size.width

                for (i in 0 until count) {
                    val amp = safeBars[i].coerceIn(0.16f, 1.0f)
                    val barH = (maxBarHeight * amp).coerceAtLeast(6f)
                    val left = i * slotWidth + (slotWidth - barWidth) / 2f
                    val top = centerY - barH / 2f
                    val barCenterX = left + barWidth / 2f
                    val barColor = if (barCenterX <= activeCutoffX) activeColor else inactiveColor

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                // Playhead handle dot when active/seeking
                if (clampedProgress > 0f) {
                    val headX = activeCutoffX.coerceIn(6f, size.width - 6f)
                    drawCircle(
                        color = activeColor,
                        radius = 6.dp.toPx(),
                        center = Offset(headX, centerY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5.dp.toPx(),
                        center = Offset(headX, centerY)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = VoiceHelper.formatDuration(currentSeconds),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (currentSeconds > 0) activeColor else SchoolMuted
            )
            val lang = LocalAppLanguage.current
            Text(
                text = lang.pick("ከፈለጉት ሰከንድ ላይ ጠቅ ያድርጉ", "Tap anywhere on wave to seek"),
                fontSize = 9.sp,
                color = SchoolMuted
            )
            Text(
                text = VoiceHelper.formatDuration(totalSeconds),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolMuted
            )
        }
    }
}

@Composable
fun AnnouncementVoicePlayerBar(
    announcement: AnnouncementEntity,
    downloadState: AnnouncementMediaDownloadState?,
    isPlaying: Boolean,
    isActivePlayer: Boolean = false,
    currentPositionMs: Int = 0,
    totalDurationMs: Int = 0,
    currentPositionMsProvider: (() -> Int)? = null,
    totalDurationMsProvider: (() -> Int)? = null,
    onPlayOrDownloadClick: () -> Unit,
    onSeekFraction: (Float) -> Unit = {}
) {
    val hasVoice = !announcement.voiceUrl.isNullOrBlank() || !announcement.localVoicePath.isNullOrBlank()
    if (!hasVoice) return
    val lang = LocalAppLanguage.current

    val rawVoicePath = announcement.localVoicePath
    val localVoiceExists = rememberFileExists(rawVoicePath, minBytes = 50L)
    val localVoicePath = if (localVoiceExists) rawVoicePath else null
    val isDownloading = downloadState?.isDownloading == true
    val progress = downloadState?.progressPercent ?: 0
    val durationText = remember(announcement.voiceDurationSec, lang) {
        if (announcement.voiceDurationSec > 0) {
            VoiceHelper.formatDuration(announcement.voiceDurationSec)
        } else {
            lang.pick("ድምፅ", "Voice")
        }
    }

    val cachedBars = com.example.util.UiPerformanceUtils.getCachedWaveform(localVoicePath)
    val waveformBars by produceState(
        initialValue = cachedBars ?: VoiceHelper.defaultPlaceholderWave(42),
        key1 = localVoicePath,
        key2 = cachedBars
    ) {
        if (cachedBars != null) {
            value = cachedBars
            return@produceState
        }
        val extracted = withContext(Dispatchers.IO) {
            VoiceHelper.extractWaveformBars(localVoicePath, 42)
        }
        if (localVoicePath != null) {
            com.example.util.UiPerformanceUtils.cacheWaveform(localVoicePath, extracted)
        }
        value = extracted
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isPlaying) Color(0xFFDBEAFE) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (isPlaying) SchoolPrimary else SchoolPrimary.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("announcement_voice_bar_${announcement.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isDownloading) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { (progress.coerceIn(1, 100)) / 100f },
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 3.dp,
                            color = SchoolPrimary,
                            trackColor = Color(0xFFDBEAFE)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onPlayOrDownloadClick,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = SchoolPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(46.dp)
                            .testTag("voice_play_pause_btn_${announcement.id}")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "አቁም (Pause)" else "አጫውት (Play)",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = SchoolPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = lang.pick("🎙️ የድምፅ መልዕክት ($durationText)", "🎙️ Voice Message ($durationText)"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = when {
                            isDownloading -> lang.pick("$progress% · ትንሽ ጠብቁ...", "$progress% · Downloading...")
                            isPlaying -> lang.pick("⏸ በመጫወት ላይ...", "⏸ Playing...")
                            localVoiceExists -> lang.pick("▶ ለማዳመጥ ይንኩ (Wave ላይ መዝለል ይቻላል)", "▶ Tap to play (Seek on wave)")
                            else -> lang.pick("▶ ለማዳመጥ ይንኩ (1%–100% ያውርዱ)", "▶ Tap to download & listen")
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isDownloading || isPlaying) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isDownloading -> Color(0xFFB45309)
                            isPlaying -> SchoolPrimary
                            else -> SchoolMuted
                        }
                    )
                }

                if (isDownloading) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                    ) {
                        Text(
                            text = "$progress%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFB45309),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { (progress.coerceIn(1, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SchoolPrimary,
                    trackColor = Color(0xFFDBEAFE)
                )
            } else {
                // Isolated waveform tick scope: only this section recomposes on playback ticks
                IsolatedVoiceWaveformSection(
                    bars = waveformBars,
                    isActivePlayer = isActivePlayer,
                    fallbackDurationSec = announcement.voiceDurationSec,
                    currentPositionMs = currentPositionMs,
                    totalDurationMs = totalDurationMs,
                    currentPositionMsProvider = currentPositionMsProvider,
                    totalDurationMsProvider = totalDurationMsProvider,
                    localVoiceExists = localVoiceExists,
                    onSeekFraction = onSeekFraction,
                    onDownloadClick = onPlayOrDownloadClick
                )
            }
        }
    }
}

@Composable
private fun IsolatedVoiceWaveformSection(
    bars: List<Float>,
    isActivePlayer: Boolean,
    fallbackDurationSec: Int,
    currentPositionMs: Int,
    totalDurationMs: Int,
    currentPositionMsProvider: (() -> Int)?,
    totalDurationMsProvider: (() -> Int)?,
    localVoiceExists: Boolean,
    onSeekFraction: (Float) -> Unit,
    onDownloadClick: () -> Unit
) {
    val activePosMs = if (isActivePlayer) (currentPositionMsProvider?.invoke() ?: currentPositionMs) else 0
    val activeTotalMs = if (isActivePlayer) (totalDurationMsProvider?.invoke() ?: totalDurationMs) else 0

    val effectiveTotalSec = when {
        isActivePlayer && activeTotalMs > 0 -> ((activeTotalMs + 500) / 1000).coerceAtLeast(1)
        fallbackDurationSec > 0 -> fallbackDurationSec
        else -> 1
    }
    val effectiveCurrentSec = if (isActivePlayer) {
        (activePosMs / 1000).coerceIn(0, effectiveTotalSec)
    } else {
        0
    }
    val progressFraction = if (isActivePlayer && activeTotalMs > 0) {
        (activePosMs.toFloat() / activeTotalMs.toFloat()).coerceIn(0f, 1f)
    } else if (isActivePlayer && effectiveTotalSec > 0) {
        (effectiveCurrentSec.toFloat() / effectiveTotalSec.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    VoiceWaveformSeekBar(
        bars = bars,
        progressFraction = progressFraction,
        currentSeconds = effectiveCurrentSec,
        totalSeconds = effectiveTotalSec,
        enabled = true,
        onSeekFraction = { frac ->
            if (localVoiceExists) {
                onSeekFraction(frac)
            } else {
                onDownloadClick()
            }
        }
    )
}

@Composable
fun AnnouncementFullScreenImageDialog(
    localFilePath: String?,
    onDismiss: () -> Unit
) {
    val fileReady = rememberFileExists(localFilePath, minBytes = 50L)
    if (localFilePath.isNullOrBlank() || !fileReady) return
    val file = remember(localFilePath) { File(localFilePath) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onDismiss() },
            color = Color.Black.copy(alpha = 0.95f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = file,
                    contentDescription = "ሙሉ ፎቶ",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )

                IconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.25f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "ዝጋ",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
