package com.paper.thaleia.data

enum class AppSkin(val storageKey: String) {
    WARM("warm"),
    DEFAULT("default"),
    HIGH_CONTRAST("high_contrast");

    companion object {
        fun fromKey(key: String?): AppSkin =
            entries.firstOrNull { it.storageKey == key } ?: WARM
    }
}
