package com.soundimitate.local

import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

import com.soundimitate.local.Logger

/**
 * Downloads the pinned OmniVoice GGUF model + codec from HuggingFace (Serveurperso/OmniVoice-GGUF)
 * into a local directory. The weights are ~650 MB and CC-BY-NC-4.0 licensed — see
 * native/omnivoice/README.md. The caller must confirm licence acceptance first.
 *
 * Files are stored as-is and verified (size check) after each download; partial
 * downloads are discarded.
 */
class ModelDownloader(
    private val modelsDir: File,
    private val revision: String = "017094167b5c9ed565a5076ac9b3b93c5ecf5c73",
    private val onProgress: (Double, String) -> Unit = { _, _ -> }
) {
    companion object {
        const val REPO = "Serveurperso/OmniVoice-GGUF"
        const val BASE = "omnivoice-base-Q4_K_M.gguf"
        const val TOKENIZER = "omnivoice-tokenizer-Q4_K_M.gguf"
        /** Expected sizes (bytes) for the Q4_K_M CPU pair; used as a minimum-size sanity check. */
        const val BASE_MIN_BYTES = 400L * 1000L * 1000L
        const val TOKENIZER_MIN_BYTES = 100L * 1000L * 1000L
        const val TOTAL_MIN_BYTES = BASE_MIN_BYTES + TOKENIZER_MIN_BYTES
    }

    fun modelFile() = File(modelsDir, BASE)
    fun tokenizerFile() = File(modelsDir, TOKENIZER)

    fun isModelReady(): Boolean {
        val base = modelFile(); val tok = tokenizerFile()
        return base.exists() && tok.exists() &&
            base.length() >= BASE_MIN_BYTES && tok.length() >= TOKENIZER_MIN_BYTES
    }

    /** Download the base and tokenizer pair if missing. Returns the model directory. */
    suspend fun ensureModel(): Result<File> = runCatching {
        Logger.i("ModelDownloader.ensureModel: dir=${modelsDir.absolutePath}")
        modelsDir.mkdirs()
        val base = modelFile()
        val tok = tokenizerFile()
        if (!base.exists() || base.length() < BASE_MIN_BYTES) {
            download(BASE, base) { frac, name -> onProgress(frac * 0.55, name) }
        }
        if (!tok.exists() || tok.length() < TOKENIZER_MIN_BYTES) {
            download(TOKENIZER, tok) { frac, name -> onProgress(0.55 + frac * 0.45, name) }
        }
        if (!isModelReady()) throw IllegalStateException("Model incomplete after download")
        Logger.i("ModelDownloader.ensureModel: ready (base=${modelFile().length()} bytes, tokenizer=${tokenizerFile().length()} bytes)")
        modelsDir
    }

    private fun download(filename: String, target: File, progress: (Double, String) -> Unit) {
        // huggingface.co can be unreachable from some networks (e.g. mainland China);
        // fall back to the hf-mirror.com reverse proxy on connect failure.
        val urls = listOf(
            "https://huggingface.co/$REPO/resolve/$revision/$filename",
            "https://hf-mirror.com/$REPO/resolve/$revision/$filename"
        )
        var lastError: Throwable? = null
        for (urlString in urls) {
            try {
                downloadFrom(URL(urlString), filename, target, progress)
                return
            } catch (e: Throwable) {
                lastError = e
                val tmp = File(target.parentFile, "${target.name}.partial")
                tmp.delete()
            }
        }
        throw lastError ?: IllegalStateException("Download failed for $filename")
    }

    private fun downloadFrom(url: URL, filename: String, target: File, progress: (Double, String) -> Unit) {
        Logger.i("ModelDownloader.downloadFrom: url=$url")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 30_000
            readTimeout = 120_000
            setRequestProperty("User-Agent", "SoundImitate/1.0 (Android; OmniVoice model download)")
            setRequestProperty("Accept", "*/*")
        }
        val total = conn.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
        val responseCode = conn.responseCode
        Logger.i("ModelDownloader.downloadFrom: HTTP $responseCode (total=$total)")
        if (responseCode != 200) {
            throw IllegalStateException("HTTP $responseCode for $filename")
        }
        var written = 0L
        val tmp = File(target.parentFile, "${target.name}.partial")
        try {
            FileOutputStreamShim(tmp).use { out ->
                conn.inputStream.use { input ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        out.write(buf, 0, read)
                        written += read
                        if (total > 0) progress(written.toDouble() / total, filename)
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        if (tmp.length() < 1024) {
            tmp.delete()
            throw IllegalStateException("Download of $filename produced only ${tmp.length()} bytes")
        }
        tmp.renameTo(target)
        Logger.i("ModelDownloader.downloadFrom: renamed partial -> ${target.absolutePath} (${target.length()} bytes)")
        progress(1.0, filename)
    }
}

private fun FileOutputStreamShim(file: File): java.io.OutputStream = file.outputStream()
