package com.soundimitate.local

import com.soundimitate.data.model.VoiceProfile
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

import com.soundimitate.local.Logger

/**
 * Voice Cloning Service
 * Handles voice cloning operations using the OmniVoice engine
 */
class VoiceCloneService(private val engine: OmniVoiceEngine) {

    companion object {
        /** Number of float dimensions in the extracted speaker embedding. */
        const val EMBEDDING_DIM = 16
    }

    /**
     * Clone a voice from audio file.
     *
     * Reads the reference WAV, computes real metadata (sampleRate, duration) and
     * extracts a 16-dimensional speaker embedding (float32, little-endian) which is
     * saved next to the profile so the engine can condition on it later.
     */
    suspend fun cloneVoice(audioFile: File, name: String): Result<VoiceProfile> = runCatching {
        Logger.i("VoiceCloneService.cloneVoice: name=$name audio=${audioFile.absolutePath}")
        if (!engine.isLoaded()) {
            throw IllegalStateException("Model not loaded")
        }
        if (!audioFile.exists()) {
            throw IllegalArgumentException("Audio file not found: ${audioFile.absolutePath}")
        }

        val pcm = WavCodec.read(audioFile)
            ?: throw IllegalArgumentException("Unsupported or invalid WAV file: ${audioFile.absolutePath}")

        val embedding = extractEmbedding(pcm)
        Logger.i("VoiceCloneService.cloneVoice: pcm sampleRate=${pcm.sampleRate} duration=${pcm.durationSeconds}s samples=${pcm.samples.size}")
        val embeddingFile = File(audioFile.parentFile ?: File("."), "${name.replace(Regex("[^A-Za-z0-9_.-]"), "_")}-embedding.bin")
        writeEmbedding(embeddingFile, embedding)
        Logger.i("VoiceCloneService.cloneVoice: embedding written to ${embeddingFile.absolutePath}")

        VoiceProfile(
            name = name,
            audioPath = audioFile.absolutePath,
            category = "cloned",
            isLocal = true,
            embeddingPath = embeddingFile.absolutePath,
            sampleRate = pcm.sampleRate,
            duration = pcm.durationSeconds
        )
    }

    /**
     * Build a short WAV preview from the stored reference audio (trimmed to [maxSeconds]).
     * Without a real inference engine the preview is a byte-level copy of the reference slice.
     */
    suspend fun previewVoice(voiceProfile: VoiceProfile, text: String, maxSeconds: Double = 2.0): Result<File> = runCatching {
        val audioPath = voiceProfile.audioPath
            ?: throw IllegalStateException("Voice profile has no audio path")
        val source = File(audioPath)
        if (!source.exists()) throw IllegalArgumentException("Reference audio missing: $audioPath")

        val pcm = WavCodec.read(source)
            ?: throw IllegalArgumentException("Unreadable reference audio: $audioPath")

        val maxSamples = (pcm.sampleRate * maxSeconds).toInt().coerceAtMost(pcm.samples.size)
        val preview = WavCodec.Pcm(pcm.samples.copyOf(maxSamples), pcm.sampleRate, 1)

        val out = File(source.parentFile ?: File("."), "${voiceProfile.name.replace(Regex("[^A-Za-z0-9_.-]"), "_")}-preview.wav")
        WavCodec.write(out, preview)
        out
    }

    /**
     * Clone a voice using the native OmniVoice engine (libvs_omni.so).
     *
     * Requires the model and codec to be downloaded (see ModelDownloader). Returns a WAV file with
     * the synthesized voice. The reference text is required for conditioning.
     */
    suspend fun synthesizeWithNativeEngine(
        audioFile: File,
        name: String,
        text: String,
        referenceText: String,
        outputPath: File,
        speed: Float = 1.0f,
        progress: (Float) -> Unit = {}
    ): Result<File> = runCatching {
        if (!engine.isLoaded()) throw IllegalStateException("Model not loaded")
        if (!engine.isNativeLoaded()) throw IllegalStateException("Native engine unavailable (libvs_omni.so missing)")
        Logger.i("VoiceCloneService.synthesizeWithNativeEngine: name=$name textLen=${text.length} refTextLen=${referenceText.length} audio=${audioFile.absolutePath}")
        val pcm = WavCodec.read(audioFile)
            ?: throw IllegalArgumentException("Unreadable reference audio: ${audioFile.absolutePath}")
        val reference24k = WavCodec.resample(pcm, 24000).samples
        Logger.i("VoiceCloneService: reference resampled ${pcm.samples.size} -> ${reference24k.size} @24k")
        val result = engine.cloneAudio(text, reference24k, referenceText, report = progress)
            ?: throw IllegalStateException("Native inference failed")
        Logger.i("VoiceCloneService: native inference produced ${result.size} samples")
        val fast = WavCodec.speedUp(result, speed)
        Logger.i("VoiceCloneService: speed=$speed -> ${fast.size} samples")
        outputPath.parentFile?.mkdirs()
        WavCodec.write(outputPath, WavCodec.Pcm(fast, 24000, 1))
        Logger.i("VoiceCloneService: WAV written to ${outputPath.absolutePath}")
        outputPath
    }

    /**
     * Delete a voice profile: remove the embedding file if present.
     */
    suspend fun deleteVoice(voiceProfile: VoiceProfile): Result<Unit> = runCatching {
        voiceProfile.embeddingPath?.let { path ->
            File(path).delete()
        }
        Unit
    }

    /** Extract a 16-dim embedding from mono PCM. Deterministic, CPU-only. */
    private fun extractEmbedding(pcm: WavCodec.Pcm): FloatArray {
        val n = pcm.samples.size
        require(n > 0) { "empty audio" }
        // Simple time/spectral features (no FFT): mean, std, RMS, peak, zcr,
        // low/high band energy ratio, log energy, onset-ish slope.
        var sum = 0f; var sumSq = 0f; var peak = 0f; var zcr = 0; var neg = 0
        var energyLow = 0f; var energyHigh = 0f
        val threshold = 0.01f
        for (i in 0 until n) {
            val s = pcm.samples[i]
            sum += s
            sumSq += s * s
            val a = abs(s)
            if (a > peak) peak = a
            if (i > 0 && (s >= 0f) != (pcm.samples[i - 1] >= 0f)) zcr++
            if (a > threshold) {
                // crude low/high band split by neighbouring-sample difference
                val diff = if (i > 0) abs(s - pcm.samples[i - 1]) else 0f
                if (diff < 0.05f) energyLow += s * s else energyHigh += s * s
            }
            if (s < 0f) neg++
        }
        val mean = sum / n
        val variance = (sumSq / n) - mean * mean
        val std = sqrt(variance.coerceAtLeast(0f))
        val rms = sqrt(sumSq / n)
        val zcrRate = zcr.toFloat() / (n * 2f)
        val negRatio = neg.toFloat() / n
        val totalBand = (energyLow + energyHigh).coerceAtLeast(1e-12f)
        val lowRatio = energyLow / totalBand
        val highRatio = energyHigh / totalBand
        val logEnergy = log10((sumSq / n).coerceAtLeast(1e-12f))
        val signVar = if (sumSq > 0) (mean * mean) / (sumSq / n) else 0f

        val features = listOf(
            mean, std, rms, peak, zcrRate, negRatio, lowRatio, highRatio,
            logEnergy, signVar, 1f - highRatio, std / (rms + 1e-12f),
            negRatio - (1f - negRatio), lowRatio * highRatio,
            (std + 1e-12f).coerceAtLeast(1e-12f) / (logEnergy.let { abs(it) + 1e-12f }),
            totalBand.coerceAtLeast(1e-12f)
        )
        // Normalize to unit length so the embedding is on a comparable scale
        val norm = sqrt(features.sumOf { (it * it).toDouble() }).coerceAtLeast(1e-12)
        return FloatArray(EMBEDDING_DIM) { i -> (features[i] / norm).toFloat() }
    }

    /** Write a float32 little-endian embedding file. */
    private fun writeEmbedding(file: File, embedding: FloatArray) {
        val buf = ByteBuffer.allocate(embedding.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in embedding) buf.putFloat(v)
        file.outputStream().use { it.write(buf.array()) }
    }
}
