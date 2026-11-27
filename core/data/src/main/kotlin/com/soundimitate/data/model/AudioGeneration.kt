package com.soundimitate.data.model

import kotlinx.serialization.Serializable

@Serializable
data class AudioGeneration(
    val id: Long = 0,
    val text: String,
    val voiceProfileId: Long,
    val audioPath: String,
    val createdAt: Long = System.currentTimeMillis(),
    val duration: Double = 0.0,
    val category: String = "default"
)
