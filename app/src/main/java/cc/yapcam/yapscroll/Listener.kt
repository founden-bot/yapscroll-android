package cc.yapcam.yapscroll

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import kotlin.concurrent.thread
import kotlin.concurrent.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Tells someone speaking from the room around them, by loudness alone. */
class Voice {
    private var floor = 0.004
    private var last = 0L
    fun hears(level: Double, now: Long): Boolean {
        // The room's own sound is the quietest of the last while; a voice stands clear above it.
        floor = if (level < floor) level * 0.5 + floor * 0.5 else min(0.03, floor * 1.004)
        if (level > max(0.006, floor * 3.2)) last = now
        return last > 0 && now - last < 450
    }
}

/**
 * Listens to the reader on the phone itself. With the language's speech files it says which words it hears; without
 * them it says only whether someone is speaking, so the script can still move at the reader's speed and wait in a pause.
 * No sound and no words are kept or sent anywhere.
 */
class Listener(private val folder: File?, private val events: Events) {
    interface Events {
        /** From here on the words lead. */
        fun listening()
        /** [words]: everything heard in this utterance so far. */
        fun heard(words: String, utterance: String)
        fun speaking(now: Boolean)
        /** The phone hears slower than the reader speaks, or could not start: only [speaking] follows from here on. */
        fun withoutWords(why: Why)
        fun closed()
    }
    enum class Why { SLOW, FAILED }

    /** Where the sound comes from; tests put a recording here. */
    interface Sound { fun open(): Boolean; fun read(into: ShortArray): Int; fun close() }

    @Volatile private var running = true
    private val main = Handler(Looper.getMainLooper())
    private val worker = thread(name = "listener") { runCatching { run() }.onFailure { android.util.Log.e(TAG, "listening stopped", it); say { closed() } } }

    private fun say(what: Events.() -> Unit) { main.post { if (running) events.what() } }

    fun stop() { running = false }

    private fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val sound = source()
        if (!sound.open()) { say { closed() }; return }
        val queue = java.util.concurrent.LinkedBlockingQueue<FloatArray>(200)
        // Getting ready to hear words can take a few seconds; the microphone is already open, so nothing said is lost: it is caught up right after.
        val ear = folder?.let { dir -> thread(name = "ear") { runCatching { ready(dir) { hear(it, queue) } }.onFailure { android.util.Log.e(TAG, "speech files", it); say { withoutWords(Why.FAILED) } } } }
        val samples = ShortArray(RATE / 10)
        val ears = Voice()
        var speaking = false
        var spoken = false
        try {
            while (running) {
                val n = sound.read(samples)
                if (n <= 0) { if (n < 0) { say { closed() }; break } else continue }
                val part = FloatArray(n) { samples[it] / 32768f }
                var sum = 0.0
                for (x in part) sum += x * x
                val voice = ears.hears(sqrt(sum / n), SystemClock.elapsedRealtime())
                if (voice != speaking) { speaking = voice; say { speaking(voice) } }
                if (ear != null) {
                    // Until the first word there is nothing to catch up with but the last second.
                    if (voice) spoken = true
                    if (!spoken) while (queue.size > 9) queue.poll()
                    queue.offer(part)
                }
            }
        } finally {
            running = false
            sound.close()
        }
    }

    private fun hear(recognizer: OnlineRecognizer, queue: java.util.concurrent.LinkedBlockingQueue<FloatArray>) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY)
        val stream = recognizer.createStream("")
        say { listening() }
        val session = System.nanoTime().toString(36)
        var utterance = 0
        var text = ""
        var late = 0
        var busy = 0.0
        var heard = 0.0
        try {
            while (running) {
                val part = queue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                val began = System.nanoTime()
                stream.acceptWaveform(part, RATE)
                while (running && recognizer.isReady(stream)) recognizer.decode(stream)
                val now = recognizer.getResult(stream).text.trim()
                if (now != text) { text = now; if (now.isNotEmpty()) { val id = "$session.$utterance"; say { heard(now, id) } } }
                if (recognizer.isEndpoint(stream)) { recognizer.reset(stream); utterance++; text = "" }
                busy += (System.nanoTime() - began) / 1e9
                heard += part.size / RATE.toDouble()
                if (heard >= 8) {
                    if (BuildConfig.DEBUG) android.util.Log.i(TAG, "hearing takes %.2f of real time, %.1f s behind".format(busy / heard, queue.size / 10f))
                    // A phone that hears slower than people speak falls behind further with every sentence; once can be a phone that was busy.
                    if (busy < heard * 0.9 || queue.size < 20) late = 0
                    else if (++late == 2) { say { withoutWords(Why.SLOW) }; return }
                    busy = 0.0; heard = 0.0
                }
            }
        } finally { stream.release() }
    }

    companion object {
        const val RATE = 16000
        const val TAG = "YapScroll"
        /** Tests replace the microphone. */
        var source: () -> Sound = { Microphone() }

        private val lock = java.util.concurrent.locks.ReentrantLock()
        private var kept: Pair<File, OnlineRecognizer>? = null

        /** One recognizer at a time, kept between two readings so the second one starts at once. */
        private fun ready(dir: File, use: (OnlineRecognizer) -> Unit) = lock.withLock {
            if (kept?.first != dir) {
                kept?.second?.release(); kept = null
                val began = SystemClock.elapsedRealtime()
                kept = dir to guarded(dir) { recognizerFor(dir) }
                android.util.Log.i(TAG, "ready to hear words after ${SystemClock.elapsedRealtime() - began} ms")
            }
            use(kept!!.second)
        }

        /**
         * The speech library is not ours, and a phone it falls over on takes the whole app down with it, at every start.
         * A file marks that it is starting; two starts that never came to an end, and this version leaves it alone there:
         * the text then moves by loudness. An update tries again.
         */
        internal fun <T> guarded(dir: File, start: () -> T): T {
            val mark = File(dir, "starting-${BuildConfig.VERSION_CODE}")
            val before = if (mark.exists()) mark.readText().toIntOrNull() ?: 1 else 0
            if (before >= 2) error("the speech library stopped this app twice")
            mark.writeText("${before + 1}")
            return start().also { mark.delete() }
        }

        /** Reads the speech files before the first word is spoken. */
        fun prepare(dir: File) { thread(name = "prepare") { runCatching { ready(dir) { } }.onFailure { android.util.Log.e(TAG, "speech files", it) } } }

        /** Gives the memory back when the app leaves the screen. */
        fun letGo() { thread(name = "let go") { lock.withLock { kept?.second?.release(); kept = null } } }

        private fun recognizerFor(dir: File): OnlineRecognizer {
            fun part(name: String) = File(dir, name).path
            val config = OnlineRecognizerConfig()
            config.modelConfig = OnlineModelConfig().apply {
                transducer = OnlineTransducerModelConfig().apply { encoder = part("encoder.onnx"); decoder = part("decoder.onnx"); joiner = part("joiner.onnx") }
                tokens = part("tokens.txt")
                numThreads = 2
                provider = "cpu"
                debug = false
            }
            config.endpointConfig = EndpointConfig().apply { rule1 = EndpointRule(false, 2.4f, 0f); rule2 = EndpointRule(true, 1.0f, 0f); rule3 = EndpointRule(false, 0f, 20f) }
            config.enableEndpoint = true
            config.decodingMethod = "greedy_search"
            return OnlineRecognizer(null, config)
        }
    }

    private class Microphone : Sound {
        private var record: AudioRecord? = null
        @SuppressLint("MissingPermission")
        override fun open(): Boolean = runCatching {
            val least = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val r = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(least, RATE))
            record = r
            if (r.state != AudioRecord.STATE_INITIALIZED) false else { r.startRecording(); r.recordingState == AudioRecord.RECORDSTATE_RECORDING }
        }.getOrDefault(false)
        override fun read(into: ShortArray): Int = record?.read(into, 0, into.size) ?: -1
        override fun close() { runCatching { record?.stop() }; record?.release(); record = null }
    }
}
