package com.ady.antisnoring.audio

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

class WavWriter(private val file: File) {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHANNELS = 1
        private const val BITS_PER_SAMPLE = 16
    }

    private val outputStream = FileOutputStream(file)
    private var dataBytes = 0L

    init {
        writeHeader(0)
    }

    private fun writeHeader(dataSize: Long) {
        val byteRate = (SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8).toLong()
        val blockAlign = (CHANNELS * BITS_PER_SAMPLE / 8)

        val buf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF chunk
        buf.put("RIFF".toByteArray())
        buf.putInt(if (dataSize > 0) (36 + dataSize).toInt() else 0)
        buf.put("WAVE".toByteArray())
        // fmt sub-chunk
        buf.put("fmt ".toByteArray())
        buf.putInt(16)
        buf.putShort(1)                      // PCM
        buf.putShort(CHANNELS.toShort())
        buf.putInt(SAMPLE_RATE)
        buf.putInt(byteRate.toInt())
        buf.putShort(blockAlign.toShort())
        buf.putShort(BITS_PER_SAMPLE.toShort())
        // data sub-chunk
        buf.put("data".toByteArray())
        buf.putInt(if (dataSize > 0) dataSize.toInt() else 0)

        outputStream.write(buf.array())
    }

    fun write(buffer: ShortArray, count: Int) {
        val bytes = ByteArray(count * 2)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) bb.putShort(buffer[i])
        outputStream.write(bytes)
        dataBytes += bytes.size
    }

    fun close() {
        outputStream.flush()
        outputStream.close()

        // Patch the header with real sizes
        val channel = file.let { RandomAccessWavPatcher(it, dataBytes) }
        channel.patch()
    }

    private class RandomAccessWavPatcher(private val file: File, private val dataBytes: Long) {
        fun patch() {
            val channel: FileChannel = FileOutputStream(file, true).channel
            try {
                val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)

                // Patch chunk size at offset 4: 36 + dataBytes
                buf.clear()
                buf.putInt((36 + dataBytes).toInt())
                buf.flip()
                channel.write(buf, 4L)

                // Patch data sub-chunk size at offset 40
                buf.clear()
                buf.putInt(dataBytes.toInt())
                buf.flip()
                channel.write(buf, 40L)
            } finally {
                channel.close()
            }
        }
    }
}
