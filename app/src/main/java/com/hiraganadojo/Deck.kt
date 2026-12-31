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
 * The order cards come in: rounds of a shuffled queue.
 *
 *  - Each round contains every item once, in random order, so nothing repeats by chance.
 *  - Weak items (level 0–1) appear twice in a round, spread apart. Mastered items
 *    (level 4) sit out about every other round.
 *  - In the first round of a session, weak items from earlier sessions come early.
 *  - A missed item is put back 3 cards later and again about 9 cards later.
 *  - The same item never appears twice in a row, even across rounds.
 */
class RoundQueue<T>(private val items: () -> List<T>, private val level: (T) -> Int) {
    private val queue = ArrayList<T>()
    private var rounds = 0
    private var last: T? = null

    fun next(): T {
        if (queue.isEmpty()) buildRound()
        val i = if (queue.size > 1 && queue[0] == last) queue.indexOfFirst { it != last }.coerceAtLeast(0) else 0
        return queue.removeAt(i).also { last = it }
    }

    /** Puts [item] back so it comes after the given numbers of other cards (e.g. 3 and 9). */
    fun putBack(item: T, vararg after: Int) {
        queue.removeAll { it == item }
        after.sorted().forEach { n -> queue.add(min(n, queue.size), item) }
    }

    private fun buildRound() {
        val all = items()
        val firstRound = rounds == 0
        val keyed = mutableListOf<Pair<Double, T>>()
        all.forEach { t ->
            val lv = level(t)
            when {
                lv <= 1 -> {
                    // twice: once early, once late; very early in the first round of a session
                    keyed += Random.nextDouble() * (if (firstRound) 0.3 else 0.5) to t
                    keyed += (0.5 + Random.nextDouble() * 0.5) to t
                }
                lv >= Deck.MAX_BOX && !firstRound && Random.nextBoolean() -> Unit // sits out this round
                else -> keyed += Random.nextDouble() to t
            }
        }
        val list = keyed.sortedBy { it.first }.map { it.second }.toMutableList()
        if (list.isEmpty()) list += all.shuffled()
        // no neighbours that are the same item (also against the last card shown)
        for (i in list.indices) {
            val prev = if (i == 0) last else list[i - 1]
            if (list[i] == prev) {
                val j = (i + 1 until list.size).firstOrNull { list[it] != prev && (i == 0 || list[it] != list[i - 1]) }
                if (j != null) list[i] = list[j].also { list[j] = list[i] }
            }
        }
        queue.addAll(list)
        rounds++
    }
}

/**
 * Kana flashcards. Each character has a level from 0 (struggling) to 4 (mastered):
 *  - wrong → level 0, back after 3 cards and again after about 9;
 *  - right but slow → level unchanged, back once after about 6 cards;
 *  - right and quick → up one level.
 * "Slow" is relative to your own pace this session (about twice your usual time, at least 3 s).
 * Levels are saved per script, so the mixed mode shares progress with Hiragana / Katakana.
 */
class Deck(private val storeFor: (Kana) -> HistoryStore, private val pool: List<Kana>) {

    private val maps = LinkedHashMap<HistoryStore, MutableMap<String, Int>>().also { m ->
        pool.forEach { k -> storeFor(k).let { st -> if (st !in m) m[st] = st.loadBoxes().toMutableMap() } }
    }
    private val queue = RoundQueue({ pool }, ::box)
    private val quickTimes = mutableListOf<Long>()

    fun box(k: Kana): Int = maps.getValue(storeFor(k))[k.char] ?: NEW_BOX

    /** The time above which a correct answer counts as slow. */
    fun slowAfterMs(): Long {
        if (quickTimes.size < 5) return 5000
        val sorted = quickTimes.sorted()
        return max(3000L, (sorted[sorted.size / 2] * 2.0).toLong())
    }

    /** Records an answer; returns true if it was correct but slow. */
    fun record(k: Kana, correct: Boolean, responseMs: Long): Boolean {
        val st = storeFor(k)
        val m = maps.getValue(st)
        var slow = false
        if (!correct) {
            m[k.char] = 0
            queue.putBack(k, RETRY_AFTER, RETRY_AGAIN)
        } else {
            slow = responseMs > slowAfterMs()
            if (slow) {
                queue.putBack(k, SLOW_RETRY)
            } else {
                m[k.char] = min(box(k) + 1, MAX_BOX)
            }
            quickTimes += responseMs
        }
        st.saveBoxes(m)
        return slow
    }

    fun next(): Kana = queue.next()

    companion object {
        const val MAX_BOX = 4
        const val NEW_BOX = 2
        const val RETRY_AFTER = 3
        const val RETRY_AGAIN = 9
        const val SLOW_RETRY = 6
    }
}

/**
 * Conversation flashcards: every vocabulary word has a level. Phrases are built around
 * words taken from a [RoundQueue] of all words, so every word gets its turn and weak
 * words come twice per round. A missed phrase comes back after 3 cards and again after about 9.
 */
class PhraseDeck(private val store: HistoryStore, private val direction: Direction) {

    data class Card(val phrase: Phrase, val toJapanese: Boolean)

    private val boxes: MutableMap<String, Int> = store.loadBoxes().toMutableMap()
    private val retry = mutableListOf<Pair<Card, Int>>()
    private val words = RoundQueue({ V.studied }, ::box)

    private fun box(w: Word) = boxes[w.id] ?: Deck.NEW_BOX

    private fun studied(card: Card) = card.phrase.words.filter { it in V.studied }.distinct()

    fun record(card: Card, verdict: Verdict) {
        studied(card).forEach { w ->
            boxes[w.id] = if (verdict == Verdict.WRONG) maxOf(0, box(w) - 1) else minOf(box(w) + 1, Deck.MAX_BOX)
        }
        store.saveBoxes(boxes)
        if (verdict == Verdict.WRONG) {
            retry.removeAll { it.first.phrase.jp == card.phrase.jp }
            retry.add(card to Deck.RETRY_AFTER)
            retry.add(card to Deck.RETRY_AGAIN)
        }
    }

    fun next(previous: Card?): Card {
        // 1. A missed phrase whose turn has come
        for (i in retry.indices) retry[i] = retry[i].first to retry[i].second - 1
        val due = retry.firstOrNull { it.second < 0 && it.first.phrase.jp != previous?.phrase?.jp }
        if (due != null) {
            retry.remove(due)
            return due.first
        }

        // 2. A new phrase around the next word in the queue
        val focus = words.next()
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
