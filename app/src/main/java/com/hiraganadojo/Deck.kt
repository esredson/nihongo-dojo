package com.hiraganadojo

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * A fixed deck of cards, like a real one: every item once, and it never grows.
 *
 *  - A missed card goes back 3 cards ahead and now needs two correct answers
 *    (the second check comes about 8 cards later).
 *  - A correct but slow card goes back about 6 cards ahead once; the next correct answer clears it.
 *  - Weak items from earlier sessions start in the first third and also need two correct answers.
 *  - The progress bar counts cleared cards, so it stalls (never grows) while a card is retried.
 */
class CardDeck<T>(items: List<T>, weak: (T) -> Boolean) {

    private class Card<T>(val item: T, var needs: Int, var slowUsed: Boolean = false)

    enum class Outcome { CLEARED, AGAIN_LATER, RETRY }

    private val queue = ArrayList<Card<T>>()
    val size = items.size
    var cleared = 0
        private set

    init {
        val (weakItems, rest) = items.shuffled().partition(weak)
        val list = rest.map { Card(it, 1) }.toMutableList()
        weakItems.forEach { item ->
            val firstThird = max(1, list.size / 3)
            list.add(min(Random.nextInt(firstThird + 1), list.size), Card(item, 2))
        }
        queue.addAll(list)
    }

    val finished get() = queue.isEmpty()
    val current: T get() = queue.first().item
    val progress get() = if (size == 0) 1f else cleared.toFloat() / size

    fun answer(correct: Boolean, slow: Boolean): Outcome {
        val card = queue.removeAt(0)
        return when {
            !correct -> {
                card.needs = 2
                put(card, MISS_GAP)
                Outcome.RETRY
            }
            slow && !card.slowUsed -> {
                card.slowUsed = true
                put(card, SLOW_GAP)
                Outcome.AGAIN_LATER
            }
            else -> {
                card.needs--
                if (card.needs <= 0) {
                    cleared++
                    Outcome.CLEARED
                } else {
                    put(card, CHECK_GAP)
                    Outcome.AGAIN_LATER
                }
            }
        }
    }

    private fun put(card: Card<T>, after: Int) = queue.add(min(after, queue.size), card)

    companion object {
        const val MISS_GAP = 3
        const val SLOW_GAP = 6
        const val CHECK_GAP = 8
    }
}

/**
 * Kana session: a [CardDeck] of every character, plus the saved levels (0–4) per character.
 *  - wrong → level 0; right and quick → up one level; right but slow → level unchanged.
 * "Slow" is relative to your own pace this session (about twice your usual time, at least 3 s).
 * Levels are saved per script, so the mixed mode shares progress with Hiragana / Katakana.
 */
class Deck(private val storeFor: (Kana) -> HistoryStore, pool: List<Kana>) {

    private val maps = LinkedHashMap<HistoryStore, MutableMap<String, Int>>().also { m ->
        pool.forEach { k -> storeFor(k).let { st -> if (st !in m) m[st] = st.loadBoxes().toMutableMap() } }
    }
    private val deck = CardDeck(pool) { k -> (maps.getValue(storeFor(k))[k.char] ?: NEW_BOX) <= 1 }
    private val answerTimes = mutableListOf<Long>()

    val size get() = deck.size
    val cleared get() = deck.cleared
    val finished get() = deck.finished
    val progress get() = deck.progress
    val current: Kana get() = deck.current

    fun box(k: Kana): Int = maps.getValue(storeFor(k))[k.char] ?: NEW_BOX

    /** The time above which a correct answer counts as slow. */
    fun slowAfterMs(): Long {
        if (answerTimes.size < 5) return 5000
        val sorted = answerTimes.sorted()
        return max(3000L, (sorted[sorted.size / 2] * 2.0).toLong())
    }

    /** Records an answer to the current card; returns true if it was correct but slow. */
    fun record(correct: Boolean, responseMs: Long): Boolean {
        val k = deck.current
        val st = storeFor(k)
        val m = maps.getValue(st)
        val slow = correct && responseMs > slowAfterMs()
        when {
            !correct -> m[k.char] = 0
            !slow -> m[k.char] = min(box(k) + 1, MAX_BOX)
        }
        if (correct) answerTimes += responseMs
        st.saveBoxes(m)
        deck.answer(correct, slow)
        return slow
    }

    companion object {
        const val MAX_BOX = 4
        const val NEW_BOX = 2
    }
}

/**
 * Translation session: the deck is every vocabulary word.
 *  - Each phrase is built around the next word not yet cleared.
 *  - A correct answer clears every word in the phrase (common words clear quickly).
 *  - A missed phrase comes back after 3 cards; its words then need two correct answers,
 *    and its main word returns about 8 cards later in a different phrase.
 *  - The session ends when every word is cleared.
 */
class PhraseDeck(private val store: HistoryStore, private val direction: Direction) {

    data class Card(val phrase: Phrase, val toJapanese: Boolean, val focus: Word?)

    private val boxes: MutableMap<String, Int> = store.loadBoxes().toMutableMap()
    private val needs = HashMap<String, Int>()
    private val order = ArrayList<Word>()
    private val retry = mutableListOf<Pair<Card, Int>>()

    val size = V.studied.size
    val cleared get() = size - needs.size
    val progress get() = if (size == 0) 1f else cleared.toFloat() / size
    val finished get() = needs.isEmpty() && retry.isEmpty()

    init {
        val (weak, rest) = V.studied.shuffled().partition { w -> boxes[w.id]?.let { it <= 1 } == true }
        order.addAll(rest)
        rest.forEach { needs[it.id] = 1 }
        weak.forEach { w ->
            order.add(min(Random.nextInt(max(1, order.size / 3) + 1), order.size), w)
            needs[w.id] = 2
        }
    }

    private fun box(w: Word) = boxes[w.id] ?: Deck.NEW_BOX

    private fun studied(card: Card) = card.phrase.words.filter { it in V.studied }.distinct()

    private fun moveBack(w: Word?) {
        if (w == null || w.id !in needs) return
        order.remove(w)
        order.add(min(CardDeck.CHECK_GAP, order.size), w)
    }

    fun record(card: Card, verdict: Verdict) {
        val words = studied(card)
        words.forEach { w ->
            boxes[w.id] = if (verdict == Verdict.WRONG) maxOf(0, box(w) - 1) else minOf(box(w) + 1, Deck.MAX_BOX)
        }
        store.saveBoxes(boxes)
        if (verdict == Verdict.WRONG) {
            words.forEach { w -> if (w.id in needs) needs[w.id] = 2 }
            retry.removeAll { it.first.phrase.jp == card.phrase.jp }
            retry.add(card to CardDeck.MISS_GAP)
        } else {
            words.forEach { w ->
                val n = needs[w.id] ?: return@forEach
                if (n <= 1) {
                    needs.remove(w.id)
                    order.remove(w)
                } else {
                    needs[w.id] = n - 1
                }
            }
        }
        moveBack(card.focus)
    }

    /** The next card, or null when the deck is finished. */
    fun next(previous: Card?): Card? {
        // 1. A missed phrase whose turn has come (or any left, once every word is cleared)
        for (i in retry.indices) retry[i] = retry[i].first to retry[i].second - 1
        val due = retry.firstOrNull { it.second < 0 && it.first.phrase.jp != previous?.phrase?.jp }
            ?: if (order.isEmpty()) retry.minByOrNull { it.second } else null
        if (due != null) {
            retry.remove(due)
            return due.first
        }
        if (order.isEmpty()) return null

        // 2. A new phrase around the next word not yet cleared
        val focus = order.first()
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
        return Card(phrase, toJapanese, focus)
    }
}

/** Practice time that stops while the app is in the background. */
class ActiveClock {
    private var accumulated = 0L
    private var startedAt: Long? = SystemClock.elapsedRealtime()

    fun pause() {
        startedAt?.let { accumulated += SystemClock.elapsedRealtime() - it }
        startedAt = null
    }

    fun resume() {
        if (startedAt == null) startedAt = SystemClock.elapsedRealtime()
    }

    fun elapsedMs(): Long = accumulated + (startedAt?.let { SystemClock.elapsedRealtime() - it } ?: 0L)
}

@Composable
fun rememberActiveClock(): ActiveClock {
    val clock = remember { ActiveClock() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> clock.pause()
                Lifecycle.Event.ON_RESUME -> clock.resume()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return clock
}
