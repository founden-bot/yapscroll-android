package cc.yapcam.yapscroll

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.graphics.Typeface
import android.os.SystemClock
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The six pictures for Google Play in the language the app is set to: -e lang de. The app is used as it is, with a presenter where the camera would be. */
@RunWith(AndroidJUnit4::class)
class Pictures {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val context = test.targetContext
    private val device = UiDevice.getInstance(test)
    private val lang = InstrumentationRegistry.getArguments().getString("lang", "en")
    private val words = JSONObject(String(test.context.assets.open("captions.json").use { it.readBytes() })).getJSONObject(lang)
    private fun find(tag: String) = device.wait(Until.findObject(By.res(tag)), 15_000) ?: error("no $tag on screen")

    @Test fun all() {
        for (p in listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) test.uiAutomation.grantRuntimePermission(context.packageName, p)
        // Where the app hears the words of this language the pictures show that; elsewhere they show the text moving while someone speaks.
        val hears = Speech.of(context).pack(mapOf("in" to "id", "iw" to "he", "zh-CN" to "zh", "zh-TW" to "zh")[lang] ?: lang) != null
        Listener.source = { object : Listener.Sound {
            private val dice = java.util.Random(7)
            override fun open() = true
            override fun read(into: ShortArray): Int { Thread.sleep(into.size / 16L); for (i in into.indices) into[i] = if (hears) 0 else dice.nextInt(9000).toShort(); return into.size }
            override fun close() = Unit
        } }
        // The presenter sits lower than in the footage, so the script lies above the eyes; what is left open above is under the script.
        val film = test.context.assets.open("presenter.jpg").use(BitmapFactory::decodeStream)
        val stage = Bitmap.createBitmap(film.width, film.height, Bitmap.Config.ARGB_8888).also { b ->
            val down = film.height * 0.2f; val c = Canvas(b); val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
            // Upside down, so its lowest row is the photo's own first row and no edge shows between the two.
            c.save(); c.scale(1f, -1f, 0f, (down + 1) / 2)
            c.drawBitmap(film, android.graphics.Rect(0, 0, film.width, 40), RectF(0f, 0f, film.width.toFloat(), down + 1), smooth); c.restore()
            c.drawBitmap(film, 0f, down, smooth)
        }
        val library = Library.of(context)
        val tablet = Library.tablet(context)
        val starter = library.current!!
        test.runOnMainSync {
            Stage.picture = stage
            for ((i, share) in listOf(1f, 0.55f, 0.8f).withIndex()) library.put(Script(title = words.getJSONArray("titles").getString(2 - i), body = starter.body.take((starter.body.length * share).toInt())))
            library.put(starter)
            library.markOffered(); library.change { it.copy(countdown = false, textSize = if (tablet) 42 else 28) }
        }
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        find("read"); SystemClock.sleep(1500)
        val activity = Walk.shown()
        fun say(share: Float) { if (hears) { test.runOnMainSync { activity.reader!!.heard(starter.body.take((starter.body.length * share).toInt()), "one") }; SystemClock.sleep(300) } else SystemClock.sleep(2300) }

        find("read").click(); SystemClock.sleep(900); say(0.12f); SystemClock.sleep(300); say(0.3f); SystemClock.sleep(1300)
        picture(1, 0)
        find("read").click(); SystemClock.sleep(500)
        find("record").click(); find("timer"); SystemClock.sleep(if (hears) 6500 else 2500); say(0.2f); SystemClock.sleep(300); say(0.45f); SystemClock.sleep(1200)
        picture(3, 2)
        find("record").click(); find("saved"); SystemClock.sleep(700)
        find("scripts").click(); find("list"); SystemClock.sleep(900)
        picture(5, 3)
        find("back").click(); find("settings").click(); find("size"); SystemClock.sleep(1000)
        picture(6, 4)
        device.pressBack(); SystemClock.sleep(700)
        test.runOnMainSync { library.change { it.copy(camera = false, textSize = if (tablet) 74 else 40) } }; SystemClock.sleep(600)
        find("read").click(); SystemClock.sleep(900); say(0.1f); SystemClock.sleep(300); say(0.24f); SystemClock.sleep(1300)
        picture(4, 1)
        find("read").click(); SystemClock.sleep(500)

        // The script over another app that films.
        device.executeShellCommand("appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow")
        context.startActivity(Intent().setClassName(test.context.packageName, OtherApp::class.java.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); SystemClock.sleep(2000)
        test.runOnMainSync { library.change { it.copy(countdown = false, floatSize = if (tablet) 28 else it.floatSize) }; check(Floating.show(context, Script(title = words.getJSONArray("titles").getString(0), body = words.getString("film")), 0)) }
        find("float-play").click(); SystemClock.sleep(if (hears) 5200 else 4200)
        picture(2, 5)
        test.runOnMainSync { Floating.close(); Stage.picture = null }
    }

    /** The screen as it is, on a light ground, with one line above it. */
    private fun picture(place: Int, caption: Int) {
        val screen = test.uiAutomation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        val out = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.rgb(0xE6, 0xF0, 0xFF))
        val text = words.getJSONArray("captions").getString(caption)
        var size = 78f
        lateinit var lines: StaticLayout
        while (true) {
            val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x0B, 0x1B, 0x33); textSize = size; typeface = Typeface.create(Typeface.DEFAULT, 700, false) }
            lines = StaticLayout.Builder.obtain(text, 0, text.length, paint, 960).setAlignment(Layout.Alignment.ALIGN_CENTER).setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).setLineSpacing(0f, 1.05f).build()
            val whole = text.split(' ').all { paint.measureText(it) <= 960 }
            if (lines.lineCount <= 2 && whole || size < 50) break
            size -= 3
        }
        c.save(); c.translate(60f, 70f + (230f - lines.height) / 2); lines.draw(c); c.restore()
        val height = 1520f; val width = height * screen.width / screen.height
        val at = RectF((1080 - width) / 2, 350f, (1080 + width) / 2, 350f + height)
        val edge = RectF(at).apply { inset(-14f, -14f) }
        c.drawRoundRect(edge, 74f, 74f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x10, 0x14, 0x1A); setShadowLayer(40f, 0f, 18f, Color.argb(70, 11, 27, 51)) })
        c.save(); c.clipPath(Path().apply { addRoundRect(at, 60f, 60f, Path.Direction.CW) })
        c.drawBitmap(screen, null, at, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)); c.restore()
        // The shell may write where a screenshot goes; the app hands it over through its own folder.
        val file = File(context.getExternalFilesDir(null), "$lang-$place.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
