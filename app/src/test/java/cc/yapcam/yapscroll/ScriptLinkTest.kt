package cc.yapcam.yapscroll

import org.junit.Assert.assertEquals
import org.junit.Test

class ScriptLinkTest {
    @Test fun whatGooglePlayPassesOn() {
        assertEquals("Ab3dEf6hIj", ScriptLink.idIn("utm_source=site&utm_medium=web&utm_campaign=script-transfer&script=Ab3dEf6hIj"))
        assertEquals("Ab3dEf6hIj", ScriptLink.idIn("script=Ab3dEf6hIj&utm_source=site"))
        assertEquals(null, ScriptLink.idIn("utm_source=google-play&utm_medium=organic"))
        assertEquals(null, ScriptLink.idIn("script=../../x&utm_source=site"))
        assertEquals(null, ScriptLink.idIn(""))
    }
}
