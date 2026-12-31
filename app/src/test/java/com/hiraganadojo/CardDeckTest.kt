package com.hiraganadojo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDeckTest {

    private val items = (1..46).map { "k$it" }

    @Test
    fun allCorrectClearsEveryCardOnceAndFinishes() {
        val deck = CardDeck(items) { false }
        val seen = mutableListOf<String>()
        while (!deck.finished) {
            seen += deck.current
            deck.answer(correct = true, slow = false)
        }
        assertEquals(items.sorted(), seen.sorted())
        assertEquals(46, deck.cleared)
        assertEquals(1f, deck.progress)
    }

    @Test
    fun missedCardComesBackAfterThreeThenAfterEightAndNeedsTwoCorrect() {
        val deck = CardDeck(items) { false }
        val missed = deck.current
        deck.answer(correct = false, slow = false)
        assertEquals(0, deck.cleared) // bar stalls
        repeat(3) { assertFalse(deck.current == missed); deck.answer(true, false) }
        assertEquals(missed, deck.current)
        deck.answer(true, false) // first correct: not cleared yet
        assertEquals(3, deck.cleared)
        repeat(8) { assertFalse(deck.current == missed); deck.answer(true, false) }
        assertEquals(missed, deck.current)
        deck.answer(true, false) // second correct: cleared
        assertEquals(12, deck.cleared)
    }

    @Test
    fun slowCardReturnsOnceThenClears() {
        val deck = CardDeck(items) { false }
        val slow = deck.current
        deck.answer(correct = true, slow = true)
        repeat(6) { deck.answer(true, false) }
        assertEquals(slow, deck.current)
        deck.answer(correct = true, slow = true) // still slow, but it clears now
        assertEquals(7, deck.cleared)
        assertTrue(generateSequence { if (deck.finished) null else deck.current.also { deck.answer(true, false) } }.none { it == slow })
    }

    @Test
    fun weakItemsComeEarlyAndNeedTwo() {
        val deck = CardDeck(items) { it == "k1" }
        val order = mutableListOf<String>()
        while (!deck.finished) {
            order += deck.current
            deck.answer(true, false)
        }
        assertEquals(2, order.count { it == "k1" })
        assertTrue("weak card should come early", order.indexOf("k1") <= 16)
    }
}
