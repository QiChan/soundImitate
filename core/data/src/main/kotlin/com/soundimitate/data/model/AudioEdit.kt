package com.soundimitate.data.model

import kotlinx.serialization.Serializable

@Serializable
data class AudioEditOptions(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val format: String = "wav"
)
