package com.example.ui.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import java.io.File

private const val TAG = "VoiceNoteHelper"
const val MAX_VOICE_DURATION_SEC = 20
private const val MAX_AUDIO_BASE64_LENGTH = 175_000

data class RecordedVoiceNote(
    val base64: String,
    val durationSec: Int
)

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(): Result<Unit> {
        return try {
            cancel()
            val file = File(context.cacheDir, "odds24_voice_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(MAX_VOICE_DURATION_SEC * 1000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            startedAtMs = System.currentTimeMillis()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            cancel()
            Result.failure(e)
        }
    }

    fun stopAndEncode(): Result<RecordedVoiceNote> {
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L)
            .toInt()
            .coerceIn(1, MAX_VOICE_DURATION_SEC)
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            if (file == null || !file.exists() || file.length() == 0L) {
                return Result.failure(IllegalStateException("Sauti haikurekodiwa."))
            }
            val bytes = file.readBytes()
            file.delete()
            outputFile = null
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > MAX_AUDIO_BASE64_LENGTH) {
                Result.failure(IllegalStateException("Voice note ni kubwa sana. Rekodi fupi zaidi (<= sekunde 20)."))
            } else {
                Result.success(RecordedVoiceNote(base64 = encoded, durationSec = elapsedSec))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop/encode voice recording", e)
            cancel()
            Result.failure(e)
        }
    }

    fun cancel() {
        try {
            recorder?.apply {
                try { stop() } catch (_: Exception) {}
                release()
            }
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
        outputFile?.let { f -> if (f.exists()) f.delete() }
        outputFile = null
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var currentTempFile: File? = null

    fun play(
        audioBase64: String,
        onError: (String) -> Unit,
        onCompletion: () -> Unit
    ) {
        stop()
        try {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val tempFile = File(context.cacheDir, "odds24_play_${System.currentTimeMillis()}.m4a")
            tempFile.writeBytes(bytes)
            currentTempFile = tempFile
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    stop()
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError("Imeshindwa kucheza voice note.")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play voice note", e)
            stop()
            onError(e.localizedMessage ?: "Imeshindwa kucheza voice note.")
        }
    }

    fun stop() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        currentTempFile?.let { f -> if (f.exists()) f.delete() }
        currentTempFile = null
    }
}
