package com.ady.antisnoring.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ady.antisnoring.MainActivity
import com.ady.antisnoring.R
import com.ady.antisnoring.audio.AudioRecorder
import com.ady.antisnoring.data.db.AppDatabase
import com.ady.antisnoring.data.model.Recording
import com.ady.antisnoring.data.repository.RecordingRepository
import com.ady.antisnoring.util.FileUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class AudioRecordingService : Service() {

    enum class RecordingState { IDLE, RECORDING, PAUSED }

    companion object {
        const val ACTION_START = "com.ady.antisnoring.action.START"
        const val ACTION_PAUSE = "com.ady.antisnoring.action.PAUSE"
        const val ACTION_RESUME = "com.ady.antisnoring.action.RESUME"
        const val ACTION_STOP = "com.ady.antisnoring.action.STOP"

        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "recording_channel"
    }

    inner class RecordingBinder : Binder() {
        val service: AudioRecordingService get() = this@AudioRecordingService
    }

    private val binder = RecordingBinder()
    private val recorder = AudioRecorder()
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private lateinit var repository: RecordingRepository
    private var currentFile: File? = null

    var recordingState: RecordingState = RecordingState.IDLE
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RecordingRepository(AppDatabase.getInstance(this).recordingDao())
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart()
            ACTION_PAUSE -> handlePause()
            ACTION_RESUME -> handleResume()
            ACTION_STOP -> handleStop()
        }
        return START_NOT_STICKY
    }

    private fun handleStart() {
        if (recordingState != RecordingState.IDLE) return
        val file = FileUtil.createWavFile(this)
        currentFile = file
        recorder.start(file)
        recordingState = RecordingState.RECORDING
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    private fun handlePause() {
        if (recordingState != RecordingState.RECORDING) return
        recorder.pause()
        recordingState = RecordingState.PAUSED
    }

    private fun handleResume() {
        if (recordingState != RecordingState.PAUSED) return
        recorder.resume()
        recordingState = RecordingState.RECORDING
    }

    private fun handleStop() {
        if (recordingState == RecordingState.IDLE) return
        val duration = recorder.durationMs
        val file = currentFile
        recorder.stop()
        recordingState = RecordingState.IDLE
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (file != null && file.exists()) {
            val recording = Recording(
                name = file.nameWithoutExtension,
                filePath = file.absolutePath,
                durationMs = duration,
                createdAt = System.currentTimeMillis()
            )
            serviceScope.launch { repository.insert(recording) }
        }
        currentFile = null
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = getString(R.string.channel_description) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (recordingState != RecordingState.IDLE) recorder.stop()
        serviceJob.cancel()
    }
}
