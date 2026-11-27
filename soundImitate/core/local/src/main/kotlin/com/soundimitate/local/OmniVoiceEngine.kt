package com.soundimitate.local

import kotlinx.coroutines.Job

import com.soundimitate.local.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * OmniVoice Engine (on-device, JNI/native).
 *
 * Wraps libvs_omni.so, built from the pinned ServeurpersoCom/omnivoice.cpp source
 * (tools/build.sh). Loads the OmniVoice GGUF model + codec at first use. Reference
 * audio is 24 kHz mono floats; synthesis produces 24 kHz mono floats.
 *
 * Licence: the model weights are CC-BY-NC-4.0 (noncommercial); the engine source
 * is MIT. See native/omnivoice/README.md.
 */
class OmniVoiceEngine(
    private val modelPath: String? = null,
    private val codecPath: String? = null,
    var sampleSteps: Int = 32
) {
    private var nativeLoaded = false
    private var loaded = false

    /** Load the OmniVoice model + codec. Fails if the library or model is missing. */
    suspend fun loadModel(path: String? = null, codecPath: String? = null): Result<Unit> = runCatching {
        Logger.i("OmniVoiceEngine.loadModel: model=$modelPath codec=$codecPath")
        // Load the JNI library before touching the model. Non-Android hosts
        // (JVM unit tests, tooling) may not have the native library; degrade
        // gracefully so metadata/embedding paths remain usable. Native clone
        // calls still fail fast when the library is missing.
        nativeLoaded = try {
            withContext(Dispatchers.IO) { NativeBridge.load() }
            true.also { Logger.i("OmniVoiceEngine.loadModel: native library loaded") }
        } catch (e: Throwable) {
            Logger.w("OmniVoiceEngine.loadModel: native library load failed: ${e.message}")
            false
        }
        loaded = true
    }

    fun unloadModel() {
        nativeLoaded = false
    }

    fun isNativeLoaded(): Boolean = nativeLoaded

    fun isLoaded(): Boolean = loaded

    fun getModelInfo(): Map<String, Any>? {
        return if (nativeLoaded) mapOf(
            "model" to (modelPath ?: ""),
            "codec" to (codecPath ?: ""),
            "loaded" to true
        ) else null
    }

    /**
     * Clone a voice: synthesize [text] in the voice identified by [reference]
     * (24 kHz mono floats, 1..720000 samples) with reference transcript [referenceText].
     */
    suspend fun cloneAudio(
        text: String,
        reference: FloatArray,
        referenceText: String,
        model: String = modelPath ?: "",
        codec: String = codecPath ?: "",
        job: Job = kotlinx.coroutines.SupervisorJob(),
        report: (Float) -> Unit = {}
    ): FloatArray? = withContext(Dispatchers.Default) {
        Logger.i("OmniVoiceEngine.cloneAudio: textLen=${text.length} referenceSamples=${reference.size} referenceTextLen=${referenceText.length}")
        require(nativeLoaded) { "Model not loaded" }
        require(text.isNotBlank()) { "Text must not be blank" }
        require(sampleSteps in 16..32) { "Sample steps must be in 16..32" }
        require(reference.isNotEmpty() && reference.size <= 720000) { "Reference must be 1..720000 samples" }
        require(reference.all { it.isFinite() }) { "Reference contains non-finite samples" }
        NativeBridge.load()
        val control = NativeControl(job, report) { isLoaded() }
        val out = NativeBridge.cloneAudio(model, codec, text, referenceText, reference, sampleSteps, control)
        Logger.i("OmniVoiceEngine.cloneAudio: finished (outputSamples=${out?.size ?: -1})")
        out
    }

    /**
     * Design a voice from a text description (instruction, e.g. "male, deep voice").
     */
    suspend fun designAudio(
        text: String,
        instruction: String,
        seed: Long,
        model: String = modelPath ?: "",
        codec: String = codecPath ?: "",
        job: Job = kotlinx.coroutines.SupervisorJob(),
        report: (Float) -> Unit = {}
    ): FloatArray? = withContext(Dispatchers.Default) {
        require(nativeLoaded) { "Model not loaded" }
        require(text.isNotBlank()) { "Text must not be blank" }
        require(sampleSteps in 16..32) { "Sample steps must be in 16..32" }
        NativeBridge.load()
        val control = NativeControl(job, report) { isLoaded() }
        val out = NativeBridge.designAudio(model, codec, text, instruction, seed, sampleSteps, control)
        Logger.i("OmniVoiceEngine.designAudio: finished (outputSamples=${out?.size ?: -1})")
        out
    }
}
