package com.paper.thaleia.data

/** The six complete visual identities. Legacy preset keys map to the closest remaining skin. */
enum class AppSkin(val storageKey: String) {
    EDITORIAL("editorial"),
    BOTANICAL("botanical"),
    MINIMALIST("minimalist"),
    ROSEWATER("rosewater"),
    AETHER("aether"),
    SOLSTICE("solstice");

    companion object {
        val DEFAULT = BOTANICAL

        fun fromKey(key: String?): AppSkin = when (key) {
            "warm" -> BOTANICAL
            "default" -> EDITORIAL
            "high_contrast" -> MINIMALIST
            // Contemporary was removed. Keep users on a valid skin without touching other settings.
            "contemporary" -> EDITORIAL
            else -> entries.firstOrNull { it.storageKey == key } ?: DEFAULT
        }
    }
}
