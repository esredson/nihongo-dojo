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
    /** ADJ: person / food / thing. NUMBER: hour. */
    val tags: Set<String> = emptySet(),
    /** NUMBER: special reading before じ (e.g. よ for 4 o'clock). */
    val hourKana: String? = null,
    val hourRomaji: String? = null,
)

/** A parsed and validated vocabulary file (knowledge/vocabulary.json). */
class Vocabulary(val version: Int, val words: List<Word>) {
    private val byId = words.associateBy { it.id }
    fun get(id: String) = byId[id]

    private fun kind(k: Kind) = words.filter { it.kind == k }
    private fun adj(tag: String) = words.filter { it.kind == Kind.ADJ && tag in it.tags }

    val jobs by lazy { kind(Kind.JOB) }
    val foods by lazy { kind(Kind.FOOD) }
    val countries by lazy { kind(Kind.COUNTRY) }
    val places by lazy { kind(Kind.PLACE) }
    val things by lazy { kind(Kind.THING) }
    val names by lazy { kind(Kind.NAME) }
    val personAdj by lazy { adj("person") }
    val foodAdj by lazy { adj("food") }
    val thingAdj by lazy { adj("thing") }
    val numbers by lazy { words.filter { it.kind == Kind.NUMBER && "hour" in it.tags } }

    /** Words that get their own flashcard box. */
    val studied by lazy { words.filter { it.kind != Kind.NAME && it.id !in setOf("wa", "desu", "o") } }

    companion object {
        /** Highest file format this app understands. */
        const val SCHEMA = 1

        /** Words the sentence patterns use directly. */
        val REQUIRED = listOf(
            "kore", "wa", "to", "desu", "janai", "ka", "hai", "iie", "san", "doko", "koko", "asoko",
            "watashi", "no", "nanji", "ima", "o", "jin", "han", "ji", "konnichiwa", "kudasai", "konbanwa",
            "mataashita", "sumimasen", "hito", "tomodachi", "ookii", "chiisai", "oishii", "akai", "shiroi",
            "kakkoii", "yasashii", "akarui", "omoshiroi",
        )

        /** Parses and validates; throws IllegalArgumentException with a readable reason. */
        fun parse(json: String): Vocabulary {
            val root = org.json.JSONObject(json)
            val schema = root.optInt("schema", 0)
            require(schema in 1..SCHEMA) { "Vocabulary format $schema needs a newer app" }
            val arr = root.getJSONArray("words")
            fun strings(o: org.json.JSONObject, key: String): List<String> {
                val a = o.optJSONArray(key) ?: return emptyList()
                return List(a.length()) { a.getString(it) }
            }
            val words = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                val kind = runCatching { Kind.valueOf(o.getString("kind")) }
                    .getOrElse { throw IllegalArgumentException("Word '$id': unknown kind '${o.optString("kind")}'") }
                Word(
                    id = id,
                    kana = o.getString("kana"),
                    romaji = o.getString("romaji"),
                    en = strings(o, "en").also { require(it.isNotEmpty()) { "Word '$id' has no English meaning" } },
                    kind = kind,
                    alts = strings(o, "alts"),
                    nat = strings(o, "nat"),
                    countable = o.optBoolean("countable", true),
                    plural = o.optBoolean("plural", false),
                    tags = strings(o, "tags").toSet(),
                    hourKana = o.optString("hourKana", "").ifEmpty { null },
                    hourRomaji = o.optString("hourRomaji", "").ifEmpty { null },
                )
            }
            val v = Vocabulary(root.optInt("version", 0), words)
            val dupes = words.groupBy { it.id }.filter { it.value.size > 1 }.keys
            require(dupes.isEmpty()) { "Duplicate ids: $dupes" }
            val missing = REQUIRED.filter { v.get(it) == null }
            require(missing.isEmpty()) { "Missing required words: $missing" }
            require(v.names.size >= 2) { "Need at least 2 NAME words" }
            require(v.foods.size >= 2) { "Need at least 2 FOOD words" }
            mapOf(
                "JOB" to v.jobs, "COUNTRY" to v.countries, "PLACE" to v.places, "THING" to v.things,
                "person adjective" to v.personAdj, "food adjective" to v.foodAdj, "thing adjective" to v.thingAdj,
                "hour number" to v.numbers,
            ).forEach { (name, list) -> require(list.isNotEmpty()) { "Need at least one $name" } }
            v.countries.forEach { require(it.nat.isNotEmpty()) { "Country '${it.id}' needs a nationality (nat)" } }
            return v
        }
    }
}

/** The vocabulary in use. Set at start-up from the downloaded, cached or bundled file. */
object V {
    @Volatile
    lateinit var current: Vocabulary

    private fun req(id: String): Word = current.get(id) ?: error("Vocabulary is missing '$id'")

    val kore get() = req("kore")
    val wa get() = req("wa")
    val to get() = req("to")
    val desu get() = req("desu")
    val janai get() = req("janai")
    val ka get() = req("ka")
    val hai get() = req("hai")
    val iie get() = req("iie")
    val san get() = req("san")
    val doko get() = req("doko")
    val koko get() = req("koko")
    val asoko get() = req("asoko")
    val watashi get() = req("watashi")
    val no get() = req("no")
    val nanji get() = req("nanji")
    val ima get() = req("ima")
    val o get() = req("o")
    val jin get() = req("jin")
    val han get() = req("han")
    val ji get() = req("ji")
    val konnichiwa get() = req("konnichiwa")
    val kudasai get() = req("kudasai")
    val konbanwa get() = req("konbanwa")
    val mataAshita get() = req("mataashita")
    val sumimasen get() = req("sumimasen")
    val hito get() = req("hito")
    val tomodachi get() = req("tomodachi")
    val ookii get() = req("ookii")
    val chiisai get() = req("chiisai")
    val oishii get() = req("oishii")
    val akai get() = req("akai")
    val shiroi get() = req("shiroi")
    val kakkoii get() = req("kakkoii")
    val yasashii get() = req("yasashii")
    val akarui get() = req("akarui")
    val omoshiroi get() = req("omoshiroi")

    val jobs get() = current.jobs
    val foods get() = current.foods
    val countries get() = current.countries
    val places get() = current.places
    val things get() = current.things
    val names get() = current.names
    val personAdj get() = current.personAdj
    val foodAdj get() = current.foodAdj
    val thingAdj get() = current.thingAdj
    val numbers get() = current.numbers
    val studied get() = current.studied
    val all get() = current.words
}

// ───────────────────────────── Typing: rōmaji → kana ─────────────────────────────

object Typing {
    /** canonical(rōmaji) → written form, so "raamen" shows ラーメン and "wa" shows は. */
    private var lookupFor: Vocabulary? = null
    private var lookupCache: Map<String, String> = emptyMap()
    private val lookup: Map<String, String>
        get() {
            if (lookupFor !== V.current) {
                lookupCache = buildLookup()
                lookupFor = V.current
            }
            return lookupCache
        }

    private fun buildLookup(): Map<String, String> = buildMap {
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
        "hi" to "hello", "hey" to "hello",
        "okay" to "ok", "us" to "usa",
    )
    private val numberWords: Map<String, String> = listOf(
        "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
    ).flatMapIndexed { i, w -> listOf("${i + 1}" to w, "%02d".format(i + 1) to w) }.toMap()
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
            .map { synonyms[it] ?: numberWords[it] ?: it }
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

    private fun identity() = Template(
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

    private fun kore() = Template(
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

    private fun place() = Template(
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

    private fun adjective() = Template(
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

    private fun request() = Template(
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

    private fun time() = Template(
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
            val segs = nowSeg + listOf(seg(n.hourKana ?: n.kana, n.hourRomaji ?: n.romaji), seg(V.ji, true)) + (if (half) listOf(seg(V.han, true)) else emptyList()) + DESU
            val ws = (if (now) listOf(V.ima) else emptyList()) + listOf(n, V.ji, V.desu) + if (half) listOf(V.han) else emptyList()
            Phrase(segs, e, ws, false)
        }
    }

    private fun greeting() = Template(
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

    private var templatesFor: Vocabulary? = null
    private var templateCache: List<Template> = emptyList()
    private val templates: List<Template>
        get() {
            if (templatesFor !== V.current) {
                templateCache = listOf(identity(), kore(), place(), adjective(), request(), time(), greeting())
                templatesFor = V.current
            }
            return templateCache
        }

    /** A phrase that (usually) contains [focus]. */
    fun generate(focus: Word?): Phrase {
        val candidates = if (focus == null) templates else templates.filter { focus in it.hosts }.ifEmpty { templates }
        return candidates.random().make(Ctx(focus))
    }
}
