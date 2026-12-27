package com.paper.thaleia.ui.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** Formats `**text**` markers as bold accent text, for button and screen names. */
fun markedAnnotatedString(text: String, accent: Color): AnnotatedString {
    val markup = SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)
    return buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            val start = text.indexOf("**", index)
            if (start < 0) {
                append(text.substring(index))
                break
            }
            val end = text.indexOf("**", start + 2)
            if (end < 0) {
                append(text.substring(index))
                break
            }
            append(text.substring(index, start))
            withStyle(markup) { append(text.substring(start + 2, end)) }
            index = end + 2
        }
    }
}

/** Text body with `**text**` markup shown as bold accent text. */
@Composable
fun MarkedBodyText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val accent = MaterialTheme.colorScheme.primary
    val annotated = remember(text, accent) { markedAnnotatedString(text, accent) }
    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier,
    )
}
