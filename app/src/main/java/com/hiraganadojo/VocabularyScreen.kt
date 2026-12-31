package com.hiraganadojo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val sections = listOf(
    Kind.GREETING to ("挨拶" to "Greetings"),
    Kind.PERSON to ("人" to "People"),
    Kind.JOB to ("仕事" to "Jobs"),
    Kind.FOOD to ("食べ物" to "Food & drink"),
    Kind.COUNTRY to ("国" to "Countries"),
    Kind.PLACE to ("場所" to "Places"),
    Kind.THING to ("物" to "Things"),
    Kind.ADJ to ("形容詞" to "Adjectives"),
    Kind.NUMBER to ("数・時間" to "Numbers & time"),
    Kind.FUNCTION to ("文法" to "Grammar words"),
)

private sealed interface ListRow {
    data class Header(val jp: String, val en: String, val count: Int) : ListRow
    data class Entry(val word: Word) : ListRow
}

/** Every word the Translation mode uses, grouped by kind, with your level for each. */
@Composable
fun VocabularyScreen(vocab: Vocabulary, boxes: Map<String, Int>, onBack: () -> Unit) {
    BackHandler { onBack() }
    var query by remember { mutableStateOf("") }

    val q = query.trim().lowercase()
    val qKana = Romaji.canonical(q)
    fun matches(w: Word) = q.isEmpty() ||
        w.romaji.lowercase().contains(q) ||
        w.alts.any { it.contains(q) } ||
        w.en.any { it.lowercase().contains(q) } ||
        w.nat.any { it.lowercase().contains(q) } ||
        (qKana.isNotEmpty() && Romaji.canonical(w.kana).contains(qKana))

    val rows = buildList {
        sections.forEach { (kind, title) ->
            val words = vocab.studied.filter { it.kind == kind && matches(it) }
            if (words.isNotEmpty()) {
                add(ListRow.Header(title.first, title.second, words.size))
                words.forEach { add(ListRow.Entry(it)) }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←  Back", color = Sumi, fontFamily = Serif, fontSize = 15.sp) }
        }
        Text("単語帳", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Sumi, letterSpacing = 4.sp)
        Text(
            "VOCABULARY · ${vocab.studied.size} WORDS · LIST v${vocab.version}",
            fontFamily = Serif, fontSize = 12.sp, color = Shu, letterSpacing = 3.sp,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search: eki, station, えき…", color = SumiSoft.copy(alpha = 0.7f)) },
            shape = RoundedCornerShape(6.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Shu, unfocusedBorderColor = Kin, cursorColor = Shu,
                focusedContainerColor = WashiLight, unfocusedContainerColor = WashiLight,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelDots(null)
            Text(" new   ", fontSize = 11.sp, color = SumiSoft)
            LevelDots(0)
            Text(" weak   ", fontSize = 11.sp, color = SumiSoft)
            LevelDots(Deck.MAX_BOX)
            Text(" mastered", fontSize = 11.sp, color = SumiSoft)
        }

        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
        ) {
            if (rows.isEmpty()) {
                item { Text("No words match “$query”.", color = SumiSoft, modifier = Modifier.padding(vertical = 24.dp)) }
            }
            items(rows) { row ->
                when (row) {
                    is ListRow.Header -> Column(Modifier.padding(top = 18.dp, bottom = 6.dp)) {
                        SectionTitle(row.jp, "${row.en} · ${row.count}")
                        Spacer(Modifier.height(6.dp))
                        Ornament()
                    }
                    is ListRow.Entry -> WordRow(row.word, boxes[row.word.id])
                }
            }
        }
    }
}

@Composable
private fun WordRow(w: Word, level: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(WashiLight.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
            .border(0.5.dp, Kin.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(w.kana, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Sumi)
                Spacer(Modifier.width(8.dp))
                Text(w.romaji, fontSize = 13.sp, fontStyle = FontStyle.Italic, color = SumiSoft)
            }
            Text(w.en.joinToString(", "), fontSize = 14.sp, color = Sumi)
            if (w.nat.isNotEmpty()) {
                Text("${w.kana}じん (${w.romaji} jin) = ${w.nat.joinToString(", ")}", fontSize = 12.sp, color = SumiSoft)
            }
        }
        Spacer(Modifier.width(8.dp))
        LevelDots(level)
    }
}

/** Five small dots: filled up to the word's level (0–4). Null = not practised yet. */
@Composable
private fun LevelDots(level: Int?) {
    Row {
        for (i in 0..Deck.MAX_BOX) {
            val filled = level != null && i <= level
            val color = when {
                level == null -> Kin.copy(alpha = 0.25f)
                level <= 1 && filled -> Shu
                filled -> Matcha
                else -> Kin.copy(alpha = 0.3f)
            }
            Box(Modifier.padding(horizontal = 1.5.dp).size(7.dp).background(color, CircleShape))
        }
    }
}
