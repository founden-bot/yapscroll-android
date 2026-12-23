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
)

/** Everything the app keeps, in one file on this phone. Nothing here leaves it. */
class Library private constructor(private val context: Context) {
    private val file = File(context.filesDir, "library.json")
    var scripts by mutableStateOf(listOf<Script>())
        private set
    var options by mutableStateOf(Options())
        private set
    var pro by mutableStateOf(false)
        private set
    /** Takes that followed the voice this week, and the Monday that week began. */
    private var takes by mutableStateOf(0)
    private var week by mutableStateOf("")
    var finishedTakes = 0
        private set
    var offered = false
        private set

    init {
        val saved = runCatching { JSONObject(file.readText()) }.getOrNull()
        if (saved != null) {
            scripts = saved.optJSONArray("scripts").orEmpty().map { Script(it.getString("id"), it.optString("title"), it.optString("body"), it.optLong("edited"), it.optString("language").ifEmpty { null }) }
            saved.optJSONObject("options")?.let { o ->
                val d = Options()
                options = Options(o.optBoolean("voice", d.voice), o.optInt("wpm", d.wpm), o.optInt("textSize", d.textSize), o.optBoolean("mirror", d.mirror), o.optBoolean("camera", d.camera),
                    o.optBoolean("front", d.front), o.optBoolean("countdown", d.countdown), o.optString("open").ifEmpty { null })
            }
            pro = saved.optBoolean("pro"); takes = saved.optInt("takes"); week = saved.optString("week")
            finishedTakes = saved.optInt("finishedTakes"); offered = saved.optBoolean("offered")
        } else {
            // A first open shows a short script that explains itself as it is read.
            val first = Script(title = context.getString(R.string.starter_title), body = context.getString(R.string.starter_body))
            scripts = listOf(first)
            options = Options(open = first.id)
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

    fun own(isPro: Boolean) { if (pro != isPro) { pro = isPro; save() } }

    private fun monday() = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()

    val freeLeft: Int get() = if (week == monday()) (FREE_TAKES - takes).coerceAtLeast(0) else FREE_TAKES
    val mayFollow: Boolean get() = pro || freeLeft > 0

    /** A recorded take that followed the voice. */
    fun countTake() {
        val now = monday()
        if (week != now) { week = now; takes = 0 }
        takes++
        save()
    }

    fun countFinished() { finishedTakes++; save() }

    fun markOffered() { offered = true; save() }

    private fun save() {
        val out = JSONObject()
            .put("scripts", JSONArray(scripts.map { JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("edited", it.edited).put("language", it.language ?: "") }))
            .put("options", options.run { JSONObject().put("voice", voice).put("wpm", wpm).put("textSize", textSize).put("mirror", mirror).put("camera", camera).put("front", front).put("countdown", countdown).put("open", open ?: "") })
            .put("pro", pro).put("takes", takes).put("week", week).put("finishedTakes", finishedTakes).put("offered", offered)
        val next = File(context.filesDir, "library.next")
        next.writeText(out.toString())
        next.renameTo(file)
    }

    companion object {
        const val FREE_TAKES = 3
        private fun JSONArray?.orEmpty(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
        @Volatile private var one: Library? = null
        fun of(context: Context): Library = one ?: synchronized(this) { one ?: Library(context.applicationContext).also { one = it } }
    }
}
