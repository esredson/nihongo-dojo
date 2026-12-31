package com.hiraganadojo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/** A samurai-era rank, earned by correct answers per minute. */
data class Rank(
    val kanji: String,
    val name: String,
    val meaning: String,
    val minScore: Double,
)

object Ranks {
    val all = listOf(
        Rank("見習", "Minarai", "Apprentice", 0.0),
        Rank("足軽", "Ashigaru", "Foot soldier", 4.0),
        Rank("侍", "Samurai", "Warrior", 8.0),
        Rank("師範", "Shihan", "Master", 14.0),
        Rank("大名", "Daimyō", "Feudal lord", 20.0),
        Rank("将軍", "Shōgun", "Supreme general", 28.0),
    )

    fun forScore(score: Double, factor: Double = 1.0): Rank =
        all.last { score >= it.minScore * factor }

    fun next(rank: Rank): Rank? = all.getOrNull(all.indexOf(rank) + 1)
}

data class Session(
    val timestamp: Long,
    val correct: Int,
    val wrong: Int,
    val durationMs: Long,
) {
    val total get() = correct + wrong
    val minutes get() = durationMs / 60_000.0

    /**
     * Correct answers per minute. Sessions shorter than 30 seconds are
     * counted as 30 seconds, so a single lucky answer can't make you Shōgun.
     */
    val score get() = correct / max(minutes, 0.5)
    val accuracy get() = if (total == 0) 0.0 else correct.toDouble() / total
    fun rankIn(mode: Mode) = Ranks.forScore(score, mode.rankFactor)

    fun toJson() = JSONObject()
        .put("t", timestamp).put("c", correct).put("w", wrong).put("d", durationMs)

    companion object {
        fun fromJson(o: JSONObject) = Session(
            o.getLong("t"), o.getInt("c"), o.getInt("w"), o.getLong("d"),
        )
    }
}

/** Stores one mode's history on the phone (SharedPreferences, JSON). */
class HistoryStore(context: Context, val mode: Mode) {
    private val prefs = context.getSharedPreferences("dojo", Context.MODE_PRIVATE)
    private val p = mode.prefix

    fun load(): List<Session> {
        val raw = prefs.getString(p + "sessions", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { Session.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(session: Session): List<Session> {
        val updated = load() + session
        save(updated)
        return updated
    }

    /** Erases sessions and flashcard progress. */
    fun clear() {
        save(emptyList())
        saveBoxes(emptyMap())
    }

    /** Leitner box per card (a kana character, or a vocabulary word id). */
    fun loadBoxes(): Map<String, Int> {
        val raw = prefs.getString(p + "boxes", null) ?: return emptyMap()
        return try {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { o.getInt(it) }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun saveBoxes(boxes: Map<String, Int>) {
        val o = JSONObject()
        boxes.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(p + "boxes", o.toString()).apply()
    }

    private fun save(list: List<Session>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(p + "sessions", arr.toString()).apply()
    }

    var includeVoiced: Boolean
        get() = prefs.getBoolean(p + "voiced", false)
        set(value) = prefs.edit().putBoolean(p + "voiced", value).apply()
}

/** App-wide settings. */
class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("dojo", Context.MODE_PRIVATE)

    var mode: Mode
        get() = runCatching { Mode.valueOf(prefs.getString("mode", null)!!) }.getOrDefault(Mode.HIRAGANA)
        set(value) = prefs.edit().putString("mode", value.name).apply()

    /** The script chosen in the Kana tab. */
    var kanaMode: Mode
        get() = runCatching { Mode.valueOf(prefs.getString("kana_mode", null)!!) }.getOrDefault(Mode.HIRAGANA)
            .takeIf { it.isKana } ?: Mode.HIRAGANA
        set(value) = prefs.edit().putString("kana_mode", value.name).apply()

    var direction: Direction
        get() = runCatching { Direction.valueOf(prefs.getString("conv_dir", null)!!) }.getOrDefault(Direction.MIXED)
        set(value) = prefs.edit().putString("conv_dir", value.name).apply()
}
