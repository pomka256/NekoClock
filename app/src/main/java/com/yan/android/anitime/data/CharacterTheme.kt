package com.yan.android.anitime.data

import androidx.annotation.DrawableRes
import com.yan.android.anitime.R

enum class CharacterTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColorHex: Long,
    @DrawableRes val previewRes: Int
) {
    NEKO_ORIGINAL(
        id = "px_orig",
        title = "Neko Original",
        subtitle = "Полный цикл анимаций",
        accentColorHex = 0xFFE0AAFF,
        previewRes = R.drawable.px_orig_0_00
    ),
    TOUHOU(
        id = "px_touhou",
        title = "Touhou",
        subtitle = "Персонажи Генсокё + idle",
        accentColorHex = 0xFFFF6B8B,
        previewRes = R.drawable.px_touhou_0_00
    );

    companion object {
        fun fromId(id: String?): CharacterTheme =
            entries.firstOrNull { it.id == id } ?: NEKO_ORIGINAL
    }
}
