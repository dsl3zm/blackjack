package com.lysinger.blackjack.game

enum class Outcome { BLACKJACK, WIN, PUSH, LOSE, BUST }

data class Hand(
    val cards: List<Card> = emptyList(),
    val bet: Int = 0,
    val doubled: Boolean = false,
    val fromSplit: Boolean = false,
    val done: Boolean = false,
    val outcome: Outcome? = null,
    val payout: Int = 0,
) {
    val total: Int get() = score(cards).first
    val isSoft: Boolean get() = score(cards).second
    val isBust: Boolean get() = total > 21
    val isBlackjack: Boolean get() = !fromSplit && cards.size == 2 && total == 21
    val isPair: Boolean get() = cards.size == 2 && cards[0].rank.value == cards[1].rank.value
    val isSplitAces: Boolean get() = fromSplit && cards.firstOrNull()?.rank == Rank.ACE

    /** e.g. "17", "soft 17" shown as "7 / 17", "BJ". */
    val label: String
        get() = when {
            cards.isEmpty() -> ""
            isBlackjack -> "BJ"
            isSoft && total < 21 -> "${total - 10} / $total"
            else -> total.toString()
        }

    companion object {
        /** Returns best total and whether an ace is still being counted as 11. */
        fun score(cards: List<Card>): Pair<Int, Boolean> {
            var sum = 0
            var aces = 0
            for (c in cards) {
                sum += c.rank.value
                if (c.rank == Rank.ACE) aces++
            }
            while (sum > 21 && aces > 0) {
                sum -= 10
                aces--
            }
            return sum to (aces > 0)
        }
    }
}

object Rules {
    const val BLACKJACK_NUM = 3
    const val BLACKJACK_DEN = 2
    const val MAX_HANDS = 4

    /** Dealer stands on all 17s (including soft 17). */
    fun dealerShouldHit(dealer: Hand): Boolean = dealer.total < 17

    /** Settles a finished player hand against the dealer. Returns outcome and total amount returned to the player (stake included). */
    fun settle(hand: Hand, dealer: Hand): Pair<Outcome, Int> {
        val bet = hand.bet
        return when {
            hand.isBust -> Outcome.BUST to 0
            hand.isBlackjack && dealer.isBlackjack -> Outcome.PUSH to bet
            hand.isBlackjack -> Outcome.BLACKJACK to bet + bet * BLACKJACK_NUM / BLACKJACK_DEN
            dealer.isBlackjack -> Outcome.LOSE to 0
            dealer.isBust -> Outcome.WIN to bet * 2
            hand.total > dealer.total -> Outcome.WIN to bet * 2
            hand.total == dealer.total -> Outcome.PUSH to bet
            else -> Outcome.LOSE to 0
        }
    }
}
