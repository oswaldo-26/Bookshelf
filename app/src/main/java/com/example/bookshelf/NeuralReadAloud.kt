package com.example.bookshelf

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

sealed interface VoicePackState {
    data object NotInstalled : VoicePackState
    data class Downloading(val progress: Int) : VoicePackState
    data object Extracting : VoicePackState
    data class Installed(val sizeMb: Int) : VoicePackState
    data class Failed(val message: String) : VoicePackState
}

enum class ReadAloudPlaybackState {
    Stopped, Preparing, Playing, Paused
}

object VoicePackManager {
    const val VOICE_ID = "vits-piper-en_US-lessac-medium"
    private const val MODEL_FILENAME = "en_US-lessac-medium.onnx"
    private const val VOICE_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-en_US-lessac-medium.tar.bz2"

    fun voiceDir(context: Context): File = File(File(context.filesDir, "voices"), VOICE_ID)
    fun modelFile(context: Context): File = File(voiceDir(context), MODEL_FILENAME)
    fun tokensFile(context: Context): File = File(voiceDir(context), "tokens.txt")
    fun dataDir(context: Context): File = File(voiceDir(context), "espeak-ng-data")

    fun isInstalled(context: Context): Boolean =
        modelFile(context).let { it.exists() && it.length() > 1_000_000L } &&
            tokensFile(context).exists() &&
            dataDir(context).exists()

    fun currentState(context: Context): VoicePackState {
        if (!isInstalled(context)) return VoicePackState.NotInstalled
        val bytes = voiceDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return VoicePackState.Installed((bytes / (1024 * 1024)).toInt().coerceAtLeast(1))
    }

    fun deleteVoicePack(context: Context) {
        voiceDir(context).deleteRecursively()
    }

    suspend fun downloadAndInstall(
        context: Context,
        onState: (VoicePackState) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val archive = File(context.cacheDir, "$VOICE_ID.tar.bz2")
        val targetRoot = File(context.filesDir, "voices").apply { mkdirs() }
        val finalDir = voiceDir(context)
        try {
            onState(VoicePackState.Downloading(0))
            val conn = (URL(VOICE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Bookshelf-Android")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    onState(VoicePackState.Failed("Download failed (${conn.responseCode})"))
                    return@withContext false
                }
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(archive).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        var lastPct = -1
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            copied += count
                            if (total > 0) {
                                val pct = ((copied * 100) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onState(VoicePackState.Downloading(pct))
                                }
                            }
                        }
                        output.fd.sync()
                    }
                }
            } finally {
                conn.disconnect()
            }

            onState(VoicePackState.Extracting)
            if (finalDir.exists()) finalDir.deleteRecursively()
            val canonicalRoot = targetRoot.canonicalFile

            FileInputStream(archive).use { fis ->
                BufferedInputStream(fis).use { bis ->
                    BZip2CompressorInputStream(bis, true).use { bzis ->
                        TarArchiveInputStream(bzis).use { tis ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val entry = tis.nextEntry ?: break
                                val outFile = File(targetRoot, entry.name).canonicalFile
                                if (!outFile.path.startsWith(canonicalRoot.path + File.separator)) {
                                    continue
                                }
                                if (entry.isDirectory) {
                                    outFile.mkdirs()
                                } else {
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { out ->
                                        while (true) {
                                            val n = tis.read(buffer)
                                            if (n < 0) break
                                            out.write(buffer, 0, n)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            archive.delete()

            if (!isInstalled(context)) {
                finalDir.deleteRecursively()
                onState(VoicePackState.Failed("Voice files incomplete after extract"))
                return@withContext false
            }
            onState(currentState(context))
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            archive.delete()
            onState(VoicePackState.Failed(e.message?.take(80) ?: "Could not install voice pack"))
            false
        }
    }
}

class PdfPageTextReader(private val file: File) {
    @Volatile
    private var document: PDDocument? = null
    private val lock = Any()

    suspend fun getPageText(pageIndex: Int): String = withContext(Dispatchers.IO) {
        runCatching {
            synchronized(lock) {
                val doc = document ?: PDDocument.load(file).also { document = it }
                val pageNumber = (pageIndex + 1).coerceIn(1, doc.numberOfPages.coerceAtLeast(1))
                val stripper = PDFTextStripper().apply {
                    startPage = pageNumber
                    endPage = pageNumber
                    sortByPosition = false
                }
                stripper.getText(doc)
                    .replace(Regex("-\r?\n"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }
        }.getOrDefault("")
    }

    fun close() {
        synchronized(lock) {
            runCatching { document?.close() }
            document = null
        }
    }
}

suspend fun extractPdfPageText(file: File, pageIndex: Int): String =
    PdfPageTextReader(file).let { reader ->
        try { reader.getPageText(pageIndex) } finally { reader.close() }
    }

private fun splitIntoSentences(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val sentences = mutableListOf<String>()
    val regex = Regex("(?<=[.!?])\\s+")
    var buffer = StringBuilder()
    for (part in text.split(regex)) {
        val clean = part.trim()
        if (clean.isEmpty()) continue
        // Keep the very first chunk short so speech starts almost immediately!
        if (sentences.isEmpty()) {
            if (clean.length > 110) {
                val commaSplit = clean.indexOf(',', 40).takeIf { it in 40..110 } ?: -1
                if (commaSplit > 0) {
                    sentences += clean.substring(0, commaSplit + 1).trim()
                    sentences += clean.substring(commaSplit + 1).trim()
                } else {
                    sentences += clean
                }
            } else {
                sentences += clean
            }
            continue
        }
        if (buffer.isNotEmpty() && buffer.length + clean.length > 220) {
            sentences += buffer.toString()
            buffer = StringBuilder()
        }
        if (buffer.isNotEmpty()) buffer.append(' ')
        buffer.append(clean)
        if (buffer.length >= 80) {
            sentences += buffer.toString()
            buffer = StringBuilder()
        }
    }
    if (buffer.isNotEmpty()) sentences += buffer.toString()
    return sentences
}

class NeuralTtsPlayer(private val context: Context) {
    private var tts: OfflineTts? = null
    private val audioTrackRef = AtomicReference<AudioTrack?>(null)
    private var playJob: Job? = null
    private val paused = AtomicBoolean(false)
    private val stopped = AtomicBoolean(true)

    @Volatile
    var speed: Float = 1.0f

    fun warmupAsync(scope: CoroutineScope) {
        if (tts != null || !VoicePackManager.isInstalled(context)) return
        scope.launch(Dispatchers.IO) { ensureEngine() }
    }

    @Synchronized
    private fun ensureEngine(): Pair<OfflineTts?, String?> {
        tts?.let { return it to null }
        if (!VoicePackManager.isInstalled(context)) return null to "Voice pack not installed"
        return try {
            val vitsConfig = OfflineTtsVitsModelConfig(
                model = VoicePackManager.modelFile(context).absolutePath,
                tokens = VoicePackManager.tokensFile(context).absolutePath,
                dataDir = VoicePackManager.dataDir(context).absolutePath,
                noiseScale = 0.667f,
                noiseScaleW = 0.8f,
                lengthScale = 1.0f
            )
            val modelConfig = OfflineTtsModelConfig(
                vits = vitsConfig,
                numThreads = 2,
                debug = false,
                provider = "cpu"
            )
            val config = OfflineTtsConfig(model = modelConfig)
            val engine = OfflineTts(assetManager = null, config = config)
            tts = engine
            engine to null
        } catch (t: Throwable) {
            null to (t.message?.take(120) ?: t::class.java.simpleName)
        }
    }

    fun playText(
        scope: CoroutineScope,
        text: String,
        onState: (ReadAloudPlaybackState) -> Unit,
        onProgress: (String) -> Unit,
        onError: (String) -> Unit,
        onFinished: () -> Unit
    ) {
        stop()
        val sentences = splitIntoSentences(text)
        if (sentences.isEmpty()) {
            onError("No speakable text found on this page")
            onState(ReadAloudPlaybackState.Stopped)
            return
        }
        stopped.set(false)
        paused.set(false)
        onState(ReadAloudPlaybackState.Preparing)
        onProgress("Loading neural voice…")

        playJob = scope.launch(Dispatchers.IO) {
            try {
                val (engine, initError) = ensureEngine()
                if (engine == null) {
                    withContext(Dispatchers.Main) {
                        onError("Voice engine error: ${initError ?: "unknown"}")
                        onState(ReadAloudPlaybackState.Stopped)
                    }
                    return@launch
                }
                val sampleRate = engine.sampleRate().takeIf { it > 0 } ?: 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrackRef.set(track)
                track.play()
                var spokeAnyAudio = false

                for ((index, sentence) in sentences.withIndex()) {
                    if (stopped.get()) break
                    while (paused.get() && !stopped.get()) {
                        Thread.sleep(80)
                    }
                    if (stopped.get()) break

                    withContext(Dispatchers.Main) {
                        onProgress("Part ${index + 1}/${sentences.size}")
                    }
                    val audio = engine.generate(text = sentence, sid = 0, speed = speed)
                    val samples = audio.samples
                    if (samples.isEmpty()) continue
                    if (!spokeAnyAudio) {
                        spokeAnyAudio = true
                        withContext(Dispatchers.Main) {
                            onState(ReadAloudPlaybackState.Playing)
                        }
                    }
                    val pcm = ShortArray(samples.size) { i ->
                        (samples[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    var offset = 0
                    val chunk = 4096
                    while (offset < pcm.size && !stopped.get()) {
                        while (paused.get() && !stopped.get()) {
                            Thread.sleep(80)
                        }
                        if (stopped.get()) break
                        val len = minOf(chunk, pcm.size - offset)
                        track.write(pcm, offset, len)
                        offset += len
                    }
                }
                if (!stopped.get()) {
                    withContext(Dispatchers.Main) {
                        onState(ReadAloudPlaybackState.Stopped)
                        if (spokeAnyAudio) {
                            onFinished()
                        } else {
                            onError("Generated empty audio for this page")
                        }
                    }
                }
            } catch (_: CancellationException) {
                // ignored
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    onError("Playback error: ${t.message?.take(120) ?: t::class.java.simpleName}")
                    onState(ReadAloudPlaybackState.Stopped)
                }
            } finally {
                releaseTrack()
            }
        }
    }

    fun togglePause(onState: (ReadAloudPlaybackState) -> Unit) {
        if (stopped.get()) return
        val next = !paused.get()
        paused.set(next)
        runCatching {
            audioTrackRef.get()?.let { if (next) it.pause() else it.play() }
        }
        onState(if (next) ReadAloudPlaybackState.Paused else ReadAloudPlaybackState.Playing)
    }

    fun stop() {
        stopped.set(true)
        paused.set(false)
        playJob?.cancel()
        playJob = null
        releaseTrack()
    }

    fun release() {
        stop()
        runCatching { tts?.release() }
        tts = null
    }

    private fun releaseTrack() {
        val track = audioTrackRef.getAndSet(null) ?: return
        runCatching {
            track.pause()
            track.flush()
            track.stop()
            track.release()
        }
    }
}
