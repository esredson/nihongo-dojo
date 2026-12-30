package com.hiraganadojo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerTest {
    private val items = KanaSet.basic.map { it.char }

    @Test
    fun everythingIsShownOnceBeforeAnyRepeats() {
        repeat(50) {
            val boxes = mutableMapOf<String, Int>()
            var last: String? = null
            val shown = List(items.size) {
                Picker.pick(items, boxes, last) { it }.also { boxes[it] = 3; last = it }
            }
            assertEquals(items.toSet(), shown.toSet())
        }
    }

    @Test
    fun onceAllAreSeenWeakItemsComeUpFarMoreOften() {
        val boxes = items.associateWith { 4 } + ("め" to 0)
        val hits = (1..4000).count { Picker.pick(items, boxes, null) { it } == "め" }
        assertTrue("Came up $hits times", hits > 4000 / items.size * 5)
        assertFalse((1..500).any { Picker.pick(items, boxes, "め") { it } == "め" })
    }

    @Test
    fun weakItemsFromEarlierSessionsAreSpreadOutWorstFirst() {
        val boxes = mapOf("あ" to 1, "い" to 0, "う" to 3)
        assertEquals(listOf("い" to 4, "あ" to 8), Picker.carryOver(items, boxes) { it })
        assertTrue(Picker.carryOver(items, items.associateWith { 0 }) { it }.isEmpty())
    }
}
