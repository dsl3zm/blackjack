package com.lysinger.blackjack.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private var id = 0
    private fun c(rank: Rank) = Card(rank, Suit.SPADES, id++)
    private fun hand(vararg r: Rank, bet: Int = 10, split: Boolean = false) =
        Hand(cards = r.map { c(it) }, bet = bet, fromSplit = split)

    @Test fun acesAdjust() {
        assertEquals(21, hand(Rank.ACE, Rank.KING).total)
        assertEquals(12, hand(Rank.ACE, Rank.ACE).total)
        assertEquals(13, hand(Rank.ACE, Rank.ACE, Rank.ACE).total)
        assertEquals(21, hand(Rank.ACE, Rank.ACE, Rank.NINE).total)
        assertEquals(12, hand(Rank.ACE, Rank.FIVE, Rank.SIX).total)
    }

    @Test fun softness() {
        assertTrue(hand(Rank.ACE, Rank.SIX).isSoft)
        assertFalse(hand(Rank.ACE, Rank.SIX, Rank.TEN).isSoft)
        assertEquals("7 / 17", hand(Rank.ACE, Rank.SIX).label)
    }

    @Test fun blackjackOnlyOnFirstTwo() {
        assertTrue(hand(Rank.ACE, Rank.QUEEN).isBlackjack)
        assertFalse(hand(Rank.ACE, Rank.QUEEN, split = true).isBlackjack)
        assertFalse(hand(Rank.SEVEN, Rank.SEVEN, Rank.SEVEN).isBlackjack)
    }

    @Test fun payouts() {
        val dealer20 = hand(Rank.KING, Rank.QUEEN)
        assertEquals(Outcome.BLACKJACK to 25, Rules.settle(hand(Rank.ACE, Rank.KING), dealer20))
        assertEquals(Outcome.WIN to 20, Rules.settle(hand(Rank.TEN, Rank.FIVE, Rank.SIX), dealer20))
        assertEquals(Outcome.PUSH to 10, Rules.settle(hand(Rank.TEN, Rank.KING), dealer20))
        assertEquals(Outcome.LOSE to 0, Rules.settle(hand(Rank.TEN, Rank.NINE), dealer20))
        assertEquals(Outcome.BUST to 0, Rules.settle(hand(Rank.TEN, Rank.NINE, Rank.FIVE), hand(Rank.TEN, Rank.SIX, Rank.KING)))
        assertEquals(Outcome.WIN to 20, Rules.settle(hand(Rank.TEN, Rank.TWO), hand(Rank.TEN, Rank.SIX, Rank.KING)))
        assertEquals(Outcome.PUSH to 10, Rules.settle(hand(Rank.ACE, Rank.TEN), hand(Rank.ACE, Rank.JACK)))
        assertEquals(Outcome.LOSE to 0, Rules.settle(hand(Rank.TEN, Rank.ACE, split = true), hand(Rank.ACE, Rank.JACK)))
    }

    @Test fun dealerStandsOnSoft17() {
        assertFalse(Rules.dealerShouldHit(hand(Rank.ACE, Rank.SIX)))
        assertTrue(Rules.dealerShouldHit(hand(Rank.TEN, Rank.SIX)))
    }

    @Test fun shoeHas312Cards() {
        val shoe = Shoe(6)
        assertEquals(312, shoe.remaining)
        assertEquals(312, (0 until 312).map { shoe.draw().id }.toSet().size)
    }
}
