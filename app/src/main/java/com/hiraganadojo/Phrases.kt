package com.hiraganadojo

import kotlin.math.min
import kotlin.random.Random

// ───────────────────────────── Vocabulary ─────────────────────────────

enum class Kind { FUNCTION, GREETING, ADJ, PERSON, JOB, FOOD, COUNTRY, PLACE, THING, NUMBER, NAME }

data class Word(
    val id: String,
    val kana: String,
    val romaji: String,
    val en: List<String>,
    val kind: Kind,
    /** Other rōmaji spellings that should turn into this word while typing. */
    val alts: List<String> = emptyList(),
    /** Nationality (for countries). */
    val nat: List<String> = emptyList(),
    val countable: Boolean = true,
    val plural: Boolean = false,
)

object V {
    private fun w(id: String, kana: String, romaji: String, kind: Kind, vararg en: String) =
        Word(id, kana, romaji, en.toList(), kind)

    // Function words
    val kore = w("kore", "これ", "kore", Kind.FUNCTION, "this")
    val wa = w("wa", "は", "wa", Kind.FUNCTION, "(topic marker)")
    val to = w("to", "と", "to", Kind.FUNCTION, "and")
    val desu = w("desu", "です", "desu", Kind.FUNCTION, "is / am / are")
    val janai = w("janai", "じゃない", "janai", Kind.FUNCTION, "is not")
    val ka = w("ka", "か", "ka", Kind.FUNCTION, "(question marker)")
    val hai = w("hai", "はい", "hai", Kind.FUNCTION, "yes")
    val iie = w("iie", "いいえ", "iie", Kind.FUNCTION, "no")
    val san = w("san", "さん", "san", Kind.FUNCTION, "Mr. / Ms.")
    val doko = w("doko", "どこ", "doko", Kind.FUNCTION, "where")
    val koko = w("koko", "ここ", "koko", Kind.FUNCTION, "here")
    val asoko = w("asoko", "あそこ", "asoko", Kind.FUNCTION, "over there")
    val watashi = w("watashi", "わたし", "watashi", Kind.FUNCTION, "I")
    val no = w("no", "の", "no", Kind.FUNCTION, "'s (of)")
    val nanji = w("nanji", "なんじ", "nanji", Kind.FUNCTION, "what time")
    val ima = w("ima", "いま", "ima", Kind.FUNCTION, "now")
    val o = w("o", "を", "o", Kind.FUNCTION, "(object marker)")
    val jin = w("jin", "じん", "jin", Kind.FUNCTION, "person from…")

    // Numbers and time
    val ichi = w("ichi", "いち", "ichi", Kind.NUMBER, "one")
    val ni = w("ni", "に", "ni", Kind.NUMBER, "two")
    val san3 = w("san3", "さん", "san", Kind.NUMBER, "three")
    val han = w("han", "はん", "han", Kind.NUMBER, "half past")
    val ji = w("ji", "じ", "ji", Kind.NUMBER, "o'clock")

    // Greetings
    val konnichiwa = w("konnichiwa", "こんにちは", "konnichiwa", Kind.GREETING, "hello", "hi", "good afternoon")
    val kudasai = w("kudasai", "ください", "kudasai", Kind.GREETING, "please")
    val konbanwa = w("konbanwa", "こんばんは", "konbanwa", Kind.GREETING, "good evening")
    val mataAshita = Word("mataashita", "また あした", "mata ashita", listOf("see you tomorrow"), Kind.GREETING)
    val sumimasen = w("sumimasen", "すみません", "sumimasen", Kind.GREETING, "excuse me", "sorry", "I am sorry")

    // Adjectives
    val kakkoii = w("kakkoii", "かっこいい", "kakkoii", Kind.ADJ, "cool", "good-looking", "handsome", "stylish")
    val yasashii = w("yasashii", "やさしい", "yasashii", Kind.ADJ, "kind", "gentle", "nice", "sweet")
    val akarui = w("akarui", "あかるい", "akarui", Kind.ADJ, "cheerful", "bright", "upbeat")
    val omoshiroi = Word("omoshiroi", "おもしろい", "omoshiroi", listOf("interesting", "funny", "fun"), Kind.ADJ, alts = listOf("omoshiro"))
    val sugoi = Word("sugoi", "すごい", "sugoi", listOf("amazing", "awesome", "great", "incredible", "impressive"), Kind.ADJ, alts = listOf("sugoii"))
    val ookii = w("ookii", "おおきい", "ookii", Kind.ADJ, "big", "large")
    val chiisai = w("chiisai", "ちいさい", "chiisai", Kind.ADJ, "small", "little")
    val oishii = w("oishii", "おいしい", "oishii", Kind.ADJ, "delicious", "tasty", "good")
    val akai = w("akai", "あかい", "akai", Kind.ADJ, "red")
    val shiroi = w("shiroi", "しろい", "shiroi", Kind.ADJ, "white")

    // People
    val hito = w("hito", "ひと", "hito", Kind.PERSON, "person")
    val tomodachi = w("tomodachi", "ともだち", "tomodachi", Kind.PERSON, "friend")
    val isha = w("isha", "いしゃ", "isha", Kind.JOB, "doctor")
    val bengoshi = w("bengoshi", "べんごし", "bengoshi", Kind.JOB, "lawyer")
    val sensei = w("sensei", "せんせい", "sensei", Kind.JOB, "teacher")
    val gakusei = w("gakusei", "がくせい", "gakusei", Kind.JOB, "student")

    // Food
    private fun food(id: String, kana: String, romaji: String, countable: Boolean, vararg en: String, alts: List<String> = emptyList()) =
        Word(id, kana, romaji, en.toList(), Kind.FOOD, alts = alts, countable = countable)

    val mizu = food("mizu", "みず", "mizu", false, "water")
    val gohan = food("gohan", "ごはん", "gohan", false, "rice", "a meal")
    val sushi = food("sushi", "すし", "sushi", false, "sushi")
    val ocha = food("ocha", "おちゃ", "ocha", false, "tea", "green tea")
    val sarada = food("sarada", "サラダ", "sarada", true, "salad")
    val raamen = food("raamen", "ラーメン", "raamen", false, "ramen", "ramen noodles", alts = listOf("ramen"))
    val piza = food("piza", "ピザ", "piza", true, "pizza", alts = listOf("pizza"))
    val keeki = food("keeki", "ケーキ", "keeki", true, "cake", alts = listOf("keki"))

    // Countries
    private fun country(id: String, kana: String, romaji: String, en: List<String>, nat: String, alts: List<String> = emptyList()) =
        Word(id, kana, romaji, en, Kind.COUNTRY, alts = alts, nat = listOf(nat))

    val amerika = country("amerika", "アメリカ", "amerika", listOf("America", "the USA", "the US", "the United States"), "American")
    val kanada = country("kanada", "カナダ", "kanada", listOf("Canada"), "Canadian")
    val nihon = country("nihon", "にほん", "nihon", listOf("Japan"), "Japanese", alts = listOf("nippon"))
    val burajiru = country("burajiru", "ブラジル", "burajiru", listOf("Brazil"), "Brazilian")
    val betonamu = country("betonamu", "ベトナム", "betonamu", listOf("Vietnam"), "Vietnamese")

    // Places
    private fun place(id: String, kana: String, romaji: String, vararg en: String, alts: List<String> = emptyList()) =
        Word(id, kana, romaji, en.toList(), Kind.PLACE, alts = alts)

    val konbini = place("konbini", "コンビニ", "konbini", "convenience store", "konbini")
    val depaato = place("depaato", "デパート", "depaato", "department store", alts = listOf("depato"))
    val hoteru = place("hoteru", "ホテル", "hoteru", "hotel")
    val daigaku = place("daigaku", "だいがく", "daigaku", "university", "college")
    val basutei = place("basutei", "バスてい", "basutei", "bus stop")
    val eki = place("eki", "えき", "eki", "station", "train station")
    val kuukou = place("kuukou", "くうこう", "kuukou", "airport", alts = listOf("kukou", "kuko", "kuukoo"))
    val chikatetsu = place("chikatetsu", "ちかてつ", "chikatetsu", "subway", "subway station", "metro", "underground")

    // Things
    val kaban = Word("kaban", "かばん", "kaban", listOf("bag"), Kind.THING)
    val kooto = Word("kooto", "コート", "kooto", listOf("coat"), Kind.THING)
    val tebukuro = Word("tebukuro", "てぶくろ", "tebukuro", listOf("gloves"), Kind.THING, plural = true)
    val kutsu = Word("kutsu", "くつ", "kutsu", listOf("shoes"), Kind.THING, plural = true)

    // Names used with さん (not counted as vocabulary)
    val tanaka = Word("tanaka", "たなか", "Tanaka", listOf("Mr. Tanaka", "Ms. Tanaka", "Tanaka"), Kind.NAME)
    val suzuki = Word("suzuki", "すずき", "Suzuki", listOf("Ms. Suzuki", "Mr. Suzuki", "Suzuki"), Kind.NAME)

    val jobs = listOf(isha, bengoshi, sensei, gakusei)
    val foods = listOf(mizu, gohan, sushi, ocha, sarada, raamen, piza, keeki)
    val countries = listOf(amerika, kanada, nihon, burajiru, betonamu)
    val places = listOf(konbini, depaato, hoteru, daigaku, basutei, eki, kuukou, chikatetsu)
    val things = listOf(kaban, kooto, tebukuro, kutsu)
    val names = listOf(tanaka, suzuki)
    val personAdj = listOf(kakkoii, yasashii, akarui, omoshiroi, sugoi)
    val foodAdj = listOf(oishii, sugoi, ookii, chiisai)
    val thingAdj = listOf(akai, shiroi, ookii, chiisai, kakkoii, sugoi)
    val numbers = listOf(ichi, ni, san3)

    val all: List<Word> = listOf(
        kore, wa, to, desu, janai, ka, hai, iie, san, doko, koko, asoko, watashi, no, nanji, ima, o, jin,
        ichi, ni, san3, han, ji,
        konnichiwa, kudasai, konbanwa, mataAshita, sumimasen,
        kakkoii, yasashii, akarui, omoshiroi, sugoi, ookii, chiisai, oishii, akai, shiroi,
        hito, tomodachi,
    ) + jobs + foods + countries + places + things + names

    /** Words that get their own flashcard box. */
    val studied: List<Word> = all.filter { it.kind != Kind.NAME && it.id !in setOf("wa", "desu", "o") }

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

// ───────────────────────────── Typing: rōmaji → kana ─────────────────────────────

object Typing {
    /** canonical(rōmaji) → written form, so "raamen" shows ラーメン and "wa" shows は. */
    private val lookup: Map<String, String> = buildMap {
        V.all.filter { it.kind != Kind.NAME }.forEach { w ->
            (listOf(w.romaji.replace(" ", "")) + w.alts).forEach { r ->
                putIfAbsent(Romaji.canonical(r), w.kana.replace(" ", ""))
            }
        }
        V.names.forEach { putIfAbsent(Romaji.canonical(it.romaji), it.kana) }
        put(Romaji.canonical("wa"), "は")
        put(Romaji.canonical("o"), "を")
        put(Romaji.canonical("mata"), "また")
        put(Romaji.canonical("ashita"), "あした")
    }

    fun convertWord(raw: String): String {
        val word = raw.lowercase().replace("-san", "san").replace("-jin", "jin")
        lookup[Romaji.canonical(word)]?.let { return it }
        for (suffix in listOf("jin", "san")) {
            if (word.endsWith(suffix) && word.length > suffix.length) {
                val base = lookup[Romaji.canonical(word.dropLast(suffix.length))]
                if (base != null) return base + Romaji.toHiragana(suffix)
            }
        }
        return Romaji.toHiragana(word)
    }

    private val completedWord = Regex("[A-Za-z'\\-]+(?=[\\s,.?!])")
    private val anyWord = Regex("[A-Za-z'\\-]+")

    private fun punctuation(s: String) =
        s.replace(',', '、').replace('.', '。').replace('?', '？').replace('!', '！')

    /** Converts words that are followed by a space or punctuation (live, while typing). */
    fun convertCompleted(text: String) =
        punctuation(completedWord.replace(text) { convertWord(it.value) })

    /** Converts everything (when the answer is submitted). */
    fun convertAll(text: String) = punctuation(anyWord.replace(text) { convertWord(it.value) })
}

// ───────────────────────────── Phrases ─────────────────────────────

data class Opt(val kana: String, val romaji: String)

/** One piece of a Japanese sentence; several options = several accepted ways to say it. */
class Seg(val options: List<Opt>, val attach: Boolean = false)

enum class Verdict { CORRECT, CLOSE, WRONG }

/** A verdict plus an optional explanation shown under it. */
data class Check(val verdict: Verdict, val note: String? = null)

class Phrase(
    private val segs: List<Seg>,
    enVariants: List<String>,
    val words: List<Word>,
    private val question: Boolean,
    /** Other accepted word orders for the Japanese answer. */
    private val altOrders: List<List<Seg>> = emptyList(),
) {
    val jp: String = buildString {
        segs.forEach { seg ->
            val k = seg.options.first().kana
            if (k.isEmpty()) return@forEach
            if (isNotEmpty() && !seg.attach && last() !in "、。！？") append(' ')
            append(k)
        }
        if (isNotEmpty() && last() !in "。！？") append(if (question) "？" else "。")
    }

    val romaji: String = segs.map { it.options.first().romaji }.filter { it.isNotEmpty() }
        .joinToString(" ")
        .replaceFirstChar { it.uppercase() }
        .let { if (it.last() in ".?!") it else it + if (question) "?" else "." }

    val en: String = enVariants.first().trim()
        .replaceFirstChar { it.uppercase() }
        .let { if (it.last() in ".?!") it else it + if (question) "?" else "." }

    private val jpStrict: Set<String> by lazy {
        (listOf(segs) + altOrders).flatMap { order ->
            var acc = listOf("")
            order.forEach { seg ->
                val opts = seg.options.map { Romaji.canonical(it.kana) }.distinct()
                acc = acc.flatMap { a -> opts.map { a + it } }
            }
            acc
        }.toSet()
    }
    private val jpLoose: Set<String> by lazy { jpStrict.map { Romaji.loose(it) }.toSet() }
    private val enNorm: Set<String> = enVariants.map { English.normalize(it) }.toSet()

    fun checkJapanese(answer: String): Check {
        val c = Romaji.canonical(answer)
        if (c.isEmpty()) return Check(Verdict.WRONG)
        if (c in jpStrict) return Check(Verdict.CORRECT)
        // これ/ここ and あれ/あそこ mix-ups: right idea, wrong kind of "this/that"
        for ((expected, given, note) in swaps) {
            if (jpStrict.any { expected in it && it.replace(expected, given) == c }) return Check(Verdict.CLOSE, note)
        }
        return when {
            Romaji.loose(c) in jpLoose -> Check(Verdict.CLOSE)
            // one wrong, missing or extra syllable (e.g. すじき for すずき)
            c.length >= 4 && jpStrict.any { English.distance(it, c) <= 1 } -> Check(Verdict.CLOSE)
            c.length >= 4 && jpLoose.any { English.distance(it, Romaji.loose(c)) <= 1 } -> Check(Verdict.CLOSE)
            else -> Check(Verdict.WRONG)
        }
    }

    private companion object {
        const val PLACE_KOKO = "これ = this thing, ここ = this place. A place is meant here, so ここ."
        const val THING_KORE = "これ = this thing, ここ = this place. A thing is meant here, so これ."
        const val PLACE_ASOKO = "あれ / それ = that thing, あそこ = that place over there. A place is meant here, so あそこ."
        val swaps = listOf(
            Triple("ここ", "これ", PLACE_KOKO),
            Triple("これ", "ここ", THING_KORE),
            Triple("あそこ", "あれ", PLACE_ASOKO),
            Triple("あそこ", "それ", PLACE_ASOKO),
        )
    }

    fun checkEnglish(answer: String): Check {
        val n = English.normalize(answer)
        if (n.isEmpty()) return Check(Verdict.WRONG)
        if (n in enNorm) return Check(Verdict.CORRECT)
        val allowed = when {
            n.length >= 20 -> 2
            n.length >= 6 -> 1
            else -> 0
        }
        return Check(if (allowed > 0 && enNorm.any { English.distance(it, n) <= allowed }) Verdict.CLOSE else Verdict.WRONG)
    }
}

object English {
    private val contractions = listOf(
        "o'clock" to "", "oclock" to "", "o clock" to "",
        "it's" to "it is", "that's" to "that is", "what's" to "what is", "where's" to "where is",
        "isn't" to "is not", "aren't" to "are not", "i'm" to "i am", "you're" to "you are",
        "he's" to "he is", "she's" to "she is", "here's" to "here is", "there's" to "there is",
        "they're" to "they are", "we're" to "we are", "i'd" to "i would", "how's" to "how is",
    ).map { (a, b) -> Regex("(?<![a-z'])" + Regex.escape(a) + "(?![a-z])") to b }

    private val drop = setOf("a", "an", "the", "mr", "mrs", "ms", "miss", "san", "sir", "madam")
    private val synonyms = mapOf(
        "these" to "this", "those" to "that", "are" to "is", "am" to "is",
        "1" to "one", "2" to "two", "3" to "three", "hi" to "hello", "hey" to "hello",
        "okay" to "ok", "us" to "usa",
    )
    private val numberWords = mapOf("1" to "one", "2" to "two", "3" to "three", "01" to "one", "02" to "two", "03" to "three")
    private val clock = Regex("(\\d{1,2})\\s?[:.h]\\s?(\\d{2})")

    fun normalize(input: String): String {
        var t = input.lowercase().replace('’', '\'').replace('‘', '\'')
        t = clock.replace(t) { m ->
            val h = numberWords[m.groupValues[1]] ?: m.groupValues[1]
            if (m.groupValues[2] == "30") "$h thirty" else h
        }
        contractions.forEach { (re, b) -> t = re.replace(t, b) }
        t = t.replace(Regex("'s(?![a-z])"), "s")
        t = t.replace(Regex("[^a-z0-9 ]"), " ")
        return t.split(' ')
            .filter { it.isNotBlank() && it !in drop }
            .map { synonyms[it] ?: it }
            .map { if (it.length > 3 && it.endsWith("s") && !it.endsWith("ss") && !it.endsWith("us")) it.dropLast(1) else it }
            .joinToString(" ")
    }

    fun distance(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            cur.copyInto(prev)
        }
        return prev[b.length]
    }
}

// ───────────────────────────── Generator ─────────────────────────────

object PhraseGenerator {

    private class Ctx(val focus: Word?) {
        private var placed = false
        fun has(w: Word) = focus == w
        fun hasAny(ws: List<Word>) = focus != null && focus in ws
        fun pick(ws: List<Word>): Word =
            if (!placed && focus != null && focus in ws) { placed = true; focus } else ws.random()
    }

    private class Template(val hosts: Set<Word>, val make: (Ctx) -> Phrase)

    // Small helpers
    private fun chance(p: Double) = Random.nextDouble() < p
    private fun seg(kana: String, romaji: String, attach: Boolean = false) = Seg(listOf(Opt(kana, romaji)), attach)
    private fun seg(w: Word, attach: Boolean = false) = seg(w.kana, w.romaji, attach)
    private fun alts(attach: Boolean, vararg o: Pair<String, String>) = Seg(o.map { Opt(it.first, it.second) }, attach)

    private val WA get() = seg(V.wa, attach = true)
    private val DESU get() = seg(V.desu, attach = true)
    private val DESU_KA get() = seg("ですか", "desu ka", attach = true)
    private val JANAI
        get() = alts(
            true,
            "じゃないです" to "janai desu", "じゃありません" to "ja arimasen",
            "ではないです" to "dewa nai desu", "ではありません" to "dewa arimasen", "じゃない" to "janai",
        )

    private fun aOrAn(x: String) = if (x.first().lowercaseChar() in "aeiou") "an $x" else "a $x"

    /** Cartesian product of the parts (each a String or a List<String>), joined by spaces. */
    private fun en(vararg parts: Any): List<String> {
        var acc = listOf("")
        parts.forEach { p ->
            val opts: List<String> = when (p) {
                is String -> listOf(p)
                is List<*> -> p.map { it.toString() }
                else -> listOf(p.toString())
            }
            acc = acc.flatMap { a -> opts.map { (if (a.isEmpty()) it else "$a $it").trim() } }
        }
        return acc.map { it.replace(Regex("\\s+"), " ").trim() }
    }

    private fun indef(w: Word) = if (!w.countable || w.plural) w.en else w.en.map(::aOrAn)
    private fun def(w: Word) = w.en.map { "the $it" }
    private fun plural(job: Word) = job.en.map { it + "s" }

    // ── Subjects ──
    private class Subj(
        val segs: List<Seg>, val en: List<String>, val be: String,
        val words: List<Word>, val isI: Boolean = false,
    )

    private fun nameSeg(n: Word) = seg(n.kana + "さん", n.romaji + " san")

    private fun subjI(optional: Boolean) = Subj(
        listOf(if (optional) alts(false, "わたしは" to "watashi wa", "" to "") else seg("わたしは", "watashi wa")),
        listOf("I"), "am", listOf(V.watashi), isI = true,
    )

    private fun subjName(n: Word) = Subj(listOf(nameSeg(n), WA), n.en, "is", listOf(n, V.san))

    private fun subjFriend(c: Ctx): Subj = if (chance(0.5) || c.has(V.no)) {
        Subj(
            listOf(alts(false, "わたしの" to "watashi no", "" to ""), seg(V.tomodachi), WA),
            listOf("my friend"), "is", listOf(V.watashi, V.no, V.tomodachi),
        )
    } else {
        Subj(
            listOf(alts(false, "" to "", "わたしの" to "watashi no"), seg(V.tomodachi), WA),
            listOf("my friend", "the friend", "a friend", "friend"), "is", listOf(V.tomodachi),
        )
    }

    private fun subjPair(c: Ctx): Subj = if (chance(0.5) && !c.hasAny(V.names)) {
        Subj(
            listOf(seg(V.watashi), seg(V.to, true), seg(V.tomodachi), WA),
            listOf("my friend and I", "I and my friend", "my friend and me"), "are",
            listOf(V.watashi, V.to, V.tomodachi),
        )
    } else {
        val (a, b) = V.names.shuffled()
        Subj(
            listOf(nameSeg(a), seg(V.to, true), nameSeg(b), WA),
            en(a.en, "and", b.en) + en(b.en, "and", a.en), "are",
            listOf(a, V.to, b, V.san),
        )
    }

    /** Any subject; [allowI] = false for questions ("Am I…?" is odd). */
    private fun subject(c: Ctx, allowI: Boolean, allowPair: Boolean = false): Subj = when {
        c.has(V.watashi) && allowI -> subjI(false)
        c.has(V.tomodachi) || c.has(V.no) -> subjFriend(c)
        c.has(V.san) -> subjName(V.names.random())
        c.has(V.to) && allowPair -> subjPair(c)
        else -> {
            val r = Random.nextDouble()
            when {
                allowI && r < 0.35 -> subjI(false)
                r < 0.6 -> subjName(V.names.random())
                allowPair && r < 0.72 -> subjPair(c)
                else -> subjFriend(c)
            }
        }
    }

    private fun capBe(be: String) = when (be) { "am" -> "am"; "are" -> "are"; else -> "is" }

    // ── Templates ──

    private val identity = Template(
        (V.jobs + V.countries + listOf(V.jin, V.watashi, V.tomodachi, V.no, V.san, V.hai, V.iie, V.janai, V.ka, V.to)).toSet(),
    ) { c ->
        val useNat = when {
            c.hasAny(V.countries) || c.has(V.jin) -> true
            c.hasAny(V.jobs) -> false
            else -> chance(0.4)
        }
        val form = when {
            c.has(V.hai) -> "yes"
            c.has(V.iie) -> "no"
            c.has(V.janai) -> if (chance(0.5)) "neg" else "no"
            c.has(V.ka) -> "q"
            else -> listOf("aff", "aff", "neg", "q", "yes", "no").random()
        }
        val subj = when (form) {
            "yes", "no" -> subjI(optional = true)
            "q" -> subject(c, allowI = false, allowPair = true)
            else -> subject(c, allowI = true, allowPair = true)
        }
        val pluralSubj = subj.be == "are" && !subj.isI
        val predSegs: List<Seg>
        val predEn: List<String>
        val predWords: List<Word>
        if (useNat) {
            val k = c.pick(V.countries)
            predSegs = listOf(seg(k.kana + "じん", k.romaji + " jin"))
            predEn = k.nat + k.en.map { "from $it" }
            predWords = listOf(k, V.jin)
        } else {
            val j = c.pick(V.jobs)
            predSegs = listOf(seg(j))
            predEn = if (pluralSubj) plural(j) else indef(j)
            predWords = listOf(j)
        }
        val pre = mutableListOf<Seg>()
        val enList: List<String>
        val ending: Seg
        val extra = mutableListOf<Word>()
        when (form) {
            "aff" -> { ending = DESU; enList = en(subj.en, subj.be, predEn) }
            "neg" -> { ending = JANAI; enList = en(subj.en, subj.be, "not", predEn); extra += V.janai }
            "q" -> { ending = DESU_KA; enList = en(capBe(subj.be), subj.en, predEn); extra += V.ka }
            "yes" -> {
                pre += seg("はい、", "hai,"); ending = DESU
                enList = en(listOf("yes,"), "I am", predEn); extra += V.hai
            }
            else -> {
                pre += seg("いいえ、", "iie,"); ending = JANAI
                enList = en(listOf("no,"), "I am not", predEn); extra += listOf(V.iie, V.janai)
            }
        }
        Phrase(pre + subj.segs + predSegs + ending, enList, extra + subj.words + predWords + V.desu, form == "q")
    }

    private val kore = Template(
        (V.foods + V.things + V.thingAdj + V.foodAdj + listOf(V.kore, V.no, V.watashi, V.tomodachi, V.san, V.janai, V.ka)).toSet(),
    ) { c ->
        val words = mutableListOf(V.kore)
        val xSegs = mutableListOf<Seg>()
        val xEn: List<String>
        val plural: Boolean
        val branch = when {
            c.has(V.no) || c.has(V.watashi) || c.has(V.tomodachi) || c.has(V.san) -> "owner"
            c.hasAny(V.things) -> listOf("plain", "adj", "owner").random()
            c.hasAny(V.foods) -> listOf("plain", "adj").random()
            c.hasAny(V.thingAdj) && !c.hasAny(V.foodAdj) -> "adj"
            c.hasAny(V.foodAdj) -> "adj"
            else -> listOf("plain", "adj", "owner").random()
        }
        when (branch) {
            "owner" -> {
                val t = c.pick(V.things)
                val (oSeg, oEn, oWords) = when {
                    c.has(V.tomodachi) -> Triple(listOf(alts(false, "" to "", "わたしの" to "watashi no"), seg(V.tomodachi)), listOf("my friend's", "a friend's", "the friend's"), listOf(V.tomodachi))
                    c.has(V.san) || (!c.has(V.watashi) && chance(0.35)) -> {
                        val n = V.names.random()
                        Triple(listOf(nameSeg(n)), n.en.map { "$it's" }, listOf(n, V.san))
                    }
                    else -> Triple(listOf(seg(V.watashi)), listOf("my"), listOf(V.watashi))
                }
                xSegs += oSeg + seg(V.no, true) + seg(t)
                xEn = en(oEn, t.en)
                plural = t.plural
                words += oWords + V.no + t
            }
            "adj" -> {
                val useFood = when {
                    c.hasAny(V.foods) -> true
                    c.hasAny(V.things) -> false
                    c.has(V.oishii) -> true
                    c.has(V.akai) || c.has(V.shiroi) || c.has(V.kakkoii) -> false
                    else -> chance(0.5)
                }
                val n = if (useFood) c.pick(V.foods) else c.pick(V.things)
                val a = c.pick(if (useFood) V.foodAdj else V.thingAdj)
                xSegs += listOf(seg(a), seg(n))
                xEn = a.en.flatMap { ae -> n.en.map { ne -> if (n.countable && !n.plural) aOrAn("$ae $ne") else "$ae $ne" } }
                plural = n.plural
                words += listOf(a, n)
            }
            else -> {
                val n = if (c.hasAny(V.foods) || (!c.hasAny(V.things) && chance(0.5))) c.pick(V.foods) else c.pick(V.things)
                xSegs += seg(n)
                xEn = indef(n)
                plural = n.plural
                words += n
            }
        }
        val demo = if (plural) listOf("these", "they") else listOf("this", "it")
        val be = if (plural) "are" else "is"
        val form = when {
            c.has(V.janai) -> "neg"
            c.has(V.ka) -> "q"
            else -> listOf("aff", "aff", "neg", "q").random()
        }
        val segs = listOf(seg(V.kore), WA) + xSegs
        when (form) {
            "neg" -> Phrase(segs + JANAI, en(demo, be, "not", xEn), words + V.janai + V.desu, false)
            "q" -> Phrase(segs + DESU_KA, en(be, demo.first(), xEn), words + V.ka + V.desu, true)
            else -> Phrase(segs + DESU, en(demo, be, xEn), words + V.desu, false)
        }
    }

    private val place = Template(
        (V.places + listOf(V.doko, V.koko, V.asoko, V.sumimasen, V.ka)).toSet(),
    ) { c ->
        val p = c.pick(V.places)
        val pEn = def(p)
        val form = when {
            c.has(V.doko) || c.has(V.sumimasen) -> "where"
            c.has(V.koko) -> listOf("here", "kokoIs", "kokoQ").random()
            c.has(V.asoko) -> listOf("there", "asokoIs", "asokoQ").random()
            c.has(V.ka) -> listOf("where", "kokoQ", "asokoQ").random()
            else -> listOf("where", "where", "here", "there", "kokoIs", "asokoIs", "kokoQ", "asokoQ").random()
        }
        when (form) {
            "where" -> {
                val polite = c.has(V.sumimasen) || chance(0.4)
                val pre = if (polite) listOf(seg("すみません、", "sumimasen,")) else emptyList()
                val preEn: Any = if (polite) listOf("excuse me,", "sorry,") else ""
                Phrase(
                    pre + listOf(seg(p), WA, seg(V.doko), DESU_KA),
                    en(preEn, "where is", pEn),
                    (if (polite) listOf(V.sumimasen) else emptyList()) + listOf(p, V.doko, V.ka, V.desu), true,
                )
            }
            // "The station is here" and "This (place) is the station" are accepted for both
            // word orders: ここは えきです / えきは ここです.
            "here" -> Phrase(
                listOf(seg(p), WA, seg(V.koko), DESU),
                en(pEn, "is here") + en("here is", pEn) + en(pEn, "is right here") +
                    en("this place is", pEn) + en("this is", pEn),
                listOf(p, V.koko, V.desu), false,
                altOrders = listOf(listOf(seg(V.koko), WA, seg(p), DESU)),
            )
            "there" -> Phrase(
                listOf(seg(p), WA, seg(V.asoko), DESU),
                en(pEn, "is over there") + en(pEn, "is there") + en("over there is", pEn) + en(pEn, "is right over there") +
                    en("that place over there is", pEn) + en("that place is", pEn) + en("that is", pEn),
                listOf(p, V.asoko, V.desu), false,
                altOrders = listOf(listOf(seg(V.asoko), WA, seg(p), DESU)),
            )
            "kokoIs" -> Phrase(
                listOf(seg(V.koko), WA, seg(p), DESU),
                en("this (place) is", pEn) + en("this is", pEn) + en("here is", pEn) + en(pEn, "is here"),
                listOf(V.koko, p, V.desu), false,
                altOrders = listOf(listOf(seg(p), WA, seg(V.koko), DESU)),
            )
            "asokoIs" -> Phrase(
                listOf(seg(V.asoko), WA, seg(p), DESU),
                en("that place over there is", pEn) + en("that is", pEn) + en("that over there is", pEn) +
                    en("over there is", pEn) + en("that place is", pEn) + en(pEn, "is over there") + en(pEn, "is there"),
                listOf(V.asoko, p, V.desu), false,
                altOrders = listOf(listOf(seg(p), WA, seg(V.asoko), DESU)),
            )
            "kokoQ" -> Phrase(
                listOf(seg(V.koko), WA, seg(p), DESU_KA),
                en("is this (place)", pEn) + en("is this", pEn) + en("is here", pEn) + en("is", pEn, "here"),
                listOf(V.koko, p, V.ka, V.desu), true,
                altOrders = listOf(listOf(seg(p), WA, seg(V.koko), DESU_KA)),
            )
            else -> Phrase(
                listOf(seg(V.asoko), WA, seg(p), DESU_KA),
                en("is that place over there", pEn) + en("is that", pEn) + en("is that over there", pEn) +
                    en("is that place", pEn) + en("is", pEn, "over there") + en("is", pEn, "there"),
                listOf(V.asoko, p, V.ka, V.desu), true,
                altOrders = listOf(listOf(seg(p), WA, seg(V.asoko), DESU_KA)),
            )
        }
    }

    private val adjective = Template(
        (V.foods + V.things + V.foodAdj + V.thingAdj + V.personAdj + listOf(V.hito, V.tomodachi, V.watashi, V.san, V.no, V.ka)).toSet(),
    ) { c ->
        val branch = when {
            c.hasAny(V.foods) -> "food"
            c.hasAny(V.things) -> "thing"
            c.has(V.hito) || c.hasAny(listOf(V.yasashii, V.akarui, V.omoshiroi)) -> "person"
            c.has(V.tomodachi) || c.has(V.watashi) || c.has(V.san) -> "person"
            c.has(V.oishii) -> "food"
            c.has(V.akai) || c.has(V.shiroi) || c.has(V.no) -> "thing"
            else -> listOf("food", "thing", "person").random()
        }
        val q = c.has(V.ka) || chance(0.25)
        when (branch) {
            "food" -> {
                val f = c.pick(V.foods)
                val a = c.pick(V.foodAdj)
                val fEn = if (f.countable) f.en.map { "the $it" } else f.en
                val segs = listOf(seg(f), WA, seg(a), if (q) DESU_KA else DESU)
                val e = if (q) en("is", fEn, a.en) else en(fEn, "is", a.en)
                Phrase(segs, e, listOf(f, a, V.desu) + if (q) listOf(V.ka) else emptyList(), q)
            }
            "thing" -> {
                val t = c.pick(V.things)
                val a = c.pick(V.thingAdj)
                val owner = c.has(V.no) || c.has(V.watashi) || chance(0.5)
                val oSegs = if (owner) listOf(seg(V.watashi), seg(V.no, true)) else emptyList()
                val tEn = if (owner) t.en.map { "my $it" } else t.en.map { "the $it" }
                val be = if (t.plural) "are" else "is"
                val segs = oSegs + listOf(seg(t), WA, seg(a), if (q) DESU_KA else DESU)
                val e = if (q) en(be, tEn, a.en) else en(tEn, be, a.en)
                val ws = (if (owner) listOf(V.watashi, V.no) else emptyList()) + listOf(t, a, V.desu) + if (q) listOf(V.ka) else emptyList()
                Phrase(segs, e, ws, q)
            }
            else -> {
                val askable = q && !c.has(V.watashi)
                val s = subject(c, allowI = !askable)
                val a = c.pick(V.personAdj)
                val withHito = c.has(V.hito) || chance(0.4)
                val predSegs = if (withHito) listOf(seg(a), seg(V.hito)) else listOf(seg(a))
                val predEn = if (withHito) a.en.map { aOrAn("$it person") } else a.en
                val segs = s.segs + predSegs + if (askable) DESU_KA else DESU
                val e = if (askable) en(capBe(s.be), s.en, predEn) else en(s.en, s.be, predEn)
                val ws = s.words + a + V.desu + (if (withHito) listOf(V.hito) else emptyList()) + if (askable) listOf(V.ka) else emptyList()
                Phrase(segs, e, ws, askable)
            }
        }
    }

    private val request = Template(
        (V.foods + listOf(V.kudasai, V.to, V.sumimasen, V.ookii, V.chiisai)).toSet(),
    ) { c ->
        val f1 = c.pick(V.foods)
        val two = c.has(V.to) || chance(0.35)
        val f2 = if (two) V.foods.filter { it != f1 }.random() else null
        val size = if (!two && f1.countable && (c.has(V.ookii) || c.has(V.chiisai) || chance(0.3))) c.pick(listOf(V.ookii, V.chiisai)) else null
        val polite = c.has(V.sumimasen) || chance(0.3)

        fun item(f: Word) = indef(f)
        val items: List<String> = when {
            f2 != null -> en(item(f1), "and", item(f2))
            size != null -> size.en.flatMap { s -> f1.en.map { aOrAn("$s $it") } }
            else -> item(f1)
        }
        val itemsComma = items.map { "$it," }
        val core = en(itemsComma, "please") + en("please give me", items) + en("give me", items, "please") +
            en("can I have", items, "please") + en("can I have", items) + en("could I have", items, "please") +
            en("could I have", items) + en("I would like", items) + en("I would like", items, "please") +
            en("I want", items, "please") + en(items, "please")
        val enList = if (polite) en(listOf("excuse me,", "sorry,"), core) else core

        val segs = mutableListOf<Seg>()
        val ws = mutableListOf<Word>()
        if (polite) { segs += seg("すみません、", "sumimasen,"); ws += V.sumimasen }
        if (size != null) { segs += seg(size); ws += size }
        segs += seg(f1); ws += f1
        if (f2 != null) { segs += seg(V.to, true); segs += seg(f2); ws += listOf(V.to, f2) }
        segs += alts(true, "を" to "o", "" to "")
        segs += seg(V.kudasai)
        ws += V.kudasai
        Phrase(segs, enList, ws, false)
    }

    private val time = Template(
        (V.numbers + listOf(V.nanji, V.ima, V.ji, V.han, V.ka)).toSet(),
    ) { c ->
        val ask = c.has(V.nanji) || c.has(V.ka) || (!c.hasAny(V.numbers) && !c.has(V.ji) && !c.has(V.han) && chance(0.4))
        val now = c.has(V.ima) || chance(0.6)
        val nowSeg = if (now) listOf(seg(V.ima)) else emptyList()
        if (ask) {
            val e = if (now) en(listOf("what time is it now", "what is the time now", "what time is it", "what is the time")) else en(listOf("what time is it", "what is the time"))
            Phrase(nowSeg + listOf(seg(V.nanji), DESU_KA), e, (if (now) listOf(V.ima) else emptyList()) + listOf(V.nanji, V.ka, V.desu), true)
        } else {
            val n = c.pick(V.numbers)
            val half = c.has(V.han) || chance(0.4)
            val num = n.en.first()
            val base = if (half) listOf("it is half past $num", "it is $num thirty", "half past $num", "$num thirty")
            else listOf("it is $num o'clock", "it is $num", "$num o'clock")
            val e = if (now) base.map { "$it now" } + base.map { it.replaceFirst("it is", "it is now") } + base else base
            val segs = nowSeg + listOf(seg(n), seg(V.ji, true)) + (if (half) listOf(seg(V.han, true)) else emptyList()) + DESU
            val ws = (if (now) listOf(V.ima) else emptyList()) + listOf(n, V.ji, V.desu) + if (half) listOf(V.han) else emptyList()
            Phrase(segs, e, ws, false)
        }
    }

    private val greeting = Template(
        (V.countries + listOf(V.konnichiwa, V.konbanwa, V.mataAshita, V.sumimasen, V.san, V.jin, V.watashi)).toSet(),
    ) { c ->
        val branch = when {
            c.hasAny(V.countries) || c.has(V.jin) || c.has(V.watashi) -> "intro"
            c.has(V.sumimasen) -> "sumimasen"
            c.has(V.san) -> "name"
            else -> listOf("name", "name", "alone", "intro").random()
        }
        val g by lazy { c.pick(listOf(V.konnichiwa, V.konbanwa, V.mataAshita)) }
        when (branch) {
            "intro" -> {
                val hello = c.pick(listOf(V.konnichiwa, V.konbanwa))
                val asName = !c.hasAny(V.countries) && !c.has(V.jin) && chance(0.3)
                val subj = subjI(false)
                if (asName) {
                    val n = V.names.random()
                    Phrase(
                        listOf(seg(hello.kana + "。", hello.romaji + ".")) + subj.segs + seg(n.kana, n.romaji) + DESU,
                        en(hello.en.map { "$it." }, "I am", n.en.last()) + en(hello.en.map { "$it," }, "I am", n.en.last()) +
                            en(hello.en.map { "$it." }, "my name is", n.en.last()),
                        listOf(hello, V.watashi, V.desu), false,
                    )
                } else {
                    val k = c.pick(V.countries)
                    val pred = k.nat + k.en.map { "from $it" }
                    Phrase(
                        listOf(seg(hello.kana + "。", hello.romaji + ".")) + subj.segs + seg(k.kana + "じん", k.romaji + " jin") + DESU,
                        en(hello.en.map { "$it." }, "I am", pred) + en(hello.en.map { "$it," }, "I am", pred),
                        listOf(hello, V.watashi, k, V.jin, V.desu), false,
                    )
                }
            }
            "sumimasen" -> Phrase(listOf(seg(V.sumimasen)), en(V.sumimasen.en), listOf(V.sumimasen), false)
            "name" -> {
                val n = V.names.random()
                val greet = seg(g.kana.replace(" ", "") + "、", g.romaji + ",")
                Phrase(
                    listOf(greet, nameSeg(n)),
                    en(g.en.map { "$it," }, n.en) + en(n.en.map { "$it," }, g.en),
                    listOf(g, n, V.san), false,
                    altOrders = listOf(listOf(nameSeg(n), greet)), // すずきさん、こんにちは is natural too
                )
            }
            else -> Phrase(listOf(seg(g)), en(g.en), listOf(g), false)
        }
    }

    private val templates = listOf(identity, kore, place, adjective, request, time, greeting)

    /** A phrase that (usually) contains [focus]. */
    fun generate(focus: Word?): Phrase {
        val candidates = if (focus == null) templates else templates.filter { focus in it.hosts }.ifEmpty { templates }
        return candidates.random().make(Ctx(focus))
    }
}
