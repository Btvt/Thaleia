package com.paper.thaleia.data

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    FRENCH("fr");

    companion object {
        fun fromLanguageTag(languageTag: String?): AppLanguage =
            when (languageTag?.substringBefore('-')) {
                "en" -> ENGLISH
                "fr" -> FRENCH
                else -> SYSTEM
            }

        fun fromLocaleList(locales: LocaleListCompat): AppLanguage =
            if (locales.isEmpty) SYSTEM else fromLanguageTag(locales.get(0)?.language)

        fun toLocaleList(language: AppLanguage): LocaleListCompat =
            language.languageTag?.let(LocaleListCompat::forLanguageTags)
                ?: LocaleListCompat.getEmptyLocaleList()
    }
}

interface LanguagePreference {
    fun current(): AppLanguage
    fun set(language: AppLanguage)
}

object AppCompatLanguagePreference : LanguagePreference {
    override fun current(): AppLanguage =
        AppLanguage.fromLocaleList(AppCompatDelegate.getApplicationLocales())

    override fun set(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(AppLanguage.toLocaleList(language))
    }
}
