package com.soundimitate.local

import java.io.File

import com.soundimitate.local.Logger

/**
 * Shared, in-memory reference: the last recording the user successfully saved.
 *
 * The Record screen writes the path after a successful stop; the Clone screen
 * reads it when the user presses "Clone Voice". Kept separate from the
 * ViewModels so the two feature flows can share it without navigation state.
 */
object ReferenceAudioStore {
    private val lock = Any()
    private var path: File? = null

    fun set(file: File) {
        synchronized(lock) { path = file }
        Logger.i("ReferenceAudioStore.set: ${file.absolutePath} (exists=${file.exists()}, len=${if (file.exists()) file.length() else -1})")
    }

    fun get(): File? {
        val p = synchronized(lock) { path }
        Logger.d("ReferenceAudioStore.get: ${p?.absolutePath ?: "<null>"}")
        return p
    }

    fun clear() {
        synchronized(lock) { path = null }
        Logger.i("ReferenceAudioStore.clear")
    }
}
