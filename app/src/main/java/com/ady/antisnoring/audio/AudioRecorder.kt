package com.ady.antisnoring.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class AudioRecorder {
    companion object {
        const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        .coerceAtLeast(4096)

    private var audioRecord: AudioRecord? = null
    private var wavWriter: WavWriter? = null
    private var recordingThread: Thread? = null

    private val isRecording = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val startTimeMs = AtomicLong(0)
    private val accumulatedMs = AtomicLong(0)
    private val pauseStartMs = AtomicLong(0)

    val durationMs: Long
        get() {
            return if (isRecording.get()) {
                if (isPaused.get()) {
                    accumulatedMs.get()
                } else {
                    accumulatedMs.get() + (System.currentTimeMillis() - startTimeMs.get())
                }
            } else {
                accumulatedMs.get()
            }
        }

    fun start(outputFile: File) {
        if (isRecording.get()) return
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )
        wavWriter = WavWriter(outputFile)
        isRecording.set(true)
        isPaused.set(false)
        accumulatedMs.set(0)
        startTimeMs.set(System.currentTimeMillis())
        audioRecord!!.startRecording()
        recordingThread = Thread(::recordLoop, "AudioRecorderThread").also { it.start() }
    }

    fun pause() {
        if (!isRecording.get() || isPaused.get()) return
        isPaused.set(true)
        accumulatedMs.addAndGet(System.currentTimeMillis() - startTimeMs.get())
        pauseStartMs.set(System.currentTimeMillis())
    }

    fun resume() {
        if (!isRecording.get() || !isPaused.get()) return
        isPaused.set(false)
        startTimeMs.set(System.currentTimeMillis())
    }

    fun stop() {
        if (!isRecording.get()) return
        if (!isPaused.get()) {
            accumulatedMs.addAndGet(System.currentTimeMillis() - startTimeMs.get())
        }
        isRecording.set(false)
        isPaused.set(false)
        recordingThread?.join(2000)
        recordingThread = null
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        wavWriter?.close()
        wavWriter = null
    }

    private fun recordLoop() {
        val buffer = ShortArray(bufferSize / 2)
        while (isRecording.get()) {
            val read = audioRecord?.read(buffer, 0, buffer.size) ?: break
            if (read > 0 && !isPaused.get()) {
                wavWriter?.write(buffer, read)
            }
        }
    }
}
