package com.ady.antisnoring.ui.detail

import android.app.Application
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.ady.antisnoring.audio.FftProcessor
import com.ady.antisnoring.data.db.AppDatabase
import com.ady.antisnoring.data.model.Recording
import com.ady.antisnoring.data.repository.RecordingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DetailViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = RecordingRepository(
        AppDatabase.getInstance(app).recordingDao()
    )

    private val _recording = MutableLiveData<Recording?>()
    val recording: LiveData<Recording?> = _recording

    private val _fftData = MutableLiveData<FloatArray>()
    val fftData: LiveData<FloatArray> = _fftData

    private var mediaPlayer: MediaPlayer? = null

    private val _playbackError = MutableLiveData<String?>()
    val playbackError: LiveData<String?> = _playbackError

    fun load(recordingId: Long) {
        viewModelScope.launch {
            val rec = repository.getById(recordingId)
            _recording.postValue(rec)
            if (rec != null) computeFft(rec)
        }
    }

    private suspend fun computeFft(recording: Recording) = withContext(Dispatchers.IO) {
        try {
            val samples = readPcmSamples(recording.filePath)
            if (samples.isNotEmpty()) {
                val magnitudes = FftProcessor.process(samples)
                _fftData.postValue(magnitudes)
            }
        } catch (_: Exception) { }
    }

    private fun readPcmSamples(filePath: String): ShortArray {
        val file = File(filePath)
        if (!file.exists()) return ShortArray(0)
        val raf = RandomAccessFile(file, "r")
        return try {
            // Skip 44-byte WAV header
            raf.seek(44)
            val remaining = (raf.length() - 44).coerceAtLeast(0)
            val byteCount = remaining.coerceAtMost(2 * 65536).toInt() // up to 64K samples
            val bytes = ByteArray(byteCount)
            val read = raf.read(bytes)
            if (read <= 0) return ShortArray(0)
            val buf = ByteBuffer.wrap(bytes, 0, read).order(ByteOrder.LITTLE_ENDIAN)
            ShortArray(read / 2) { buf.short }
        } finally {
            raf.close()
        }
    }

    fun play(filePath: String) {
        stopPlayback()
        _playbackError.postValue(null)
        val fis = try { FileInputStream(filePath) } catch (e: Exception) {
            _playbackError.postValue(e.message)
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(fis.fd)
                prepare()
                start()
                setOnCompletionListener { stopPlayback() }
            }
        } catch (e: Exception) {
            _playbackError.postValue(e.message)
            mediaPlayer?.release()
            mediaPlayer = null
        } finally {
            fis.close()
        }
    }

    fun stopPlayback() {
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    fun deleteRecording(recording: Recording) {
        viewModelScope.launch { repository.delete(recording) }
    }

    fun renameRecording(recording: Recording, newName: String) {
        viewModelScope.launch {
            repository.rename(recording, newName)
            _recording.postValue(recording.copy(name = newName))
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPlayback()
    }
}
