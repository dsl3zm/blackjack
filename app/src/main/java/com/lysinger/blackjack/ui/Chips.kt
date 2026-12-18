package com.lysinger.blackjack.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun chipColor(value: Int): Color = when {
    value >= 500 -> Color(0xFF5E2B97)
    value >= 100 -> Color(0xFF202124)
    value >= 25 -> Color(0xFF1E7D45)
    else -> Color(0xFFC0392B)
}

@Composable
fun Chip(value: Int, size: Dp, modifier: Modifier = Modifier, showLabel: Boolean = true) {
    val base = chipColor(value)
    Box(modifier.size(size).shadow(4.dp, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(base, r)
            // Edge spots
            for (i in 0 until 8) {
                rotate(i * 45f) {
                    drawRect(
                        Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(center.x - r * 0.13f, center.y - r),
                        size = Size(r * 0.26f, r * 0.24f),
                    )
                }
            }
            drawCircle(Color.Black.copy(alpha = 0.18f), r * 0.68f)
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.66f, style = Stroke(r * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.25f), r, style = Stroke(r * 0.04f))
        }
        if (showLabel) {
            Text(
                value.toString(),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = with(LocalDensity.current) { (size * if (value >= 100) 0.26f else 0.3f).toSp() },
            )
        }
    }
}

@Composable
fun ChipButton(value: Int, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(stiffness = 700f), label = "chip")
    Chip(
        value = value,
        size = 60.dp,
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
    )
}

/** Breaks an amount into a stack of chip denominations (largest first). */
fun chipStack(amount: Int): List<Int> {
    var left = amount
    val out = mutableListOf<Int>()
    for (d in listOf(500, 100, 25, 5)) {
        while (left >= d && out.size < 12) {
            out += d
            left -= d
        }
    }
    return out
}

@Composable
fun ChipStack(amount: Int, size: Dp, modifier: Modifier = Modifier) {
    val stack = chipStack(amount).take(7)
    val step = size * 0.12f
    Box(modifier.size(size, size + step * (stack.size - 1).coerceAtLeast(0)), contentAlignment = Alignment.BottomCenter) {
        stack.forEachIndexed { i, v ->
            Chip(v, size, Modifier.offset(y = -step * i), showLabel = false)
        }
    }
}
