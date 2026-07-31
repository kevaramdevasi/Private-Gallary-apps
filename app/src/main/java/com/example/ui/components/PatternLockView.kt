package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import kotlinx.coroutines.launch

data class PatternDot(
    val id: Int,
    val row: Int,
    val col: Int,
    val center: Offset
)

@Composable
fun PatternLockView(
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onPatternComplete: (String) -> Unit
) {
    val selectedDots = remember { mutableStateListOf<Int>() }
    var currentTouchPoint by remember { mutableStateOf<Offset?>(null) }
    val pathColor = if (isError) ErrorRed else PrimaryBlue
    val dotColor = if (isError) ErrorRed else MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(24.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isError) {
                    if (isError) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            selectedDots.clear()
                            val dot = findDotAt(offset, size.width.toFloat(), size.height.toFloat())
                            if (dot != null) {
                                selectedDots.add(dot.id)
                            }
                            currentTouchPoint = offset
                        },
                        onDrag = { change, _ ->
                            val offset = change.position
                            currentTouchPoint = offset
                            val dot = findDotAt(offset, size.width.toFloat(), size.height.toFloat())
                            if (dot != null && !selectedDots.contains(dot.id)) {
                                selectedDots.add(dot.id)
                            }
                        },
                        onDragEnd = {
                            if (selectedDots.isNotEmpty()) {
                                val patternString = selectedDots.joinToString("-")
                                onPatternComplete(patternString)
                            }
                            currentTouchPoint = null
                        },
                        onDragCancel = {
                            selectedDots.clear()
                            currentTouchPoint = null
                        }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            val cellWidth = width / 3f
            val cellHeight = height / 3f

            val dots = mutableListOf<PatternDot>()
            for (row in 0 until 3) {
                for (col in 0 until 3) {
                    val id = row * 3 + col
                    val center = Offset(col * cellWidth + cellWidth / 2f, row * cellHeight + cellHeight / 2f)
                    dots.add(PatternDot(id, row, col, center))
                }
            }

            // Draw connecting lines between selected dots
            if (selectedDots.size > 1) {
                val path = Path()
                val firstDot = dots[selectedDots[0]]
                path.moveTo(firstDot.center.x, firstDot.center.y)
                for (i in 1 until selectedDots.size) {
                    val nextDot = dots[selectedDots[i]]
                    path.lineTo(nextDot.center.x, nextDot.center.y)
                }
                currentTouchPoint?.let { touch ->
                    path.lineTo(touch.x, touch.y)
                }
                drawPath(
                    path = path,
                    color = pathColor.copy(alpha = 0.8f),
                    style = Stroke(width = 12f, cap = StrokeCap.Round)
                )
            } else if (selectedDots.size == 1 && currentTouchPoint != null) {
                val firstDot = dots[selectedDots[0]]
                drawLine(
                    color = pathColor.copy(alpha = 0.8f),
                    start = firstDot.center,
                    end = currentTouchPoint!!,
                    strokeWidth = 12f,
                    cap = StrokeCap.Round
                )
            }

            // Draw 3x3 Dots
            dots.forEach { dot ->
                val isSelected = selectedDots.contains(dot.id)
                val radius = if (isSelected) 18f else 12f

                if (isSelected) {
                    // Outer glow ring
                    drawCircle(
                        color = pathColor.copy(alpha = 0.25f),
                        radius = 36f,
                        center = dot.center
                    )
                }

                drawCircle(
                    color = if (isSelected) pathColor else dotColor.copy(alpha = 0.5f),
                    radius = radius,
                    center = dot.center
                )
            }
        }
    }
}

private fun findDotAt(offset: Offset, width: Float, height: Float): PatternDot? {
    val cellWidth = width / 3f
    val cellHeight = height / 3f
    val touchRadius = cellWidth * 0.4f

    for (row in 0 until 3) {
        for (col in 0 until 3) {
            val center = Offset(col * cellWidth + cellWidth / 2f, row * cellHeight + cellHeight / 2f)
            val dx = offset.x - center.x
            val dy = offset.y - center.y
            if (dx * dx + dy * dy <= touchRadius * touchRadius) {
                return PatternDot(row * 3 + col, row, col, center)
            }
        }
    }
    return null
}
