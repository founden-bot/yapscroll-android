package cc.yapcam.yapscroll

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Big documents on a phone, where a text is matched by another library than on the machine that runs the rules. */
@RunWith(AndroidJUnit4::class)
class FilesTest {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val context = test.targetContext
    private val device = UiDevice.getInstance(test)

    /** Word writes nearly every phrase as a piece of its own. */
    private val pieces = 30_000
    private fun word() = File(context.cacheDir, "A long talk.docx").also { f ->
        ZipOutputStream(f.outputStream().buffered()).use { z ->
            z.putNextEntry(ZipEntry("word/document.xml"))
            z.write(buildString {
                append("<w:document><w:body><w:p>")
                for (i in 1..pieces) { append("<w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\"/><w:sz w:val=\"24\"/></w:rPr><w:t xml:space=\"preserve\">so&#8217;s </w:t></w:r>"); if (i % 100 == 0) append("</w:p><w:p>") }
                append("</w:p></w:body></w:document>")
            }.toByteArray()); z.closeEntry()
        }
    }
    private val rich = buildString { append("{\\rtf1\\ansi{\\fonttbl{\\f0 Arial;}}"); for (i in 1..pieces) append("{\\rtlch\\fcs1 \\af0\\ltrch\\fcs0 \\insrsid1234567 so\\'92s }"); append("}") }

    private fun quick(what: String, longest: Long, read: () -> String): String {
        val began = SystemClock.elapsedRealtime(); val text = read(); val took = SystemClock.elapsedRealtime() - began
        Log.i("WALK", "$what: ${text.length} characters in $took ms"); assertTrue("$what took $took ms", took < longest)
        return text
    }

    @Test fun readsABigWordAndRichTextFile() {
        val file = word(); Log.i("WALK", "a Word file of ${file.length()} bytes")
        val said = quick("Word", 8000) { file.inputStream().use(ScriptFile::textOf) }
        assertEquals(pieces, said.split(Regex("\\s+")).size); assertTrue(said.startsWith("so\u2019s so\u2019s"))
        assertEquals(pieces, quick("rich text", 8000) { rich.byteInputStream(Charsets.ISO_8859_1).use(ScriptFile::textOf) }.split(Regex("\\s+")).size)
        assertEquals(pieces, quick("OpenDocument entities", 8000) { val f = File(context.cacheDir, "o.odt"); ZipOutputStream(f.outputStream()).use { z -> z.putNextEntry(ZipEntry("content.xml")); z.write(("<office:text><text:p>" + "so&apos;s ".repeat(pieces) + "</text:p></office:text>").toByteArray()); z.closeEntry() }; f.inputStream().use(ScriptFile::textOf) }.split(Regex("\\s+")).size)
    }

    /** From the button of the script list to the editor; then another one shared while that editor is open. */
    @Test fun opensOneFileAfterAnother() {
        for (p in listOf(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)) test.uiAutomation.grantRuntimePermission(context.packageName, p)
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertNotNull(device.wait(Until.findObject(By.res("record")), 20_000))
        fun shows(title: String) = assertNotNull("the editor shows $title", device.wait(Until.findObject(By.res("title").text(title)), 30_000))
        val activity = Walk.shown()
        val file = word()
        test.runOnMainSync { activity.openFile(Uri.fromFile(file)) }
        shows("A long talk")
        val small = File(context.cacheDir, "Second.txt").apply { writeText("The second one.") }
        test.runOnMainSync { activity.openFile(Uri.fromFile(small)) }
        shows("Second")
        test.runOnMainSync { activity.openFile(Uri.fromFile(File(context.cacheDir, "not there.docx"))) }
        SystemClock.sleep(1500); shows("Second")
        device.findObject(By.res("done")).click()
        assertNotNull(device.wait(Until.findObject(By.res("record")), 12_000))
        var body = ""; test.runOnMainSync { body = Library.of(context).current!!.body }
        assertEquals("The second one.", body)
    }
}
