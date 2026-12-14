package com.applemusicktv.i18n

import com.applemusicktv.data.network.LyricLine
import com.applemusicktv.data.network.LyricWord
import com.github.houbb.opencc4j.util.ZhConverterUtil

enum class LyricsScript {
    Original, Simplified, Traditional;

    fun step(direction: Int) = entries[(ordinal + direction + entries.size) % entries.size]

    /** Convert display copies only. The player and saved lyrics always keep the source text. */
    fun convert(lines: List<LyricLine>): List<LyricLine> {
        if (this == Original) return lines
        return lines.map { line ->
            val text = convertText(line.text)
            val background = line.background?.let { bg ->
                val backing = convertText(bg.text)
                bg.copy(text = backing, words = alignWords(bg.text, backing, bg.words))
            }
            line.copy(text = text, words = alignWords(line.text, text, line.words), background = background)
        }
    }

    private fun convertText(text: String): String = when (this) {
        Original -> text
        Simplified -> ZhConverterUtil.toSimple(text)
        Traditional -> ZhConverterUtil.toTraditional(text)
    }

    // Convert whole phrases first ("头发" → "頭髮", "发光" → "發光"), then reuse each
    // timed span's original character range. A Han character can occupy two UTF-16 units.
    private fun alignWords(source: String, result: String, words: List<LyricWord>): List<LyricWord> {
        if (source == result || words.isEmpty()) return words
        val sameCount = source.codePointCount(0, source.length) == result.codePointCount(0, result.length)
        var cursor = 0
        return words.map { word ->
            val start = source.indexOf(word.text, cursor)
            if (start < 0 || !sameCount) {
                word.copy(text = convertText(word.text))
            } else {
                cursor = start + word.text.length
                val from = result.offsetByCodePoints(0, source.codePointCount(0, start))
                val to = result.offsetByCodePoints(from, source.codePointCount(start, cursor))
                word.copy(text = result.substring(from, to))
            }
        }
    }
}
