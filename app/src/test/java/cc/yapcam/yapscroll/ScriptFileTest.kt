package cc.yapcam.yapscroll

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ScriptFileTest {
    private fun zip(vararg parts: Pair<String, String>) = ByteArrayOutputStream().also { out -> ZipOutputStream(out).use { z -> for ((name, text) in parts) { z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry() } } }.toByteArray().inputStream()

    @Test fun word() = assertEquals("Hello & welcome.\n\nSecond line\nbroken here",
        ScriptFile.textOf(zip("word/document.xml" to "<w:document><w:body><w:p><w:pPr/><w:r><w:t>Hello &amp; </w:t></w:r><w:r><w:t xml:space=\"preserve\">welcome.</w:t></w:r></w:p><w:p><w:r><w:t>Second line</w:t><w:br/><w:t>broken here</w:t></w:r></w:p></w:body></w:document>")))

    @Test fun slidesWithNotes() = assertEquals("Say this first.\n\nThen this.",
        ScriptFile.textOf(zip("ppt/slides/slide1.xml" to "<p:sld><a:p><a:r><a:t>Title</a:t></a:r></a:p></p:sld>", "ppt/slides/slide2.xml" to "<p:sld><a:p><a:r><a:t>Two</a:t></a:r></a:p></p:sld>",
            "ppt/slides/_rels/slide1.xml.rels" to "<Relationship Target=\"../notesSlides/notesSlide2.xml\"/>", "ppt/slides/_rels/slide2.xml.rels" to "<Relationship Target=\"../notesSlides/notesSlide1.xml\"/>",
            "ppt/notesSlides/notesSlide2.xml" to "<p:sp><p:ph type=\"sldNum\"/><a:p><a:r><a:t>7</a:t></a:r></a:p></p:sp><p:sp><p:ph type=\"body\" idx=\"1\"/><a:p><a:r><a:t>Say this first.</a:t></a:r></a:p></p:sp>",
            "ppt/notesSlides/notesSlide1.xml" to "<p:sp><p:ph type=\"body\" idx=\"1\"/><a:p><a:r><a:t>Then this.</a:t></a:r></a:p></p:sp>")))

    @Test fun openDocument() = assertEquals("One\n\nTwo  three", ScriptFile.textOf(zip("content.xml" to "<office:text><text:h>One</text:h><text:p>Two <text:s/>three</text:p></office:text>")))

    @Test fun rich() = assertEquals("Café \"now\"\nnext \u2019", ScriptFile.textOf("{\\rtf1\\ansi{\\fonttbl{\\f0 Arial;}}{\\*\\generator x;}\\f0 Caf\\'e9 \\ldblquote now\\rdblquote\\par next \\u8217?\\par}".byteInputStream(Charsets.ISO_8859_1)))

    @Test fun plain() { assertEquals("é one\n\ntwo", ScriptFile.textOf("\uFEFFé one\r\n\r\n\r\n\r\ntwo ".byteInputStream())); assertEquals("é", ScriptFile.textOf(byteArrayOf(0xE9.toByte()).inputStream())) }
}
