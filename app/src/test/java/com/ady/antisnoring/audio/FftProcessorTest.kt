package com.ady.antisnoring.audio

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class FftProcessorTest {

    @Test
    fun `zero input produces all zero magnitudes`() {
        val samples = ShortArray(1024) { 0 }
        val result = FftProcessor.process(samples)
        assertTrue("Result should be non-empty", result.isNotEmpty())
        result.forEach { assertEquals("Magnitude should be zero", 0f, it, 0.01f) }
    }

    @Test
    fun `sine wave at known frequency peaks at correct bin`() {
        val n = 4096
        val sampleRate = 44100
        val frequency = 440.0  // 440 Hz
        val samples = ShortArray(n) { i ->
            (Short.MAX_VALUE * sin(2.0 * PI * frequency * i / sampleRate)).toInt().toShort()
        }
        val result = FftProcessor.process(samples)

        // Expected bin for 440 Hz: freq * N / sampleRate
        val expectedBin = (frequency * n / sampleRate).roundToInt()
        val peakBin = result.indices.maxByOrNull { result[it] } ?: -1

        // Peak should be within 2 bins of expected
        assertTrue(
            "Peak bin $peakBin should be near expected bin $expectedBin",
            abs(peakBin - expectedBin) <= 2
        )
    }

    @Test
    fun `empty input returns single zero bin`() {
        val result = FftProcessor.process(ShortArray(0))
        assertEquals(1, result.size)
        assertEquals(0f, result[0], 0f)
    }

    @Test
    fun `result has half as many bins as power of two input size`() {
        val samples = ShortArray(1024) { 100 }
        val result = FftProcessor.process(samples)
        assertEquals(512, result.size)
    }
}
