package com.ady.antisnoring.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.ady.antisnoring.data.db.AppDatabase
import com.ady.antisnoring.data.model.Recording
import com.ady.antisnoring.data.repository.RecordingRepository
import com.ady.antisnoring.service.AudioRecordingService
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = RecordingRepository(
        AppDatabase.getInstance(app).recordingDao()
    )

    val recordings: LiveData<List<Recording>> = repository.recordings.asLiveData()

    fun deleteRecording(recording: Recording) {
        viewModelScope.launch { repository.delete(recording) }
    }

    fun renameRecording(recording: Recording, newName: String) {
        viewModelScope.launch { repository.rename(recording, newName) }
    }
}
