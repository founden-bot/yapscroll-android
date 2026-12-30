package cc.yapcam.yapscroll

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID

/** @param language what the person chose for this script, or null: the app tells it from the text. */
data class Script(val id: String = UUID.randomUUID().toString(), val title: String, val body: String, val edited: Long = System.currentTimeMillis(), val language: String? = null)

data class Options(
    val voice: Boolean = true, val wpm: Int = 140, val textSize: Int = 30, val mirror: Boolean = false, val camera: Boolean = true,
    val front: Boolean = true, val countdown: Boolean = true, val open: String? = null,
    /** The window over other apps: its text size, how much shows through it in percent, and the size it was pulled to in dp (0: its own). */
    val floatSize: Int = 21, val floatSee: Int = 15, val floatWide: Int = 0, val floatHigh: Int = 0,
    /** Whether that window's script starts and stops with the recording of the app under it. */
    val floatWith: Boolean = true,
)

/** Everything the app keeps, in one file on this phone. Nothing here leaves it. */
class Library private constructor(private val context: Context) {
    private val file = File(context.filesDir, "library.json")
    var scripts by mutableStateOf(listOf<Script>())
        private set
    var options by mutableStateOf(Options())
        private set
    private var purchased by mutableStateOf(false)
    private var reviewUnlocked by mutableStateOf(ReviewAccess.isUnlocked(context))
    val pro: Boolean get() = purchased || reviewUnlocked
    /** Takes that followed the voice this week, openings of the window over other apps, and the Monday that week began. */
    private var takes by mutableStateOf(0)
    private var floats by mutableStateOf(0)
    private var week by mutableStateOf("")
    var finishedTakes = 0
        private set
    var offered = false
        private set
    /** This is the app's first start on this phone. */
    var fresh = false
        private set

    init {
        val saved = runCatching { JSONObject(file.readText()) }.getOrNull()
        if (saved != null) {
            scripts = saved.optJSONArray("scripts").orEmpty().map { Script(it.getString("id"), it.optString("title"), it.optString("body"), it.optLong("edited"), it.optString("language").ifEmpty { null }) }
            saved.optJSONObject("options")?.let { o ->
                val d = Options()
                options = Options(o.optBoolean("voice", d.voice), o.optInt("wpm", d.wpm), o.optInt("textSize", d.textSize), o.optBoolean("mirror", d.mirror), o.optBoolean("camera", d.camera),
                    o.optBoolean("front", d.front), o.optBoolean("countdown", d.countdown), o.optString("open").ifEmpty { null },
                    o.optInt("floatSize", d.floatSize), o.optInt("floatSee", d.floatSee), o.optInt("floatWide"), o.optInt("floatHigh"), o.optBoolean("floatWith", d.floatWith))
            }
            purchased = saved.optBoolean("pro"); takes = saved.optInt("takes"); floats = saved.optInt("floats"); week = saved.optString("week")
            finishedTakes = saved.optInt("finishedTakes"); offered = saved.optBoolean("offered")
        } else {
            fresh = true
            // A first open shows a short script that explains itself as it is read.
            val first = Script(title = context.getString(R.string.starter_title), body = context.getString(R.string.starter_body))
            scripts = listOf(first)
            options = Options(open = first.id, textSize = if (tablet(context)) 44 else Options().textSize)
            save()
        }
    }

    val current: Script? get() = scripts.firstOrNull { it.id == options.open } ?: scripts.firstOrNull()

    fun put(script: Script) {
        scripts = (listOf(script) + scripts.filter { it.id != script.id })
        options = options.copy(open = script.id)
        save()
    }

    fun delete(id: String) { scripts = scripts.filter { it.id != id }; save() }

    fun change(what: (Options) -> Options) { options = what(options); save() }

    fun own(isPro: Boolean) { if (purchased != isPro) { purchased = isPro; save() } }

    fun grantReviewAccess() { ReviewAccess.setUnlocked(context, true); reviewUnlocked = true }

    private fun monday() = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()

    val freeLeft: Int get() = if (week == monday()) (FREE_TAKES - takes).coerceAtLeast(0) else FREE_TAKES
    val mayFollow: Boolean get() = pro || freeLeft > 0
    val floatsLeft: Int get() = if (week == monday()) (FREE_FLOATS - floats).coerceAtLeast(0) else FREE_FLOATS
    val mayFloat: Boolean get() = pro || floatsLeft > 0

    /** A recorded take that followed the voice. */
    fun countTake() { thisWeek(); takes++; save() }

    /** A reading in the window over other apps. */
    fun countFloat() { thisWeek(); floats++; save() }

    private fun thisWeek() { val now = monday(); if (week != now) { week = now; takes = 0; floats = 0 } }

    fun countFinished() { finishedTakes++; save() }

    fun markOffered() { offered = true; save() }

    private fun save() {
        val out = JSONObject()
            .put("scripts", JSONArray(scripts.map { JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("edited", it.edited).put("language", it.language ?: "") }))
            .put("options", options.run { JSONObject().put("voice", voice).put("wpm", wpm).put("textSize", textSize).put("mirror", mirror).put("camera", camera).put("front", front).put("countdown", countdown).put("open", open ?: "").put("floatSize", floatSize).put("floatSee", floatSee).put("floatWide", floatWide).put("floatHigh", floatHigh).put("floatWith", floatWith) })
            .put("pro", purchased).put("takes", takes).put("floats", floats).put("week", week).put("finishedTakes", finishedTakes).put("offered", offered)
        val next = File(context.filesDir, "library.next")
        next.writeText(out.toString())
        next.renameTo(file)
    }

    companion object {
        const val FREE_TAKES = 3
        const val FREE_FLOATS = 3
        fun tablet(context: Context) = context.resources.configuration.smallestScreenWidthDp >= 600
        /** The text sizes to choose from. A tablet stands behind the glass of a teleprompter, and is read from meters away. */
        fun sizes(context: Context) = 18..(if (tablet(context)) 144 else 72)
        private fun JSONArray?.orEmpty(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
        @Volatile private var one: Library? = null
        fun of(context: Context): Library = one ?: synchronized(this) { one ?: Library(context.applicationContext).also { one = it } }
    }
}
