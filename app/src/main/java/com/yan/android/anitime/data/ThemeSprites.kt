package com.yan.android.anitime.data

import com.yan.android.anitime.R

object ThemeSprites {
    fun colonRes(theme: CharacterTheme): Int = when (theme) {
        CharacterTheme.NEKO_ORIGINAL -> R.drawable.px_orig_colon_00
        CharacterTheme.TOUHOU -> R.drawable.px_touhou_colon_00
    }

    fun widgetDigitLayout(theme: CharacterTheme, digit: Int): Int {
        val d = digit.coerceIn(0, 9)
        return when (theme) {
            CharacterTheme.NEKO_ORIGINAL -> when (d) {
                0 -> R.layout.digit_anim_px_orig_0
                1 -> R.layout.digit_anim_px_orig_1
                2 -> R.layout.digit_anim_px_orig_2
                3 -> R.layout.digit_anim_px_orig_3
                4 -> R.layout.digit_anim_px_orig_4
                5 -> R.layout.digit_anim_px_orig_5
                6 -> R.layout.digit_anim_px_orig_6
                7 -> R.layout.digit_anim_px_orig_7
                8 -> R.layout.digit_anim_px_orig_8
                9 -> R.layout.digit_anim_px_orig_9
                else -> R.layout.digit_anim_px_orig_0
            }
            CharacterTheme.TOUHOU -> when (d) {
                0 -> R.layout.digit_anim_px_touhou_0
                1 -> R.layout.digit_anim_px_touhou_1
                2 -> R.layout.digit_anim_px_touhou_2
                3 -> R.layout.digit_anim_px_touhou_3
                4 -> R.layout.digit_anim_px_touhou_4
                5 -> R.layout.digit_anim_px_touhou_5
                6 -> R.layout.digit_anim_px_touhou_6
                7 -> R.layout.digit_anim_px_touhou_7
                8 -> R.layout.digit_anim_px_touhou_8
                9 -> R.layout.digit_anim_px_touhou_9
                else -> R.layout.digit_anim_px_touhou_0
            }
        }
    }

    fun digitFrames(theme: CharacterTheme, digit: Int): List<Int> {
        val d = digit.coerceIn(0, 9)
        return when (theme) {
            CharacterTheme.NEKO_ORIGINAL -> when (d) {
                0 -> listOf(R.drawable.px_orig_0_00, R.drawable.px_orig_0_01, R.drawable.px_orig_0_02, R.drawable.px_orig_0_03, R.drawable.px_orig_0_04, R.drawable.px_orig_0_05, R.drawable.px_orig_0_06, R.drawable.px_orig_0_07, R.drawable.px_orig_0_08, R.drawable.px_orig_0_09)
                1 -> listOf(R.drawable.px_orig_1_00, R.drawable.px_orig_1_01, R.drawable.px_orig_1_02, R.drawable.px_orig_1_03, R.drawable.px_orig_1_04, R.drawable.px_orig_1_05, R.drawable.px_orig_1_06, R.drawable.px_orig_1_07, R.drawable.px_orig_1_08)
                2 -> listOf(R.drawable.px_orig_2_00, R.drawable.px_orig_2_01, R.drawable.px_orig_2_02, R.drawable.px_orig_2_03, R.drawable.px_orig_2_04, R.drawable.px_orig_2_05, R.drawable.px_orig_2_06, R.drawable.px_orig_2_07, R.drawable.px_orig_2_08)
                3 -> listOf(R.drawable.px_orig_3_00, R.drawable.px_orig_3_01, R.drawable.px_orig_3_02, R.drawable.px_orig_3_03, R.drawable.px_orig_3_04, R.drawable.px_orig_3_05, R.drawable.px_orig_3_06, R.drawable.px_orig_3_07, R.drawable.px_orig_3_08, R.drawable.px_orig_3_09, R.drawable.px_orig_3_10, R.drawable.px_orig_3_11)
                4 -> listOf(R.drawable.px_orig_4_00, R.drawable.px_orig_4_01, R.drawable.px_orig_4_02, R.drawable.px_orig_4_03, R.drawable.px_orig_4_04, R.drawable.px_orig_4_05, R.drawable.px_orig_4_06, R.drawable.px_orig_4_07, R.drawable.px_orig_4_08, R.drawable.px_orig_4_09)
                5 -> listOf(R.drawable.px_orig_5_00, R.drawable.px_orig_5_01, R.drawable.px_orig_5_02, R.drawable.px_orig_5_03, R.drawable.px_orig_5_04, R.drawable.px_orig_5_05, R.drawable.px_orig_5_06, R.drawable.px_orig_5_07)
                6 -> listOf(R.drawable.px_orig_6_00, R.drawable.px_orig_6_01, R.drawable.px_orig_6_02, R.drawable.px_orig_6_03, R.drawable.px_orig_6_04, R.drawable.px_orig_6_05, R.drawable.px_orig_6_06, R.drawable.px_orig_6_07, R.drawable.px_orig_6_08)
                7 -> listOf(R.drawable.px_orig_7_00, R.drawable.px_orig_7_01, R.drawable.px_orig_7_02, R.drawable.px_orig_7_03, R.drawable.px_orig_7_04, R.drawable.px_orig_7_05, R.drawable.px_orig_7_06, R.drawable.px_orig_7_07, R.drawable.px_orig_7_08)
                8 -> listOf(R.drawable.px_orig_8_00, R.drawable.px_orig_8_01, R.drawable.px_orig_8_02, R.drawable.px_orig_8_03, R.drawable.px_orig_8_04, R.drawable.px_orig_8_05)
                9 -> listOf(R.drawable.px_orig_9_00, R.drawable.px_orig_9_01, R.drawable.px_orig_9_02, R.drawable.px_orig_9_03, R.drawable.px_orig_9_04, R.drawable.px_orig_9_05, R.drawable.px_orig_9_06, R.drawable.px_orig_9_07)
                else -> listOf(R.drawable.px_orig_0_00)
            }
            CharacterTheme.TOUHOU -> when (d) {
                0 -> listOf(R.drawable.px_touhou_0_00, R.drawable.px_touhou_0_01, R.drawable.px_touhou_0_02, R.drawable.px_touhou_0_03)
                1 -> listOf(R.drawable.px_touhou_1_00, R.drawable.px_touhou_1_01, R.drawable.px_touhou_1_02, R.drawable.px_touhou_1_03)
                2 -> listOf(R.drawable.px_touhou_2_00, R.drawable.px_touhou_2_01, R.drawable.px_touhou_2_02, R.drawable.px_touhou_2_03)
                3 -> listOf(R.drawable.px_touhou_3_00, R.drawable.px_touhou_3_01, R.drawable.px_touhou_3_02, R.drawable.px_touhou_3_03)
                4 -> listOf(R.drawable.px_touhou_4_00, R.drawable.px_touhou_4_01, R.drawable.px_touhou_4_02, R.drawable.px_touhou_4_03)
                5 -> listOf(R.drawable.px_touhou_5_00, R.drawable.px_touhou_5_01, R.drawable.px_touhou_5_02, R.drawable.px_touhou_5_03)
                6 -> listOf(R.drawable.px_touhou_6_00, R.drawable.px_touhou_6_01, R.drawable.px_touhou_6_02, R.drawable.px_touhou_6_03)
                7 -> listOf(R.drawable.px_touhou_7_00, R.drawable.px_touhou_7_01, R.drawable.px_touhou_7_02, R.drawable.px_touhou_7_03)
                8 -> listOf(R.drawable.px_touhou_8_00, R.drawable.px_touhou_8_01, R.drawable.px_touhou_8_02, R.drawable.px_touhou_8_03)
                9 -> listOf(R.drawable.px_touhou_9_00, R.drawable.px_touhou_9_01, R.drawable.px_touhou_9_02, R.drawable.px_touhou_9_03)
                else -> listOf(R.drawable.px_touhou_0_00)
            }
        }
    }
}
