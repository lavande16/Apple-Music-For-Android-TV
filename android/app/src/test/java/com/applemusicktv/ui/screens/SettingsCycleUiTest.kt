package com.applemusicktv.ui.screens

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.applemusicktv.i18n.AppLanguage
import com.applemusicktv.i18n.LanguageChoice
import com.applemusicktv.i18n.LyricsScript
import com.applemusicktv.data.network.LyricLine
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import com.applemusicktv.ui.theme.AppPalette
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28], application=Application::class, qualifiers="w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsCycleUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Before fun setup() { AppLanguage.initialize(compose.activity); AppLanguage.select(LanguageChoice.Chinese); AppPalette.setDark(compose.activity, false) }
    @After fun cleanup() { AppLanguage.select(LanguageChoice.System); AppPalette.setDark(compose.activity, false) }
    @Test fun appearanceBothButtonsAlwaysToggle() {
        compose.setContent { AppearanceSettingsSection() }
        for (button in listOf("+", "+", "−", "−")) {
            val before = AppPalette.isDark
            compose.onNodeWithText(button).assertIsEnabled().performClick()
            compose.runOnIdle { assertEquals(!before, AppPalette.isDark) }
        }
    }
    @Test fun lyricsScriptCyclesIndependentlyAndRestoresOriginal() {
        compose.setContent { LanguageSettingsSection() }
        compose.onNodeWithText("歌词繁简转换").assertIsDisplayed()
        compose.onNodeWithText("保持原文").assertIsDisplayed()
        compose.onAllNodesWithText("+").onLast().performClick()
        compose.onNodeWithText("繁体转简体").assertIsDisplayed()
        compose.onAllNodesWithText("+").onLast().performClick()
        compose.onNodeWithText("简体转繁体").assertIsDisplayed()
        compose.onAllNodesWithText("+").onLast().performClick()
        compose.onNodeWithText("保持原文").assertIsDisplayed()
        compose.onAllNodesWithText("−").onLast().performClick()
        assertEquals(LyricsScript.Traditional, AppLanguage.lyricsScript)
        assertEquals(LanguageChoice.Chinese, AppLanguage.choice)
        compose.runOnIdle { AppLanguage.select(LanguageChoice.English) }
        compose.onNodeWithText("Traditional").assertIsDisplayed()
    }

    @Test fun conversionNeverPublishesSourceOrPreviousLyricsEvenOnTheFirstFrame() {
        val source = mutableStateOf(listOf(LyricLine(0, 1000, "風與雲")))
        val script = mutableStateOf(LyricsScript.Simplified)
        val rendered = mutableListOf<String>()
        compose.setContent {
            val lines = rememberDisplayLyrics(source.value, script.value)
            // Observe every committed composition, including the one before conversion finishes.
            SideEffect { rendered.addAll(lines.map { it.text }) }
            if (lines.isNotEmpty()) LyricsPanel(lines, rememberUpdatedState(100L), 0L, {})
        }
        fun assertOnlyShown(expected: String) {
            compose.waitUntil(10000) { compose.onAllNodesWithText(expected).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(expected).assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(listOf(expected), rendered.distinct())
                rendered.clear()
            }
        }
        assertOnlyShown("风与云")
        compose.runOnIdle { source.value = listOf(LyricLine(0, 1000, "愛與音乐")) }
        assertOnlyShown("爱与音乐")
        compose.runOnIdle { script.value = LyricsScript.Traditional }
        assertOnlyShown("愛與音樂")
        compose.runOnIdle { script.value = LyricsScript.Original }
        assertOnlyShown("愛與音乐")
    }

    @Test fun playingLyricsFollowScriptAndSongChangesWithoutSettingsControls() {
        val source = mutableStateOf(listOf(LyricLine(0, 1000, "風與雲")))
        compose.setContent {
            LyricsPanel(rememberDisplayLyrics(source.value, AppLanguage.lyricsScript),
                rememberUpdatedState(100L), 0L, {})
        }
        fun awaitText(text: String) {
            compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        awaitText("風與雲")
        compose.onNodeWithText("歌词繁简转换").assertDoesNotExist()
        compose.runOnIdle { AppLanguage.selectLyricsScript(LyricsScript.Simplified) }
        awaitText("风与云")
        compose.runOnIdle { source.value = listOf(LyricLine(0, 1000, "音樂")) }
        awaitText("音乐")
        compose.onNodeWithText("风与云").assertDoesNotExist()
        compose.runOnIdle { AppLanguage.selectLyricsScript(LyricsScript.Original) }
        awaitText("音樂")
    }

    @Test fun languageWrapsInBothDirections() {
        compose.setContent { LanguageSettingsSection() }
        compose.onAllNodesWithText("+").onFirst().performClick()
        assertEquals(LanguageChoice.English, AppLanguage.choice)
        compose.onAllNodesWithText("+").onFirst().performClick()
        assertEquals(LanguageChoice.System, AppLanguage.choice)
        compose.onAllNodesWithText("−").onFirst().performClick()
        assertEquals(LanguageChoice.English, AppLanguage.choice)
        compose.onAllNodesWithText("−").onFirst().performClick()
        assertEquals(LanguageChoice.Chinese, AppLanguage.choice)
        compose.onAllNodesWithText("−").onFirst().performClick()
        assertEquals(LanguageChoice.System, AppLanguage.choice)
    }
}
