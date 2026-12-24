package uz.gapi.gapiring

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import org.json.JSONArray
import org.json.JSONObject

/** The generation loop over the four graphs in a model folder (bundle.json, tokenizer.json, *_int8.onnx, voices/).
 *  Plain JVM code: no Android classes. One line at a time (not thread-safe). */
class Engine(private val dir: File, threads: Int = 2) : Closeable {
    private class State(val input: String, val output: String, val dtype: String, val shape: LongArray, val ones: Boolean)

    private val env = OrtEnvironment.getEnvironment()
    private val meta = JSONObject(File(dir, "bundle.json").readText())
    private val tokenizer = Tokenizer(JSONObject(File(dir, "tokenizer.json").readText()))
    private val textCond: OrtSession
    private val main: OrtSession
    private val flow: OrtSession
    private val decoder: OrtSession
    private val ldim = meta.getInt("latent_dim")
    private val dim = meta.getInt("conditioning_dim")
    private val lmStates = manifest(meta.getJSONArray("flow_lm_state_manifest"))
    private val mimiStates = manifest(meta.getJSONArray("mimi_state_manifest"))
    private val voiceStates = HashMap<String, OrtSession.Result>()
    val sampleRate: Int = meta.getInt("sample_rate")

    init {
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(threads)
            setInterOpNumThreads(1)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        fun session(name: String) = env.createSession(File(dir, "${name}_int8.onnx").path, opts)
        textCond = session("text_conditioner")
        main = session("flow_lm_main")
        flow = session("flow_lm_flow")
        decoder = session("mimi_decoder")
    }

    private fun manifest(a: JSONArray) = (0 until a.length()).map { a.getJSONObject(it) }.map { m ->
        val shape = m.getJSONArray("shape")
        State(m.getString("input_name"), m.getString("output_name"), m.getString("dtype"),
            LongArray(shape.length()) { shape.getLong(it) }, m.optString("fill") == "ones")
    }

    private fun floats(data: FloatArray, vararg shape: Long) = OnnxTensor.createTensor(env, FloatBuffer.wrap(data), shape)

    private fun initial(states: List<State>): List<OnnxTensor> = states.map { s ->
        val size = s.shape.fold(1L) { a, b -> a * b }.toInt()
        when (s.dtype) {
            "int64" -> OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(size)), s.shape)
            "bool" -> OnnxTensor.createTensor(env, ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { b ->
                repeat(size) { b.put((if (s.ones) 1 else 0).toByte()) }; b.rewind() }, s.shape, OnnxJavaType.BOOL)
            else -> floats(FloatArray(size) { if (s.ones) 1f else 0f }, *s.shape)
        }
    }

    /** One step of the backbone: the result holds "conditioning", "eos_logit" and the next states. */
    private fun step(sequence: OnnxTensor, text: OnnxTensor, states: List<OnnxTensor>): OrtSession.Result {
        val feed = HashMap<String, OnnxTensor>()
        feed["sequence"] = sequence
        feed["text_embeddings"] = text
        lmStates.forEachIndexed { i, s -> feed[s.input] = states[i] }
        return main.run(feed)
    }

    private fun states(result: OrtSession.Result, manifest: List<State>) = manifest.map { result.get(it.output).get() as OnnxTensor }

    private fun voice(voice: String): List<OnnxTensor> {
        val result = voiceStates.getOrPut(voice) {
            val file = File(dir, "voices/$voice.bin")
            require(file.exists()) { "voice $voice: choose from ${Speech.VOICES}" }
            val shape = meta.getJSONObject("voice_shapes").getJSONArray(voice)
            val data = FloatArray((file.length() / 4).toInt())
            ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(data)
            val init = initial(lmStates)
            floats(data, *LongArray(shape.length()) { shape.getLong(it) }).use { emb ->
                floats(FloatArray(0), 1, 0, ldim.toLong()).use { empty -> step(empty, emb, init).also { init.forEach(OnnxTensor::close) } }
            }
        }
        return states(result, lmStates)
    }

    /** The token ids the model reads for a line. */
    fun tokens(text: String, style: Speech.Style = Speech.style()): IntArray =
        tokenizer.encode(Speech.full(text, style.tags))

    /** Calls [onChunk] with 24 kHz mono float audio as it is made: the first chunk after one frame (80 ms), then every
     *  [chunkFrames] frames. A text of any length: a longer one is spoken piece by piece ([Speech.splitText]), [pause]
     *  seconds of silence apart. Return false from [onChunk] to stop. */
    fun stream(text: String, voice: String = "f1", style: Speech.Style = Speech.style(), seed: Int = 1,
               chunkFrames: Int = 3, pause: Double = 0.25, onChunk: (FloatArray) -> Boolean) {
        val gap = (pause * sampleRate).toInt()
        for ((i, piece) in Speech.splitText(text, style.limit, style.hard).withIndex()) {
            if (i > 0 && gap > 0 && !onChunk(FloatArray(gap))) return
            if (!line(piece, voice, style, seed, chunkFrames, onChunk)) return
        }
    }

    /** One sentence or a short paragraph; false if [onChunk] stopped it. */
    private fun line(text: String, voice: String, style: Speech.Style, seed: Int, chunkFrames: Int,
                     onChunk: (FloatArray) -> Boolean): Boolean {
        val rand = Mulberry32(seed)
        val std = sqrt(meta.getDouble("temperature"))
        val ids = tokens(text, style)
        val maxGen = ((ids.size / meta.getDouble("tokens_per_second_estimate") + meta.getDouble("gen_seconds_padding")) * meta.getDouble("frame_rate")).toInt()
        val after = (if (Speech.words(text) <= 4) 3 else 1) + 2
        val eosThreshold = meta.getDouble("eos_threshold")
        val minFrames = meta.getInt("min_frames_before_eos")
        val fade = meta.getInt("fade_in_samples")

        var lm: OrtSession.Result = OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(ids.size) { ids[it].toLong() }), longArrayOf(1, ids.size.toLong())).use { tokenIds ->
            textCond.run(mapOf("token_ids" to tokenIds)).use { cond ->
                floats(FloatArray(0), 1, 0, ldim.toLong()).use { empty -> step(empty, cond.get("text_embeddings").get() as OnnxTensor, voice(voice)) }
            }
        }
        var mimi: OrtSession.Result? = null
        var mimiState = initial(mimiStates)
        val emptyText = floats(FloatArray(0), 1, 0, dim.toLong())
        val s0 = floats(floatArrayOf(0f), 1, 1)
        val s1 = floats(floatArrayOf(1f), 1, 1)
        var latent = FloatArray(ldim) { Float.NaN }
        val pending = ArrayList<FloatArray>()
        var eosStep = -1
        var first = true

        fun decode(): FloatArray {
            val data = FloatArray(pending.size * ldim)
            pending.forEachIndexed { i, l -> l.copyInto(data, i * ldim) }
            val feed = HashMap<String, OnnxTensor>()
            val lat = floats(data, 1, pending.size.toLong(), ldim.toLong())
            feed["latent"] = lat
            mimiStates.forEachIndexed { i, s -> feed[s.input] = mimiState[i] }
            val out = decoder.run(feed)
            lat.close()
            if (mimi == null) mimiState.forEach(OnnxTensor::close) else mimi!!.close()
            mimi = out
            mimiState = states(out, mimiStates)
            val buf = (out.get("audio").get() as OnnxTensor).floatBuffer
            val audio = FloatArray(buf.remaining()).also { buf.get(it) }
            if (first) {
                for (i in 0 until min(fade, audio.size)) audio[i] *= i.toFloat() / fade
                first = false
            }
            pending.clear()
            return audio
        }

        try {
            var go = true
            var step = 0
            while (go && step < maxGen) {
                val next = floats(latent, 1, 1, ldim.toLong()).use { seq -> step(seq, emptyText, states(lm, lmStates)) }
                lm.close()
                lm = next
                val eos = (lm.get("eos_logit").get() as OnnxTensor).floatBuffer.get(0)
                if (eos > eosThreshold && eosStep == -1 && step >= minFrames) eosStep = step
                if (eosStep != -1 && step >= eosStep + after) break
                val noise = FloatArray(ldim)
                var i = 0
                while (i < ldim) {   // Box-Muller pairs
                    val u = max(rand.next(), 1e-12)
                    val v = rand.next()
                    val r = sqrt(-2 * ln(u)) * std
                    noise[i] = (r * cos(2 * PI * v)).toFloat()
                    if (i + 1 < ldim) noise[i + 1] = (r * sin(2 * PI * v)).toFloat()
                    i += 2
                }
                val dir = floats(noise, 1, ldim.toLong()).use { x ->
                    flow.run(mapOf("c" to (lm.get("conditioning").get() as OnnxTensor), "s" to s0, "t" to s1, "x" to x)).use { out ->
                        val b = (out.get("flow_dir").get() as OnnxTensor).floatBuffer
                        FloatArray(ldim).also { b.get(it) }
                    }
                }
                latent = FloatArray(ldim) { noise[it] + dir[it] }
                pending.add(latent)
                if (first || pending.size >= chunkFrames) go = onChunk(decode())
                step++
            }
            if (go && pending.isNotEmpty()) go = onChunk(decode())
            return go
        } finally {
            lm.close()
            if (mimi == null) mimiState.forEach(OnnxTensor::close) else mimi!!.close()
            emptyText.close(); s0.close(); s1.close()
        }
    }

    /** The whole line as one array. */
    fun speak(text: String, voice: String = "f1", style: Speech.Style = Speech.style(), seed: Int = 1): FloatArray {
        val parts = ArrayList<FloatArray>()
        stream(text, voice, style, seed) { parts.add(it) }
        val out = FloatArray(parts.sumOf { it.size })
        var o = 0
        for (p in parts) { p.copyInto(out, o); o += p.size }
        return out
    }

    override fun close() {
        voiceStates.values.forEach { it.close() }
        listOf(textCond, main, flow, decoder).forEach { it.close() }
    }
}

/** The random generator the other Gapiring runtimes use (the same numbers for a seed; the takes still differ a little
 *  between platforms, whose arithmetic differs). */
class Mulberry32(private var seed: Int) {
    fun next(): Double {
        seed += 0x6D2B79F5
        var t = (seed xor (seed ushr 15)) * (1 or seed)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296.0
    }
}
