package com.soundimitate.local

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File

import com.soundimitate.local.Logger

/**
 * Audio Recorder
 * Handles audio recording for voice cloning
 */
class AudioRecorder(private val context: android.content.Context) {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recordingFile: File? = null
    private var readerThread: Thread? = null
    
    companion object {
        private val SAMPLE_RATE = 16000
        private val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }
    
    /**
     * Start recording. Spawns a reader thread that streams PCM chunks into a
     * 16-bit little-endian WAV file via WavCodec.
     */
    fun startRecording(outputFile: File): Result<Unit> = runCatching {
        Logger.i("AudioRecorder.startRecording: output=${outputFile.absolutePath}")
        recordingFile = outputFile

        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        // getMinBufferSize may return -1 on unusual devices; fall back to a safe size.
        val bufferSize = if (minBuffer > 0) minBuffer else SAMPLE_RATE * 2 * 4  // 2 channels-worth, ~4 frames of audio
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )
        audioRecord = record
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            audioRecord = null
            throw IllegalStateException("AudioRecord failed to initialize (state=${record.state})")
        }
        try {
            record.startRecording()
        } catch (e: Throwable) {
            record.release()
            audioRecord = null
            throw IllegalStateException("startRecording failed: ${e.message}")
        }
        isRecording = true

        Logger.i("AudioRecorder: reader thread started (bufferSize=$bufferSize)")
        readerThread = Thread {
            val buffer = ShortArray(bufferSize / 2)
            val out = java.io.FileOutputStream(outputFile)
            val samples = java.util.ArrayList<Short>()
            while (isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: break
                if (read > 0) {
                    for (i in 0 until read) samples.add(buffer[i])
                }
            }
            Logger.i("AudioRecorder: reader loop ended (samples=${samples.size})")
            // Write final WAV from accumulated samples once recording stops.
            val pcmSamples = FloatArray(samples.size) { i -> samples[i] / Short.MAX_VALUE.toFloat() }
            WavCodec.write(out, WavCodec.Pcm(pcmSamples, SAMPLE_RATE, 1))
            out.close()
            Logger.i("AudioRecorder: WAV written to ${recordingFile?.absolutePath}")
        }
        readerThread?.start()
    }
    
    /**
     * Stop recording. Waits for the reader thread to flush the WAV file.
     */
    fun stopRecording(): Result<File> = runCatching {
        Logger.i("AudioRecorder.stopRecording")
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        readerThread?.join(5_000)
        readerThread = null
        Logger.i("AudioRecorder.stopRecording: completed path=${recordingFile?.absolutePath}")

        recordingFile ?: throw IllegalStateException("No recording file")
    }
    
    /**
     * Check if currently recording
     */
    fun isCurrentlyRecording(): Boolean = isRecording
    
    /**
     * Play the recorded audio
     */
    fun playRecording(file: File): Result<Unit> = runCatching {
        Logger.i("AudioRecorder.playRecording: ${file.absolutePath} (exists=${file.exists()})")
        if (!file.exists()) throw IllegalArgumentException("File missing: ${file.absolutePath}")
        val player = android.media.MediaPlayer()
        player.setOnCompletionListener { p -> p.release() }
        player.setOnErrorListener { p, _, _ -> p.release(); true }
        player.setDataSource(context, android.net.Uri.fromFile(file))
        player.prepare()
        player.start()
    }
    
    /**
     * Delete a recording
     */
    fun deleteRecording(file: File): Boolean {
        return file.delete()
    }
}
