package com.ady.antisnoring.service

import android.content.ComponentName
import android.content.ServiceConnection

class RecordingServiceConnection : ServiceConnection {
    var binder: AudioRecordingService.RecordingBinder? = null
        private set

    var onConnected: ((AudioRecordingService) -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null

    override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
        binder = service as? AudioRecordingService.RecordingBinder
        binder?.service?.let { onConnected?.invoke(it) }
    }

    override fun onServiceDisconnected(name: ComponentName?) {
        binder = null
        onDisconnected?.invoke()
    }
}
