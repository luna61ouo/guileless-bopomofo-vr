/*
 * Guileless Bopomofo — Luna mixed-input fork
 * Copyright (C) 2026 luna61ouo
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.ghostsinthelab.apps.guilelessbopomofo.mixed

/**
 * 中英混打的判斷核心（純 Kotlin，不碰 Android，可直接跑單元測試）。
 *
 * 實體鍵盤、大千排列。使用者直接打英文，畫面先顯示英文；
 * 規則（2026-12-19 定案，見 FORK-NOTES.md 第 9 項）：
 *  1. 聲調鍵（3 4 6 7）＝一個字的結尾；聲調前的鍵不論順序，各歸其位（聲母／介音／韻母）。
 *  2. 按聲調就從聲調往前回推，同類位置被佔就停（靠近聲調的為準），
 *     取「最長、而且是合法音節」的那一段；停點以前全部當雜訊丟掉。
 *  3. 前面湊不成字的一律丟掉，包括英文（要英文就按 Enter）。
 *  4. 空白＝分隔，也是一聲：整段剛好是一個合法字（可亂序、不刪鍵）才轉一聲，
 *     否則當分隔，連同空白直接送出英文。
 *  5. Enter：把緩衝區照原樣送出英文。
 */
object Dachen {
    enum class Slot { INITIAL, MEDIAL, FINAL }

    val keyToSymbol: Map<Char, Char> = mapOf(
        '1' to 'ㄅ', 'q' to 'ㄆ', 'a' to 'ㄇ', 'z' to 'ㄈ',
        '2' to 'ㄉ', 'w' to 'ㄊ', 's' to 'ㄋ', 'x' to 'ㄌ',
        'e' to 'ㄍ', 'd' to 'ㄎ', 'c' to 'ㄏ',
        'r' to 'ㄐ', 'f' to 'ㄑ', 'v' to 'ㄒ',
        '5' to 'ㄓ', 't' to 'ㄔ', 'g' to 'ㄕ', 'b' to 'ㄖ',
        'y' to 'ㄗ', 'h' to 'ㄘ', 'n' to 'ㄙ',
        'u' to 'ㄧ', 'j' to 'ㄨ', 'm' to 'ㄩ',
        '8' to 'ㄚ', 'i' to 'ㄛ', 'k' to 'ㄜ', ',' to 'ㄝ',
        '9' to 'ㄞ', 'o' to 'ㄟ', 'l' to 'ㄠ', '.' to 'ㄡ',
        '0' to 'ㄢ', 'p' to 'ㄣ', ';' to 'ㄤ', '/' to 'ㄥ', '-' to 'ㄦ',
    )

    /** 聲調鍵 → 聲調符號；一聲由空白鍵表示，符號為空字串。 */
    val toneKeyToMark: Map<Char, String> = mapOf('6' to "ˊ", '3' to "ˇ", '4' to "ˋ", '7' to "˙")

    private const val INITIALS = "ㄅㄆㄇㄈㄉㄊㄋㄌㄍㄎㄏㄐㄑㄒㄓㄔㄕㄖㄗㄘㄙ"
    private const val MEDIALS = "ㄧㄨㄩ"

    fun slotOf(symbol: Char): Slot = when (symbol) {
        in INITIALS -> Slot.INITIAL
        in MEDIALS -> Slot.MEDIAL
        else -> Slot.FINAL
    }
}

/** 合法音節表（含聲調符號，一聲不帶符號），例如 "ㄏㄠˇ"、"ㄧ"。 */
class SyllableTable(private val valid: Set<String>) {
    fun isValid(symbols: String): Boolean = symbols in valid
    val size: Int get() = valid.size

    companion object {
        /** 從 libchewing 的 word.csv（字,頻率,注音）讀出所有出現過的音節。 */
        fun fromWordCsv(lines: Sequence<String>): SyllableTable = SyllableTable(
            lines.filterNot { it.startsWith("#") }
                .mapNotNull { line -> line.split(',').getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() } }
                .toHashSet()
        )
    }
}

/**
 * 轉出來的一個字的讀音。
 * @param symbols 注音（含聲調符號），例如 "ㄏㄠˇ"
 * @param keys 照標準順序（聲母、介音、韻母、聲調）排好的大千鍵，可直接餵給選字引擎；一聲以空白結尾
 * @param dropped 被當成雜訊丟掉的前段原文
 */
data class Syllable(val symbols: String, val keys: String, val dropped: String)

sealed class MixedAction {
    /** 這個鍵已收進英文緩衝區，畫面顯示 [raw]。 */
    data class Pending(val raw: String) : MixedAction()

    /** 湊成一個字了：把 [syllable] 交給選字引擎，英文緩衝區已清空。 */
    data class Convert(val syllable: Syllable) : MixedAction()

    /** 直接送出這段文字（英文）。 */
    data class CommitText(val text: String) : MixedAction()

    /** 緩衝區是空的，這個鍵交還原本的流程處理。 */
    data object PassThrough : MixedAction()
}

class MixedComposer(private val table: SyllableTable) {
    private val raw = StringBuilder()

    val pending: String get() = raw.toString()
    val isEmpty: Boolean get() = raw.isEmpty()

    fun reset() = raw.setLength(0)

    /** 一般可列印字元（不含空白）。 */
    fun onChar(c: Char): MixedAction {
        val toneMark = Dachen.toneKeyToMark[c]
        if (toneMark != null) {
            val syllable = backtrack(raw.toString(), c, toneMark)
            if (syllable != null) {
                raw.setLength(0)
                return MixedAction.Convert(syllable)
            }
        }
        raw.append(c)
        return MixedAction.Pending(raw.toString())
    }

    fun onSpace(): MixedAction {
        if (raw.isEmpty()) return MixedAction.PassThrough
        val whole = raw.toString()
        val syllable = wholeAsFirstTone(whole)
        raw.setLength(0)
        return if (syllable != null) MixedAction.Convert(syllable) else MixedAction.CommitText("$whole ")
    }

    fun onEnter(): MixedAction {
        if (raw.isEmpty()) return MixedAction.PassThrough
        val text = raw.toString()
        raw.setLength(0)
        return MixedAction.CommitText(text)
    }

    fun onBackspace(): MixedAction {
        if (raw.isEmpty()) return MixedAction.PassThrough
        raw.setLength(raw.length - 1)
        return MixedAction.Pending(raw.toString())
    }

    /** 從聲調往前回推，取最長的合法後段。 */
    private fun backtrack(buffer: String, toneKey: Char, toneMark: String): Syllable? {
        val used = HashSet<Dachen.Slot>()
        var maxLen = 0
        for (i in buffer.indices.reversed()) {
            val symbol = Dachen.keyToSymbol[buffer[i]] ?: break
            if (!used.add(Dachen.slotOf(symbol))) break
            maxLen++
        }
        for (len in maxLen downTo 1) {
            val tail = buffer.substring(buffer.length - len)
            val syllable = build(tail, toneKey.toString(), toneMark, buffer.substring(0, buffer.length - len))
            if (syllable != null) return syllable
        }
        return null
    }

    /** 空白：整段剛好是一個一聲的合法字（可亂序、不刪鍵）。 */
    private fun wholeAsFirstTone(buffer: String): Syllable? {
        val slots = HashSet<Dachen.Slot>()
        for (c in buffer) {
            val symbol = Dachen.keyToSymbol[c] ?: return null
            if (!slots.add(Dachen.slotOf(symbol))) return null
        }
        return build(buffer, " ", "", "")
    }

    /** [keys] 裡每個位置最多一個鍵（呼叫端保證），排成標準順序再查表。 */
    private fun build(keys: String, toneKey: String, toneMark: String, dropped: String): Syllable? {
        val bySlot = keys.associateBy { Dachen.slotOf(Dachen.keyToSymbol.getValue(it)) }
        val ordered = listOf(Dachen.Slot.INITIAL, Dachen.Slot.MEDIAL, Dachen.Slot.FINAL).mapNotNull { bySlot[it] }
        val symbols = ordered.map { Dachen.keyToSymbol.getValue(it) }.joinToString("") + toneMark
        if (!table.isValid(symbols)) return null
        return Syllable(symbols, ordered.joinToString("") + toneKey, dropped)
    }
}
