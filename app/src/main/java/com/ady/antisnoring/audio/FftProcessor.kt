package com.ady.antisnoring.audio

import kotlin.math.*

object FftProcessor {

    /**
     * Computes the FFT magnitude spectrum of [samples].
     * The input is zero-padded or truncated to the nearest power-of-two <= samples.size.
     * Returns a FloatArray of N/2 magnitude values.
     */
    fun process(samples: ShortArray): FloatArray {
        val n = prevPowerOfTwo(samples.size)
        if (n < 2) return FloatArray(1)

        // Apply Hann window and convert to doubles
        val re = DoubleArray(n)
        val im = DoubleArray(n)
        for (i in 0 until n) {
            val hann = 0.5 * (1.0 - cos(2.0 * PI * i / (n - 1)))
            re[i] = samples[i] * hann
            im[i] = 0.0
        }

        fft(re, im)

        // Magnitude for bins 0..N/2-1
        val result = FloatArray(n / 2)
        for (i in 0 until n / 2) {
            result[i] = sqrt(re[i] * re[i] + im[i] * im[i]).toFloat()
        }
        return result
    }

    /** Cooley-Tukey radix-2 FFT in-place; n must be a power of two. */
    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        // Bit-reversal permutation
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var tmp = re[i]; re[i] = re[j]; re[j] = tmp
                tmp = im[i]; im[i] = im[j]; im[j] = tmp
            }
        }
        // Butterfly stages
        var len = 2
        while (len <= n) {
            val halfLen = len / 2
            val ang = -2.0 * PI / len
            val wRe = cos(ang)
            val wIm = sin(ang)
            var i = 0
            while (i < n) {
                var curWRe = 1.0
                var curWIm = 0.0
                for (k in 0 until halfLen) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + halfLen] * curWRe - im[i + k + halfLen] * curWIm
                    val vIm = re[i + k + halfLen] * curWIm + im[i + k + halfLen] * curWRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + halfLen] = uRe - vRe
                    im[i + k + halfLen] = uIm - vIm
                    val newWRe = curWRe * wRe - curWIm * wIm
                    curWIm = curWRe * wIm + curWIm * wRe
                    curWRe = newWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun prevPowerOfTwo(n: Int): Int {
        if (n <= 0) return 0
        var p = 1
        while (p * 2 <= n) p = p shl 1
        return p
    }
}
