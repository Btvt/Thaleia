package com.paper.thaleia.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Represents the edge of a calendar grid where drag selection should be active.
 */
sealed class CalendarEdge {
    data object Left : CalendarEdge()
    data object Right : CalendarEdge()
    data object Top : CalendarEdge()
    data object Bottom : CalendarEdge()
    data object None : CalendarEdge()
}

/**
 * Shows a red highlight zone when dragging beyond calendar edges.
 */
@Composable
fun DragSelectionHighlight(
    edge: CalendarEdge,
    modifier: Modifier = Modifier
) {
    when (edge) {
        is CalendarEdge.Left -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .offset(x = (-10).dp)
                    .size(width = 20.dp, height = 100.dp)
                    .background(Color.Red.copy(alpha = 0.3f))
            )
        }
        is CalendarEdge.Right -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .offset(x = (10).dp)
                    .size(width = 20.dp, height = 100.dp)
                    .background(Color.Red.copy(alpha = 0.3f))
            )
        }
        is CalendarEdge.Top -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .offset(y = (-10).dp)
                    .size(width = 100.dp, height = 20.dp)
                    .background(Color.Red.copy(alpha = 0.3f))
            )
        }
        is CalendarEdge.Bottom -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .offset(y = (10).dp)
                    .size(width = 100.dp, height = 20.dp)
                    .background(Color.Red.copy(alpha = 0.3f))
            )
        }
        is CalendarEdge.None -> {
            // No highlight
        }
    }
}