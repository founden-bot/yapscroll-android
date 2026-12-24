package cc.yapcam.yapscroll

import android.graphics.Typeface
import android.os.SystemClock
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.max

/** Where the reader is in one script, and the text as it is drawn: moved by the voice, by the clock, or by a finger. */
class Reader(val script: Script) : Listener.Events {
    enum class Hearing { OFF, OPENING, WORDS, SPEAKING_ONLY, CLOSED }

    val text = SpannableString(script.body.ifEmpty { " " })
    private val follower = Follower(script.body)
    val words get() = follower.size
    var wpm = 140f
    /** Dark edges around the letters, for a ground that shows what is behind it. */
    var shadow = false

    var running by mutableStateOf(false)
        private set
    var hearing by mutableStateOf(Hearing.OFF)
        private set
    var ended by mutableStateOf(false)
        private set
    var slow by mutableStateOf(false)
        private set
    /** The next word to say; the part behind the point is how far the clock is into it. */
    var place by mutableFloatStateOf(0f)
        private set
    /** Changes with every frame the text moved, so the drawing follows. */
    var frame by mutableIntStateOf(0)
        private set
    /** Whether the words heard, and not the clock, moved the text in this run. */
    var followed = false
        private set

    /** Whether the video went without sound for a moment in this run. */
    var silenced = false
        private set

    private var listener: Listener? = null
    private var video: Voice? = null
    private var speaking = false
    private var firstWords = 0L
    private var layout: StaticLayout? = null
    private val scroll = Scroll()
    private var lastFrame = 0L
    private var held = false
    private var shown = -1
    private val past = ForegroundColorSpan(0x73FFFFFF)

    fun layoutFor(width: Int, sizePx: Float): StaticLayout {
        layout?.let { if (it.width == width && it.paint.textSize == sizePx) return it }
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = sizePx; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); if (shadow) setShadowLayer(sizePx / 6, 0f, 0f, 0xE6000000.toInt()) }
        val made = StaticLayout.Builder.obtain(text, 0, text.length, paint, max(1, width)).setLineSpacing(0f, 1.22f).setIncludePad(false)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR).setAlignment(Layout.Alignment.ALIGN_NORMAL).setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).build()
        layout = made
        scroll.snap(target(made))
        frame++
        return made
    }

    val offset get() = scroll.value

    private fun charAt(place: Float): Int {
        if (follower.size == 0) return 0
        val i = place.toInt()
        if (i >= follower.size) return text.length
        val range = follower.ranges[i]
        return range.first + ((place - i) * (range.last - range.first + 1)).toInt()
    }

    /** The line being read, and how far into it, so the text glides instead of jumping line by line. */
    private fun target(layout: StaticLayout): Float {
        val at = charAt(place).coerceIn(0, text.length)
        val line = layout.getLineForOffset(at)
        val from = layout.getLineStart(line); val to = max(from + 1, layout.getLineEnd(line))
        val into = (at - from).toFloat() / (to - from)
        val top = layout.getLineTop(line).toFloat(); val next = layout.getLineBottom(line).toFloat()
        return top + (next - top) * into
    }

    fun step(nanos: Long) {
        val dt = if (lastFrame == 0L) 0.0 else ((nanos - lastFrame) / 1e9).coerceIn(0.0, 0.1)
        lastFrame = nanos
        val byClock = running && !held && !ended && (listener == null || (speaking && (hearing == Hearing.SPEAKING_ONLY || hearing == Hearing.OPENING)))
        if (byClock && words > 0) {
            // A long word takes longer to say than a short one.
            val i = place.toInt().coerceAtMost(words - 1)
            val length = follower.ranges[i].let { it.last - it.first + 1 }
            place = (place + wpm / 60f * dt.toFloat() * (6f / (length + 1.5f)).coerceIn(0.6f, 1.6f)).coerceAtMost(words.toFloat())
            if (place >= words) end()
        }
        val layout = layout ?: return
        val at = place.toInt()
        if (at != shown) {
            shown = at
            text.removeSpan(past)
            val to = if (at >= words) text.length else follower.ranges[at].first
            if (to > 0) text.setSpan(past, 0, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            frame++
        }
        if (held) return
        val target = target(layout)
        if (!scroll.settled(target)) { scroll.step(target, if (listener != null) 0.42 else 0.25, dt); frame++ }
    }

    private fun end() { if (!ended) { ended = true } }

    fun seek(to: Int) {
        follower.seek(to)
        place = follower.position.toFloat()
        ended = false
    }

    /** Where a take begins: at the first word, or where the reader put the script while it stood still. */
    var beginning = 0
        private set
    private fun put(at: Int) { seek(at); if (!running) beginning = at }

    fun top() = put(0)

    fun drag(by: Float) {
        val layout = layout ?: return
        held = true
        scroll.snap((scroll.value - by).coerceIn(0f, layout.height.toFloat()))
        frame++
    }

    fun dropped() {
        val layout = layout ?: return
        held = false
        val from = layout.getLineStart(layout.getLineForVertical(scroll.value.toInt()))
        put(follower.ranges.indexOfFirst { it.last >= from }.let { if (it < 0) max(0, words - 1) else it })
    }

    /** Back by some lines, for the button of a remote: what was missed is read once more. While it goes on, it goes on from there. */
    fun back(lines: Int) {
        val layout = layout ?: return
        val line = layout.getLineForOffset(charAt(place).coerceIn(0, text.length))
        val from = layout.getLineStart(max(0, line - lines))
        put(follower.ranges.indexOfFirst { it.last >= from }.coerceAtLeast(0))
    }

    /** @param ear null for a fixed speed; otherwise the folder of the language's speech files, or none yet. */
    fun start(ear: Ear?) {
        stop()
        if (ended || place >= words) seek(0)
        followed = false; slow = false; silenced = false; video = null; running = true; firstWords = 0
        if (ear != null) { hearing = if (ear.folder == null) Hearing.SPEAKING_ONLY else Hearing.OPENING; speaking = false; listener = Listener(ear.folder, this) }
    }

    /** The speech files arrived while the reader was already going: from here on the words lead. */
    fun hearWords(ear: Ear) {
        if (!running || listener == null || ear.folder == null) return
        listener?.stop()
        follower.seek(place.toInt())
        hearing = Hearing.OPENING; firstWords = 0
        listener = Listener(ear.folder, this)
    }

    fun stop() {
        listener?.stop(); listener = null
        running = false; speaking = false; hearing = Hearing.OFF
    }

    /**
     * The video's own sound goes before the listening. A phone that cannot give its microphone to both (some with Android 10)
     * moves the text at the reader's speed instead, by how loud the video's sound is.
     */
    fun videoSound(kept: Boolean, peak: Double) {
        if (!running || listener == null) return
        if (!kept) silenced = true
        if (video == null && (!kept || hearing == Hearing.CLOSED)) { listener?.stop(); video = Voice(); hearing = Hearing.SPEAKING_ONLY }
        // The peak of speech is about four times its mean level.
        video?.let { speaking = it.hears(peak / 4, SystemClock.elapsedRealtime()) }
    }

    class Ear(val folder: java.io.File?)

    override fun listening() { if (hearing == Hearing.OPENING) hearing = Hearing.WORDS }
    override fun heard(words: String, utterance: String) {
        if (held) return
        hearing = Hearing.WORDS
        if (firstWords == 0L) firstWords = SystemClock.elapsedRealtime()
        val before = follower.position
        val now = follower.follow(words, utterance)
        // While the speech files were read the clock led; the first words catch up with it instead of pulling the text back.
        if (now < place && SystemClock.elapsedRealtime() - firstWords < 3000) { if (now > before) followed = true; return }
        if (now > before) {
            place = now.toFloat(); followed = true
            if (now >= this.words) end()
        }
    }
    override fun speaking(now: Boolean) { speaking = now }
    override fun withoutWords(why: Listener.Why) { slow = why == Listener.Why.SLOW; hearing = Hearing.SPEAKING_ONLY }
    override fun closed() { hearing = Hearing.CLOSED }
}
