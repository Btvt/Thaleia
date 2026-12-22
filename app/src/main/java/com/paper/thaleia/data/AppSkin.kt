package com.paper.thaleia.data

/** The four complete visual identities. Legacy preset keys map to the closest new skin. */
enum class AppSkin(val storageKey: String) {
    EDITORIAL("editorial"),
    BOTANICAL("botanical"),
    MINIMALIST("minimalist"),
    CONTEMPORARY("contemporary");

    companion object {
        fun fromKey(key: String?): AppSkin = when (key) {
            "warm" -> BOTANICAL
            "default" -> EDITORIAL
            "high_contrast" -> MINIMALIST
            else -> entries.firstOrNull { it.storageKey == key } ?: EDITORIAL
        }
    }
}
