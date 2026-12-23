package cc.yapcam.yapscroll

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.ZipInputStream

/** A script out of a file: plain text, Word (.docx), PowerPoint (.pptx: its speaker notes, else its slides) or OpenDocument (.odt). */
object ScriptFile {
    const val LONGEST = 200_000
    private const val LARGEST = 30_000_000

    class Read(val title: String, val text: String)

    fun read(resolver: ContentResolver, uri: Uri): Read? = runCatching {
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: ""
        val text = resolver.openInputStream(uri)?.use { textOf(it) } ?: return null
        if (text.isBlank()) null else Read(name.substringBeforeLast('.').trim(), text.take(LONGEST))
    }.getOrNull()

    fun textOf(input: InputStream): String {
        val bytes = input.buffered().let { b -> val out = java.io.ByteArrayOutputStream(); val part = ByteArray(65536); while (out.size() < LARGEST) { val n = b.read(part); if (n < 0) break; out.write(part, 0, n) }; out.toByteArray() }
        if (bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) return office(bytes)
        if (bytes.take(5).toByteArray().decodeToString() == "{\\rtf") return rtf(bytes.toString(Charsets.ISO_8859_1))
        if (bytes.take(5).toByteArray().decodeToString() == "%PDF-") return ""
        return tidy(plain(bytes))
    }

    private fun plain(b: ByteArray): String = when {
        b.size > 1 && b[0] == 0xFF.toByte() && b[1] == 0xFE.toByte() -> String(b, 2, b.size - 2, Charsets.UTF_16LE)
        b.size > 1 && b[0] == 0xFE.toByte() && b[1] == 0xFF.toByte() -> String(b, 2, b.size - 2, Charsets.UTF_16BE)
        else -> runCatching { Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString().removePrefix("\uFEFF") }.getOrElse { String(b, charset("windows-1252")) }
    }

    private fun office(bytes: ByteArray): String {
        val parts = HashMap<String, String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.name == "word/document.xml" || e.name == "content.xml" || Regex("ppt/(slides/slide|notesSlides/notesSlide)\\d+\\.xml").matches(e.name) || e.name.startsWith("ppt/slides/_rels/"))
                    parts[e.name] = zip.readBytes().decodeToString()
            }
        }
        parts["word/document.xml"]?.let { return tidy(xml(it, "w:p", "w:t", breaks = listOf("w:br", "w:cr"), tab = "w:tab")) }
        parts["content.xml"]?.let { doc ->
            return tidy(entities(doc.replace(Regex("(?s)<office:annotation.*?</office:annotation>"), "").replace(Regex("<text:line-break/>"), "\n").replace(Regex("<text:(tab|s)[^>]*/>"), " ")
                .replace(Regex("</text:(p|h)>"), "\n\n").replace(Regex("<[^>]+>"), "")))
        }
        fun number(name: String) = Regex("\\d+").find(name.substringAfterLast('/'))!!.value.toInt()
        val slides = parts.keys.filter { it.startsWith("ppt/slides/slide") }.sortedBy(::number)
        val notes = slides.map { slide ->
            val target = parts["ppt/slides/_rels/" + slide.substringAfterLast('/') + ".rels"]?.let { Regex("notesSlides/notesSlide\\d+\\.xml").find(it)?.value } ?: return@map ""
            // The notes page also holds the slide's picture and number; the notes are the shape of type "body".
            Regex("(?s)<p:sp>.*?</p:sp>").findAll(parts["ppt/$target"] ?: "").filter { "type=\"body\"" in it.value }.joinToString("\n") { xml(it.value, "a:p", "a:t", listOf("a:br"), null) }
        }
        val spoken = if (notes.any { it.isNotBlank() }) notes else slides.map { xml(parts.getValue(it), "a:p", "a:t", listOf("a:br"), null) }
        return tidy(spoken.filter { it.isNotBlank() }.joinToString("\n\n"))
    }

    private fun xml(source: String, paragraph: String, text: String, breaks: List<String>, tab: String?): String {
        val out = StringBuilder()
        val stops = Regex("(?s)</$paragraph>|<$text(?: [^>]*)?>(.*?)</$text>" + breaks.joinToString("") { "|<$it(?: [^>]*)?/>" } + (tab?.let { "|<$it(?: [^>]*)?/>" } ?: ""))
        for (m in stops.findAll(source)) when {
            m.value.startsWith("</") -> out.append(if (paragraph == "w:p") "\n\n" else "\n")
            m.groups[1] != null -> out.append(entities(m.groupValues[1]))
            tab != null && m.value.startsWith("<$tab") -> out.append(' ')
            else -> out.append('\n')
        }
        return out.toString()
    }

    private fun entities(s: String) = Regex("&(#x?[0-9a-fA-F]+|\\w+);").replace(s) {
        val v = it.groupValues[1]
        when (v) {
            "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"
            else -> (if (v.startsWith("#x")) v.drop(2).toIntOrNull(16) else if (v.startsWith("#")) v.drop(1).toIntOrNull() else null)?.let { c -> String(Character.toChars(c)) } ?: it.value
        }
    }

    private fun rtf(s: String): String {
        val out = StringBuilder()
        val skip = ArrayDeque<Boolean>().apply { add(false) }
        var i = 0
        var after = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '{' -> { skip.addLast(skip.last()); i++; if (s.startsWith("\\*", i) || Regex("\\\\(fonttbl|colortbl|stylesheet|info|pict|header|footer|generator)").matchesAt(s, i)) skip[skip.size - 1] = true }
                c == '}' -> { if (skip.size > 1) skip.removeLast(); i++ }
                c == '\\' -> {
                    val m = Regex("\\\\(?:'([0-9a-fA-F]{2})|([a-zA-Z]+)(-?\\d+)? ?|(.))", RegexOption.DOT_MATCHES_ALL).matchAt(s, i)
                    if (m == null) { i++; continue }
                    i = m.range.last + 1
                    if (skip.last()) continue
                    val hex = m.groupValues[1]; val word = m.groupValues[2]; val n = m.groupValues[3].toIntOrNull()
                    when {
                        hex.isNotEmpty() -> if (after > 0) after-- else out.append(String(byteArrayOf(hex.toInt(16).toByte()), charset("windows-1252")))
                        word == "u" && n != null -> { out.append((if (n < 0) n + 65536 else n).toChar()); after = 1 }
                        word == "par" -> out.append("\n"); word == "line" -> out.append("\n"); word == "tab" -> out.append(' ')
                        word == "emdash" -> out.append(", "); word == "endash" -> out.append('-'); word == "rquote" || word == "lquote" -> out.append('\''); word == "rdblquote" || word == "ldblquote" -> out.append('"')
                        m.groupValues[4].let { it == "\\" || it == "{" || it == "}" } -> out.append(m.groupValues[4])
                        m.groupValues[4] == "~" -> out.append(' ')
                    }
                }
                c == '\r' || c == '\n' -> i++
                else -> { if (!skip.last()) { if (after > 0) after-- else out.append(c) }; i++ }
            }
        }
        return tidy(out.toString())
    }

    private fun tidy(s: String) = s.replace("\r\n", "\n").replace('\r', '\n').replace('\u00a0', ' ').replace(Regex("[ \\t]+\n"), "\n").replace(Regex("\n{3,}"), "\n\n").trim()
}
