package com.yan.android.anitime.data

enum class AnimationSpeed(
    val id: String,
    val label: String,
    val intervalMs: Int
) {
    SLOW("slow", "Плавно", 340),
    NORMAL("normal", "Обычная", 220),
    FAST("fast", "Быстро", 120);

    companion object {
        fun fromId(id: String?): AnimationSpeed =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}
