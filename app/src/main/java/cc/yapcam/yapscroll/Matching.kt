package cc.yapcam.yapscroll

import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Every place the pattern fits, one after the other. Kotlin's Regex.findAll, matchAt and replace with a function make a new
 * matcher for every place, and on Android a matcher copies the whole text it is given: a long script took seconds, a big
 * Word file a minute. One matcher goes through any text in one pass.
 */
internal inline fun Pattern.each(text: CharSequence, what: (Matcher) -> Unit) {
    val m = matcher(text)
    while (m.find()) what(m)
}
