package com.example.myapplication.settings

enum class PreferredVideoQuality {
    DEFAULT,
    LOWEST,
    HIGHEST;

    internal fun selectHeight(availableHeights: Collection<Int>): Int? {
        val heights = availableHeights.filter { it > 0 }.distinct().sorted()
        if (heights.isEmpty()) return null

        return when (this) {
            DEFAULT -> heights[(heights.size - 1) / 2]
            LOWEST -> heights.first()
            HIGHEST -> heights.last()
        }
    }
}
