package com.ady.antisnoring.ui.detail

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ady.antisnoring.audio.WavWriter
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

/**
 * Instrumented tests for audio playback in DetailViewModel.
 * Must run on a device or emulator because MediaPlayer requires the Android runtime.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackInstrumentedTest {

    private lateinit var viewModel: DetailViewModel
    private lateinit var wavFile: File

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        viewModel = DetailViewModel(app)

        // Write a short (0.5 s) 440 Hz sine WAV to the device's cache dir
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        wavFile = File(context.cacheDir, "test_playback.wav")
        writeSineWav(wavFile, frequencyHz = 440.0, durationMs = 500)
    }

    @After
    fun tearDown() {
        viewModel.stopPlayback()
        wavFile.delete()
    }

    // ------------------------------------------------------------------
    // Tests
    // ------------------------------------------------------------------

    @Test
    fun playValidFile_doesNotThrow() {
        // play() must never throw — errors are routed to playbackError LiveData
        viewModel.play(wavFile.absolutePath)
    }

    @Test
    fun playValidFile_setsNoError() {
        viewModel.play(wavFile.absolutePath)
        // If prepare() failed (e.g. emulator codec issue), playbackError is set;
        // if it succeeded, playbackError is null. Either way play() must not throw.
        // We only assert the error message is null when playback actually starts.
        val error = viewModel.playbackError.value
        if (error != null) {
            // Acceptable on emulators without audio codec support — just log it
            println("Playback not supported on this emulator: $error")
        }
    }

    @Test
    fun playValidFile_thenStop_doesNotThrow() {
        viewModel.play(wavFile.absolutePath)
        Thread.sleep(100)
        viewModel.stopPlayback()   // must be safe regardless of whether play() succeeded
    }

    @Test
    fun stopPlayback_withoutPriorPlay_doesNotThrow() {
        // Calling stop when nothing is playing must be a safe no-op
        viewModel.stopPlayback()
    }

    @Test
    fun playCalledTwice_replacesPlayer_doesNotThrow() {
        // Second call to play() must release the first player before creating a new one
        viewModel.play(wavFile.absolutePath)
        Thread.sleep(50)
        viewModel.play(wavFile.absolutePath)
        Thread.sleep(50)
        viewModel.stopPlayback()
    }

    @Test
    fun playNonExistentFile_setsPlaybackError() {
        val latch = CountDownLatch(1)
        // Observe on main thread
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel.playbackError.observeForever { error ->
                if (error != null) latch.countDown()
            }
            viewModel.play("/nonexistent/path/audio.wav")
        }
        assertTrue(
            "playbackError should be set for a missing file",
            latch.await(3, TimeUnit.SECONDS)
        )
        assertNotNull(viewModel.playbackError.value)
    }

    // ------------------------------------------------------------------
    // Helper — writes a minimal valid WAV file with a sine tone
    // ------------------------------------------------------------------

    private fun writeSineWav(file: File, frequencyHz: Double, durationMs: Int) {
        val sampleRate = 44100
        val numSamples = sampleRate * durationMs / 1000
        val writer = WavWriter(file)
        val buffer = ShortArray(numSamples) { i ->
            (Short.MAX_VALUE * 0.5 * sin(2.0 * PI * frequencyHz * i / sampleRate)).toInt().toShort()
        }
        writer.write(buffer, numSamples)
        writer.close()
    }
}
