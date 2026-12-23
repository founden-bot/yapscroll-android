package cc.yapcam.yapscroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cases the iPhone app's matcher is held to (Tests/Follower*Checks.swift), here for the same rules in Kotlin. */
class FollowerTest {
    private fun check(good: Boolean, what: String) = assertTrue(what, good)
    private fun check(got: Int, want: Int, what: String) = assertEquals(what, want, got)

    @Test fun places() {
        var f = Follower("Welcome to the show. Today we talk about great ideas and simple tools.")
        check(f.follow("welcome to the show", "0") == 4, "exact alignment")
        check(f.follow("welcome to the show", "0") == 4, "duplicate partial is idempotent")
        check(f.follow("welcome to the show today we talk", "0") == 7, "partial revision advances")
        check(f.follow("", "1") == 7, "silence holds position")
        check(f.follow("purple dinosaurs eat umbrellas", "2") == 7, "unrelated speech holds position")
        check(f.follow("about really great ideas and simple tools", "3") == 13, "ad-lib insertion tolerated")
        f.seek(0)
        check(f.position == 0, "restart clears cursor")
        var repeatScript = Follower("Start right here then take a breath start right here and carry on")
        check(repeatScript.follow("start right here", "0") == 3, "repeated phrase chooses nearest occurrence")
        check(repeatScript.follow("start right here", "0") == 3, "duplicate does not jump to later repeated phrase")
        check(repeatScript.follow("start right", "0") == 3, "shortened recognition revision does not jump ahead")
        check(repeatScript.follow("start right here then take a breath", "0") == 7, "expanded revision remains aligned")
        check(repeatScript.follow("start right here", "1") == 10, "new segment can follow a genuinely repeated phrase")
        check(Follower.tokenize("Don’t panic. Café, 42!") == listOf("dont", "panic", "cafe", "42"), "Unicode and apostrophes")
        var one = Follower("one two three")
        check(one.follow("three", "0") == 0, "single word cannot jump ahead")
        check(one.follow("one", "1") == 1, "next single word advances")
        var empty = Follower("")
        check(empty.follow("anything", "0") == 0, "empty script is safe")
        one.seek(999)
        check(one.position == 3, "seek bounded by script length")
        var recovery = Follower("We start here. Tomorrow we build useful tools for everyone. Then we share our work.")
        check(recovery.follow("we start here", "0") == 3, "establish position before an ad-lib")
        check(recovery.follow("we start here actually val me explain a little tomorrow we build", "0") == 6,
              "fresh exact words recover immediately despite earlier ad-lib words")
        check(recovery.follow("we start here actually val me explain a little tomorrow we build useful tools", "0") == 8,
              "recovery continues on the very next partial result")
        check(recovery.follow("we start here actually val me explain a little tomorrow we build", "0") == 8,
              "shorter revised result never moves the recovered cursor")
        check(recovery.follow("we start here actually val me explain a little tomorrow we build useful tools for everyone", "0") == 10,
              "expanded result resumes after a shorter revision")
        var nearest = Follower("Start here now. Read this line then pause. Read this line then stop.")
        nearest.follow("start here now", "0")
        check(nearest.follow("um actually something completely different read this line", "1") == 6,
              "after an ad-lib, a phrase the script repeats resumes at its occurrence right after the place")
        var far = Follower("Start here now. One two three four five six seven eight nine ten eleven twelve distant unique phrase.")
        far.follow("start here now", "0")
        check(far.follow("um actually something completely different distant unique phrase", "1") == 18,
              "three distinctive words pick the reader up further on")
        check(far.follow("um actually something completely different one two", "2") == 18,
              "words already passed never move the place back")
        var common = Follower("Start here now. We walk on through the town and past the old mill until the river bends to the sea.")
        common.follow("start here now", "0")
        check(common.follow("um actually something completely different to the", "1") == 3,
              "small common words far ahead do not move the place")
        // Speech is rarely word for word: a changed word, a dropped word or a
        // filler carries the reader on without waiting.
        var loose = Follower("Today I want to talk about building habits that last. Most people start with big goals and quit within weeks.")
        check(loose.follow("today i want to talk about making habits that last", "0") == 10, "a changed word does not stop the script")
        check(loose.follow("most people start with um huge goals and quit", "1") == 18, "fillers and a synonym carry the reader on")
        check(loose.follow("most people start with um huge goals and quit in weeks", "1") == 20, "a small word said differently is followed")
        var forms = Follower("She follows five simple rules every morning.")
        check(forms.follow("she follow 5 simple rules", "0") == 5, "word forms and numbers match their written form")
        var skipped = Follower("Welcome back to the channel. Today we test a new camera. It records in four k. The battery lasts all day. Let us begin.")
        skipped.follow("welcome back to the channel", "0")
        check(skipped.follow("the battery lasts", "1") == 19, "skipping two sentences, three distinctive words pick the reader up")
        // Scripts in every language: words are words as they are spoken, so a
        // fixed speed in words a minute reads the same in any of them.
        check(Follower.wordRanges("नमस्ते दोस्तों, आज हम शुरू करते हैं").size == 7, "Hindi vowel signs stay inside their word")
        check(Follower.wordRanges("Привет, друзья! Сегодня я покажу вам камеру.").size == 7, "Cyrillic words")
        check(Follower.wordRanges("مرحبا بكم في القناة").size == 4, "Arabic words")
        check(Follower.tokenize("안녕하세요 여러분, 오늘은 카메라를 소개합니다.").size == 5, "Korean words are spaced")
    }

    @Test fun jumpsAndStalls() {
        val middle = "We cannot predict every change in the coming years so we prepare carefully and keep learning from what happens around us each day while choosing our own next steps with care"
        var jump = Follower("Your future is not secure. That is certain. $middle. That's certain. Keep reading.")
        check(jump.follow("your future is not secure", "0"), 5, "establish the reported phrase")
        check(jump.follow("that's certain", "1"), 8, "contraction must match here instead of a later exact phrase")

        var shortJump = Follower("We start here. $middle. That is certain.")
        shortJump.follow("we start here", "0")
        check(shortJump.follow("is certain", "1"), 3, "two common words cannot skip a paragraph")

        var stall = Follower("That's the end of it. Now we begin again.")
        for ((index, text) in listOf("that is", "the", "end", "of", "it").withIndex()) {
            stall.follow(text, index.toString())
        }
        check(stall.position, 5, "expanded contraction followed by short segments must not deadlock")

        var misheard = Follower("We reach the end of it. Now we begin again.")
        misheard.follow("we reach the", "0")
        for ((index, text) in listOf("and", "of", "it").withIndex()) {
            misheard.follow(text, (index + 1).toString())
        }
        check(misheard.position, 6, "subsequent words recover one misheard word across segment boundaries")

        var local = Follower("We reach the end of it. Now we begin again.")
        local.follow("we reach the", "0")
        check(local.follow("and of it", "1"), 6, "two local confirmed words tolerate one recognition error")

        val readings = listOf(
            "Your future is not secure. That is certain. Keep reading the next sentence." to "your future is not secure that's certain keep reading the next sentence",
            "That's the end of it. Now we're ready and we won't stop." to "that is the end of it now we are ready and we will not stop",
            "We reach the end of it. Now we begin again." to "we reach the and of it now we begin again",
            "Well I'll say it's clear we're ready. Don't stop here." to "well i will say it is clear we are ready do not stop here"
        )
        for ((script, spoken) in readings) {
            val tokens = spoken.split(" ")
            for (size in 1..tokens.size) {
                var follower = Follower(script)
                for (start in 0 until tokens.size step size) {
                    val end = minOf(tokens.size, start + size)
                    for (partialEnd in start + 1..end) {
                        follower.follow(tokens.subList(start, partialEnd).joinToString(" "), start.toString())
                    }
                }
                check(follower.position, follower.size, "complete reading with volatile revisions and segment size $size: $spoken")
            }
        }

        var stale = Follower("one two one two three")
        check(stale.follow("one", "a"), 1, "first segment")
        check(stale.follow("two", "b"), 2, "next segment")
        check(stale.follow("one two", "a"), 2, "late prior-segment revision must not replay repeated words")
        check(stale.follow("one", "c"), 3, "fresh repeated word still advances")
        check(stale.follow("", "d"), 3, "silence never advances")

        var shortened = Follower("one two two three")
        check(shortened.follow("one two", "a"), 2, "position before shortened revision")
        check(shortened.follow("two", "a"), 2, "short revision cannot consume the next identical word")
        check(shortened.follow("one two two", "a"), 3, "expanded revision can consume genuine repetition")

        var final = Follower("We know it's")
        check(final.follow("we know it", "a"), 2, "partial contraction cannot finish a written word")
        check(final.follow("is", "b"), 3, "split contraction completes its written word")

        // Reported stall: recognition missed a sentence, the reader went on.
        val habits = "Today I want to talk about building habits that last. Most people start with big goals and quit within weeks. The trick is to make every step so small that you cannot fail. Then you repeat it every single day."
        var behind = Follower(habits)
        behind.follow("today i want to talk about building habits that last", "a")
        val nextSentence = "the trick is to make every step so small".split(" ")
        for (count in 1..nextSentence.size) behind.follow(nextSentence.take(count).joinToString(" "), "b")
        check(behind.position, 29, "a reader a whole sentence ahead is caught up by exact unique words")

        var threeFar = Follower(habits)
        threeFar.follow("today i want to talk about building habits that last", "a")
        check(threeFar.follow("so small that", "b"), 10, "three words cannot move the cursor more than eight words")

        var fourFar = Follower(habits)
        fourFar.follow("today i want to talk about building habits that last", "a")
        check(fourFar.follow("to make every step", "b"), 27, "four exact words may catch up within twenty-four words")

        val repeated = "Start the show now. We open with a short story of the ocean and the moon. Talk about the plan for the day. " + middle + ". Talk about the plan for the week. Finish strong."
        var ambiguous = Follower(repeated)
        ambiguous.follow("start the show now", "a")
        check(ambiguous.follow("about the plan for", "b"), 4, "a phrase that appears twice ahead never jumps")

        val longWords = (0 until 90).map { "word$it" }
        var long = Follower(longWords.joinToString(" ") + " finish")
        check(long.follow(longWords.joinToString(" "), "a"), 90, "long contiguous result is not limited by the rolling context window")
        check(long.follow("finish", "b"), 91, "next segment after a long result")
    }
}
