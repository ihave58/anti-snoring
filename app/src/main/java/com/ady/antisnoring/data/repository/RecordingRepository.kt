package com.ady.antisnoring.data.repository

import com.ady.antisnoring.data.db.RecordingDao
import com.ady.antisnoring.data.model.Recording
import kotlinx.coroutines.flow.Flow
import java.io.File

class RecordingRepository(private val dao: RecordingDao) {

    val recordings: Flow<List<Recording>> = dao.getAll()

    suspend fun insert(recording: Recording): Long = dao.insert(recording)

    suspend fun getById(id: Long): Recording? = dao.getById(id)

    suspend fun delete(recording: Recording) {
        dao.delete(recording)
        File(recording.filePath).delete()
    }

    suspend fun rename(recording: Recording, newName: String) {
        dao.update(recording.copy(name = newName))
    }
}
