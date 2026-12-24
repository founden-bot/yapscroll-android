package cc.yapcam.yapscroll

import android.Manifest
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage as LifeStage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The app used the way a person uses it, with a recorded voice in place of the microphone. */
@RunWith(AndroidJUnit4::class)
class Walk {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val context = test.targetContext
    private val device = UiDevice.getInstance(test)
    private val library get() = Library.of(context)

    private fun say(what: String) { Log.i("WALK", what) }
    private fun shell(command: String) = device.executeShellCommand(command)
    private fun shot(name: String) { shell("screencap -p /sdcard/Download/$name.png") }
    private fun find(tag: String, wait: Long = 12_000): UiObject2 = device.wait(Until.findObject(By.res(tag)), wait) ?: run { shot("missing-$tag"); error("no $tag on screen") }
    private fun gone(tag: String) = assertTrue("$tag stays", device.wait(Until.gone(By.res(tag)), 8000))
    private fun <T> main(what: () -> T): T { var out: Result<T>? = null; test.runOnMainSync { out = runCatching(what) }; return out!!.getOrThrow() }
    private fun activity(): MainActivity = shown()
    private fun reader(): Reader = activity().reader!!

    /** A recording read out at the speed it was spoken: silence until [go], as a person waits until the app listens. */
    private class Recording(bytes: ByteArray) : Listener.Sound {
        private val from = (0 until bytes.size - 8).first { bytes[it] == 'd'.code.toByte() && bytes[it + 1] == 'a'.code.toByte() && bytes[it + 2] == 't'.code.toByte() && bytes[it + 3] == 'a'.code.toByte() } + 8
        private val samples = ShortArray((bytes.size - from) / 2) { ((bytes[from + 2 * it].toInt() and 255) or (bytes[from + 2 * it + 1].toInt() shl 8)).toShort() }
        private var at = 0
        private var began = 0L
        private var silent = 0
        @Volatile var go = false
        val seconds = samples.size / 16000
        override fun open(): Boolean { at = 0; silent = 0; began = SystemClock.elapsedRealtime(); return true }
        override fun read(into: ShortArray): Int {
            val due = began + (silent + at + into.size) / 16L
            val wait = due - SystemClock.elapsedRealtime()
            if (wait > 0) Thread.sleep(wait)
            if (!go) { into.fill(0); silent += into.size; return into.size }
            for (i in into.indices) into[i] = if (at + i < samples.size) samples[at + i] else 0
            at += into.size
            return into.size
        }
        override fun close() = Unit
    }

    private fun asset(name: String) = test.context.assets.open(name).use { it.readBytes() }

    @Before fun open() {
        shell("mkdir -p /sdcard/Download")
        for (p in listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) test.uiAutomation.grantRuntimePermission(context.packageName, p)
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        find("record")
    }

    @After fun put() { Listener.source = realSource }
    private val realSource = Listener.source

    private fun script(title: String, body: String, language: String? = null) {
        main { library.put(Script(title = title, body = body, language = language)) }
        device.waitForIdle()
        SystemClock.sleep(700)
    }

    private fun files(language: String): Speech.Pack {
        val speech = Speech.of(context)
        val pack = speech.pack(language)!!
        val began = SystemClock.elapsedRealtime()
        main { speech.fetch(pack) }
        while (!speech.ready(pack)) { assertTrue("the $language files do not arrive", SystemClock.elapsedRealtime() - began < 240_000); assertTrue("fetching failed", main { speech.fetches[pack.id] } !is Speech.Fetch.Failed); SystemClock.sleep(500) }
        say("$language files: ${pack.megabytes} MB in ${(SystemClock.elapsedRealtime() - began) / 1000} s")
        SystemClock.sleep(500)
        return pack
    }

    /** Until the app says it listens; the test machine reads the speech files far slower than a phone does. */
    private fun untilItListens(): Reader {
        val began = SystemClock.elapsedRealtime()
        while (reader().hearing != Reader.Hearing.WORDS) { assertTrue("it does not listen: ${reader().hearing}", SystemClock.elapsedRealtime() - began < 90_000); SystemClock.sleep(100) }
        say("listening after ${SystemClock.elapsedRealtime() - began} ms")
        return reader()
    }

    private fun follows(name: String, body: String, sound: String, language: String) {
        files(language)
        script(name, body, language)
        val recording = Recording(asset(sound))
        Listener.source = { recording }
        find("read").click()
        untilItListens()
        recording.go = true
        val began = SystemClock.elapsedRealtime()
        var half = -1f
        var words = 0
        while (SystemClock.elapsedRealtime() - began < (recording.seconds + 12) * 1000L) {
            val r = reader()
            words = r.words
            if (half < 0 && SystemClock.elapsedRealtime() - began > recording.seconds * 500L) { half = r.place; shot("voice-$language"); say("$name half way: word ${r.place.toInt()} of $words, ${r.hearing}, slow ${r.slow}") }
            if (r.ended) break
            SystemClock.sleep(250)
        }
        val r = reader()
        val end = if (r.ended) words else r.place.toInt()
        say("$name: the voice led to word $end of $words in ${(SystemClock.elapsedRealtime() - began) / 1000} s of ${recording.seconds}")
        assertTrue("half way it stands at $half of $words", half > words * 0.25f && half < words * 0.75f)
        assertTrue("it reached $end of $words", end >= words * 0.93f)
    }

    @Test fun followsAnEnglishReading() = follows("Gettysburg", String(asset("reading.txt")).trim(), "reading.wav", "en")

    @Test fun followsADutchReading() = follows("Zinnen", JSONObject(String(asset("dutch.json"))).getString("text"), "dutch.wav", "nl")

    @Test fun aFixedSpeedRunsToTheEnd() {
        script("Fixed", "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty.")
        find("fixed").click()
        main { library.change { it.copy(wpm = 200) } }
        find("read").click()
        SystemClock.sleep(3000)
        val at = reader().place
        shot("fixed")
        assertTrue("after 3 seconds at $at", at in 4f..16f)
        SystemClock.sleep(8000)
        assertTrue("it stops at the end", !reader().running)
        find("voice").click()
    }

    @Test fun aTakeIsSavedWithSoundAndPictureWhileTheVoiceLeads() {
        files("en")
        script("Take", String(asset("reading.txt")).trim(), "en")
        val recording = Recording(asset("reading.wav"))
        Listener.source = { recording }
        val before = videos()
        find("record").click()
        find("countdown")
        shot("countdown")
        find("timer", 20_000)
        untilItListens()
        recording.go = true
        SystemClock.sleep(12_000)
        shot("recording")
        val at = reader().place
        find("record").click()
        find("later", 15_000)
        shot("first-take")
        assertTrue("the voice led to $at", at > 8)
        find("later").click()
        find("record")
        val after = videos()
        assertEquals("one new video", before.size + 1, after.size)
        val uri = after.first { it !in before }
        val m = MediaExtractor().apply { setDataSource(context, uri, null) }
        val kinds = (0 until m.trackCount).map { m.getTrackFormat(it).run { getString(MediaFormat.KEY_MIME) + " " + getLong(MediaFormat.KEY_DURATION) / 1000 + " ms" } }
        say("the take: $kinds")
        val long = (0 until m.trackCount).map { m.getTrackFormat(it).getLong(MediaFormat.KEY_DURATION) / 1_000_000f }
        assertTrue("sound and picture as long as each other: $long", long.max() - long.min() < 1.5f && long.max() > 5f)
        assertTrue("picture and sound: $kinds", kinds.any { it.startsWith("video/") } && kinds.any { it.startsWith("audio/") })
        assertEquals("one of three used", 2, main { library.freeLeft })
        find("record"); shot("after-take")
        main { library.countTake(); library.countTake() }
        find("record").click()
        find("later"); shot("used")
        find("later").click()
        assertTrue("a fixed speed instead", !main { library.options.voice })
        find("voice").click()
    }

    /** The video's sound and the listening each have the microphone open at the same time; Android must silence neither. */
    @Test fun theMicrophoneServesTheVideoAndTheListening() {
        script("Both", String(asset("reading.txt")).trim(), "en")
        main { library.markOffered() }
        val own = realSource()
        var read = 0L
        Listener.source = { object : Listener.Sound { override fun open() = own.open(); override fun read(into: ShortArray) = own.read(into).also { read += it }; override fun close() = own.close() } }
        val before = videos()
        find("record").click()
        find("timer", 20_000)
        SystemClock.sleep(6000)
        val now = context.getSystemService(android.media.AudioManager::class.java).activeRecordingConfigurations.map { it.clientAudioSource to it.isClientSilenced }
        val lost = reader().silenced; val hearing = reader().hearing
        find("record").click()
        find("saved")
        say("both microphones: $now (source, silenced), ${read / 16000f} s heard, $hearing, the video's sound was lost: $lost")
        assertTrue("the video lost its sound", !lost)
        assertTrue("one is silenced: $now", now.none { it.second })
        // Android 10 may give the microphone to the video alone; the text then moves by the video's sound.
        if (android.os.Build.VERSION.SDK_INT >= 30) assertEquals("two are open: $now", 2, now.size)
        assertTrue("only ${read / 16000f} s were heard", read > 16000 * 5 || (android.os.Build.VERSION.SDK_INT < 30 && hearing == Reader.Hearing.SPEAKING_ONLY))
        assertEquals(before.size + 1, videos().size)
    }

    private fun videos(): List<Uri> = context.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Video.Media._ID), null, null, null)!!.use { c -> buildList { while (c.moveToNext()) add(Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getString(0))) } }

    @Test fun writesAndChoosesScripts() {
        find("scripts").click()
        find("list"); shot("scripts")
        find("new").click()
        find("title").text = "My talk"
        find("body").text = "Good morning everyone. This is my talk."
        shot("edit")
        find("done").click()
        find("record")
        assertEquals("My talk", main { library.current!!.title })
        shot("prompter")
        find("settings").click()
        find("size"); shot("settings")
        find("language").click()
        SystemClock.sleep(800); shot("languages")
        device.pressBack()
        SystemClock.sleep(500)
    }

    /** The longest script the app takes, hours of speech: changed in the editor, read to its last word. What is being written is kept when the app is left in the middle. */
    @Test fun writesAndReadsAVeryLongScript() {
        fun until(what: String, seconds: Int, there: () -> Boolean) {
            val began = SystemClock.elapsedRealtime()
            while (!there()) { if (SystemClock.elapsedRealtime() - began > seconds * 1000L) { shot("long-missed"); error("$what: not after $seconds s") }; SystemClock.sleep(50) }
            say("$what after ${SystemClock.elapsedRealtime() - began} ms")
        }
        fun away() { device.pressHome(); SystemClock.sleep(1500) }
        fun back() { context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); find("done") }
        val body = generateSequence(1) { it + 1 }.map { "Sentence $it says one thing and ends." }.take(ScriptFile.LONGEST / 40).joinToString(" ").take(ScriptFile.LONGEST - 100)
        val opened = SystemClock.elapsedRealtime(); Reader(Script(title = "Long", body = body)); val took = SystemClock.elapsedRealtime() - opened
        say("its words are found in $took ms"); assertTrue("$took ms to open it", took < 6000)
        script("Long", body)
        val words = reader().words
        say("$words words, ${body.length} characters")
        find("edit").click()
        find("body", 30_000).click(); SystemClock.sleep(2000)
        // One letter at a time, as a person types: a word sent in one go carries one time, and Android drops the keys of it that are more than ten seconds old when a slow phone gets to them.
        for (n in 1..6) { shell("input text ${"quokka"[n - 1]}"); until("letter $n shows", 30) { "quokka".take(n) in find("body").text } }
        SystemClock.sleep(1000); shot("long-edit")
        assertNotNull("the count of words", device.findObject(By.textContains(java.text.NumberFormat.getInstance().format(words))))
        away()
        until("what was typed is kept", 10) { library.current!!.body.let { "quokka" in it && it.length == body.length + 6 } }
        back(); shot("long-back")
        find("done").click(); find("record")
        main { library.change { it.copy(voice = false, wpm = 300) } }
        try {
            find("read").click()
            val reading = reader()
            until("the text runs", 20) { reading.place > 8 }
            shot("long-start")
            main { reading.seek(words - 12) }
            until("the last word", 20) { reading.ended }
            shot("long-end")
        } finally { main { library.change { it.copy(voice = true, wpm = 140) } } }

        val before = main { library.scripts.size }
        find("scripts").click(); find("new").click(); find("body").text = "A thought to keep"
        away()
        until("a new script is kept", 5) { library.current!!.body == "A thought to keep" }
        back(); find("body").text = "A thought to keep, and more"
        find("done").click(); find("record")
        assertEquals("one script, not two", before + 1, main { library.scripts.size })
        assertEquals("A thought to keep, and more", main { library.current!!.body })
    }

    @Test fun readsAFileAnotherAppShares() {
        context.startActivity(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Shared words to read.").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertTrue(find("body").text.contains("Shared words"))
        find("done").click()
        find("record")
        assertEquals("Shared words to read.", main { library.current!!.body })
    }

    /** A script by its link, here one of the templates yapcam.cc has for everyone: under the lens at once, and opened again as it was left. */
    @Test fun opensAScriptByItsLink() {
        fun open(id: String) = context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("yapscroll://script?id=$id")).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        fun until(what: String, there: () -> Boolean) { val began = SystemClock.elapsedRealtime(); while (!main(there)) { if (SystemClock.elapsedRealtime() - began > 40_000) { shot("link-missed"); error(what) }; SystemClock.sleep(100) } }
        val id = "link-templateyoutubev"
        open("templateyoutubev"); until("the template is here") { library.current?.id == id }
        find("record"); shot("link")
        val script = main { library.current!! }
        assertEquals("Full YouTube video", script.title); assertTrue(script.body.startsWith("[The hook"))
        val before = main { library.scripts.size }
        main { library.put(script.copy(body = "Changed on this phone")); library.put(Script(title = "Another", body = "Another one")) }
        open("templateyoutubev"); until("it is open again") { library.current?.id == id }
        assertEquals("Changed on this phone", main { library.current!!.body }); assertEquals(before + 1, main { library.scripts.size })
        // One that is gone changes nothing here.
        open("nosuchscript1"); SystemClock.sleep(6000); find("record"); shot("link-gone")
        assertEquals(id, main { library.current!!.id }); assertEquals(before + 1, main { library.scripts.size })
        assertEquals(null, ScriptLink.read("{\"title\":null,\"script\":\" \"}")); assertEquals("", ScriptLink.read("{\"title\":null,\"script\":\"Words\"}")!!.title)
    }

    /** A phone held sideways has its lens at the short side: the script stands beside it, whichever way the phone is turned. */
    @Test fun keepsTheTextBesideTheLens() {
        try {
            for ((side, turn) in listOf<Pair<String, () -> Unit>>("left" to { device.setOrientationLeft() }, "right" to { device.setOrientationRight() })) {
                turn(); SystemClock.sleep(2500)
                val wide = device.displayWidth
                assertTrue("the phone is on its side", wide > device.displayHeight)
                val text = find("script").visibleBounds; val button = find("record").visibleBounds
                shot("side-$side")
                say("held sideways, lens $side: the text from ${text.left} to ${text.right}, the button at ${button.centerX()} of $wide")
                if (side == "left") assertTrue("$text of $wide", text.left < wide * 0.15f && text.right < wide * 0.55f && button.left > text.right)
                else assertTrue("$text of $wide", text.right > wide * 0.85f && text.left > wide * 0.45f && button.right < text.left)
            }
            find("settings").click(); find("size"); shot("side-settings"); device.pressBack()
            find("record")
            plansShown()
            for (seen in listOf("plan-YEAR", "plan-MONTH", "plan-ONCE", "buy", "later")) find(seen, 5000)
            shot("side-pro")
            main { Shop.of(context).plans = emptyList() }
        } finally { device.setOrientationNatural(); device.unfreezeRotation() }
    }

    /** The price page with plans as Google Play gives them. */
    private fun plansShown() {
        val y = Shop.Plan(Shop.Period.YEAR, "$29.99", 29_990_000, "USD", 7, null, null)
        val m = Shop.Plan(Shop.Period.MONTH, "$7.99", 7_990_000, "USD", 0, null, null)
        val o = Shop.Plan(Shop.Period.ONCE, "$79.99", 79_990_000, "USD", 0, null, null)
        val a = activity()
        main { a.page = MainActivity.Page.Pro(MainActivity.Why.SETTINGS) }
        find("buy")
        // This phone has no Google Play: its own answer, that there are no plans, comes first.
        val began = SystemClock.elapsedRealtime()
        while (!main { Shop.of(context).unreachable } && SystemClock.elapsedRealtime() - began < 10_000) SystemClock.sleep(200)
        main { Shop.of(context).plans = listOf(y, m, o) }
    }

    @Test fun showsThePlansGooglePlayHas() {
        plansShown()
        find("plan-YEAR"); shot("pro")
        find("plan-MONTH").click(); SystemClock.sleep(400); shot("pro-month")
        assertNotNull(find("buy"))
        main { Shop.of(context).plans = emptyList() }
        device.pressBack()
    }

    private fun float(): Floating = main { Floating.open } ?: run { shot("no-float"); error("no window over the other apps") }

    /** The script over another app: asked for once, moved and pulled by its bar, beside the lens when the phone is turned, and gone in the app itself. */
    @Test fun theScriptFloatsOverOtherApps() {
        val mine = context.packageName
        shell("appops set $mine SYSTEM_ALERT_WINDOW deny")
        script("Over others", (1..300).joinToString(" ") { "word$it" })
        find("float"); shot("float-chip")
        find("float").click()
        find("float-how"); shot("float-ask")
        find("float-go").click()
        SystemClock.sleep(4000); shot("float-settings-page")
        assertTrue("it floats without the permission", main { Floating.open } == null)
        shell("appops set $mine SYSTEM_ALERT_WINDOW allow")
        val given = SystemClock.elapsedRealtime()
        while (main { Floating.open } == null) { assertTrue("it does not float once it may", SystemClock.elapsedRealtime() - given < 8000); SystemClock.sleep(200) }
        shot("float-given")
        // Whoever steps back from the settings page comes through the app, which leaves the window where it is.
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        SystemClock.sleep(2500)
        find("float-play"); assertTrue("the app stays in front", !front(mine)); shot("float-home")

        context.startActivity(Intent().setClassName(test.context.packageName, OtherApp::class.java.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        SystemClock.sleep(2500)
        assertTrue("the other app is in front", front(test.context.packageName))
        find("float-faster").click(); find("float-faster").click()
        assertEquals(160, main { library.options.wpm })
        find("float-play").click()
        find("float-countdown"); shot("float-countdown")
        SystemClock.sleep(6000); val early = float().reader.place
        SystemClock.sleep(9000); val late = float().reader.place
        shot("float-runs")
        say("over another app: word ${early.toInt()}, 9 s later ${late.toInt()}")
        assertTrue("from $early to $late in 9 seconds", late - early in 12f..36f)
        assertTrue("it counts as used", float().counted && main { library.floatsLeft } == 2)
        // A tap on the text holds it.
        find("script").click(); SystemClock.sleep(1200)
        assertTrue("a tap does not hold it", !float().reader.running)

        val bar = find("float-bar").visibleBounds; val was = float().place.y; val high = float().place.height
        device.drag(bar.centerX() + 20, bar.centerY(), bar.centerX() + 20, bar.centerY() + 300, 30); SystemClock.sleep(600)
        val moved = float().place.y - was
        assertTrue("the bar moved it by $moved", moved in 240..310)
        // Android 10 goes on naming the place the window had before it moved, so the corner is worked out from the window itself.
        val pull = (18 * context.resources.displayMetrics.density).toInt()
        val cornerX = float().place.run { x + width } - pull; val cornerY = float().place.run { y + height } - pull
        device.drag(cornerX, cornerY, cornerX, cornerY + 160, 30); SystemClock.sleep(600)
        assertTrue("the corner pulled it from $high to ${float().place.height}", float().place.height - high in 110..175)
        find("float-settings").click(); find("float-size"); shot("float-tuning"); find("float-settings").click()

        try {
            for ((side, turn) in listOf<Pair<String, () -> Unit>>("left" to { device.setOrientationLeft() }, "right" to { device.setOrientationRight() })) {
                turn(); SystemClock.sleep(2500); shot("float-side-$side")
                val p = float().place; val wide = maxOf(device.displayWidth, device.displayHeight)
                say("on its $side: ${p.x} + ${p.width} of $wide")
                if (side == "left") assertTrue("${p.x} of $wide", p.x < wide * 0.15f && p.x + p.width < wide * 0.65f) else assertTrue("${p.x} of $wide", p.x + p.width > wide * 0.85f && p.x > wide * 0.35f)
            }
            // Back upright, again and again: a window that keeps the place it had on the wide screen lies beside the upright one.
            for ((n, turn) in listOf<() -> Unit>({ device.setOrientationRight() }, { device.setOrientationLeft() }, { device.setOrientationRight() }, { device.setOrientationLeft() }).withIndex()) {
                turn(); SystemClock.sleep(if (n < 2) 1500 else 250); device.setOrientationNatural(); SystemClock.sleep(3000)
                val p = float().place; val wide = minOf(device.displayWidth, device.displayHeight)
                say("upright again, turn ${n + 1}: ${p.x} + ${p.width} of $wide"); assertTrue("${p.x} + ${p.width} of $wide", p.x >= 0 && p.x + p.width <= wide)
            }
            shot("float-upright-again")
        } finally { device.setOrientationNatural(); device.unfreezeRotation() }
        SystemClock.sleep(1500); find("float-play")

        // Its button for the scripts opens the app, where the window has nothing to do.
        find("float-settings").click()
        find("float-size"); device.findObject(By.res("float-scripts"))?.click() ?: main { context.startActivity(Intent(context, MainActivity::class.java).setAction(MainActivity.SCRIPTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        find("list"); assertTrue("it still floats in the app", main { Floating.open } == null)
        find("back").click(); find("float")

        main { library.countFloat(); library.countFloat() }
        find("float").click(); find("later"); shot("floats-used"); find("later").click()
    }

    private fun front(app: String) = shell("dumpsys activity activities").lineSequence().firstOrNull { "ResumedActivity" in it }.orEmpty().contains("$app/")

    /** The script floats over the phone's own camera app, which is given all it asks for. What comes back presses its button. */
    private fun overTheCamera(title: String): () -> Unit {
        shell("appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow")
        // Asked by the shell: an app itself does not see which others are there. Every phone image of these tests has a camera app.
        val answer = shell("cmd package resolve-activity --brief -a android.media.action.VIDEO_CAMERA")
        val camera = answer.lineSequence().map { it.trim() }.lastOrNull { "/" in it }?.substringBefore("/") ?: error("no camera app on this phone: $answer")
        for (p in listOf("CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE", "READ_MEDIA_VIDEO", "READ_MEDIA_IMAGES")) shell("pm grant $camera android.permission.$p")
        script(title, (1..200).joinToString(" ") { "word$it" })
        find("float").click(); find("float-play")
        say(shell("am start -a android.media.action.VIDEO_CAMERA").trim()); SystemClock.sleep(6000); shot("camera-app")
        // Its welcome page has a button that can lie half under the phone's own bar.
        repeat(3) { device.findObject(By.res("$camera:id/confirm_button"))?.visibleBounds?.let { device.click(it.centerX(), it.top + 4) }; SystemClock.sleep(700) }
        return {
            val shutter = device.findObject(By.res("$camera:id/shutter_button")) ?: run { shot("no-shutter"); error("$camera has no button this test knows") }
            shutter.visibleBounds.let { device.click(it.centerX(), it.top + 8) }
        }
    }

    private fun microphones() = context.getSystemService(android.media.AudioManager::class.java).activeRecordingConfigurations.map { it.clientAudioSource to it.isClientSilenced }

    /** The phone's own camera app films with sound while the script runs over it. */
    @Test fun theCameraAppKeepsItsSoundUnderTheWindow() {
        val shutter = overTheCamera("Over the camera")
        find("float-play").click(); SystemClock.sleep(4000)
        val from = float().reader.place
        shutter(); SystemClock.sleep(4000)
        val now = microphones()
        SystemClock.sleep(3000); shot("camera-app-films")
        val to = float().reader.place
        say("over the camera app: word ${from.toInt()} to ${to.toInt()}; microphones $now")
        shutter()
        assertTrue("the text ran from $from to $to", to - from > 8)
        assertTrue("the camera app does not film", now.isNotEmpty())
        assertTrue("a microphone is silenced: $now", now.none { it.second })
    }

    /** Nobody touches the window: the script starts when the camera app begins to film, stands when it stops, and goes on with the next take. */
    @Test fun theScriptStartsAndStopsWithTheCameraApp() {
        val shutter = overTheCamera("With the camera")
        assertTrue("it starts before anything is filmed, microphones ${microphones()}", !float().reader.running && float().reader.place == 0f)
        find("float-tip"); shot("with-before")
        fun until(runs: Boolean) { val began = SystemClock.elapsedRealtime(); while (float().reader.running != runs) { if (SystemClock.elapsedRealtime() - began > 8000) { shot("with-not-$runs"); error("running is not $runs after 8 s, microphones ${microphones()}") }; SystemClock.sleep(50) }; say("running $runs after ${SystemClock.elapsedRealtime() - began} ms, microphones ${microphones()}") }
        shutter(); until(true); SystemClock.sleep(6000); shot("with-films")
        val first = float().reader.place
        shutter(); until(false); SystemClock.sleep(1500)
        val stands = float().reader.place
        SystemClock.sleep(1500)
        assertTrue("6 seconds of filming led to $first", first > 8)
        assertEquals("it stands", stands, float().reader.place)
        shutter(); until(true); SystemClock.sleep(6500)
        assertTrue("the next take goes on from $stands to ${float().reader.place}", float().reader.place > stands + 8)
        // Held by hand while the camera still films: that is the reader's word.
        val held = float().reader.place; find("float-play").click(); SystemClock.sleep(1500)
        assertTrue("it does not hold", !float().reader.running); assertTrue("held after 5 seconds, it stays where it was", float().reader.place >= held - 1)
        shutter(); SystemClock.sleep(2500)
        // Held at once: whoever did not want it to start finds the script where it was.
        val before = float().reader.place
        shutter(); until(true); SystemClock.sleep(1200); find("float-play").click(); SystemClock.sleep(800)
        assertEquals("a start nobody wanted is taken back", before.toInt(), float().reader.place.toInt())
        shutter(); SystemClock.sleep(2500)
        find("float-settings").click(); find("float-size"); shot("with-switch")
        main { library.change { it.copy(floatWith = false) } }; find("float-settings").click()
        val off = float().reader.place
        shutter(); SystemClock.sleep(3500); val films = microphones(); shutter()
        assertTrue("the camera app does not film", films.isNotEmpty())
        assertEquals("switched off, it waits for a press", off, float().reader.place)
    }

    /** Clickers, pedals, shutter remotes and keyboards send keys; the first one after a touch counts too. */
    @Test fun aRemoteAndTheVolumeButtonWorkTheApp() {
        script("With a remote", (1..300).joinToString(" ") { "word$it" })
        main { library.change { it.copy(voice = false, wpm = 200, countdown = false) }; library.markOffered() }
        fun key(code: Int) { device.pressKeyCode(code); SystemClock.sleep(400) }
        fun runs(what: String, yes: Boolean) = assertEquals(what, yes, reader().running)
        find("settings").click(); find("remote"); shot("remote-settings"); device.pressBack(); find("record")
        SystemClock.sleep(600)
        key(KeyEvent.KEYCODE_PAGE_DOWN); runs("a pedal's first press", true)
        SystemClock.sleep(8000); shot("remote-reads")
        key(KeyEvent.KEYCODE_PAGE_DOWN); runs("and its second", false)
        val at = reader().place
        key(KeyEvent.KEYCODE_PAGE_UP); SystemClock.sleep(500)
        val back = reader().place
        say("back from word ${at.toInt()} to ${back.toInt()}"); assertTrue("back from $at to $back", back < at - 3)
        key(KeyEvent.KEYCODE_SPACE); runs("space", true); key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); runs("a headset", false)
        key(KeyEvent.KEYCODE_DPAD_UP); key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("faster once, slower twice", 190, main { library.options.wpm })
        key(KeyEvent.KEYCODE_M); assertTrue("mirrored", main { library.options.mirror }); key(KeyEvent.KEYCODE_M)
        key(KeyEvent.KEYCODE_R); assertEquals("over again", 0f, reader().place)

        val before = videos()
        key(KeyEvent.KEYCODE_VOLUME_UP); find("timer", 20_000); SystemClock.sleep(3500)
        runs("the take", true)
        key(KeyEvent.KEYCODE_PAGE_DOWN); runs("held in the take", false); key(KeyEvent.KEYCODE_PAGE_DOWN); runs("and on", true)
        key(KeyEvent.KEYCODE_VOLUME_UP); find("saved"); shot("remote-take")
        assertEquals("one new video", before.size + 1, videos().size)
        key(KeyEvent.KEYCODE_ENTER); find("timer", 20_000); SystemClock.sleep(2500); key(KeyEvent.KEYCODE_ENTER); find("saved")
        assertEquals("and one more", before.size + 2, videos().size)

        // A keyboard's Tab key still chooses a button, and Enter then presses it.
        repeat(12) { if (device.findObject(By.res("scripts"))?.isFocused != true) key(KeyEvent.KEYCODE_TAB) }
        assertTrue("Tab does not reach the scripts", find("scripts").isFocused)
        key(KeyEvent.KEYCODE_ENTER); find("list")
        find("back").click(); find("record")
    }

    companion object {
        /** The app's screen as it is now. */
        fun shown(): MainActivity {
            lateinit var it: MainActivity
            InstrumentationRegistry.getInstrumentation().runOnMainSync { it = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(LifeStage.RESUMED).first() as MainActivity }
            return it
        }
    }
}
