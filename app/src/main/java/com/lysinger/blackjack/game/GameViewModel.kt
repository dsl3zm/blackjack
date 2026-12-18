package com.lysinger.blackjack.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Phase { BETTING, DEALING, PLAYER_TURN, DEALER_TURN, ROUND_OVER }

data class Stats(
    val handsPlayed: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val pushes: Int = 0,
    val blackjacks: Int = 0,
    val biggestWin: Int = 0,
    val peakBankroll: Int = GameViewModel.STARTING_BANKROLL,
)

data class GameState(
    val bankroll: Int = GameViewModel.STARTING_BANKROLL,
    val currentBet: Int = 0,
    val lastBet: Int = 0,
    val phase: Phase = Phase.BETTING,
    val playerHands: List<Hand> = emptyList(),
    val activeHand: Int = 0,
    val dealerCards: List<Card> = emptyList(),
    val holeRevealed: Boolean = false,
    val banner: String? = null,
    val roundNet: Int? = null,
    val busy: Boolean = false,
    val stats: Stats = Stats(),
) {
    val dealerHand: Hand get() = Hand(cards = dealerCards)

    /** Dealer total visible to the player (hole card hidden until revealed). */
    val dealerLabel: String
        get() = when {
            dealerCards.isEmpty() -> ""
            holeRevealed -> dealerHand.label
            else -> Hand(cards = dealerCards.take(1)).label
        }

    val available: Int get() = bankroll - currentBet
    val current: Hand? get() = playerHands.getOrNull(activeHand)

    val canHit: Boolean get() = phase == Phase.PLAYER_TURN && !busy
    val canStand: Boolean get() = canHit
    val canDouble: Boolean
        get() = canHit && current?.let { it.cards.size == 2 && bankroll >= it.bet } == true
    val canSplit: Boolean
        get() = canHit && playerHands.size < Rules.MAX_HANDS &&
            current?.let { it.isPair && bankroll >= it.bet } == true
    val canDeal: Boolean
        get() = !busy && (phase == Phase.BETTING || phase == Phase.ROUND_OVER) &&
            (currentBet > 0 || (lastBet in 1..bankroll))
    val isBroke: Boolean
        get() = !busy && (phase == Phase.BETTING || phase == Phase.ROUND_OVER) &&
            currentBet == 0 && bankroll < GameViewModel.MIN_CHIP
}

class GameViewModel(app: Application) : AndroidViewModel(app) {

    companion object {
        const val STARTING_BANKROLL = 1000
        const val MIN_CHIP = 5
        val CHIPS = listOf(5, 25, 100, 500)
        private const val DEAL_DELAY = 380L
        private const val PREFS = "blackjack"
    }

    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val shoe = Shoe(decks = 6)

    private val _state = MutableStateFlow(
        GameState(
            bankroll = prefs.getInt("bankroll", STARTING_BANKROLL),
            lastBet = prefs.getInt("lastBet", 0),
            stats = Stats(
                handsPlayed = prefs.getInt("handsPlayed", 0),
                wins = prefs.getInt("wins", 0),
                losses = prefs.getInt("losses", 0),
                pushes = prefs.getInt("pushes", 0),
                blackjacks = prefs.getInt("blackjacks", 0),
                biggestWin = prefs.getInt("biggestWin", 0),
                peakBankroll = prefs.getInt("peakBankroll", STARTING_BANKROLL),
            ),
        )
    )
    val state: StateFlow<GameState> = _state.asStateFlow()

    // ---------------------------------------------------------------- betting

    fun addChip(value: Int) {
        if (_state.value.busy) return
        if (_state.value.phase == Phase.ROUND_OVER) clearTable()
        val s = _state.value
        if (s.phase != Phase.BETTING || value > s.available) return
        _state.update { it.copy(currentBet = it.currentBet + value) }
    }

    fun clearBet() {
        if (_state.value.busy) return
        if (_state.value.phase == Phase.ROUND_OVER) clearTable()
        _state.update { if (it.phase == Phase.BETTING) it.copy(currentBet = 0) else it }
    }

    fun refill() {
        _state.update { it.copy(bankroll = STARTING_BANKROLL, currentBet = 0, lastBet = 0) }
        persist()
    }

    fun resetStats() {
        _state.update {
            it.copy(stats = Stats(peakBankroll = it.bankroll))
        }
        persist()
    }

    private fun clearTable() {
        _state.update {
            it.copy(
                phase = Phase.BETTING,
                playerHands = emptyList(),
                dealerCards = emptyList(),
                holeRevealed = false,
                banner = null,
                roundNet = null,
                currentBet = 0,
                activeHand = 0,
            )
        }
    }

    // ---------------------------------------------------------------- dealing

    fun deal() {
        if (!_state.value.canDeal) return
        val pending = _state.value
        val bet = if (pending.phase == Phase.BETTING && pending.currentBet > 0) pending.currentBet else pending.lastBet
        if (bet <= 0 || bet > pending.bankroll) return

        action {
            clearTable()
            if (shoe.needsShuffle) {
                shoe.shuffle()
                _state.update { it.copy(banner = "Shuffling the shoe…") }
                delay(900)
            }
            _state.update {
                it.copy(
                    phase = Phase.DEALING,
                    bankroll = it.bankroll - bet,
                    currentBet = 0,
                    lastBet = bet,
                    playerHands = listOf(Hand(bet = bet)),
                    activeHand = 0,
                    banner = null,
                )
            }
            dealToPlayer(0)
            dealToDealer()
            dealToPlayer(0)
            dealToDealer()

            val s = _state.value
            val player = s.playerHands[0]
            // Dealer peeks for blackjack when showing an ace or ten.
            if (s.dealerHand.isBlackjack || player.isBlackjack) {
                delay(250)
                revealHole()
                finishRound()
            } else {
                _state.update { it.copy(phase = Phase.PLAYER_TURN) }
            }
        }
    }

    fun hit() {
        if (!_state.value.canHit) return
        action {
            val i = _state.value.activeHand
            dealToPlayer(i)
            val h = _state.value.playerHands[i]
            if (h.isBust || h.total == 21) nextHand()
        }
    }

    fun stand() {
        if (!_state.value.canStand) return
        action { nextHand() }
    }

    fun double() {
        if (!_state.value.canDouble) return
        action {
            val i = _state.value.activeHand
            _state.update { s ->
                val h = s.playerHands[i]
                s.copy(
                    bankroll = s.bankroll - h.bet,
                    playerHands = s.playerHands.replace(i, h.copy(bet = h.bet * 2, doubled = true)),
                )
            }
            dealToPlayer(i)
            nextHand()
        }
    }

    fun split() {
        if (!_state.value.canSplit) return
        action {
            val i = _state.value.activeHand
            _state.update { s ->
                val h = s.playerHands[i]
                val a = Hand(cards = listOf(h.cards[0]), bet = h.bet, fromSplit = true)
                val b = Hand(cards = listOf(h.cards[1]), bet = h.bet, fromSplit = true)
                val hands = s.playerHands.toMutableList().apply {
                    set(i, a)
                    add(i + 1, b)
                }
                s.copy(bankroll = s.bankroll - h.bet, playerHands = hands)
            }
            delay(DEAL_DELAY)
            dealToPlayer(i)
            dealToPlayer(i + 1)
            val first = _state.value.playerHands[i]
            // Split aces get one card each; a 21 needs no decision.
            if (first.isSplitAces || first.total == 21) nextHand()
        }
    }

    // ---------------------------------------------------------------- internals

    private fun action(block: suspend () -> Unit) {
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun dealToPlayer(index: Int) {
        val card = shoe.draw()
        _state.update { s ->
            val h = s.playerHands[index]
            s.copy(playerHands = s.playerHands.replace(index, h.copy(cards = h.cards + card)))
        }
        delay(DEAL_DELAY)
    }

    private suspend fun dealToDealer() {
        val card = shoe.draw()
        _state.update { it.copy(dealerCards = it.dealerCards + card) }
        delay(DEAL_DELAY)
    }

    private suspend fun revealHole() {
        _state.update { it.copy(holeRevealed = true) }
        delay(550)
    }

    /** Marks the active hand finished and moves to the next one needing a decision, or to the dealer. */
    private suspend fun nextHand() {
        var s = _state.value
        var i = s.activeHand
        _state.update { it.copy(playerHands = it.playerHands.replace(i, it.playerHands[i].copy(done = true))) }
        while (true) {
            i++
            s = _state.value
            if (i >= s.playerHands.size) break
            val h = s.playerHands[i]
            if (h.isSplitAces || h.total == 21) {
                _state.update { it.copy(playerHands = it.playerHands.replace(i, h.copy(done = true))) }
                continue
            }
            _state.update { it.copy(activeHand = i, phase = Phase.PLAYER_TURN) }
            return
        }
        dealerTurn()
    }

    private suspend fun dealerTurn() {
        _state.update { it.copy(phase = Phase.DEALER_TURN, activeHand = -1) }
        delay(200)
        revealHole()
        val anyLive = _state.value.playerHands.any { !it.isBust }
        if (anyLive) {
            while (Rules.dealerShouldHit(_state.value.dealerHand)) {
                dealToDealer()
            }
        }
        finishRound()
    }

    private suspend fun finishRound() {
        delay(200)
        val s = _state.value
        val dealer = s.dealerHand
        var returned = 0
        var staked = 0
        val settled = s.playerHands.map { h ->
            val (outcome, payout) = Rules.settle(h, dealer)
            returned += payout
            staked += h.bet
            h.copy(outcome = outcome, payout = payout, done = true)
        }
        val net = returned - staked

        val banner = if (settled.size == 1) {
            when (settled[0].outcome) {
                Outcome.BLACKJACK -> "Blackjack!"
                Outcome.WIN -> if (dealer.isBust) "Dealer busts — you win" else "You win"
                Outcome.PUSH -> "Push"
                Outcome.BUST -> "Bust"
                Outcome.LOSE -> if (dealer.isBlackjack) "Dealer blackjack" else "Dealer wins"
                null -> null
            }
        } else {
            when {
                net > 0 -> "You come out ahead"
                net < 0 -> "Dealer takes it"
                else -> "Even round"
            }
        }

        val old = s.stats
        val newBankroll = s.bankroll + returned
        val stats = old.copy(
            handsPlayed = old.handsPlayed + settled.size,
            wins = old.wins + settled.count { it.outcome == Outcome.WIN || it.outcome == Outcome.BLACKJACK },
            losses = old.losses + settled.count { it.outcome == Outcome.LOSE || it.outcome == Outcome.BUST },
            pushes = old.pushes + settled.count { it.outcome == Outcome.PUSH },
            blackjacks = old.blackjacks + settled.count { it.outcome == Outcome.BLACKJACK },
            biggestWin = maxOf(old.biggestWin, net),
            peakBankroll = maxOf(old.peakBankroll, newBankroll),
        )

        _state.update {
            it.copy(
                phase = Phase.ROUND_OVER,
                playerHands = settled,
                activeHand = -1,
                bankroll = newBankroll,
                currentBet = 0,
                banner = banner,
                roundNet = net,
                stats = stats,
            )
        }
        persist()
    }

    private fun persist() {
        val s = _state.value
        prefs.edit()
            .putInt("bankroll", s.bankroll)
            .putInt("lastBet", s.lastBet)
            .putInt("handsPlayed", s.stats.handsPlayed)
            .putInt("wins", s.stats.wins)
            .putInt("losses", s.stats.losses)
            .putInt("pushes", s.stats.pushes)
            .putInt("blackjacks", s.stats.blackjacks)
            .putInt("biggestWin", s.stats.biggestWin)
            .putInt("peakBankroll", s.stats.peakBankroll)
            .apply()
    }
}

private fun <T> List<T>.replace(index: Int, value: T): List<T> =
    toMutableList().also { it[index] = value }
