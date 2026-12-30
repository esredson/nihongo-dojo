package com.hiraganadojo

/**
 * Rōmaji → kana conversion (works like a phone's Japanese keyboard) and the
 * normalisation used to compare Japanese answers.
 */
object Romaji {

    private val table: Map<String, String> = buildMap {
        fun row(cons: String, kana: String) {
            // kana: 5 characters for a i u e o (use '_' where a sound doesn't exist)
            "aiueo".forEachIndexed { i, v -> if (kana[i] != '_') put(cons + v, kana[i].toString()) }
        }
        row("", "あいうえお")
        row("k", "かきくけこ"); row("s", "さしすせそ"); row("t", "たちつてと")
        row("n", "なにぬねの"); row("h", "はひふへほ"); row("m", "まみむめも")
        row("y", "や_ゆ_よ"); row("r", "らりるれろ"); row("l", "らりるれろ")
        row("w", "わ___を"); row("g", "がぎぐげご"); row("z", "ざじずぜぞ")
        row("d", "だぢづでど"); row("b", "ばびぶべぼ"); row("p", "ぱぴぷぺぽ")
        put("shi", "し"); put("chi", "ち"); put("tsu", "つ"); put("fu", "ふ"); put("ji", "じ")
        put("si", "し"); put("ti", "ち"); put("tu", "つ"); put("hu", "ふ"); put("zi", "じ")
        put("di", "ぢ"); put("du", "づ"); put("dzu", "づ")
        // ゃ ゅ ょ combinations
        val small = mapOf("a" to "ゃ", "u" to "ゅ", "o" to "ょ")
        mapOf(
            "ky" to "き", "gy" to "ぎ", "ny" to "に", "hy" to "ひ", "my" to "み", "ry" to "り",
            "by" to "び", "py" to "ぴ", "sh" to "し", "sy" to "し", "ch" to "ち", "ty" to "ち",
            "cy" to "ち", "j" to "じ", "jy" to "じ", "zy" to "じ", "dy" to "ぢ",
        ).forEach { (c, k) -> small.forEach { (v, s) -> put(c + v, k + s) } }
        put("she", "しぇ"); put("che", "ちぇ"); put("je", "じぇ")
        put("fa", "ふぁ"); put("fi", "ふぃ"); put("fe", "ふぇ"); put("fo", "ふぉ")
        put("thi", "てぃ"); put("dhi", "でぃ"); put("va", "ゔぁ"); put("vi", "ゔぃ"); put("vu", "ゔ")
        put("-", "ー")
    }

    private const val VOWELS = "aiueo"

    /** Converts every ASCII-letter run in [text] to hiragana; other characters pass through. */
    fun toHiragana(text: String): String {
        val s = text.lowercase()
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == 'n') {
                val next = s.getOrNull(i + 1)
                when {
                    next == null || !(next.isLetter() || next == '\'') -> { out.append('ん'); i++; continue }
                    next == '\'' -> { out.append('ん'); i += 2; continue }
                    next == 'n' -> {
                        val after = s.getOrNull(i + 2)
                        out.append('ん')
                        // "nn" + vowel/y: the second n starts the next syllable (konnichiwa)
                        i += if (after != null && (after in VOWELS || after == 'y')) 1 else 2
                        continue
                    }
                    next !in VOWELS && next != 'y' -> { out.append('ん'); i++; continue }
                }
            }
            // Doubled consonant → small っ (kakkoii, kitte, matcha)
            val next = s.getOrNull(i + 1)
            if (c in 'a'..'z' && c !in VOWELS && c != 'n' &&
                (next == c || (c == 't' && next == 'c'))
            ) {
                out.append('っ'); i++; continue
            }
            var matched = false
            for (len in 3 downTo 1) {
                if (i + len <= s.length) {
                    val k = table[s.substring(i, i + len)]
                    if (k != null) { out.append(k); i += len; matched = true; break }
                }
            }
            if (!matched) {
                out.append(
                    when (c) {
                        ',' -> '、'; '.' -> '。'; '?' -> '？'; '!' -> '！'
                        else -> c
                    }
                )
                i++
            }
        }
        return out.toString()
    }

    fun toKatakana(hira: String) = buildString {
        hira.forEach { append(if (it in 'ぁ'..'ゖ') it + 0x60 else it) }
    }

    fun katakanaToHiragana(text: String) = buildString {
        text.forEach { append(if (it in 'ァ'..'ヶ') it - 0x60 else it) }
    }

    private val vowelRows = mapOf(
        'あ' to "あかさたなはまやらわがざだばぱぁゃ",
        'い' to "いきしちにひみりぎじぢびぴぃ",
        'う' to "うくすつぬふむゆるぐずづぶぷぅゅゔ",
        'え' to "えけせてねへめれげぜでべぺぇ",
        'お' to "おこそとのほもよろをごぞどぼぽぉょ",
    )

    private fun vowelOf(c: Char): Char? = vowelRows.entries.firstOrNull { c in it.value }?.key

    /**
     * Strict comparable form: hiragana only, long-vowel mark spelled out,
     * particles は/を/へ read as わ/お/え, no spaces or punctuation.
     */
    fun canonical(text: String): String {
        val h = katakanaToHiragana(toHiragana(text))
        val out = StringBuilder()
        for (c in h) {
            when {
                c == 'ー' -> out.lastOrNull()?.let { vowelOf(it) }?.let { out.append(it) }
                c == 'は' -> out.append('わ')
                c == 'を' -> out.append('お')
                c == 'へ' -> out.append('え')
                c in 'ぁ'..'ゖ' -> out.append(c)
                // anything else (spaces, punctuation, stray letters) is ignored
                c.isLetter() && c.code < 128 -> out.append(c)
            }
        }
        return out.toString()
    }

    /** Lenient form: also ignores long vowels and small っ (kukou ≈ kuukou). */
    fun loose(canonical: String): String {
        val out = StringBuilder()
        for (c in canonical) {
            if (c == 'っ') continue
            val prev = out.lastOrNull()
            val pv = prev?.let { vowelOf(it) }
            val isLong = pv != null && (
                c == pv || (pv == 'お' && c == 'う') || (pv == 'え' && c == 'い')
                ) && c in "あいうえお"
            if (!isLong) out.append(c)
        }
        return out.toString()
    }
}
