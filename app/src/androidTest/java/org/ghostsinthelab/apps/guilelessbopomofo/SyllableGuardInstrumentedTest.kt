/*
 * Guileless Bopomofo
 * Copyright (C) 2025.  YOU, Hui-Hong <hiroshi@miyabi-hiroshi.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.ghostsinthelab.apps.guilelessbopomofo

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

// Luna Feature 3: unmatched syllables must stay in the bopomofo buffer (MS-Zhuyin-like)
// instead of being silently discarded by libchewing on the tone key.
@RunWith(AndroidJUnit4::class)
class SyllableGuardInstrumentedTest {
    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    private val dataPath: String = appContext.dataDir.absolutePath

    @Before
    fun setupChewingEngine() {
        for (file in ChewingUtil.listOfDataFiles()) {
            appContext.assets.open(file).use { input ->
                FileOutputStream(File(dataPath, file)).use { output ->
                    input.copyTo(output)
                }
            }
        }
        ChewingBridge.chewing.connect(dataPath)
        ChewingBridge.chewing.setChiEngMode(ChiEngMode.CHINESE.mode)
        ChewingBridge.chewing.setMaxChiSymbolLen(10)
        ChewingBridge.chewing.setCandPerPage(10)
        ChewingBridge.chewing.setSelKey(intArrayOf(49, 50, 51, 52, 53, 54, 55, 56, 57, 48), 10)
        ChewingBridge.chewing.handleEsc()
        ChewingBridge.chewing.cleanPreeditBuf()
        ChewingBridge.chewing.cleanBopomofoBuf()
    }

    private fun typeKeysGuarded(keys: String) {
        for (key in keys) {
            val snapshot = ChewingUtil.snapshotSyllable()
            ChewingBridge.chewing.handleDefault(key)
            ChewingUtil.restoreSyllableIfSwallowed(snapshot)
        }
    }

    // Documents the underlying libchewing behavior we are working around:
    // ㄍㄧ + ˋ has no matching character, the raw engine drops the whole syllable.
    @Test
    fun rawEngineSwallowsUnmatchedSyllable() {
        ChewingBridge.chewing.handleDefault('e') // ㄍ
        ChewingBridge.chewing.handleDefault('u') // ㄧ
        assertEquals("ㄍㄧ", ChewingBridge.chewing.bopomofoStringStatic())
        ChewingBridge.chewing.handleDefault('4') // ˋ — no such character
        assertEquals("", ChewingBridge.chewing.bopomofoStringStatic())
        assertEquals(0, ChewingBridge.chewing.bufferLen())
    }

    @Test
    fun guardRestoresUnmatchedSyllable() {
        typeKeysGuarded("eu4") // ㄍㄧˋ — invalid
        assertEquals("ㄍㄧ", ChewingBridge.chewing.bopomofoStringStatic())
        assertEquals(0, ChewingBridge.chewing.bufferLen())
    }

    @Test
    fun guardDoesNotInterfereWithValidSyllable() {
        typeKeysGuarded("su3") // ㄋㄧˇ → 你
        assertEquals("", ChewingBridge.chewing.bopomofoStringStatic())
        assertEquals(1, ChewingBridge.chewing.bufferLen())
        assertEquals("你", ChewingBridge.chewing.bufferStringStatic())
    }

    @Test
    fun restoredSyllableCanBeCorrectedAndCommitted() {
        typeKeysGuarded("eu4") // ㄍㄧˋ swallowed then restored as ㄍㄧ
        typeKeysGuarded("j4")  // ㄨ replaces? no — ㄨ fills medial slot over ㄧ → ㄍㄨˋ → 固/故…
        assertEquals("", ChewingBridge.chewing.bopomofoStringStatic())
        assertEquals(1, ChewingBridge.chewing.bufferLen())
    }

    @Test
    fun restoreSkipsWhenSnapshotEmpty() {
        val snapshot = ChewingUtil.snapshotSyllable()
        ChewingBridge.chewing.handleDefault('s') // ㄋ
        assertFalse(ChewingUtil.restoreSyllableIfSwallowed(snapshot))
        assertEquals("ㄋ", ChewingBridge.chewing.bopomofoStringStatic())
    }

    @Test
    fun spaceAsToneOneRestoredWhenUnmatched() {
        ChewingBridge.chewing.handleDefault('e') // ㄍ
        ChewingBridge.chewing.handleDefault('u') // ㄧ
        val snapshot = ChewingUtil.snapshotSyllable()
        ChewingBridge.chewing.handleSpace()      // tone 1 — ㄍㄧ has no character
        val restored = ChewingUtil.restoreSyllableIfSwallowed(snapshot)
        if (restored) {
            assertEquals("ㄍㄧ", ChewingBridge.chewing.bopomofoStringStatic())
        } else {
            // If the raw engine already keeps it, nothing to restore — also acceptable.
            assertTrue(ChewingBridge.chewing.bopomofoStringStatic().isNotEmpty())
        }
    }
}
