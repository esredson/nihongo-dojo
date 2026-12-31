package com.hiraganadojo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundQueueTest {

    private val items = (1..46).map { "k$it" }

    @Test
    fun everyItemOncePerRoundAndNeverTwiceInARow() {
        val q = RoundQueue({ items }) { Deck.NEW_BOX }
        val seen = List(46 * 20) { q.next() }
        seen.chunked(46).forEach { round -> assertEquals(items.toSet(), round.toSet()) }
        seen.zipWithNext().forEach { (a, b) -> assertTrue("$a repeated", a != b) }
    }

    @Test
    fun weakItemsComeTwiceAndMasteredSometimesRest() {
        val levels = items.associateWith { if (it == "k1") 0 else Deck.MAX_BOX }
        val q = RoundQueue({ items }) { levels.getValue(it) }
        val first = List(47) { q.next() } // first round: k1 twice, everyone else once
        assertEquals(2, first.count { it == "k1" })
        assertTrue("weak item should come early", first.indexOf("k1") < 15)
        val later = List(400) { q.next() }
        assertTrue("weak item should be frequent", later.count { it == "k1" } > later.count { it == "k2" })
    }

    @Test
    fun missedItemComesBackAfterThreeAndNine() {
        val q = RoundQueue({ items }) { Deck.NEW_BOX }
        val missed = q.next()
        q.putBack(missed, 3, 9)
        val nextCards = List(12) { q.next() }
        assertEquals(missed, nextCards[3])
        assertEquals(missed, nextCards[9])
    }
}
