package cc.yapcam.yapscroll

import java.text.BreakIterator
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Finds where the reader is in the script from what was heard, the way a listener would: by the words that carry the
 * script's meaning. People change a word, drop one, add "um", ad-lib a sentence or skip a line and pick the story up
 * further on; the follower expects all of that. The same rules as YapCam's on the iPhone (ScriptFollower.swift), with
 * the same tests.
 *
 * Every script word has a weight: words that occur once weigh most, repeated ones less, function words almost nothing.
 * A local alignment of the last heard words against the script around and ahead of the reader finds the place they best
 * explain. The place moves on as soon as the evidence outweighs the jump: the next word needs one match, a skipped line
 * a few distinctive ones, and a phrase that fits two places moves nothing. It never moves back on its own.
 */
class Follower(script: String) {
    /** Where each written word stands in the script. */
    val ranges: List<IntRange> = wordRanges(script)
    val size get() = ranges.size
    var position = 0
        private set

    private class Term(val text: String, val weight: Double = 1.0)

    private val speech: List<Term>
    private val offsets: IntArray
    private val lexicalAt = HashMap<Int, Int>()
    private var lastUpdate = ""
    private var segment = ""
    private var segmentTokens = 0
    private var previousTokens: List<String> = emptyList()
    private var context: List<String> = emptyList()
    private val retired = ArrayDeque<String>()

    init {
        val spoken = ArrayList<String>()
        val starts = ArrayList<Int>().apply { add(0) }
        // A script says most of its words again and again: each is taken apart once.
        val known = HashMap<String, List<String>>()
        ranges.forEachIndexed { index, range ->
            val start = spoken.size
            spoken += known.getOrPut(script.substring(range)) { expand(fold(script.substring(range))) }
            for (end in start + 1 until spoken.size) lexicalAt[end] = index
            starts += spoken.size
            lexicalAt[spoken.size] = index + 1
        }
        offsets = starts.toIntArray()
        val counts = spoken.groupingBy { it }.eachCount()
        speech = spoken.map {
            val base = if (it in FUNCTION_WORDS || it.length <= (if (dense(it)) 1 else 2)) 0.25 else 1.0
            Term(it, base / sqrt(counts.getValue(it).toDouble()))
        }
    }

    fun seek(to: Int) {
        position = to.coerceIn(0, size)
        lastUpdate = ""; segment = ""; segmentTokens = 0
        previousTokens = emptyList(); context = emptyList(); retired.clear()
    }

    /** [heard] is everything recognized in this utterance so far, [segment] the utterance it belongs to. */
    fun follow(heard: String, segment: String): Int {
        val tokens = speechTokens(heard)
        val signature = segment + ":" + tokens.joinToString(" ")
        if (signature == lastUpdate || tokens.isEmpty() || position >= size) return position
        if (segment != this.segment) {
            // A late revision of older sound is not another utterance.
            if (segment in retired) return position
            if (this.segment.isNotEmpty()) { retired.addLast(this.segment); while (retired.size > 32) retired.removeFirst() }
            context = (context + previousTokens).takeLast(16)
            this.segment = segment
            segmentTokens = 0
        }
        val shortened = tokens.size < segmentTokens
        segmentTokens = max(segmentTokens, tokens.size)
        lastUpdate = signature
        previousTokens = tokens
        // A revision that drops words is recognition changing its mind about sound already followed.
        if (shortened) return position
        val cursor = offsets[position]
        // Words spoken exactly at the place always carry the reader on.
        val exact = cursor + tokens.size
        if (exact <= speech.size && tokens.indices.all { speech[cursor + it].text == tokens[it] }) {
            lexicalAt[exact]?.let { position = max(position, it); return position }
        }
        val end = place((context + tokens).takeLast(LISTENING).map { Term(it) }, cursor)
        if (end != null) lexicalEnd(end)?.let { position = max(position, it) }
        return position
    }

    private fun lexicalEnd(end: Int): Int? {
        var i = end
        while (i > 0 && i !in lexicalAt) i--
        return lexicalAt[i]
    }

    private class Cell(
        @JvmField var score: Double = 0.0, @JvmField var fresh: Double = 0.0, @JvmField var freshMatches: Int = 0,
        @JvmField var anchors: Int = 0, @JvmField var end: Int = -1, @JvmField var heard: Int = -1,
    ) { fun copy() = Cell(score, fresh, freshMatches, anchors, end, heard) }

    /** The speech position the heard words put the reader at, or null to hold. */
    private fun place(heard: List<Term>, cursor: Int): Int? {
        val count = heard.size
        val lower = max(0, cursor - count - 6)
        val upper = min(speech.size, cursor + LOOKAHEAD)
        if (count == 0 || upper <= lower) return null
        val width = upper - lower
        var previous = Array(width + 1) { Cell() }
        val candidates = HashMap<Int, Cell>()
        for (i in 0 until count) {
            val spoken = heard[i]
            val insertion = if (spoken.text in FILLERS) 0.02 else 0.12
            val row = Array(width + 1) { Cell() }
            for (j in 1..width) {
                val term = speech[lower + j - 1]
                val alike = similarity(spoken.text, term.text)
                var best = Cell()
                val diagonal = previous[j - 1].copy()
                if (alike >= 0.55) {
                    diagonal.score += term.weight * alike + 0.05
                    diagonal.end = lower + j
                    diagonal.heard = i
                    if (lower + j > cursor) { diagonal.fresh += term.weight * alike; diagonal.freshMatches++ } else diagonal.anchors++
                } else diagonal.score -= 0.3
                if (diagonal.score > best.score) best = diagonal
                if (previous[j].score - insertion > best.score) best = previous[j].copy().also { it.score -= insertion }
                val skipped = 0.04 + 0.1 * term.weight
                if (row[j - 1].score - skipped > best.score) best = row[j - 1].copy().also { it.score -= skipped }
                row[j] = best
                if (i == count - 1 && best.score > 0 && best.end >= 0 && (candidates[best.end]?.let { it.score < best.score } != false)) candidates[best.end] = best
            }
            previous = row
        }
        // Only what was just said places the reader.
        val recent = candidates.values.filter { it.heard >= count - 2 }
        val strongest = candidates.values.maxOfOrNull { it.score } ?: 0.0
        for (best in recent.filter { it.end > cursor }.sortedWith(compareByDescending<Cell> { it.score }.thenBy { it.end })) {
            val distance = best.end - cursor
            if (distance <= 2) { if (best.freshMatches >= 1) return best.end; continue }
            if (distance <= 6) {
                val carried = best.anchors > 0 && (best.freshMatches >= 2 || best.fresh >= 0.85)
                if (!carried && !(best.freshMatches >= 2 && best.fresh >= 0.85)) continue
            } else {
                val needed = if (distance <= 20) 1.5 else if (distance <= 60) 2.1 else 2.8
                if (best.fresh < needed || best.freshMatches < 2) continue
            }
            if (best.score < strongest - (if (distance <= 6) 0.35 else 0.0)) continue
            // Words that fit another place about as well move nothing.
            if (recent.any { abs(it.end - best.end) > 3 && it.score >= best.score - 0.35 }) continue
            return best.end
        }
        return null
    }

    companion object {
        private const val LOOKAHEAD = 220
        private const val LISTENING = 14
        private val WORD = Regex("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*(?:[’'][\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*)*").toPattern()
        /** Writing that puts no spaces between words. */
        private val UNSPACED = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsThai}\\p{IsLao}\\p{IsKhmer}\\p{IsMyanmar}]")
        private val MARKS = Regex("[\\u0300-\\u036f]")

        fun wordRanges(text: String): List<IntRange> {
            val out = ArrayList<IntRange>()
            fun add(part: String, from: Int) = WORD.each(part) { out += (from + it.start()) until (from + it.end()) }
            if (!UNSPACED.containsMatchIn(text)) return out.also { add(text, 0) }
            val words = BreakIterator.getWordInstance(Locale.ROOT).apply { setText(text) }
            var from = words.first()
            var to = words.next()
            while (to != BreakIterator.DONE) {
                val part = text.substring(from, to)
                if (UNSPACED.containsMatchIn(part)) out += from until to
                else add(part, from)
                from = to
                to = words.next()
            }
            return out
        }

        fun fold(word: String): String = if (word.all { it < '\u0080' }) word.lowercase(Locale.ROOT) else
            Normalizer.normalize(MARKS.replace(Normalizer.normalize(word, Normalizer.Form.NFKD), ""), Normalizer.Form.NFC).lowercase(Locale.ROOT).replace('’', '\'').let { if (UNSPACED.containsMatchIn(it)) simplified(it) else it }

        /** Speech is heard in simplified Chinese characters; a script in traditional ones is matched in the same. Set by the app: only Android knows the table. */
        var simplified: (String) -> String = { it }

        fun tokenize(text: String): List<String> = wordRanges(text).map { fold(text.substring(it)).replace("'", "") }

        fun dense(word: String) = word.any { it in '\u3040'..'\u30ff' || it in '\u3400'..'\u9fff' || it in '\uac00'..'\ud7af' || it in '\uf900'..'\ufaff' }

        private fun speechTokens(text: String) = wordRanges(text).flatMap { expand(fold(text.substring(it))) }

        private val IS = setOf("that's", "it's", "he's", "she's", "there's", "here's", "what's", "who's", "where's")
        private val ENDINGS = listOf("n't" to "not", "'re" to "are", "'ve" to "have", "'ll" to "will", "'m" to "am")

        private fun expand(word: String): List<String> {
            when (word) {
                "can't", "cannot" -> return listOf("can", "not")
                "won't" -> return listOf("will", "not")
                "shan't" -> return listOf("shall", "not")
                in IS -> return listOf(word.dropLast(2), "is")
            }
            for ((ending, full) in ENDINGS) if (word.endsWith(ending) && word.length > ending.length) return listOf(word.dropLast(ending.length), full)
            return listOf(word.replace("'", ""))
        }

        /** How surely a heard word is this script word, from 0 to 1. */
        fun similarity(a: String, b: String): Double {
            if (a == b) return 1.0
            val x = number(a); val y = number(b)
            if (x != null && y != null) return if (x == y) 0.95 else 0.0
            val longer = max(a.length, b.length)
            // Short words misheard by one sound: "and" for "end".
            if (a.length == 3 && b.length == 3) return if (editDistance(a, b) == 1) 0.6 else 0.0
            if (longer < 4 || min(a.length, b.length) < 3) return 0.0
            if (abs(a.length - b.length) <= (longer * 0.28).toInt()) {
                val close = 1 - editDistance(a, b).toDouble() / longer
                if (close >= 0.72) return close * 0.85
            }
            // One stem, another ending: "build" and "building".
            var shared = 0
            while (shared < min(a.length, b.length) && a[shared] == b[shared]) shared++
            return if (shared >= 5 || (shared >= 4 && shared.toDouble() / longer >= 0.6)) 0.7 else 0.0
        }

        private fun editDistance(a: String, b: String): Int {
            val row = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var diagonal = row[0]
                row[0] = i
                for (j in 1..b.length) {
                    val above = row[j]
                    row[j] = min(min(row[j] + 1, row[j - 1] + 1), diagonal + if (a[i - 1] == b[j - 1]) 0 else 1)
                    diagonal = above
                }
            }
            return row[b.length]
        }

        private fun number(word: String) = word.toIntOrNull() ?: NUMBERS[word]

        private val NUMBERS: Map<String, Int> = HashMap<String, Int>().apply {
            listOf(
                "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty",
                "nul een twee drie vier vijf zes zeven acht negen tien elf twaalf dertien veertien vijftien zestien zeventien achttien negentien twintig",
                "null eins zwei drei vier funf sechs sieben acht neun zehn elf zwolf",
                "zero un deux trois quatre cinq six sept huit neuf dix onze douze",
                "cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce",
                "zero uno due tre quattro cinque sei sette otto nove dieci undici dodici",
                "zero um dois tres quatro cinco seis sete oito nove dez onze doze",
            ).forEach { line -> line.split(" ").forEachIndexed { value, word -> putIfAbsent(word, value) } }
            putAll(mapOf("thirty" to 30, "forty" to 40, "fifty" to 50, "hundred" to 100, "thousand" to 1000, "dertig" to 30, "veertig" to 40, "vijftig" to 50, "honderd" to 100, "duizend" to 1000))
        }

        private fun words(text: String) = text.split(" ").toHashSet()

        private val FILLERS = words("um uh uhm umm erm er hmm mm eh ehm euh like so okay ok right well actually basically yeah nou dus eigenlijk zeg maar gewoon ja also alors bueno pues allora tipo")

        /** Words that hold sentences together: hearing one says little about where the reader is. */
        private val FUNCTION_WORDS = words(
            "a an the and or but so if then than that this these those there here what which who whom whose when where why how i me my mine we us our ours you your yours he him his she her " +
            "hers it its they them their theirs is am are was were be been being have has had do does did will would shall should can could may might must of to in on at by for with from up " +
            "down out off over under into onto about as just very too also not no yes all any some each every one own such only same more most much many now get got let lets " +
            "de het een en of maar want dus dat die dit deze wat wie waar hoe als dan toen ik jij je hij zij ze wij we jullie u mij me jou hem haar ons onze hun hen mijn jouw uw zich " +
            "er hier daar in op aan met van voor naar bij uit om over onder door tot te ook nog al wel toch even zo heel is ben bent zijn was waren heb hebt heeft hebben had wordt worden werd " +
            "zal zou kan kun kunt kunnen moet mag wil niet geen gaat gaan " +
            "der die das den dem des ein eine einen einem einer und oder aber dass wenn ich du er sie es wir ihr mich dich sich uns euch mein dein sein unser ist bin bist sind war hat habe " +
            "haben wird werden mit von zu im auf an fur aus bei nach auch noch nicht kein so wie " +
            "le la les un une des du et ou mais donc que qui je tu il elle nous vous ils elles mon ma mes ton ta son sa ses est suis sont etre ai avoir dans sur pour avec par pas " +
            "ne ce cette ces au aux se en y " +
            "el los las una unos o pero yo usted nosotros es estoy esta con por para sin del lo gli uno e che io noi voi sono per di da della os " +
            "as um uma eu voce ele ela nos sao com do em no na nao",
        )
    }
}
