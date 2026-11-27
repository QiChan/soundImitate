package com.soundimitate.local

import com.soundimitate.data.model.VoiceProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream

class ServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sine(rate: Int, seconds: Double, freq: Double = 440.0): WavCodec.Pcm {
        val n = (rate * seconds).toInt()
        val samples = FloatArray(n) { Math.sin(2.0 * Math.PI * freq * it / rate).toFloat() * 0.5f }
        return WavCodec.Pcm(samples, rate, 1)
    }

    private fun writeWav(file: File, pcm: WavCodec.Pcm) {
        file.outputStream().use { out -> WavCodec.write(out, pcm) }
    }

    @Test
    fun `cloneVoice extracts metadata and embedding file`() = runBlocking {
        val wav = File(tempFolder.root, "ref.wav")
        writeWav(wav, sine(16000, 0.25))

        val engine = OmniVoiceEngine()
        engine.loadModel("fake-model")

        val result = VoiceCloneService(engine).cloneVoice(wav, "test-voice")

        assertTrue(result.isSuccess)
        val profile = result.getOrThrow()
        assertEquals("test-voice", profile.name)
        assertEquals("cloned", profile.category)
        assertEquals(16000, profile.sampleRate)
        assertEquals(0.25, profile.duration, 0.01)
        assertNotNull(profile.embeddingPath)
        assertTrue(File(profile.embeddingPath!!).exists())
        // 16 floats * 4 bytes
        assertEquals(16 * 4, File(profile.embeddingPath!!).length())
    }

    @Test
    fun `cloneVoice fails when file missing`() = runBlocking {
        val engine = OmniVoiceEngine()
        engine.loadModel("fake-model")
        val result = VoiceCloneService(engine).cloneVoice(File(tempFolder.root, "missing.wav"), "x")
        assertTrue(result.isFailure)
    }

    @Test
    fun `previewVoice exports a readable trimmed wav`() = runBlocking {
        val wav = File(tempFolder.root, "ref.wav")
        writeWav(wav, sine(16000, 1.0))

        val engine = OmniVoiceEngine()
        engine.loadModel("fake-model")
        val clone = VoiceCloneService(engine)
        val profile = clone.cloneVoice(wav, "voice").getOrThrow()

        val preview = clone.previewVoice(profile, "hello", maxSeconds = 0.5)
        assertTrue(preview.isSuccess)
        val out = preview.getOrThrow()
        assertTrue(out.exists())
        val read = WavCodec.read(out.inputStream())
        assertNotNull(read)
        assertTrue(read!!.samples.size <= 16000 * 0.5 + 2)
        // preview must be smaller than the source
        assertTrue(read.samples.size < sine(16000, 1.0).samples.size)
    }

    @Test
    fun `previewVoice fails when reference missing`() {
        runBlocking {
            val engine = OmniVoiceEngine()
            engine.loadModel("fake-model")
            val profile = VoiceProfile(
                name = "ghost",
                audioPath = File(tempFolder.root, "missing.wav").absolutePath,
                category = "cloned",
                isLocal = true
            )
            val result = VoiceCloneService(engine).previewVoice(profile, "text")
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun `generateSpeech writes a valid wav file`() = runBlocking {
        val engine = OmniVoiceEngine()
        engine.loadModel("fake-model")
        val service = TTSService(engine)
        val profile = VoiceProfile(name = "v", audioPath = null, category = "cloned", isLocal = true)

        val out = File(tempFolder.root, "out.wav")
        val result = service.generateSpeech("Hello world", profile, out)

        assertTrue(result.isSuccess)
        assertTrue(out.exists())
        val read = WavCodec.read(out.inputStream())
        assertNotNull(read)
        assertTrue(read!!.samples.size > 0)
        assertEquals(TTSService.OUTPUT_SAMPLE_RATE, read.sampleRate)
    }

    @Test
    fun `generateSpeech fails on blank text`() = runBlocking {
        val engine = OmniVoiceEngine()
        engine.loadModel("fake-model")
        val service = TTSService(engine)
        val profile = VoiceProfile(name = "v", audioPath = null, category = "cloned", isLocal = true)
        val result = service.generateSpeech("   ", profile, File(tempFolder.root, "out.wav"))
        assertTrue(result.isFailure)
    }

    @Test
    fun `getSupportedLanguages covers ten languages`() {
        val engine = OmniVoiceEngine()
        val langs = TTSService(engine).getSupportedLanguages()
        assertEquals(10, langs.size)
        assertTrue(langs.contains("zh"))
    }
}
