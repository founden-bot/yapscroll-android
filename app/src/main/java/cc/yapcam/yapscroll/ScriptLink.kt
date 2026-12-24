package cc.yapcam.yapscroll

import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A script from yapcam.cc, written there or by an AI assistant, fetched by the id in its link. The id is random, and only who holds it can read the script. */
object ScriptLink {
    private val ID = Regex("[A-Za-z0-9_-]{4,80}")

    /** yapscroll://script?id=... */
    fun idOf(address: Uri): String? = if (address.scheme == "yapscroll" && address.host == "script") runCatching { address.getQueryParameter("id") }.getOrNull()?.takeIf(ID::matches) else null

    /** What Google Play passes on from the page the app was installed from, such as utm_source=site&script=... */
    fun idIn(referrer: String): String? = referrer.split('&').firstOrNull { it.startsWith("script=") }?.removePrefix("script=")?.takeIf(ID::matches)

    fun fetch(id: String): ScriptFile.Read? = runCatching {
        // yapcam.cc counts that a script was opened in the app, and nothing about who did. The tests are not counted.
        val c = URL("https://yapcam.cc/api/scripts/$id" + if (BuildConfig.DEBUG) "" else "?by=yapscroll").openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 15_000; c.setRequestProperty("User-Agent", "YapScroll/${BuildConfig.VERSION_NAME}")
        try { if (c.responseCode == 200) read(c.inputStream.use { it.readBytes().decodeToString() }) else null } finally { c.disconnect() }
    }.getOrNull()

    fun read(answer: String): ScriptFile.Read? = runCatching {
        val o = JSONObject(answer)
        val text = o.getString("script").trim()
        if (text.isEmpty()) null else ScriptFile.Read(if (o.isNull("title")) "" else o.getString("title").trim(), text.take(ScriptFile.LONGEST))
    }.getOrNull()
}
