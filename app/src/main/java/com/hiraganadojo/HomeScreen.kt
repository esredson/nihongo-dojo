package com.hiraganadojo

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    mode: Mode,
    lastKanaMode: Mode,
    onModeChange: (Mode) -> Unit,
    history: List<Session>,
    boxes: Map<String, Int>,
    includeVoiced: Boolean,
    onToggleVoiced: (Boolean) -> Unit,
    direction: Direction,
    onDirectionChange: (Direction) -> Unit,
    vocab: Vocabulary,
    vocabNote: String?,
    checking: Boolean,
    onStart: () -> Unit,
    onClearHistory: () -> Unit,
    onShowVocabulary: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val best = history.best()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Text("日本語道場", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 38.sp, color = Sumi, letterSpacing = 4.sp)
        Text("NIHONGO DOJO", fontFamily = Serif, fontSize = 13.sp, color = Shu, letterSpacing = 6.sp)
        Spacer(Modifier.height(10.dp))
        Ornament(Modifier.padding(horizontal = 40.dp))
        Spacer(Modifier.height(18.dp))

        ModeTabs(mode, lastKanaMode, onModeChange)
        Spacer(Modifier.height(16.dp))

        // Best rank
        Plaque(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (best != null) {
                    val rank = best.rankIn(mode)
                    Hanko(rank.kanji, 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Highest ${mode.title.lowercase()} rank", color = SumiSoft, fontSize = 13.sp)
                        Text("${rank.name} · ${rank.meaning}", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                        Text("%.1f correct / min · %d sessions".format(best.score, history.size), color = SumiSoft, fontSize = 13.sp)
                    }
                } else {
                    Hanko("初", 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Welcome, student", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(
                            when (mode) {
                                Mode.HIRAGANA -> "Read each hiragana and type its sound."
                                Mode.KATAKANA -> "Read each katakana and type its sound."
                                Mode.BOTH -> "Hiragana and katakana, mixed at random. Type each sound."
                                Mode.CONVERSATION -> "Translate short phrases both ways. Type Japanese in rōmaji: words turn into kana as you go. The session ends when every word has been cleared."
                            } + if (mode.isKana) " The session ends when the deck is cleared." else "",
                            color = SumiSoft, fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Options
        Plaque(Modifier.fillMaxWidth()) {
            if (mode.isKana) {
                Text("Script", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Mode.HIRAGANA to "ひらがな", Mode.KATAKANA to "カタカナ", Mode.BOTH to "Both").forEach { (m, label) ->
                        Chip(label, selected = m == mode, modifier = Modifier.weight(1f)) { onModeChange(m) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Include ゛ and ゜", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            when (mode) {
                                Mode.HIRAGANA -> "が ざ だ ば ぱ rows (ga, ji, be, po…)"
                                Mode.KATAKANA -> "ガ ザ ダ バ パ rows (ga, ji, be, po…)"
                                else -> "が/ガ ざ/ザ だ/ダ ば/バ ぱ/パ rows"
                            },
                            color = SumiSoft, fontSize = 13.sp,
                        )
                    }
                    Switch(
                        checked = includeVoiced,
                        onCheckedChange = onToggleVoiced,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = WashiLight, checkedTrackColor = Shu,
                            uncheckedThumbColor = SumiSoft, uncheckedTrackColor = WashiDeep, uncheckedBorderColor = SumiSoft,
                        ),
                    )
                }
            } else {
                Text("Direction", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Direction.entries.forEach { d ->
                        Chip(d.label, selected = d == direction, modifier = Modifier.weight(1f)) { onDirectionChange(d) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("${vocab.studied.size} words · word list v${vocab.version}", color = SumiSoft, fontSize = 13.sp)
                when {
                    checking -> Text("Checking for new words…", color = Kin, fontSize = 13.sp)
                    vocabNote != null -> Text(vocabNote, color = if (vocabNote.startsWith("✨")) Matcha else SumiSoft, fontSize = 13.sp)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onShowVocabulary,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Kin),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Sumi),
                ) { Text("単語帳  View all ${vocab.studied.size} words  →", fontFamily = Serif, fontSize = 15.sp) }
            }
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = onStart,
            enabled = !checking,
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Shu, contentColor = WashiLight,
                disabledContainerColor = Shu.copy(alpha = 0.5f), disabledContentColor = WashiLight,
            ),
        ) {
            Text("始め", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            Text("Start", fontFamily = Serif, fontSize = 20.sp, letterSpacing = 2.sp)
        }

        // To review
        if (boxes.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Plaque(Modifier.fillMaxWidth()) {
                SectionTitle("復習", "To review")
                Spacer(Modifier.height(10.dp))
                if (mode.isKana) {
                    val allKana = KanaSet.pool(mode, includeVoiced)
                    val weak = allKana.filter { (boxes[it.char] ?: Deck.NEW_BOX) <= 1 }.sortedBy { boxes[it.char] ?: Deck.NEW_BOX }
                    val mastered = allKana.count { (boxes[it.char] ?: Deck.NEW_BOX) >= Deck.MAX_BOX }
                    if (weak.isEmpty()) {
                        Text("No weak characters right now. 見事! (Splendid!)", color = Matcha, fontSize = 14.sp)
                    } else {
                        Text(weak.joinToString("  ") { it.char }, fontFamily = Serif, fontSize = 30.sp, color = Shu, lineHeight = 42.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("These come up more often until you get them right.", color = SumiSoft, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Mastered: $mastered / ${allKana.size}", color = SumiSoft, fontSize = 13.sp)
                } else {
                    val weak = vocab.studied.filter { boxes.containsKey(it.id) && boxes[it.id]!! <= 1 }
                        .sortedBy { boxes[it.id] }.take(12)
                    val mastered = vocab.studied.count { (boxes[it.id] ?: 0) >= Deck.MAX_BOX }
                    if (weak.isEmpty()) {
                        Text("No weak words right now. 見事! (Splendid!)", color = Matcha, fontSize = 14.sp)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            weak.forEach { WordChip(it) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Phrases with these words come up more often.", color = SumiSoft, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Mastered: $mastered / ${vocab.studied.size} words", color = SumiSoft, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // History
        Plaque(Modifier.fillMaxWidth()) {
            SectionTitle("修行の道", "Path of training")
            Spacer(Modifier.height(12.dp))
            HistoryChart(history, mode)
            if (history.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Ornament()
                Spacer(Modifier.height(4.dp))
                history.takeLast(6).reversed().forEach { SessionRow(it, mode) }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { confirmClear = true }, modifier = Modifier.align(Alignment.End)) {
                    Text("Clear ${mode.title.lowercase()} history", color = SumiSoft, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(90.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = WashiLight,
            title = { Text("Clear ${mode.title} history?", fontFamily = Serif) },
            text = {
                Text(
                    if (mode == Mode.BOTH) {
                        "Every saved mixed session and its highest rank will be erased. Flashcard progress is shared with the Hiragana and Katakana modes and is kept. This can't be undone."
                    } else {
                        "Every saved ${mode.title.lowercase()} session, its highest rank and its flashcard progress will be erased. The other modes keep their history. This can't be undone."
                    }
                )
            },
            confirmButton = { TextButton(onClick = { confirmClear = false; onClearHistory() }) { Text("Clear", color = Shu) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = Sumi) } },
        )
    }
}

@Composable
private fun ModeTabs(mode: Mode, lastKanaMode: Mode, onModeChange: (Mode) -> Unit) {
    // Two tabs: Kana (the script is picked below) and Translation
    data class Tab(val glyph: String, val jp: String, val title: String, val target: Mode, val selected: Boolean)
    val tabs = listOf(
        Tab("あア", "かな", "Kana", lastKanaMode, mode.isKana),
        Tab(Mode.CONVERSATION.glyph, Mode.CONVERSATION.jp, Mode.CONVERSATION.title, Mode.CONVERSATION, mode == Mode.CONVERSATION),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        tabs.forEach { t ->
            val selected = t.selected
            val bg by animateColorAsState(if (selected) Shu else WashiLight, label = "tabBg")
            val fg by animateColorAsState(if (selected) WashiLight else Sumi, label = "tabFg")
            Column(
                Modifier
                    .weight(1f)
                    .background(bg, RoundedCornerShape(6.dp))
                    .border(1.dp, if (selected) Shu else Kin.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .clickable { if (!selected) onModeChange(t.target) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(t.glyph, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = fg)
                Text(t.jp, fontFamily = Serif, fontSize = 13.sp, color = fg)
                Text(t.title, fontSize = 11.sp, color = fg.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun Chip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        modifier = modifier
            .background(if (selected) Sumi else WashiLight, RoundedCornerShape(50))
            .border(1.dp, if (selected) Sumi else Kin.copy(alpha = 0.7f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        color = if (selected) WashiLight else Sumi,
        fontSize = 13.sp,
        fontFamily = Serif,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

/** A vocabulary word: kana, rōmaji and meaning. */
@Composable
fun WordChip(w: Word) {
    Column(
        Modifier
            .background(WashiLight, RoundedCornerShape(6.dp))
            .border(1.dp, Kin.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(w.kana, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Sumi)
        Text("${w.romaji} · ${w.en.first()}", fontSize = 11.sp, color = SumiSoft)
    }
}

@Composable
private fun SessionRow(s: Session, mode: Mode) {
    val fmt = remember { SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()) }
    val rank = s.rankIn(mode)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Hanko(rank.kanji, 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(rank.name, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                fmt.format(Date(s.timestamp)) + if (s.finished) "" else " · unfinished",
                color = SumiSoft, fontSize = 12.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("%.1f /min".format(s.score), fontFamily = Serif, fontWeight = FontWeight.Bold, color = Shu)
            Text("○ ${s.correct}  × ${s.wrong}", color = SumiSoft, fontSize = 12.sp)
        }
    }
}

@Composable
fun HistoryChart(history: List<Session>, mode: Mode) {
    if (history.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().height(140.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("千里の道も一歩から", fontFamily = Serif, fontSize = 20.sp, color = Sumi)
            Spacer(Modifier.height(6.dp))
            Text(
                "A journey of a thousand miles begins with a single step.\nYour progress will appear here.",
                color = SumiSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        }
        return
    }

    val points = history.takeLast(30)
    val firstIndex = history.size - points.size + 1
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = Serif, fontSize = 11.sp, color = SumiSoft)
    val factor = mode.rankFactor

    Canvas(Modifier.fillMaxWidth().height(210.dp)) {
        val left = 34.dp.toPx()
        val right = 10.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = 22.dp.toPx()
        val w = size.width - left - right
        val h = size.height - top - bottom
        val maxY = max(points.maxOf { it.score }, 10.0 * factor) * 1.15

        fun x(i: Int) = if (points.size == 1) left + w / 2 else left + w * i / (points.size - 1)
        fun y(v: Double) = (top + h - (v / maxY) * h).toFloat()

        Ranks.all.filter { it.minScore * factor < maxY }.forEach { r ->
            val yy = y(r.minScore * factor)
            drawLine(
                color = Sumi.copy(alpha = if (r.minScore == 0.0) 0.35f else 0.12f),
                start = Offset(left, yy), end = Offset(left + w, yy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (r.minScore == 0.0) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            val label = measurer.measure(r.kanji, labelStyle)
            drawText(label, topLeft = Offset(0f, yy - label.size.height / 2f))
        }

        val line = Path()
        points.forEachIndexed { i, s -> if (i == 0) line.moveTo(x(i), y(s.score)) else line.lineTo(x(i), y(s.score)) }
        if (points.size > 1) {
            val area = Path().apply {
                addPath(line)
                lineTo(x(points.lastIndex), top + h)
                lineTo(x(0), top + h)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(Shu.copy(alpha = 0.28f), Color.Transparent), top, top + h))
            drawPath(line, Shu, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        points.forEachIndexed { i, s ->
            val isLast = i == points.lastIndex
            val c = Offset(x(i), y(s.score))
            val r = (if (isLast) 7f else 4.5f).dp.toPx()
            drawCircle(WashiLight, radius = r, center = c)
            val ring = when {
                !s.finished -> SumiSoft.copy(alpha = 0.6f)
                isLast -> Sumi
                else -> Shu
            }
            drawCircle(ring, radius = r, center = c, style = Stroke(width = 2.dp.toPx()))
        }

        val first = measurer.measure("#$firstIndex", labelStyle)
        drawText(first, topLeft = Offset(x(0) - first.size.width / 2f, top + h + 4.dp.toPx()))
        if (points.size > 1) {
            val last = measurer.measure("#${history.size}", labelStyle)
            drawText(last, topLeft = Offset(x(points.lastIndex) - last.size.width.toFloat(), top + h + 4.dp.toPx()))
        }
    }
    Text(
        "${scoreLabel(mode)}, last ${points.size} sessions" + if (points.any { !it.finished }) " · grey = unfinished" else "",
        color = SumiSoft, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
    )
}
