package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import java.io.File
import java.util.UUID
import kotlin.math.abs

object VoiceHelper {

    private const val TAG = "VoiceHelper"
    const val MAX_VOICE_DURATION_SEC = 180 // 3 minutes max

    fun getAnnouncementVoicesDir(context: Context): File {
        val dir = File(context.filesDir, "announcement_voices")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun formatDuration(seconds: Int): String {
        val safeSec = seconds.coerceAtLeast(0)
        val mins = safeSec / 60
        val secs = safeSec % 60
        return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }

    fun encodeAudioFileToBase64DataUri(filePath: String): String? {
        return try {
            val file = File(filePath)
            if (!file.exists() || file.length() == 0L) return null
            val bytes = file.readBytes()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:audio/mp4;base64,$b64"
        } catch (e: Exception) {
            Log.e(TAG, "Error encoding voice file", e)
            null
        }
    }

    fun decodeAudioDataUriToBytes(dataUri: String?): ByteArray? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val cleanBase64 = if (dataUri.contains(",")) {
                dataUri.substringAfter(",")
            } else {
                dataUri
            }
            Base64.decode(cleanBase64, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding voice base64", e)
            null
        }
    }

    fun getAudioDurationSeconds(filePath: String): Int {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            ((durMs + 500L) / 1000L).toInt().coerceIn(1, MAX_VOICE_DURATION_SEC)
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Extracts normalized waveform amplitudes (0.18f..1.0f) across [barCount] buckets
     * using real AAC frame sizes from MediaExtractor when available, with a deterministic
     * file-bytes fallback for environments without media codecs.
     */
    fun extractWaveformBars(filePath: String?, barCount: Int = 42): List<Float> {
        val count = barCount.coerceAtLeast(8)
        if (filePath.isNullOrBlank()) return defaultPlaceholderWave(count)
        val file = File(filePath)
        if (!file.exists() || file.length() < 32L) return defaultPlaceholderWave(count)

        val extractorSamples = mutableListOf<Float>()
        var extractor: MediaExtractor? = null
        try {
            extractor = MediaExtractor()
            extractor.setDataSource(file.absolutePath)
            var audioTrack = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    break
                }
            }
            if (audioTrack >= 0) {
                extractor.selectTrack(audioTrack)
                while (extractorSamples.size < 6000) {
                    val sampleSize = extractor.sampleSize
                    if (sampleSize < 0) break
                    extractorSamples.add(sampleSize.toFloat())
                    if (!extractor.advance()) break
                }
            }
        } catch (_: Exception) {
            // Fall back to byte sampling below
        } finally {
            try {
                extractor?.release()
            } catch (_: Exception) {}
        }

        if (extractorSamples.size >= count) {
            return bucketizeAndNormalize(extractorSamples, count)
        }

        return try {
            val bytes = file.readBytes()
            if (bytes.size < count) return defaultPlaceholderWave(count)
            val step = (bytes.size / count).coerceAtLeast(1)
            val raw = List(count) { idx ->
                val start = idx * step
                val end = minOf(start + step, bytes.size)
                var sum = 0f
                for (p in start until end) {
                    sum += abs(bytes[p].toInt())
                }
                sum / (end - start).coerceAtLeast(1)
            }
            bucketizeAndNormalize(raw, count)
        } catch (_: Exception) {
            defaultPlaceholderWave(count)
        }
    }

    private fun bucketizeAndNormalize(samples: List<Float>, barCount: Int): List<Float> {
        if (samples.isEmpty()) return defaultPlaceholderWave(barCount)
        val buckets = MutableList(barCount) { 0f }
        val chunkSize = samples.size.toFloat() / barCount
        for (i in 0 until barCount) {
            val start = (i * chunkSize).toInt().coerceIn(0, samples.lastIndex)
            val end = (((i + 1) * chunkSize).toInt()).coerceIn(start + 1, samples.size)
            var peak = 0f
            var sum = 0f
            for (j in start until end) {
                val v = samples[j]
                sum += v
                if (v > peak) peak = v
            }
            buckets[i] = ((sum / (end - start)) * 0.6f) + (peak * 0.4f)
        }

        val minVal = buckets.minOrNull() ?: 0f
        val maxVal = buckets.maxOrNull() ?: 1f
        val span = (maxVal - minVal).coerceAtLeast(1e-4f)
        return buckets.map { value ->
            val norm = (value - minVal) / span
            (0.18f + norm * 0.82f).coerceIn(0.18f, 1.0f)
        }
    }

    fun defaultPlaceholderWave(barCount: Int = 42): List<Float> {
        val pattern = listOf(0.32f, 0.55f, 0.78f, 0.45f, 0.90f, 0.64f, 0.38f, 0.82f, 0.50f, 0.70f)
        return List(barCount) { idx -> pattern[idx % pattern.size] }
    }
}

class VoiceRecorderManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(onMaxDurationReached: (() -> Unit)? = null): File? {
        stopAndReleaseInternal(deleteFile = true)
        return try {
            val dir = VoiceHelper.getAnnouncementVoicesDir(context)
            val file = File(dir, "voice_draft_${UUID.randomUUID().toString().take(8)}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(22050)
                setAudioEncodingBitRate(32000)
                setMaxDuration(VoiceHelper.MAX_VOICE_DURATION_SEC * 1000)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        onMaxDurationReached?.invoke()
                    }
                }
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            recorder = mediaRecorder
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            file
        } catch (e: Exception) {
            Log.e("VoiceRecorderManager", "Failed to start recording", e)
            stopAndReleaseInternal(deleteFile = true)
            null
        }
    }

    fun getNormalizedAmplitude(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (0.18f + (amp / 22000f).coerceIn(0f, 0.82f))
        } catch (_: Exception) {
            0.22f
        }
    }

    /**
     * Stops active recording and returns Pair(filePath, durationSeconds) capped at 180s
     */
    fun stopRecording(): Pair<String, Int>? {
        val currentRecorder = recorder ?: return null
        val file = outputFile
        val elapsedSec = (((System.currentTimeMillis() - startTimeMs) + 500L) / 1000L)
            .toInt()
            .coerceIn(1, VoiceHelper.MAX_VOICE_DURATION_SEC)

        return try {
            currentRecorder.stop()
            currentRecorder.release()
            recorder = null
            if (file != null && file.exists() && file.length() > 256L) {
                val measured = VoiceHelper.getAudioDurationSeconds(file.absolutePath)
                val finalDuration = (if (measured > 0) measured else elapsedSec)
                    .coerceIn(1, VoiceHelper.MAX_VOICE_DURATION_SEC)
                Pair(file.absolutePath, finalDuration)
            } else {
                file?.delete()
                null
            }
        } catch (e: Exception) {
            Log.e("VoiceRecorderManager", "Failed to stop recording cleanly", e)
            try {
                currentRecorder.release()
            } catch (_: Exception) {}
            recorder = null
            file?.delete()
            null
        } finally {
            outputFile = null
        }
    }

    fun cancelAndDelete(filePath: String? = null) {
        stopAndReleaseInternal(deleteFile = true)
        if (!filePath.isNullOrBlank()) {
            try {
                File(filePath).delete()
            } catch (_: Exception) {}
        }
    }

    private fun stopAndReleaseInternal(deleteFile: Boolean) {
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try {
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        if (deleteFile) {
            try {
                outputFile?.delete()
            } catch (_: Exception) {}
        }
        outputFile = null
    }
}

class VoicePlayerManager {
    private var mediaPlayer: MediaPlayer? = null
    private var currentPath: String? = null
    var activeId: String? = null
        private set

    fun isPlaying(id: String): Boolean {
        return activeId == id && try {
            mediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }
    }

    fun playOrToggle(
        id: String,
        filePath: String,
        startAtMs: Int? = null,
        onStateChanged: (playingId: String?, isPlaying: Boolean) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            onError("የድምፅ ፋይሉ አልተገኘም")
            return
        }

        // Same item tapped while loaded -> toggle play/pause
        if (activeId == id && mediaPlayer != null) {
            val mp = mediaPlayer!!
            try {
                if (startAtMs != null) {
                    mp.seekTo(startAtMs.coerceIn(0, (mp.duration - 100).coerceAtLeast(0)))
                    if (!mp.isPlaying) {
                        mp.start()
                    }
                    onStateChanged(id, true)
                    return
                }
                if (mp.isPlaying) {
                    mp.pause()
                    onStateChanged(id, false)
                } else {
                    mp.start()
                    onStateChanged(id, true)
                }
                return
            } catch (_: Exception) {
                release()
            }
        }

        // Prepare and play new item
        release()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(filePath)
                setOnCompletionListener {
                    activeId = null
                    currentPath = null
                    release()
                    onStateChanged(null, false)
                }
                setOnErrorListener { _, _, _ ->
                    activeId = null
                    currentPath = null
                    release()
                    onStateChanged(null, false)
                    onError("ድምጹን ማጫወት አልተቻለም")
                    true
                }
                prepare()
                if (startAtMs != null && startAtMs > 0) {
                    seekTo(startAtMs.coerceIn(0, (duration - 100).coerceAtLeast(0)))
                }
                start()
            }
            mediaPlayer = mp
            activeId = id
            currentPath = filePath
            onStateChanged(id, true)
        } catch (e: Exception) {
            Log.e("VoicePlayerManager", "Error playing audio", e)
            release()
            onStateChanged(null, false)
            onError("ድምጹን ማጫወት አልተቻለም")
        }
    }

    fun seekToFraction(
        id: String,
        filePath: String,
        fraction: Float,
        fallbackDurationSec: Int,
        onStateChanged: (playingId: String?, isPlaying: Boolean) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val clamped = fraction.coerceIn(0f, 0.99f)
        if (activeId == id && mediaPlayer != null) {
            try {
                val mp = mediaPlayer!!
                val totalMs = mp.duration.takeIf { it > 0 } ?: (fallbackDurationSec * 1000)
                val targetMs = (totalMs * clamped).toInt().coerceIn(0, (totalMs - 100).coerceAtLeast(0))
                mp.seekTo(targetMs)
                if (!mp.isPlaying) {
                    mp.start()
                    onStateChanged(id, true)
                }
                return
            } catch (_: Exception) {
                release()
            }
        }

        val totalMs = (fallbackDurationSec.coerceAtLeast(1) * 1000)
        val targetMs = (totalMs * clamped).toInt()
        playOrToggle(
            id = id,
            filePath = filePath,
            startAtMs = targetMs,
            onStateChanged = onStateChanged,
            onError = onError
        )
    }

    fun currentPositionMs(): Int {
        return try {
            mediaPlayer?.currentPosition ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun totalDurationMs(): Int {
        return try {
            mediaPlayer?.duration?.takeIf { it > 0 } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun release() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        activeId = null
        currentPath = null
    }
}
