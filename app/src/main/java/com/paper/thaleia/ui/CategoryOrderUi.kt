package com.paper.thaleia.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.paper.thaleia.domain.DEFAULT_LOG_CATEGORY_ORDER
import com.paper.thaleia.domain.LogCategory

val LocalCategoryOrder = staticCompositionLocalOf<List<LogCategory>> {
    DEFAULT_LOG_CATEGORY_ORDER
}
