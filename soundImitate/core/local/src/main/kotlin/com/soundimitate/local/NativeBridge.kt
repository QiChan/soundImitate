package com.soundimitate.local

import androidx.annotation.Keep
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

/**
 * JNI bridge to the OmniVoice native runtime (libvs_omni.so), built from
 * ServeurpersoCom/omnivoice.cpp (pinned in native/omnivoice/build.sh).
 *
 * The reference audio is a 24 kHz mono float array; the native engine returns 24 kHz
 * mono floats. Both [cloneAudio] and [designAudio] take a [NativeControl] whose
 * methods are called from native code; it must be a named class, not a lambda, so
 * the JNI lookup by signature succeeds.
 */
@Keep
class NativeControl @JvmOverloads constructor(
    private val job: Job,
    private val report: (Float) -> Unit,
    private val allowed: () -> Boolean = { true }
) {
    fun cancelled(): Boolean {
        return !job.isActive || !allowed()
    }

    fun progress(value: Float) {
        if (!cancelled()) report(value)
    }
}

@Keep
internal object NativeBridge {
    private var loaded = false

    @Synchronized
    fun load() {
        if (loaded) return
        System.loadLibrary("vs_omni")
        loaded = true
    }

    external fun omniAbi(): Int

    external fun cloneAudio(
        model: String,
        codec: String,
        text: String,
        referenceText: String,
        reference: FloatArray,
        numSteps: Int,
        control: NativeControl
    ): FloatArray?

    external fun designAudio(
        model: String,
        codec: String,
        text: String,
        instruction: String,
        seed: Long,
        numSteps: Int,
        control: NativeControl
    ): FloatArray?
}
