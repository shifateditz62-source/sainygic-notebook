package com.example.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(targetFile: File): Result<Unit> = runCatching {
        stopRecordingInternal()
        outputFile = targetFile
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        rec.setAudioEncodingBitRate(96000)
        rec.setAudioSamplingRate(44100)
        rec.setOutputFile(targetFile.absolutePath)
        rec.prepare()
        rec.start()
        recorder = rec
        startTimeMs = System.currentTimeMillis()
    }

    fun stopRecording(): Pair<File, Long>? {
        val file = outputFile ?: return null
        val duration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)
        stopRecordingInternal()
        outputFile = null
        return if (file.exists() && file.length() > 0L) Pair(file, duration) else null
    }

    fun cancelRecording() {
        val file = outputFile
        stopRecordingInternal()
        outputFile = null
        runCatching { file?.delete() }
    }

    private fun stopRecordingInternal() {
        recorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        recorder = null
    }
}

class AudioPlayerHelper {
    private var player: MediaPlayer? = null
    var currentlyPlayingId: String? = null
        private set

    fun play(
        attachmentId: String,
        filePath: String,
        onCompletion: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    currentlyPlayingId = null
                    onCompletion()
                }
                start()
            }
            player = mp
            currentlyPlayingId = attachmentId
        } catch (e: Exception) {
            currentlyPlayingId = null
            onError(e.message ?: "Unable to play audio")
        }
    }

    fun stop() {
        player?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        player = null
        currentlyPlayingId = null
    }

    fun getCurrentPositionMs(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
    fun getDurationMs(): Int = runCatching { player?.duration ?: 0 }.getOrDefault(0)
}
