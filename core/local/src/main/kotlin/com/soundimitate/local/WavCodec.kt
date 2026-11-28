package com.soundimitate.local

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal RIFF/WAVE codec for 16-bit PCM mono/stereo audio.
 *
 * Pure JVM (no Android dependencies) so it is unit-testable on the host.
 * Used by the recorder, the engine and the editor to read/write audio files.
 */
object WavCodec {

    data class Pcm(
        val samples: FloatArray,   // mono, normalized to [-1, 1]
        val sampleRate: Int,
        val channels: Int
    ) {
        val durationSeconds: Double
            get() = if (sampleRate > 0) samples.size.toDouble() / (sampleRate * channels) else 0.0
    }

    private const val RIFF = "RIFF"
    private const val WAVE = "WAVE"
    private const val FMT = "fmt "
    private const val DATA = "data"

    /**
     * Write [pcm] to [out] as a 16-bit PCM WAV file.
     */
    fun write(out: OutputStream, pcm: Pcm) {
        require(pcm.sampleRate > 0) { "sampleRate must be positive" }
        require(pcm.channels >= 1) { "channels must be >= 1" }
        val bytesPerSample = 2
        val blockAlign = bytesPerSample * pcm.channels
        val dataSize = pcm.samples.size * bytesPerSample
        val buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

        buf.put(RIFF.toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSize)
        buf.put(WAVE.toByteArray(Charsets.US_ASCII))
        buf.put(FMT.toByteArray(Charsets.US_ASCII))
        buf.putInt(16)                       // fmt chunk size (PCM)
        buf.putShort(1.toShort())            // audio format: PCM
        buf.putShort(pcm.channels.toShort())
        buf.putInt(pcm.sampleRate)
        buf.putInt(pcm.sampleRate * blockAlign)
        buf.putShort(blockAlign.toShort())
        buf.putShort(16.toShort())           // bits per sample
        buf.put(DATA.toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSize)
        for (s in pcm.samples) {
            val v = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt()
            buf.putShort(v.toShort())
        }
        out.write(buf.array())
    }

    fun write(file: File, pcm: Pcm) {
        file.outputStream().use { write(it, pcm) }
    }

    /**
     * Read a 16-bit PCM WAV file. Returns null if the file is not a valid
     * 16-bit PCM WAV. Multi-channel input is downmixed to mono.
     */
    fun read(input: InputStream): Pcm? {
        val buf = input.readBytes()
        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.size < 12) return null
        if (String(buf, 0, 4, Charsets.US_ASCII) != RIFF) return null
        if (String(buf, 8, 4, Charsets.US_ASCII) != WAVE) return null

        var pos = 12
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var audioFormat = 0
        var dataOffset = -1
        var dataLength = 0

        while (pos + 8 <= buf.size) {
            val chunkId = String(buf, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4)
            val body = pos + 8
            if (body + chunkSize > buf.size) break
            when (chunkId) {
                FMT -> {
                    audioFormat = bb.getShort(body).toInt()
                    channels = bb.getShort(body + 2).toInt()
                    sampleRate = bb.getInt(body + 4)
                    // byteRate, blockAlign
                    bb.getInt(body + 8); bb.getShort(body + 12)
                    bitsPerSample = bb.getShort(body + 14).toInt()
                }
                DATA -> {
                    dataOffset = body
                    dataLength = minOf(chunkSize, buf.size - body)
                }
            }
            pos = body + chunkSize + (chunkSize and 1) // chunks are word-aligned
        }

        if (audioFormat != 1 || channels < 1 || sampleRate <= 0 || bitsPerSample != 16 || dataOffset < 0) {
            return null
        }

        val frameCount = dataLength / (2 * channels)
        val samples = FloatArray(frameCount)
        val bb2 = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frameCount) {
            var sum = 0
            for (c in 0 until channels) {
                sum += bb2.getShort(dataOffset + i * 2 * channels + c * 2).toInt()
            }
            samples[i] = sum / (channels * Short.MAX_VALUE.toFloat())
        }
        return Pcm(samples = samples, sampleRate = sampleRate, channels = 1)
    }

    fun read(file: File): Pcm? =
        if (file.exists()) file.inputStream().use { read(it) } else null

    /**
     * Speed-up/slow-down of mono PCM samples by the given factor (>1 = faster
     * speech, <1 = slower). The sample rate is kept the same, so the resulting
     * audio plays [factor]x sooner (and sounds proportionally pitched).
     */
    fun speedUp(samples: FloatArray, factor: Float): FloatArray {
        if (factor <= 0.0001f || samples.isEmpty()) return samples
        if (kotlin.math.abs(factor - 1f) < 0.001f) return samples
        val outLen = (samples.size / factor).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * factor
            val idx = srcPos.toInt()
            val frac = srcPos - idx
            val a = samples[idx.coerceIn(0, samples.size - 1)]
            val b = samples[(idx + 1).coerceIn(0, samples.size - 1)]
            out[i] = a + (b - a) * frac.toFloat()
        }
        return out
    }

    /**
     * Resample [pcm] to [targetRate] using linear interpolation.
     */
    fun resample(pcm: Pcm, targetRate: Int): Pcm {
        if (targetRate <= 0 || pcm.sampleRate == targetRate) return pcm
        val ratio = pcm.sampleRate.toDouble() / targetRate
        val outLen = (pcm.samples.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx = srcPos.toInt()
            val frac = srcPos - idx
            val a = pcm.samples[idx.coerceIn(0, pcm.samples.size - 1)]
            val b = pcm.samples[(idx + 1).coerceIn(0, pcm.samples.size - 1)]
            out[i] = a + (b - a) * frac.toFloat()
        }
        return Pcm(samples = out, sampleRate = targetRate, channels = 1)
    }
}
