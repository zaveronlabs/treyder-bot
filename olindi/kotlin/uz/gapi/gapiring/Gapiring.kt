package uz.gapi.gapiring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.Closeable
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.max

/**
 * Gapiring Edge on the phone: Uzbek text-to-speech with the model inside the library, no network.
 *
 *     val tts = Gapiring.create(context)                      // off the main thread: unpacks the model once (117 MB)
 *     tts.play("Assalomu alaykum! Namuna kompaniyasining virtual yordamchisiman, sizga qanday yordam bera olaman?", voice = "f1", role = "assistant", manner = "warm")
 *
 * [play] returns at once and speaks on a worker thread; [stream] and [speak] run on the calling thread.
 */
class Gapiring private constructor(private val engine: Engine) : Closeable {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "gapiring").apply { isDaemon = true } }
    @Volatile private var generation = 0

    val sampleRate: Int get() = engine.sampleRate

    /** 24 kHz mono float chunks as they are made; return false from [onChunk] to stop. Blocks: call off the main thread.
     *  [manner]: neutral when left out; for the narrator the genre (book, article, news, tale), book when left out.
     *  One optional mark at a time: [pace] "slow" or "fast"; [serious] for the narrator's article and news;
     *  [hesitant] for the lively assistant with small hesitations. See [Speech.ROLE_MANNERS], [Speech.PACE_MANNERS]. */
    fun stream(text: String, voice: String = "f1", role: String = "assistant", manner: String? = null, seed: Int = 1,
               pace: String? = null, serious: Boolean = false, hesitant: Boolean = false, onChunk: (FloatArray) -> Boolean) {
        val style = Speech.style(role, manner, pace, serious, hesitant)
        synchronized(engine) { engine.stream(text, voice, style, seed, onChunk = onChunk) }
    }

    /** The whole line as one array. Blocks: call off the main thread. */
    fun speak(text: String, voice: String = "f1", role: String = "assistant", manner: String? = null, seed: Int = 1,
              pace: String? = null, serious: Boolean = false, hesitant: Boolean = false): FloatArray {
        val style = Speech.style(role, manner, pace, serious, hesitant)
        return synchronized(engine) { engine.speak(text, voice, style, seed) }
    }

    /** Speaks the line through the device's audio output as it is made. A new call waits for the line before it;
     *  [stop] drops what is playing and what waits. */
    fun play(text: String, voice: String = "f1", role: String = "assistant", manner: String? = null, seed: Int = 1,
             pace: String? = null, serious: Boolean = false, hesitant: Boolean = false, onDone: (() -> Unit)? = null) {
        Speech.style(role, manner, pace, serious, hesitant)   // a wrong name fails here, not on the worker thread
        val mine = generation
        worker.execute {
            if (mine != generation) return@execute
            val format = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            val size = max(AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT), sampleRate * 4 / 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(format).setBufferSizeInBytes(size).setTransferMode(AudioTrack.MODE_STREAM).build()
            var written = 0
            try {
                track.play()
                stream(text, voice, role, manner, seed, pace, serious, hesitant) { chunk ->
                    if (mine == generation) { track.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING); written += chunk.size }
                    mine == generation
                }
                if (mine == generation) {
                    // what is still in the buffer plays out after stop(); stop() also resets the head position, so the
                    // rest is timed from the position read before it (writes block, so it is at most the buffer)
                    val left = (written - track.playbackHeadPosition).coerceIn(0, written)
                    track.stop()
                    val deadline = System.currentTimeMillis() + 1000L * left / sampleRate + 60
                    while (mine == generation && System.currentTimeMillis() < deadline) Thread.sleep(20)
                }
            } finally {
                track.release()
                onDone?.invoke()
            }
        }
    }

    /** Stops the line that is playing and drops the ones that wait. */
    fun stop() { generation++ }

    override fun close() {
        stop()
        worker.shutdown()
        synchronized(engine) { engine.close() }
    }

    companion object {
        const val VERSION = "0.2.0"

        /** Loads the model that ships inside the library. The first call copies it from the app's assets to the app's
         *  storage (about 117 MB, a few seconds); call it off the main thread. */
        fun create(context: Context, threads: Int = 2): Gapiring {
            // Newer ONNX Runtime builds send usage events to Microsoft unless this is set before the library loads
            // (1.23.2, the version this library asks for, has none); a value the app set is left alone.
            try { android.system.Os.setenv("ORT_DISABLE_TELEMETRY", "1", false) } catch (_: Exception) {}
            return Gapiring(Engine(install(context.applicationContext), threads))
        }

        private fun install(context: Context): File {
            val dir = File(context.noBackupFilesDir, "gapiring/edge-$VERSION")
            val done = File(dir, ".complete")
            if (done.exists()) return dir
            dir.deleteRecursively()
            copy(context, "gapiring/edge", dir)
            done.writeText(VERSION)
            dir.parentFile?.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }   // models of older versions
            return dir
        }

        private fun copy(context: Context, asset: String, to: File) {
            val children = context.assets.list(asset).orEmpty()
            if (children.isEmpty()) {
                to.parentFile?.mkdirs()
                context.assets.open(asset).use { input -> to.outputStream().use { input.copyTo(it, 1 shl 20) } }
            } else {
                to.mkdirs()
                for (c in children) copy(context, "$asset/$c", File(to, c))
            }
        }
    }
}
