package org.ghostsinthelab.apps.guilelessbopomofo.mixed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class MixedComposerTest {
    companion object {
        lateinit var table: SyllableTable

        @BeforeClass
        @JvmStatic
        fun load() {
            table = SyllableTable.fromWordCsv(File("src/main/assets/word.csv").readLines().asSequence())
        }
    }

    /** 依序打一串鍵（' ' 走空白、'\n' 走 Enter），回傳每一步的結果。 */
    private fun type(input: String, c: MixedComposer = MixedComposer(table)): List<MixedAction> =
        input.map {
            when (it) {
                ' ' -> c.onSpace()
                '\n' -> c.onEnter()
                else -> c.onChar(it)
            }
        }

    private fun converted(input: String): List<Syllable> =
        type(input).filterIsInstance<MixedAction.Convert>().map { it.syllable }

    @Test fun tableLoaded() = assertTrue("音節表 ${table.size}", table.size > 1300)

    @Test fun inOrder() = assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "")), converted("cl3"))

    @Test fun outOfOrder() = assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "")), converted("lc3"))

    @Test fun strayKeyDropped() = assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "d")), converted("dcl3"))

    @Test fun longJunkDropped() =
        assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "asdjakf")), converted("asdjakfcl3"))

    @Test fun englishBeforeChineseIsEaten() =
        assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "hello")), converted("hellocl3"))

    @Test fun twoSyllables() =
        assertEquals(listOf("ㄋㄧˇ", "ㄏㄠˇ"), converted("su3cl3").map { it.symbols })

    @Test fun shorterTailWhenLongerInvalid() =
        // ㄏㄨㄠˇ 不存在，退一格取 ㄏㄠˇ
        assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "j")), converted("jcl3"))

    @Test fun spaceKeepsEnglish() {
        assertEquals(MixedAction.CommitText("hello "), type("hello ").last())
        assertEquals(MixedAction.CommitText("ok "), type("ok ").last())
    }

    @Test fun spaceFirstToneWhenWholeIsSyllable() =
        assertEquals(listOf(Syllable("ㄧ", "u ", "")), converted("u "))

    @Test fun spaceFirstToneOutOfOrder() =
        // ㄏㄠ（蒿），亂序 lc
        assertEquals(listOf(Syllable("ㄏㄠ", "cl ", "")), converted("lc "))

    @Test fun toneWithoutSyllableStaysEnglish() =
        assertEquals(MixedAction.Pending("abc3"), type("abc3").last())

    @Test fun enterCommitsEnglish() {
        val c = MixedComposer(table)
        type("abc", c)
        assertEquals(MixedAction.CommitText("abc"), c.onEnter())
        assertTrue(c.isEmpty)
        assertEquals(MixedAction.PassThrough, c.onEnter())
    }

    @Test fun uppercaseIsNeverBopomofo() =
        assertEquals(listOf(Syllable("ㄏㄠˇ", "cl3", "H")), converted("Hcl3"))

    @Test fun backspace() {
        val c = MixedComposer(table)
        type("ab", c)
        assertEquals(MixedAction.Pending("a"), c.onBackspace())
        assertEquals(MixedAction.Pending(""), c.onBackspace())
        assertEquals(MixedAction.PassThrough, c.onBackspace())
    }
}
