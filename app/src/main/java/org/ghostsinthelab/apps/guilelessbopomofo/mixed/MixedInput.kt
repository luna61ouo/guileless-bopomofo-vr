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

import android.content.Context
import android.util.Log

/** 全域持有中英混打的判斷器；音節表從 assets/word.csv 讀。 */
object MixedInput {
    private const val LOG_TAG = "MixedInput"

    @Volatile
    var composer: MixedComposer? = null
        private set

    fun init(context: Context) {
        if (composer != null) return
        try {
            val table = context.assets.open("word.csv").bufferedReader().useLines {
                SyllableTable.fromWordCsv(it)
            }
            composer = MixedComposer(table)
            Log.d(LOG_TAG, "loaded ${table.size} syllables")
        } catch (e: Exception) {
            Log.e(LOG_TAG, "failed to load syllable table, mixed input disabled", e)
        }
    }

    /** 顯示用：英文緩衝區目前的內容。 */
    val pending: String get() = composer?.pending ?: ""
}
