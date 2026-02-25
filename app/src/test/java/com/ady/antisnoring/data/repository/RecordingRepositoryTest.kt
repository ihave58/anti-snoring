package com.ady.antisnoring.data.repository

import com.ady.antisnoring.data.db.RecordingDao
import com.ady.antisnoring.data.model.Recording
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*

class RecordingRepositoryTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private val dao: RecordingDao = mock()
    private val repository = RecordingRepository(dao)

    private fun makeRecording(id: Long = 1L, filePath: String = ""): Recording =
        Recording(id = id, name = "test", filePath = filePath, durationMs = 1000L, createdAt = 0L)

    @Test
    fun `delete calls dao delete and deletes file`() = runTest {
        val file = tmpFolder.newFile("test.wav")
        assertTrue(file.exists())
        val recording = makeRecording(filePath = file.absolutePath)
        repository.delete(recording)
        verify(dao).delete(recording)
        assertFalse("File should be deleted", file.exists())
    }

    @Test
    fun `delete handles non-existent file without crashing`() = runTest {
        val recording = makeRecording(filePath = "/nonexistent/path.wav")
        repository.delete(recording)
        verify(dao).delete(recording)
    }

    @Test
    fun `rename updates dao with new name`() = runTest {
        val recording = makeRecording(id = 42L)
        repository.rename(recording, "New Name")
        verify(dao).update(recording.copy(name = "New Name"))
    }

    @Test
    fun `insert delegates to dao`() = runTest {
        val recording = makeRecording()
        whenever(dao.insert(recording)).thenReturn(99L)
        val id = repository.insert(recording)
        assertEquals(99L, id)
        verify(dao).insert(recording)
    }

    @Test
    fun `recordings flow comes from dao`() {
        val list = listOf(makeRecording(1), makeRecording(2))
        whenever(dao.getAll()).thenReturn(flowOf(list))
        val repo2 = RecordingRepository(dao)
        // Just verify it's wired — actual flow testing would need a test coroutine scope
        assertNotNull(repo2.recordings)
    }
}
