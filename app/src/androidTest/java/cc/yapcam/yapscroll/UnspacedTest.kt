package cc.yapcam.yapscroll

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Writing without spaces is cut into words by Android itself, so these cases run on a phone. */
@RunWith(AndroidJUnit4::class)
class UnspacedTest {
    private fun check(good: Boolean, what: String) = assertTrue(what, good)

    @Test fun places() {
        val japanese = "皆さん、こんにちは。今日は新しいカメラを紹介します。"
        check(Follower.wordRanges(japanese).size >= 8, "Japanese splits into words, not one run per sentence")
        check(Follower.wordRanges(japanese).size <= 20, "Japanese words are words, not single characters")
        check(Follower.wordRanges("大家好，今天我给大家介绍一台新相机。").size >= 6, "Chinese splits into words")
        check(Follower.wordRanges("สวัสดีครับ วันนี้เราจะมาแนะนำกล้องใหม่").size >= 5, "Thai splits into words")
        check(Follower.tokenize("今日はYapCamの2つの機能を紹介します") .contains("yapcam"), "a Latin name inside Japanese stays one word")
        check(Follower.dense("今日") && Follower.dense("오늘") && !Follower.dense("today"), "dense writing")
        var ja = Follower("皆さん、こんにちは。今日は新しいカメラを紹介します。まず、画質を見てください。最後に、価格をお伝えします。")
        val jaStart = ja.follow("皆さんこんにちは今日は新しいカメラを紹介します", "0")
        check(jaStart >= 6, "Japanese speech is followed")
        check(ja.follow("えーと最後に価格をお伝えします", "1") > jaStart, "a skip in Japanese picks the reader up further on")
        var zh = Follower("大家好，今天我给大家介绍一台新相机。首先看看画质。最后说说价格。")
        val zhStart = zh.follow("大家好今天我给大家介绍一台新相机", "0")
        check(zhStart >= 5, "Chinese speech is followed")
        check(zh.follow("嗯最后说说价格", "1") >= zhStart, "Chinese never moves back")
        var ko = Follower("안녕하세요 여러분. 오늘은 새로운 카메라를 소개합니다. 마지막으로 가격을 알려드릴게요.")
        check(ko.follow("안녕하세요 여러분 오늘은 새로운 카메라를 소개합니다", "0") == 6, "Korean speech is followed")
        var ru = Follower("Привет, друзья! Сегодня я покажу вам новую камеру. В конце расскажу о цене.")
        check(ru.follow("привет друзья сегодня я покажу вам новую камеру", "0") == 8, "Russian speech is followed")
    }

    @Test fun traditionalIsMatchedToSimplified() {
        val t = android.icu.text.Transliterator.getInstance("Traditional-Simplified")
        Follower.simplified = { t.transliterate(it) }
        val f = Follower("\u4f60\u597d\uff0c\u4eca\u5929\u6211\u60f3\u4ecb\u7d39\u4e00\u53f0\u65b0\u76f8\u6a5f\u3002")
        assertTrue(f.follow("\u4f60\u597d\u4eca\u5929\u6211\u60f3\u4ecb\u7ecd\u4e00\u53f0\u65b0\u76f8\u673a", "0") >= f.size - 1)
        Follower.simplified = { it }
    }
}
