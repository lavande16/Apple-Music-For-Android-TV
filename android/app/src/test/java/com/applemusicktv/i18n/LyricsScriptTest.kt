package com.applemusicktv.i18n

import com.applemusicktv.data.network.LyricBackground
import com.applemusicktv.data.network.LyricLine
import com.applemusicktv.data.network.LyricWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LyricsScriptTest {
    @Test fun simplifiedConvertsLeadAndBackingWithoutChangingTimesOrSource() {
        val source = listOf(LyricLine(100, 900, "愛 你 🎵",
            listOf(LyricWord(100, 300, "愛"), LyricWord(400, 900, "你")),
            LyricBackground(200, 700, "（音樂）", listOf(LyricWord(300, 500, "音樂")))))
        val expected = LyricLine(100, 900, "爱 你 🎵",
            listOf(LyricWord(100, 300, "爱"), LyricWord(400, 900, "你")),
            LyricBackground(200, 700, "（音乐）", listOf(LyricWord(300, 500, "音乐"))))
        assertEquals(expected, LyricsScript.Simplified.convert(source).single())
        assertSame(source, LyricsScript.Original.convert(source))
        assertEquals("愛 你 🎵", source.single().text)
        assertEquals("音樂", source.single().background!!.words.single().text)
    }

    @Test fun traditionalUsesPhraseContextAcrossIndividualTimedCharacters() {
        val timed = listOf("头", "发", "发", "光").mapIndexed { i, text ->
            LyricWord(i * 100L, i * 100L + 100, text)
        }
        val source = LyricLine(0, 400, "🎵 头发 发光!", timed)
        val output = LyricsScript.Traditional.convert(listOf(source)).single()
        assertEquals("🎵 頭髮 發光!", output.text)
        assertEquals(listOf("頭", "髮", "發", "光"), output.words.map { it.text })
        assertEquals(timed.map { it.startMs }, output.words.map { it.startMs })
    }

    @Test fun handlesPlainLyricsAndLeavesOtherTextAlone() {
        val source = listOf(LyricLine(-1, text = "風與雲"), LyricLine(500, 900, "Hey, 123!"))
        assertEquals(listOf("风与云", "Hey, 123!"), LyricsScript.Simplified.convert(source).map { it.text })
        assertEquals(emptyList<LyricLine>(), LyricsScript.Traditional.convert(emptyList()))
    }
}
