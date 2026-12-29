package com.example.pdf

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Offline voice comment recorder & player inspired by PdfCraft for Android.
 * Records AAC/M4A clips strictly inside app-private storage (zero cloud uploads).
 */
class VoiceCommentRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(docId: Long, pageIndex: Int): File? {
        stopRecording()
        return runCatching {
            val dir = File(context.filesDir, "voice_comments").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(dir, "vc_${docId}_p${pageIndex + 1}_$stamp.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(22_050)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = r
            activeFile = outFile
            outFile
        }.getOrNull()
    }

    fun stopRecording(): File? {
        val file = activeFile
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        activeFile = null
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancelRecording() {
        val file = activeFile
        stopRecording()
        runCatching { file?.delete() }
    }
}

/**
 * Simple on-device playback wrapper for voice comments.
 */
class VoiceCommentPlayer {
    private var player: MediaPlayer? = null
    var activePath: String? = null
        private set

    fun play(path: String, onComplete: () -> Unit = {}, onError: () -> Unit = {}): Boolean {
        stop()
        val f = File(path)
        if (!f.exists()) {
            onError()
            return false
        }
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError()
                    true
                }
                prepare()
                start()
            }
            player = mp
            activePath = path
            true
        }.getOrElse {
            onError()
            false
        }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        activePath = null
    }
}
