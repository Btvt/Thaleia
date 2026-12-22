package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.paper.thaleia.ui.core.SkinSectionTitle

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    SkinSectionTitle(title = title, modifier = modifier, trailing = trailing)
}
