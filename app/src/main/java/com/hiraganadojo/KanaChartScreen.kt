package com.hiraganadojo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The 五十音 grid in hiragana; '・' marks an empty cell. */
private val basicRows = listOf(
    "あいうえお", "かきくけこ", "さしすせそ", "たちつてと", "なにぬねの",
    "はひふへほ", "まみむめも", "や・ゆ・よ", "らりるれろ", "わ・・・を", "ん・・・・",
)
private val voicedRows = listOf("がぎぐげご", "ざじずぜぞ", "だぢづでど", "ばびぶべぼ", "ぱぴぷぺぽ")

/**
 * Syllabary chart with your level for every character.
 * [hiraganaBoxes] / [katakanaBoxes] are the saved levels of each script.
 */
@Composable
fun KanaChartScreen(
    mode: Mode,
    hiraganaBoxes: Map<String, Int>,
    katakanaBoxes: Map<String, Int>,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    // Hiragana or Katakana follows the selected mode; "Both" lets you switch here
    var katakana by remember { mutableStateOf(mode == Mode.KATAKANA) }
    val boxes = if (katakana) katakanaBoxes else hiraganaBoxes
    val all = KanaSet.basic + KanaSet.voiced
    val byChar = all.associateBy { it.char }
    fun shown(h: Char) = if (katakana) Romaji.toKatakana(h.toString()) else h.toString()

    val levels = all.map { boxes[shown(it.char.first())] }
    val mastered = levels.count { it != null && it >= Deck.MAX_BOX }
    val weak = levels.count { it != null && it <= 1 }
    val unseen = levels.count { it == null }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBack) { Text("←  Back", color = Sumi, fontFamily = Serif, fontSize = 15.sp) }
        Text("五十音", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Sumi, letterSpacing = 4.sp)
        Text(
            (if (katakana) "KATAKANA" else "HIRAGANA") + " · ${all.size} CHARACTERS",
            fontFamily = Serif, fontSize = 12.sp, color = Shu, letterSpacing = 3.sp,
        )

        if (mode == Mode.BOTH) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("ひらがな", selected = !katakana, modifier = Modifier.weight(1f)) { katakana = false }
                Chip("カタカナ", selected = katakana, modifier = Modifier.weight(1f)) { katakana = true }
            }
        }

        Spacer(Modifier.height(12.dp))
        Plaque(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Summary("Mastered", mastered, Matcha)
                Summary("Weak", weak, Shu)
                Summary("Not yet seen", unseen, SumiSoft)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Swatch(null); Text(" new  ", fontSize = 11.sp, color = SumiSoft)
                Swatch(0); Text(" weak  ", fontSize = 11.sp, color = SumiSoft)
                Swatch(2); Text(" learning  ", fontSize = 11.sp, color = SumiSoft)
                Swatch(Deck.MAX_BOX); Text(" mastered", fontSize = 11.sp, color = SumiSoft)
            }
        }

        Spacer(Modifier.height(16.dp))
        Grid(basicRows, byChar, ::shown, boxes)
        Spacer(Modifier.height(18.dp))
        SectionTitle("濁音・半濁音", "With ゛ and ゜")
        Spacer(Modifier.height(8.dp))
        Grid(voicedRows, byChar, ::shown, boxes)
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun Grid(rows: List<String>, byChar: Map<String, Kana>, shown: (Char) -> String, boxes: Map<String, Int>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { h ->
                    val kana = byChar[h.toString()]
                    if (kana == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(0.9f))
                    } else {
                        val c = shown(h)
                        Cell(c, kana.romaji, boxes[c], Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun levelColors(level: Int?): Pair<Color, Color> = when {
    level == null -> WashiLight to Kin.copy(alpha = 0.45f)
    level <= 1 -> Shu.copy(alpha = 0.14f) to Shu.copy(alpha = 0.7f)
    level >= Deck.MAX_BOX -> Matcha.copy(alpha = 0.16f) to Matcha.copy(alpha = 0.7f)
    else -> Kin.copy(alpha = 0.16f) to Kin.copy(alpha = 0.8f)
}

@Composable
private fun Cell(char: String, romaji: String, level: Int?, modifier: Modifier) {
    val (bg, border) = levelColors(level)
    Column(
        modifier
            .aspectRatio(0.9f)
            .background(bg, RoundedCornerShape(6.dp))
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(char, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Sumi, lineHeight = 26.sp)
        Text(romaji, fontSize = 10.sp, color = SumiSoft, lineHeight = 11.sp)
        Row {
            for (i in 0..Deck.MAX_BOX) {
                val filled = level != null && i <= level
                Box(
                    Modifier
                        .padding(horizontal = 1.dp)
                        .size(4.dp)
                        .background(if (filled) border else Kin.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun Summary(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = color)
        Text(label, fontSize = 12.sp, color = SumiSoft)
    }
}

@Composable
private fun Swatch(level: Int?) {
    val (bg, border) = levelColors(level)
    Box(Modifier.width(14.dp).height(14.dp).background(bg, RoundedCornerShape(3.dp)).border(1.dp, border, RoundedCornerShape(3.dp)))
}
