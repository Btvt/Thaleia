package com.paper.thaleia.data

/** Text size choice shared by every skin. The scale multiplies the system font scale. */
enum class AppTextSize(val storageKey: String, val scale: Float) {
    SMALL("small", 0.9f),
    DEFAULT("default", 1f),
    LARGE("large", 1.15f),
    EXTRA_LARGE("extra_large", 1.3f);

    companion object {
        /** Upper limit for the combined scale, to keep layouts readable. */
        const val MAX_FONT_SCALE = 2.0f

        fun fromKey(key: String?): AppTextSize =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT

        fun combinedFontScale(systemFontScale: Float, textSize: AppTextSize): Float =
            (systemFontScale * textSize.scale).coerceAtMost(MAX_FONT_SCALE)
    }
}
