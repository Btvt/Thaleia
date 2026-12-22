package com.paper.thaleia.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shows a visual indicator for drag operations that indicates where to drag beyond calendar edges.
 */
@Composable
fun CalendarDragIndicator(
    isDragging: Boolean,
    edgePosition: CalendarEdge = CalendarEdge.None,
    modifier: Modifier = Modifier
) {
    if (isDragging) {
        when (edgePosition) {
            is CalendarEdge.Left -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .offset(x = (-15).dp)
                        .size(width = 30.dp, height = 200.dp)
                        .background(Color.Red.copy(alpha = 0.3f))
                )
            }
            is CalendarEdge.Right -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .offset(x = (15).dp)
                        .size(width = 30.dp, height = 200.dp)
                        .background(Color.Red.copy(alpha = 0.3f))
                )
            }
            is CalendarEdge.Top -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .offset(y = (-15).dp)
                        .size(width = 200.dp, height = 30.dp)
                        .background(Color.Red.copy(alpha = 0.3f))
                )
            }
            is CalendarEdge.Bottom -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .offset(y = (15).dp)
                        .size(width = 200.dp, height = 30.dp)
                        .background(Color.Red.copy(alpha = 0.3f))
                )
            }
            is CalendarEdge.None -> {
                // No indicator
            }
        }
    }
}