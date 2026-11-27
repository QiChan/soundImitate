package com.soundimitate.local

import android.util.Log

/**
 * Central logger facade. All app logging goes through this file so the hilog
 * tag is consistent and filtering on the device is trivial:
 *
 *   hdc shell hilog -s soundimitate
 *
 * (or `hdc shell hilog | grep soundimitate` on older versions)
 */
object Logger {
    private const val TAG = "soundimitate"

    fun i(message: String) = log(Log.INFO, message)
    fun d(message: String) = log(Log.DEBUG, message)
    fun w(message: String) = log(Log.WARN, message)
    fun e(message: String, throwable: Throwable? = null) {
        log(Log.ERROR, if (throwable != null) "$message (${throwable.javaClass.simpleName}: ${throwable.message})" else message)
        throwable?.stackTrace?.take(5)?.forEach { log(Log.ERROR, "  at $it") }
    }

    private fun log(priority: Int, message: String) {
        try {
            when (priority) {
                Log.DEBUG -> Log.d(TAG, message)
                Log.INFO -> Log.i(TAG, message)
                Log.WARN -> Log.w(TAG, message)
                else -> Log.e(TAG, message)
            }
        } catch (_: Throwable) {
            // Non-Android host (JVM unit tests) or missing JNI — degrade quietly.
        }
    }
}
