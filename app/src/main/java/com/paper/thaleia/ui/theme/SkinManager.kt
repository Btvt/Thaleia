package com.paper.thaleia.ui.theme

import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin

data class SkinInfo(
    @param:StringRes val nameRes: Int,
    @param:StringRes val taglineRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:StringRes val navigationRes: Int,
)

/** Single catalogue for skin metadata and selection screens. Add a new skin here and in skinDefinition. */
object SkinManager {
    val skins: List<AppSkin> = AppSkin.entries

    fun info(skin: AppSkin): SkinInfo = when (skin) {
        AppSkin.EDITORIAL -> SkinInfo(
            nameRes = R.string.skin_editorial_name,
            taglineRes = R.string.skin_editorial_tagline,
            descriptionRes = R.string.skin_editorial_description,
            navigationRes = R.string.skin_editorial_navigation,
        )
        AppSkin.BOTANICAL -> SkinInfo(
            nameRes = R.string.skin_botanical_name,
            taglineRes = R.string.skin_botanical_tagline,
            descriptionRes = R.string.skin_botanical_description,
            navigationRes = R.string.skin_botanical_navigation,
        )
        AppSkin.MINIMALIST -> SkinInfo(
            nameRes = R.string.skin_minimalist_name,
            taglineRes = R.string.skin_minimalist_tagline,
            descriptionRes = R.string.skin_minimalist_description,
            navigationRes = R.string.skin_minimalist_navigation,
        )
        AppSkin.ROSEWATER -> SkinInfo(
            nameRes = R.string.skin_rosewater_name,
            taglineRes = R.string.skin_rosewater_tagline,
            descriptionRes = R.string.skin_rosewater_description,
            navigationRes = R.string.skin_rosewater_navigation,
        )
        AppSkin.AETHER -> SkinInfo(
            nameRes = R.string.skin_aether_name,
            taglineRes = R.string.skin_aether_tagline,
            descriptionRes = R.string.skin_aether_description,
            navigationRes = R.string.skin_aether_navigation,
        )
        AppSkin.SOLSTICE -> SkinInfo(
            nameRes = R.string.skin_solstice_name,
            taglineRes = R.string.skin_solstice_tagline,
            descriptionRes = R.string.skin_solstice_description,
            navigationRes = R.string.skin_solstice_navigation,
        )
    }
}
