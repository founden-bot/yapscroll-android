package cc.yapcam.yapscroll

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** A speech library that takes the app down is left alone after the second time. */
@RunWith(AndroidJUnit4::class)
class GuardTest {
    @Test fun leavesItAloneAfterTwoFalls() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "guard").apply { deleteRecursively(); mkdirs() }
        var starts = 0
        assertEquals("a start that ends well", 7, Listener.guarded(dir) { starts++; 7 })
        assertEquals("leaves no mark", 0, dir.list()!!.size)
        // A crash never comes back from the library: what it leaves behind is the mark.
        repeat(2) { runCatching { Listener.guarded(dir) { starts++; error("as if it fell") } } }
        assertTrue("the third start is refused", runCatching { Listener.guarded(dir) { starts++ } }.isFailure)
        assertEquals("the library was not started again", 3, starts)
        dir.deleteRecursively()
    }
}
