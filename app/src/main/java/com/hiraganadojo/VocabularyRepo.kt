package com.hiraganadojo

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Where the Conversation vocabulary comes from, best first:
 *  1. the live file on GitHub (branch knowledge-live, published only after tests pass),
 *  2. the last downloaded copy saved on the phone,
 *  3. the copy built into the app.
 */
class VocabularyRepo(private val context: Context) {

    sealed interface Refresh {
        data class Updated(val vocabulary: Vocabulary) : Refresh
        data object Offline : Refresh
        data class Rejected(val reason: String) : Refresh
    }

    private val cacheFile = File(context.filesDir, "vocabulary.json")

    /** Cached or bundled vocabulary, whichever is newer. */
    fun loadLocal(): Vocabulary {
        val bundled = Vocabulary.parse(context.assets.open("vocabulary.json").bufferedReader().use { it.readText() })
        val cached = runCatching { Vocabulary.parse(cacheFile.readText()) }.getOrNull()
        return if (cached != null && cached.version >= bundled.version) cached else bundled
    }

    suspend fun refresh(): Refresh = withContext(Dispatchers.IO) {
        val text = try {
            val conn = URL("$LIVE_URL?t=${System.currentTimeMillis() / 60_000}").openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.useCaches = false
            try {
                if (conn.responseCode != 200) return@withContext Refresh.Offline
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            return@withContext Refresh.Offline
        }
        try {
            val v = Vocabulary.parse(text)
            cacheFile.writeText(text)
            Refresh.Updated(v)
        } catch (e: Exception) {
            Refresh.Rejected(e.message ?: "Unreadable vocabulary file")
        }
    }

    companion object {
        const val LIVE_URL = "https://raw.githubusercontent.com/esredson/practice_japanese/knowledge-live/vocabulary.json"
    }
}
