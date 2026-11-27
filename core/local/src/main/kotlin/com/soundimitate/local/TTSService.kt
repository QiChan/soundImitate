package com.soundimitate.local

import com.soundimitate.data.model.VoiceProfile
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

/**
 * Text-to-Speech Service
 * Generates speech from text using cloned voices
 */
class TTSService(private val engine: OmniVoiceEngine) {

    companion object {
        const val OUTPUT_SAMPLE_RATE = 16000
    }

    /**
     * Generate speech from text.
     *
     * The OmniVoice engine is not yet wired to a native runtime; until it is,
     * this writes a real (placeholder) WAV: a tone whose frequency is derived
     * deterministically from the text and the voice profile, so the output is a
     * valid, playable 16-bit PCM file that stands in for model inference.
     */
    suspend fun generateSpeech(
        text: String,
        voiceProfile: VoiceProfile,
        outputPath: File
    ): Result<File> = runCatching {
        if (!engine.isLoaded()) {
            throw IllegalStateException("Model not loaded")
        }
        if (text.isBlank()) {
            throw IllegalArgumentException("Text must not be blank")
        }
        outputPath.parentFile?.mkdirs()

        // Deterministic placeholder synthesis (replace with real inference).
        val seed = (text + (voiceProfile.embeddingPath ?: "")).hashCode()
        val baseFreq = 140.0 + (kotlin.math.abs(seed) % 120)
        val seconds = (0.6 + text.length * 0.02).coerceIn(0.6, 8.0)
        val total = (OUTPUT_SAMPLE_RATE * seconds).toInt()
        val samples = FloatArray(total)
        for (i in 0 until total) {
            val t = i.toDouble() / OUTPUT_SAMPLE_RATE
            val wobble = sin(2.0 * Math.PI * 3.0 * t) * 0.02
            val envelope = if (t < 0.02) t / 0.02 else if (t > seconds - 0.05) (seconds - t) / 0.05 else 1.0
            samples[i] = ((sin(2.0 * Math.PI * baseFreq * t) * 0.35 + wobble) * envelope.coerceIn(0.0, 1.0)).toFloat()
        }
        WavCodec.write(outputPath, WavCodec.Pcm(samples, OUTPUT_SAMPLE_RATE, 1))
        outputPath
    }

    /**
     * Cancel ongoing generation
     */
    fun cancelGeneration() {
        // Orchestrated by the engine; reserved for future native inference.
    }

    /**
     * Get supported languages
     */
    fun getSupportedLanguages(): List<String> {
        return listOf(
            "en", "zh", "ja", "ko", "fr", "de", "es", "ar", "hi", "pt"
        )
    }
}
