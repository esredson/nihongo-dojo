package com.hiraganadojo

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Flashcard-style scheduling (Leitner boxes).
 *
 * Every character lives in a box from 0 (struggling) to 4 (mastered).
 *  - Wrong answer → back to box 0, and it is shown again after 3 other cards.
 *  - Right answer → moves up one box.
 * Characters in lower boxes are picked much more often:
 *   box 0 = 8×, box 1 = 4×, box 2 = 2× (new characters start here), box 3 = 1×, box 4 = ½×.
 * Boxes are saved, so your weak characters carry over to the next session.
 */
class Deck(private val store: HistoryStore, private val pool: List<Kana>) {

    private val boxes: MutableMap<String, Int> = store.loadBoxes().toMutableMap()
    private val retry = mutableListOf<Retry>()

    private class Retry(val kana: Kana, var turnsLeft: Int)

    fun box(k: Kana): Int = boxes[k.char] ?: NEW_BOX

    fun record(k: Kana, correct: Boolean) {
        boxes[k.char] = if (correct) min(box(k) + 1, MAX_BOX) else 0
        store.saveBoxes(boxes)
        retry.removeAll { it.kana == k }
        if (!correct) retry.add(Retry(k, RETRY_AFTER))
    }

    fun next(current: Kana?): Kana {
        // 1. A recently missed character whose turn has come
        retry.forEach { it.turnsLeft-- }
        val due = retry.firstOrNull { it.turnsLeft <= 0 && it.kana != current }
        if (due != null) {
            retry.remove(due)
            return due.kana
        }

        // 2. Otherwise a weighted random pick, never the same card twice in a row
        val candidates = pool.filter { it != current }
        val weights = candidates.map { weight(box(it)) }
        var r = Random.nextDouble(weights.sum())
        candidates.forEachIndexed { i, k ->
            r -= weights[i]
            if (r <= 0) return k
        }
        return candidates.last()
    }

    companion object {
        const val MAX_BOX = 4
        const val NEW_BOX = 2
        const val RETRY_AFTER = 3

        fun weight(box: Int): Double = 8.0 / (1 shl max(0, min(box, MAX_BOX)))
    }
}

/**
 * Flashcards for conversation: every vocabulary word has a Leitner box.
 * Each card is a freshly generated phrase built around a word picked by weight
 * (weak words far more often). A missed phrase comes back after 3 cards.
 */
class PhraseDeck(private val store: HistoryStore, private val direction: Direction) {

    data class Card(val phrase: Phrase, val toJapanese: Boolean)

    private val boxes: MutableMap<String, Int> = store.loadBoxes().toMutableMap()
    private val retry = mutableListOf<Pair<Card, Int>>()

    private fun box(w: Word) = boxes[w.id] ?: Deck.NEW_BOX

    private fun studied(card: Card) = card.phrase.words.filter { it in V.studied }.distinct()

    fun record(card: Card, verdict: Verdict) {
        studied(card).forEach { w ->
            boxes[w.id] = if (verdict == Verdict.WRONG) maxOf(0, box(w) - 1) else minOf(box(w) + 1, Deck.MAX_BOX)
        }
        store.saveBoxes(boxes)
        retry.removeAll { it.first.phrase.jp == card.phrase.jp }
        if (verdict == Verdict.WRONG) retry.add(card to Deck.RETRY_AFTER)
    }

    fun next(previous: Card?): Card {
        // 1. A missed phrase whose turn has come
        for (i in retry.indices) retry[i] = retry[i].first to retry[i].second - 1
        val due = retry.firstOrNull { it.second <= 0 && it.first.phrase.jp != previous?.phrase?.jp }
        if (due != null) {
            retry.remove(due)
            return due.first
        }

        // 2. A new phrase around a word chosen by weight
        val words = V.studied
        val weights = words.map { Deck.weight(box(it)) }
        var r = Random.nextDouble(weights.sum())
        var focus = words.last()
        for (i in words.indices) {
            r -= weights[i]
            if (r <= 0) { focus = words[i]; break }
        }
        var phrase = PhraseGenerator.generate(focus)
        repeat(12) {
            if (focus in phrase.words && phrase.jp != previous?.phrase?.jp) return@repeat
            phrase = PhraseGenerator.generate(focus)
        }
        val toJapanese = when (direction) {
            Direction.JP_TO_EN -> false
            Direction.EN_TO_JP -> true
            Direction.MIXED -> Random.nextBoolean()
        }
        return Card(phrase, toJapanese)
    }
}
