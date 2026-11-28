package com.soundimitate.data.model

import kotlinx.serialization.Serializable

@Serializable
data class VoiceProfile(
    val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val audioPath: String? = null,
    val category: String = "default",
    val tags: List<String> = emptyList(),
    val isLocal: Boolean = true,
    /** Path to the extracted speaker embedding (float32, little-endian). Null until cloned. */
    val embeddingPath: String? = null,
    /** Sample rate of the reference audio in Hz (0 = unknown). */
    val sampleRate: Int = 0,
    /** Duration of the reference audio in seconds (0 = unknown). */
    val duration: Double = 0.0,
    /** Optional reference transcript for the recorded voice. */
    val transcript: String = "",
    /** Playback speed multiplier for a cloned voice (1.0 = normal). Preserved at play time. */
    val speed: Float = 1.0f
)
