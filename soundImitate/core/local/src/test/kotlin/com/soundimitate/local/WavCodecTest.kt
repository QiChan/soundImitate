package com.soundimitate.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class WavCodecTest {

    private fun sine(rate: Int, seconds: Double, freq: Double = 440.0): WavCodec.Pcm {
        val n = (rate * seconds).toInt()
        val samples = FloatArray(n) { Math.sin(2.0 * Math.PI * freq * it / rate).toFloat() * 0.5f }
        return WavCodec.Pcm(samples, rate, 1)
    }

    @Test
    fun `write then read round-trips samples`() {
        val pcm = sine(16000, 0.5)
        val out = ByteArrayOutputStream()
        WavCodec.write(out, pcm)
        val bytes = out.toByteArray()

        // WAV header sanity
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        assertEquals(44 + pcm.samples.size * 2, bytes.size)

        val read = WavCodec.read(bytes.inputStream())
        assertNotNull(read)
        assertEquals(pcm.sampleRate, read!!.sampleRate)
        assertEquals(pcm.samples.size, read.samples.size)
        // 16-bit quantization: allow ~1/32768 error
        for (i in pcm.samples.indices) {
            assertTrue(
                "sample $i: ${pcm.samples[i]} vs ${read.samples[i]}",
                kotlin.math.abs(pcm.samples[i] - read.samples[i]) < 1f / 32768f + 1e-6f
            )
        }
    }

    @Test
    fun `read rejects non-wav data`() {
        assertNull(WavCodec.read(ByteArray(64) { 0x42 }.inputStream()))
    }

    @Test
    fun `read rejects too-short data`() {
        assertNull(WavCodec.read(ByteArray(10).inputStream()))
    }

    @Test
    fun `read rejects non-pcm format`() {
        // Build a WAV with audioFormat = 3 (IEEE float) which we do not support
        val pcm = sine(16000, 0.1)
        val out = ByteArrayOutputStream()
        WavCodec.write(out, pcm)
        val bytes = out.toByteArray()
        bytes[20] = 3.toByte() // audio format field
        assertNull(WavCodec.read(bytes.inputStream()))
    }

    @Test
    fun `resample changes sample rate and preserves length ratio`() {
        val pcm = sine(16000, 1.0)
        val resampled = WavCodec.resample(pcm, 8000)
        assertEquals(8000, resampled.sampleRate)
        assertEquals(8000, resampled.samples.size)
    }

    @Test
    fun `resample to same rate is identity`() {
        val pcm = sine(16000, 0.2)
        val same = WavCodec.resample(pcm, 16000)
        assertEquals(pcm.samples.toList(), same.samples.toList())
    }

    @Test
    fun `duration is computed from samples`() {
        val pcm = sine(16000, 1.0)
        assertEquals(1.0, pcm.durationSeconds, 1e-9)
    }
}