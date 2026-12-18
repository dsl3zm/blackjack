package com.lysinger.blackjack.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lysinger.blackjack.game.Card
import com.lysinger.blackjack.game.GameState
import com.lysinger.blackjack.game.GameViewModel
import com.lysinger.blackjack.game.Hand
import com.lysinger.blackjack.game.Outcome
import com.lysinger.blackjack.game.Phase

private fun money(v: Int) = "$" + "%,d".format(v)

@Composable
fun GameScreen(vm: GameViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var showStats by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    0f to Palette.FeltCenter,
                    0.55f to Palette.FeltMid,
                    1f to Palette.FeltEdge,
                    center = Offset.Unspecified,
                    radius = 1600f,
                )
            )
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            TopBar(s, onStats = { showStats = true })
            DealerArea(s, Modifier.weight(1f))
            TableCenter(s)
            PlayerArea(s, Modifier.weight(1.25f))
            Controls(s, vm)
        }
    }

    if (showStats) StatsDialog(s, onDismiss = { showStats = false }, onReset = { vm.resetStats() })
}

// ------------------------------------------------------------------ top bar

@Composable
private fun TopBar(s: GameState, onStats: () -> Unit) {
    val shown by animateIntAsState(s.available, tween(600), label = "bankroll")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "BLACKJACK",
                color = Palette.Gold,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 4.sp,
            )
            Text("6 decks · pays 3:2", color = Palette.Gold.copy(alpha = 0.6f), fontSize = 11.sp, letterSpacing = 1.sp)
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x55000000))
                .border(1.dp, Palette.GoldFaint, RoundedCornerShape(50))
                .padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Chip(100, 22.dp, showLabel = false)
            Spacer(Modifier.width(8.dp))
            Text(money(shown), color = Palette.Ivory, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0x55000000))
                .border(1.dp, Palette.GoldFaint, CircleShape)
                .clickable(onClick = onStats),
            contentAlignment = Alignment.Center,
        ) {
            Text("★", color = Palette.Gold, fontSize = 18.sp)
        }
    }
}

// ------------------------------------------------------------------ dealer

@Composable
private fun DealerArea(s: GameState, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("DEALER", color = Palette.Gold.copy(alpha = 0.75f), fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.SemiBold)
            if (s.dealerLabel.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                TotalBadge(s.dealerLabel, highlight = s.holeRevealed && s.dealerHand.isBust, bust = s.holeRevealed && s.dealerHand.isBust)
            }
        }
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val cardW = minOf(84.dp, maxWidth / 4.2f)
            CardFan(
                cards = s.dealerCards,
                cardWidth = cardW,
                faceUp = { i -> i != 1 || s.holeRevealed },
                minHeight = cardW * CARD_RATIO,
            )
        }
    }
}

// ------------------------------------------------------------------ center felt print + banner

@Composable
private fun TableCenter(s: GameState) {
    Box(Modifier.fillMaxWidth().height(86.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(0.55f)) {
            Text(
                "BLACKJACK PAYS 3 TO 2",
                color = Palette.Gold,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 3.sp,
            )
            Box(Modifier.padding(vertical = 4.dp).width(220.dp).height(1.dp).background(Palette.Gold.copy(alpha = 0.6f)))
            Text("Dealer must stand on all 17s", color = Palette.Gold, fontSize = 11.sp, letterSpacing = 1.5.sp)
        }

        AnimatedVisibility(
            visible = s.banner != null,
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 400f), initialScale = 0.6f) + fadeIn(),
            exit = scaleOut(targetScale = 0.8f) + fadeOut(),
        ) {
            val net = s.roundNet
            val accent = when {
                net == null -> Palette.Gold
                net > 0 -> Palette.Win
                net < 0 -> Palette.Lose
                else -> Palette.Push
            }
            Column(
                Modifier
                    .shadow(16.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xE6081A10))
                    .border(1.5.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 26.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    s.banner ?: "",
                    color = Palette.Ivory,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                )
                if (net != null) {
                    Text(
                        when {
                            net > 0 -> "+" + money(net)
                            net < 0 -> "−" + money(-net)
                            else -> "bet returned"
                        },
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ player

@Composable
private fun PlayerArea(s: GameState, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (s.playerHands.isEmpty()) {
            BetSpot(s.currentBet)
        } else {
            val n = s.playerHands.size
            val cardW = when (n) {
                1 -> minOf(88.dp, maxWidth / 4f)
                2 -> minOf(66.dp, maxWidth / 5.6f)
                else -> minOf(50.dp, maxWidth / (n * 2.3f))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                s.playerHands.forEachIndexed { i, hand ->
                    PlayerHand(hand, active = i == s.activeHand && s.phase == Phase.PLAYER_TURN, cardWidth = cardW, showIndex = n > 1)
                }
            }
        }
    }
}

@Composable
private fun PlayerHand(hand: Hand, active: Boolean, cardWidth: Dp, showIndex: Boolean) {
    val lift by animateDpAsState(if (active) (-8).dp else 0.dp, spring(stiffness = 300f), label = "lift")
    val dim by animateFloatAsState(if (hand.done && hand.outcome == null && !active) 0.75f else 1f, label = "dim")
    Column(
        Modifier.offset(y = lift).alpha(dim),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            if (hand.cards.isNotEmpty()) {
                TotalBadge(hand.label, highlight = active || hand.isBlackjack, bust = hand.isBust)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .then(if (active) Modifier.border(2.dp, Palette.Gold, RoundedCornerShape(12.dp)) else Modifier)
                .padding(6.dp)
        ) {
            CardFan(hand.cards, cardWidth, faceUp = { true }, minHeight = cardWidth * CARD_RATIO, step = if (showIndex) 0.34f else 0.4f)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipStack(hand.bet, 22.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                money(hand.bet) + if (hand.doubled) " ×2" else "",
                color = Palette.Ivory,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }
        Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
            hand.outcome?.let { OutcomeTag(it) }
        }
    }
}

@Composable
private fun OutcomeTag(o: Outcome) {
    val (text, color) = when (o) {
        Outcome.BLACKJACK -> "BLACKJACK" to Palette.Gold
        Outcome.WIN -> "WIN" to Palette.Win
        Outcome.PUSH -> "PUSH" to Palette.Push
        Outcome.LOSE -> "LOSE" to Palette.Lose
        Outcome.BUST -> "BUST" to Palette.Lose
    }
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp,
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x66000000))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun TotalBadge(text: String, highlight: Boolean, bust: Boolean) {
    val bg = when {
        bust -> Color(0xFFB3261E)
        highlight -> Palette.Gold
        else -> Color(0xCC0B1F15)
    }
    val fg = if (highlight && !bust) Palette.Ink else Palette.Ivory
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically { -it / 2 } + fadeIn()) togetherWith (slideOutVertically { it / 2 } + fadeOut())
        },
        label = "total",
    ) { t ->
        Text(
            t,
            color = fg,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .border(1.dp, Palette.GoldFaint, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun CardFan(
    cards: List<Card>,
    cardWidth: Dp,
    faceUp: (Int) -> Boolean,
    minHeight: Dp,
    step: Float = 0.42f,
) {
    val n = cards.size
    // Tighten the fan for long hands so it stays compact.
    val stepW = cardWidth * (if (n > 5) step * 5f / n else step)
    val width = if (n == 0) cardWidth else cardWidth + stepW * (n - 1)
    Box(Modifier.width(width).height(minHeight)) {
        cards.forEachIndexed { i, card ->
            key(card.id) {
                PlayingCard(card, faceUp(i), cardWidth, Modifier.offset(x = stepW * i))
            }
        }
    }
}

@Composable
private fun BetSpot(amount: Int) {
    val pulse by animateFloatAsState(if (amount > 0) 1f else 0.94f, spring(dampingRatio = 0.4f), label = "spot")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(150.dp)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                .drawBehind {
                    drawCircle(Color(0x22000000))
                    drawCircle(
                        Palette.Gold.copy(alpha = 0.7f),
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (amount > 0) {
                ChipStack(amount, 64.dp)
            } else {
                Text(
                    "PLACE\nYOUR BET",
                    color = Palette.Gold.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (amount > 0) money(amount) else " ",
            color = Palette.Ivory,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
    }
}

// ------------------------------------------------------------------ controls

@Composable
private fun Controls(s: GameState, vm: GameViewModel) {
    val haptics = LocalHapticFeedback.current
    fun tap(block: () -> Unit) = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); block() }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x66000000))))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val betting = s.phase == Phase.BETTING || s.phase == Phase.ROUND_OVER
        AnimatedContent(
            targetState = when {
                s.isBroke -> 2
                betting -> 0
                else -> 1
            },
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically { it / 3 }) togetherWith fadeOut(tween(150)) },
            label = "controls",
        ) { mode ->
            when (mode) {
                2 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("You're out of chips.", color = Palette.Ivory, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    GameButton("Buy back in · $1,000", primary = true, enabled = true, modifier = Modifier.fillMaxWidth(), onClick = tap(vm::refill))
                }
                0 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        val avail = if (s.phase == Phase.ROUND_OVER) s.bankroll else s.available
                        for (c in GameViewModel.CHIPS) {
                            ChipButton(c, enabled = !s.busy && c <= avail, onClick = tap { vm.addChip(c) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GameButton(
                            "Clear",
                            primary = false,
                            enabled = s.phase == Phase.BETTING && s.currentBet > 0 && !s.busy,
                            modifier = Modifier.weight(1f),
                            onClick = tap(vm::clearBet),
                        )
                        val rebet = s.phase == Phase.ROUND_OVER || s.currentBet == 0
                        GameButton(
                            if (rebet && s.lastBet > 0) "Deal · ${money(s.lastBet)}" else "Deal",
                            primary = true,
                            enabled = s.canDeal,
                            modifier = Modifier.weight(2f),
                            onClick = tap(vm::deal),
                        )
                    }
                }
                else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameButton("Hit", primary = true, enabled = s.canHit, modifier = Modifier.weight(1f), onClick = tap(vm::hit))
                    GameButton("Stand", primary = true, enabled = s.canStand, modifier = Modifier.weight(1f), onClick = tap(vm::stand))
                    GameButton("Double", primary = false, enabled = s.canDouble, modifier = Modifier.weight(1f), onClick = tap(vm::double))
                    GameButton("Split", primary = false, enabled = s.canSplit, modifier = Modifier.weight(1f), onClick = tap(vm::split))
                }
            }
        }
    }
}

@Composable
private fun GameButton(text: String, primary: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(stiffness = 800f), label = "btn")
    val shape = RoundedCornerShape(16.dp)
    val fill = if (primary) {
        Brush.verticalGradient(listOf(Color(0xFFF3D58A), Palette.GoldDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1D3A2B), Color(0xFF10261B)))
    }
    Box(
        modifier
            .height(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.38f)
            .shadow(if (enabled) 6.dp else 0.dp, shape)
            .clip(shape)
            .background(fill)
            .border(1.dp, if (primary) Color(0x66FFFFFF) else Palette.GoldFaint, shape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (primary) Palette.Ink else Palette.Gold,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------ stats

@Composable
private fun StatsDialog(s: GameState, onDismiss: () -> Unit, onReset: () -> Unit) {
    val st = s.stats
    val decided = st.wins + st.losses
    val winRate = if (decided == 0) "—" else "${(st.wins * 100f / decided).toInt()}%"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E2A1D),
        title = { Text("Your table stats", fontFamily = FontFamily.Serif, color = Palette.Gold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatRow("Bankroll", money(s.bankroll))
                StatRow("Peak bankroll", money(st.peakBankroll))
                StatRow("Hands played", st.handsPlayed.toString())
                StatRow("Won / lost / pushed", "${st.wins} / ${st.losses} / ${st.pushes}")
                StatRow("Win rate (excl. pushes)", winRate)
                StatRow("Blackjacks", st.blackjacks.toString())
                StatRow("Biggest round", money(st.biggestWin))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Palette.Gold) } },
        dismissButton = {
            TextButton(onClick = { onReset(); onDismiss() }) { Text("Reset stats", color = Palette.Lose) }
        },
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = Palette.Ivory.copy(alpha = 0.75f), modifier = Modifier.weight(1f))
        Text(value, color = Palette.Ivory, fontWeight = FontWeight.Bold)
    }
}
