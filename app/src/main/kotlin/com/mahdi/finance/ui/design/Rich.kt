package com.mahdi.finance.ui.design

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import com.mahdi.finance.ui.Fmt

/**
 * Fills a localized template ("You keep %1$s") with styled pieces, so amounts inside sentences
 * keep their figures face. Placeholders are %1$s…%9$s; digits in the template follow the
 * digit preference.
 */
fun rich(template: String, vararg args: AnnotatedString): AnnotatedString = buildAnnotatedString {
    var i = 0
    val t = template
    while (i < t.length) {
        if (t[i] == '%' && i + 3 < t.length && t[i + 1].isDigit() && t[i + 2] == '$' && t[i + 3] == 's') {
            val n = t[i + 1] - '1'
            args.getOrNull(n)?.let { append(it) }
            i += 4
        } else {
            val start = i
            while (i < t.length && !(t[i] == '%' && i + 3 < t.length && t[i + 1].isDigit() && t[i + 2] == '$')) i++
            if (i == start) { append(t[i]); i++ } else append(Fmt.digits(t.substring(start, i)))
        }
    }
}

fun plain(s: String): AnnotatedString = AnnotatedString(s)
