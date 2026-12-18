package com.lysinger.blackjack.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.lysinger.blackjack.game.Card
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val CARD_RATIO = 1.42f

/**
 * A playing card that flies in from the shoe and flips face up.
 * Keep it inside `key(card.id)` so each card owns its animation state.
 */
@Composable
fun PlayingCard(card: Card, faceUp: Boolean, width: Dp, modifier: Modifier = Modifier) {
    val height = width * CARD_RATIO
    val enter = remember { Animatable(0f) }
    val flip = remember { Animatable(180f) }

    LaunchedEffect(Unit) {
        launch { enter.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 260f)) }
    }
    LaunchedEffect(faceUp) {
        if (faceUp) {
            if (enter.value < 0.5f) delay(140)
            flip.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        } else {
            flip.snapTo(180f)
        }
    }

    val density = LocalDensity.current
    Box(
        modifier
            .size(width, height)
            .graphicsLayer {
                val t = enter.value
                translationX = (1f - t) * 420f
                translationY = (1f - t) * -700f
                rotationZ = (1f - t) * 25f
                alpha = t.coerceIn(0f, 1f)
                rotationY = flip.value
                cameraDistance = 14f * density.density
            }
    ) {
        if (flip.value <= 90f) {
            CardFace(card, width)
        } else {
            CardBack(Modifier.graphicsLayer { rotationY = 180f })
        }
    }
}

@Composable
private fun CardFace(card: Card, width: Dp) {
    val color = if (card.suit.isRed) Palette.CardRed else Palette.CardBlack
    val shape = RoundedCornerShape(width * 0.09f)
    val density = LocalDensity.current
    fun sp(f: Float): TextUnit = with(density) { (width * f).toSp() }

    Box(
        Modifier
            .fillMaxSize()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Palette.Ivory)))
            .border(0.75.dp, Color(0x22000000), shape)
    ) {
        CornerIndex(card, color, ::sp, Modifier.align(Alignment.TopStart).padding(start = width * 0.07f, top = width * 0.04f))
        CornerIndex(
            card, color, ::sp,
            Modifier.align(Alignment.BottomEnd).padding(end = width * 0.07f, bottom = width * 0.04f).rotate(180f)
        )

        if (card.rank.isFace) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(width * 0.56f, width * 0.84f)
                    .clip(RoundedCornerShape(width * 0.05f))
                    .background(color.copy(alpha = 0.07f))
                    .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(width * 0.05f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(card.rank.label, color = color, fontSize = sp(0.36f), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text(card.suit.symbol, color = color, fontSize = sp(0.22f))
                }
            }
        } else {
            Text(
                card.suit.symbol,
                color = color,
                fontSize = sp(if (card.rank.label == "A") 0.62f else 0.48f),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun CornerIndex(card: Card, color: Color, sp: (Float) -> TextUnit, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            card.rank.label,
            color = color,
            fontSize = sp(if (card.rank.label == "10") 0.2f else 0.24f),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            lineHeight = sp(0.24f),
        )
        Text(card.suit.symbol, color = color, fontSize = sp(0.18f), lineHeight = sp(0.18f))
    }
}

@Composable
fun CardBack(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .fillMaxSize()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(Palette.Ivory)
            .padding(4.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.linearGradient(listOf(Palette.CardBack, Palette.CardBackDeep)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = size.width / 6f
            val line = Palette.Gold.copy(alpha = 0.28f)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(line, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = 1.2f)
                drawLine(line, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.2f)
                x += step
            }
            val inset = size.width * 0.08f
            drawRoundRect(
                color = Palette.Gold.copy(alpha = 0.7f),
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(inset, inset),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f),
            )
            drawCircle(Palette.CardBackDeep, radius = size.width * 0.2f, center = center)
            drawCircle(Palette.Gold, radius = size.width * 0.2f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
        }
        Text(
            "♠",
            color = Palette.Gold,
            fontSize = with(LocalDensity.current) { 18.dp.toSp() },
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
