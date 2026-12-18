package com.lysinger.blackjack.game

import kotlin.random.Random

enum class Suit(val symbol: String, val isRed: Boolean) {
    SPADES("♠", false),
    HEARTS("♥", true),
    DIAMONDS("♦", true),
    CLUBS("♣", false),
}

enum class Rank(val label: String, val value: Int) {
    TWO("2", 2), THREE("3", 3), FOUR("4", 4), FIVE("5", 5), SIX("6", 6),
    SEVEN("7", 7), EIGHT("8", 8), NINE("9", 9), TEN("10", 10),
    JACK("J", 10), QUEEN("Q", 10), KING("K", 10), ACE("A", 11);

    val isFace: Boolean get() = this == JACK || this == QUEEN || this == KING
}

/** [id] is unique per physical card in the shoe so the UI can key animations on it. */
data class Card(val rank: Rank, val suit: Suit, val id: Int)

/** A multi-deck shoe with a cut card. */
class Shoe(private val decks: Int = 6, private val random: Random = Random.Default) {
    private val cards = ArrayDeque<Card>()
    private var total = 0

    init {
        shuffle()
    }

    fun shuffle() {
        val fresh = mutableListOf<Card>()
        var id = 0
        repeat(decks) {
            for (suit in Suit.entries) for (rank in Rank.entries) fresh += Card(rank, suit, id++)
        }
        fresh.shuffle(random)
        cards.clear()
        cards.addAll(fresh)
        total = fresh.size
    }

    val remaining: Int get() = cards.size

    /** Reshuffle once ~75% of the shoe has been dealt. */
    val needsShuffle: Boolean get() = cards.size < total / 4

    fun draw(): Card {
        if (cards.isEmpty()) shuffle()
        return cards.removeFirst()
    }
}
