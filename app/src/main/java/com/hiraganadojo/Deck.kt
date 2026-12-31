package com.hiraganadojo

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * What comes next, for both decks:
 *  - While some items have never been answered, one of those, in random order.
 *    Weak items from earlier sessions are slipped in, one every few cards.
 *  - Once everything has been seen, a weighted pick: weak items far more often.
 * An item counts as seen when it has a saved box.
 */
object Picker {
    private const val REVIEW_EVERY = 4

    fun <T> pick(items: List<T>, boxes: Map<String, Int>, current: T?, recent: Collection<T> = emptyList(), id: (T) -> String): T {
        val pool = items.filter { it != current && it !in recent }.ifEmpty { items.filter { it != current } }
        val unseen = pool.filter { id(it) !in boxes }
        if (unseen.isNotEmpty()) return unseen.random()

        val weights = pool.map { Deck.weight(boxes[id(it)] ?: Deck.NEW_BOX) }
        var r = Random.nextDouble(weights.sum())
        pool.forEachIndexed { i, item ->
            r -= weights[i]
            if (r <= 0) return item
        }
        return pool.last()
    }

    /** Weak items from earlier sessions, worst first, with the number of cards each one waits. */
    fun <T> carryOver(items: List<T>, boxes: Map<String, Int>, id: (T) -> String): List<Pair<T, Int>> {
        if (items.all { id(it) in boxes }) return emptyList()
        return items.filter { (boxes[id(it)] ?: Deck.NEW_BOX) <= 1 }
            .shuffled()
            .sortedBy { boxes[id(it)] }
            .mapIndexed { i, item -> item to REVIEW_EVERY * (i + 1) }
    }
}

/**
 * Flashcard-style scheduling (Leitner boxes).
 *
 * Every character lives in a box from 0 (struggling) to 4 (mastered).
 *  - Wrong answer → back to box 0, and it is shown again after 3 other cards.
 *  - Right answer → moves up one box.
 * New characters come first (see [Picker]). After that, lower boxes are picked much more often:
 *   box 0 = 8×, box 1 = 4×, box 2 = 2×, box 3 = 1×, box 4 = ½×.
 * Boxes are saved, so your weak characters carry over to the next session.
 */
class Deck(private val storeFor: (Kana) -> HistoryStore, private val pool: List<Kana>) {

    // Progress is saved per script, so the mixed mode shares it with Hiragana / Katakana
    private val maps = LinkedHashMap<HistoryStore, MutableMap<String, Int>>().also { m ->
        pool.forEach { k -> storeFor(k).let { st -> if (st !in m) m[st] = st.loadBoxes().toMutableMap() } }
    }
    private val boxes: Map<String, Int> get() = HashMap<String, Int>().also { all -> maps.values.forEach { all.putAll(it) } }
    private val retry = Picker.carryOver(pool, boxes) { it.char }.map { (k, wait) -> Retry(k, wait) }.toMutableList()

    /** Recently shown characters wait this many cards before they can be picked again. */
    private val cooldown = min(8, pool.size / 3)
    private val recent = ArrayDeque<Kana>()

    private class Retry(val kana: Kana, var turnsLeft: Int)

    fun box(k: Kana): Int = maps.getValue(storeFor(k))[k.char] ?: NEW_BOX

    fun record(k: Kana, correct: Boolean) {
        val st = storeFor(k)
        val m = maps.getValue(st)
        m[k.char] = if (correct) min(box(k) + 1, MAX_BOX) else 0
        st.saveBoxes(m)
        retry.removeAll { it.kana == k }
        if (!correct) retry.add(Retry(k, RETRY_AFTER))
    }

    fun next(current: Kana?): Kana {
        // 1. A recently missed character whose turn has come
        retry.forEach { it.turnsLeft-- }
        val due = retry.firstOrNull { it.turnsLeft < 0 && it.kana != current }
        val next = if (due != null) {
            retry.remove(due)
            due.kana
        } else {
            // 2. A new character, or a weighted pick once all have been seen.
            //    Never the same card twice in a row, and recently shown ones wait their turn.
            Picker.pick(pool, boxes, current, recent) { it.char }
        }
        recent.addLast(next)
        while (recent.size > cooldown) recent.removeFirst()
        return next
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
 * Each card is a freshly generated phrase built around one word: words you have
 * never met first, then weak words far more often (see [Picker]).
 * A missed phrase comes back after 3 other cards.
 */
class PhraseDeck(private val store: HistoryStore, private val direction: Direction) {

    data class Card(val phrase: Phrase, val toJapanese: Boolean)

    private val boxes: MutableMap<String, Int> = store.loadBoxes().toMutableMap()
    private val retry = mutableListOf<Pair<Card, Int>>()
    private var carried = Picker.carryOver(V.studied, boxes) { it.id }
    private val recentFocus = ArrayDeque<Word>()

    private fun box(w: Word) = boxes[w.id] ?: Deck.NEW_BOX

    private fun studied(card: Card) = card.phrase.words.filter { it in V.studied }.distinct()

    fun record(card: Card, verdict: Verdict) {
        studied(card).forEach { w ->
            boxes[w.id] = if (verdict == Verdict.WRONG) maxOf(0, box(w) - 1) else minOf(box(w) + 1, Deck.MAX_BOX)
        }
        store.saveBoxes(boxes)
        carried = carried.filter { it.first !in card.phrase.words }
        retry.removeAll { it.first.phrase.jp == card.phrase.jp }
        if (verdict == Verdict.WRONG) retry.add(card to Deck.RETRY_AFTER)
    }

    fun next(previous: Card?): Card {
        // 1. A missed phrase whose turn has come
        for (i in retry.indices) retry[i] = retry[i].first to retry[i].second - 1
        carried = carried.map { it.first to it.second - 1 }
        val due = retry.firstOrNull { it.second < 0 && it.first.phrase.jp != previous?.phrase?.jp }
        if (due != null) {
            retry.remove(due)
            return due.first
        }

        // 2. A new phrase around a weak word from an earlier session, a new word, or a weighted pick
        val focus = carried.firstOrNull { it.second < 0 }?.first ?: Picker.pick(V.studied, boxes, null, recentFocus) { it.id }
        recentFocus.addLast(focus)
        while (recentFocus.size > 6) recentFocus.removeFirst()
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
