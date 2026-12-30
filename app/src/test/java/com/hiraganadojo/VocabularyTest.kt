package com.hiraganadojo

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Runs on GitHub every time something is pushed. If it fails, the word list is
 * not published to the app and no APK is built.
 */
class VocabularyTest {

    private val file = listOf(File("../knowledge/vocabulary.json"), File("knowledge/vocabulary.json")).first { it.exists() }

    @Before
    fun load() {
        V.current = Vocabulary.parse(file.readText())
    }

    @Test
    fun romajiMatchesKana() {
        val bad = V.all.filter { Romaji.canonical(it.romaji) != Romaji.canonical(it.kana) }
            .map { "${it.id}: '${it.romaji}' reads as ${Romaji.toHiragana(it.romaji)}, but kana is ${it.kana}" }
        assertTrue("Rōmaji and kana disagree:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun generatedPhrasesAreAnswerable() {
        val problems = linkedSetOf<String>()
        val seen = mutableSetOf<String>()
        val studied = V.studied
        repeat(6000) { i ->
            val focus = if (i % 5 == 4) null else studied[i % studied.size]
            val p = try {
                PhraseGenerator.generate(focus)
            } catch (e: Exception) {
                problems += "Generating around '${focus?.id}' crashed: $e"
                return@repeat
            }
            p.words.forEach { seen += it.id }
            if (p.jp.isBlank() || p.en.isBlank()) problems += "Empty phrase around '${focus?.id}'"
            if (p.checkJapanese(p.jp).verdict != Verdict.CORRECT) problems += "Japanese not accepted: ${p.jp}"
            val typed = Typing.convertAll(p.romaji)
            if (p.checkJapanese(typed).verdict != Verdict.CORRECT) problems += "Typing '${p.romaji}' gives '$typed', not accepted for ${p.jp}"
            if (p.checkEnglish(p.en).verdict != Verdict.CORRECT) problems += "English not accepted: '${p.en}' for ${p.jp}"
        }
        val unused = studied.map { it.id }.filter { it !in seen }
        if (unused.isNotEmpty()) problems += "Words that never appear in a phrase (need a sentence pattern): $unused"
        assertTrue(problems.take(40).joinToString("\n"), problems.isEmpty())
    }
}
