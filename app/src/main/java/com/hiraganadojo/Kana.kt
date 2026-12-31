package com.hiraganadojo

/** One hiragana character with its Hepburn reading and accepted alternatives. */
data class Kana(
    val char: String,
    val romaji: String,
    val alternatives: Set<String> = emptySet(),
) {
    fun accepts(answer: String): Boolean {
        val a = answer.trim().lowercase()
        return a == romaji || a in alternatives
    }
}

object KanaSet {
    val basic: List<Kana> = listOf(
        Kana("あ", "a"), Kana("い", "i"), Kana("う", "u"), Kana("え", "e"), Kana("お", "o"),
        Kana("か", "ka"), Kana("き", "ki"), Kana("く", "ku"), Kana("け", "ke"), Kana("こ", "ko"),
        Kana("さ", "sa"), Kana("し", "shi", setOf("si")), Kana("す", "su"), Kana("せ", "se"), Kana("そ", "so"),
        Kana("た", "ta"), Kana("ち", "chi", setOf("ti")), Kana("つ", "tsu", setOf("tu")), Kana("て", "te"), Kana("と", "to"),
        Kana("な", "na"), Kana("に", "ni"), Kana("ぬ", "nu"), Kana("ね", "ne"), Kana("の", "no"),
        Kana("は", "ha"), Kana("ひ", "hi"), Kana("ふ", "fu", setOf("hu")), Kana("へ", "he"), Kana("ほ", "ho"),
        Kana("ま", "ma"), Kana("み", "mi"), Kana("む", "mu"), Kana("め", "me"), Kana("も", "mo"),
        Kana("や", "ya"), Kana("ゆ", "yu"), Kana("よ", "yo"),
        Kana("ら", "ra"), Kana("り", "ri"), Kana("る", "ru"), Kana("れ", "re"), Kana("ろ", "ro"),
        Kana("わ", "wa"), Kana("を", "wo", setOf("o")),
        Kana("ん", "n", setOf("nn")),
    )

    /** Dakuten (゛) and handakuten (゜) characters: ga, za, da, ba, pa rows. */
    val voiced: List<Kana> = listOf(
        Kana("が", "ga"), Kana("ぎ", "gi"), Kana("ぐ", "gu"), Kana("げ", "ge"), Kana("ご", "go"),
        Kana("ざ", "za"), Kana("じ", "ji", setOf("zi")), Kana("ず", "zu"), Kana("ぜ", "ze"), Kana("ぞ", "zo"),
        Kana("だ", "da"), Kana("ぢ", "ji", setOf("di", "dji")), Kana("づ", "zu", setOf("du", "dzu")), Kana("で", "de"), Kana("ど", "do"),
        Kana("ば", "ba"), Kana("び", "bi"), Kana("ぶ", "bu"), Kana("べ", "be"), Kana("ぼ", "bo"),
        Kana("ぱ", "pa"), Kana("ぴ", "pi"), Kana("ぷ", "pu"), Kana("ぺ", "pe"), Kana("ぽ", "po"),
    )

    private fun List<Kana>.katakana() = map { it.copy(char = Romaji.toKatakana(it.char)) }

    /** Every character of the mode, always with ゛ and ゜ (が, ぱ…). */
    fun pool(mode: Mode): List<Kana> {
        val hira = basic + voiced
        return when (mode) {
            Mode.KATAKANA -> hira.katakana()
            Mode.BOTH -> hira + hira.katakana()
            else -> hira
        }
    }

    fun next(pool: List<Kana>, current: Kana?): Kana =
        pool.filter { it != current }.random()
}
