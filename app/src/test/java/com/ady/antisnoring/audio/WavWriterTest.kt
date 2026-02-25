package com.ady.antisnoring.audio

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WavWriterTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun `written file starts with RIFF header magic bytes`() {
        val file = tmpFolder.newFile("test.wav")
        val writer = WavWriter(file)
        writer.close()

        val bytes = file.readBytes()
        assertEquals('R'.code.toByte(), bytes[0])
        assertEquals('I'.code.toByte(), bytes[1])
        assertEquals('F'.code.toByte(), bytes[2])
        assertEquals('F'.code.toByte(), bytes[3])
    }

    @Test
    fun `written file contains WAVE format marker`() {
        val file = tmpFolder.newFile("test.wav")
        val writer = WavWriter(file)
        writer.close()

        val bytes = file.readBytes()
        assertEquals('W'.code.toByte(), bytes[8])
        assertEquals('A'.code.toByte(), bytes[9])
        assertEquals('V'.code.toByte(), bytes[10])
        assertEquals('E'.code.toByte(), bytes[11])
    }

    @Test
    fun `file size equals 44 plus data bytes`() {
        val file = tmpFolder.newFile("test.wav")
        val writer = WavWriter(file)
        val samples = ShortArray(100) { it.toShort() }
        writer.write(samples, samples.size)
        writer.close()

        val expectedSize = 44 + (samples.size * 2).toLong()
        assertEquals(expectedSize, file.length())
    }

    @Test
    fun `empty recording produces 44 byte file`() {
        val file = tmpFolder.newFile("empty.wav")
        val writer = WavWriter(file)
        writer.close()

        assertEquals(44L, file.length())
    }

    @Test
    fun `data sub-chunk size is patched correctly`() {
        val file = tmpFolder.newFile("patch.wav")
        val writer = WavWriter(file)
        val samples = ShortArray(512) { 1 }
        writer.write(samples, samples.size)
        writer.close()

        val bytes = file.readBytes()
        // Chunk size at offset 4 = 36 + dataBytes = 36 + 1024 = 1060
        val chunkSize = readLittleEndianInt(bytes, 4)
        assertEquals(36 + 512 * 2, chunkSize)
        // Data sub-chunk size at offset 40
        val dataSize = readLittleEndianInt(bytes, 40)
        assertEquals(512 * 2, dataSize)
    }

    private fun readLittleEndianInt(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
