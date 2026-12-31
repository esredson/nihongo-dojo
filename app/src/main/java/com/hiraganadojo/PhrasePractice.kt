package com.hiraganadojo

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class PhraseFeedback(
    val verdict: Verdict,
    val note: String?,
    val answer: String,
    val revealed: Boolean,
    val card: PhraseDeck.Card,
)

@Composable
fun PhrasePracticeScreen(
    store: HistoryStore,
    direction: Direction,
    onFinish: (Session) -> Unit,
) {
    val deck = remember { PhraseDeck(store, direction) }
    var card by remember { mutableStateOf(deck.next(null)!!) }
    var progress by remember { mutableFloatStateOf(0f) }
    var done by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue("")) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<PhraseFeedback?>(null) }
    var lastFeedback by remember { mutableStateOf<PhraseFeedback?>(null) }
    var showRomaji by remember { mutableStateOf(false) }
    val clock = rememberActiveClock() // pauses while the app is in the background
    var now by remember { mutableLongStateOf(0L) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        while (true) {
            now = clock.elapsedMs()
            delay(250)
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun session(finished: Boolean) = Session(
        System.currentTimeMillis(), correct, wrong, clock.elapsedMs(),
        cleared = correct, deckSize = deck.size, finished = finished, wordsCleared = deck.cleared,
    )

    fun stop() = onFinish(session(finished = deck.finished))
    BackHandler { stop() }

    fun submit(reveal: Boolean) {
        if (feedback != null) return
        val answer = if (card.toJapanese) Typing.convertAll(field.text).trim() else field.text.trim()
        if (!reveal && answer.isBlank()) return
        if (card.toJapanese) field = TextFieldValue(answer, TextRange(answer.length))
        val check = when {
            reveal -> Check(Verdict.WRONG)
            card.toJapanese -> card.phrase.checkJapanese(answer)
            else -> card.phrase.checkEnglish(answer)
        }
        val verdict = check.verdict
        if (verdict == Verdict.WRONG) wrong++ else correct++
        deck.record(card, verdict)
        progress = deck.progress
        done = deck.finished
        val f = PhraseFeedback(verdict, check.note, answer, reveal, card)
        feedback = f
        lastFeedback = f
        focusManager.clearFocus() // hide the keyboard so the answer is fully visible
    }

    fun next() {
        val n = deck.next(card)
        if (n == null) {
            onFinish(session(finished = true))
            return
        }
        card = n
        field = TextFieldValue("")
        feedback = null
        showRomaji = false
        runCatching { focus.requestFocus() }
    }

    val elapsed = now / 1000
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("%02d:%02d".format(elapsed / 60, elapsed % 60), fontFamily = Serif, fontSize = 22.sp, color = Sumi, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Text(Mode.CONVERSATION.jp, fontFamily = Serif, fontSize = 15.sp, color = Shu)
            Spacer(Modifier.weight(1f))
            Tally("○", correct, Matcha)
            Spacer(Modifier.width(10.dp))
            Tally("×", wrong, Shu)
        }
        Spacer(Modifier.height(10.dp))
        DeckProgressBar(progress)

        Spacer(Modifier.height(18.dp))

        // Prompt
        AnimatedContent(
            targetState = card,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 6 })
            },
            label = "card",
        ) { c ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (c.toJapanese) "ENGLISH  →  日本語" else "日本語  →  ENGLISH",
                    color = Kin, fontFamily = Serif, fontSize = 12.sp, letterSpacing = 3.sp,
                )
                Spacer(Modifier.height(8.dp))
                Plaque(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 110.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (!c.toJapanese) {
                            Text(
                                c.phrase.jp, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp,
                                lineHeight = 40.sp, color = Sumi, textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (showRomaji) {
                                Text(c.phrase.romaji, fontSize = 15.sp, fontStyle = FontStyle.Italic, color = SumiSoft, textAlign = TextAlign.Center)
                            } else {
                                TextButton(onClick = { showRomaji = true }) {
                                    Text("Show rōmaji", color = SumiSoft, fontSize = 13.sp)
                                }
                            }
                        } else {
                            Text(
                                c.phrase.en, fontFamily = Serif, fontSize = 24.sp, lineHeight = 34.sp,
                                color = Sumi, textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Type in rōmaji. Each word turns into kana after a space.",
                                fontSize = 12.sp, color = SumiSoft, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        // Feedback
        AnimatedVisibility(
            visible = feedback != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            lastFeedback?.let { FeedbackCard(it) }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = field,
            onValueChange = { v ->
                if (feedback == null) {
                    if (card.toJapanese) {
                        val converted = Typing.convertCompleted(v.text)
                        field = if (converted != v.text) TextFieldValue(converted, TextRange(converted.length)) else v
                    } else {
                        field = v
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            readOnly = feedback != null,
            placeholder = {
                Text(
                    if (card.toJapanese) "e.g. kore wa kaban desu" else "Type the English translation…",
                    color = SumiSoft.copy(alpha = 0.7f),
                )
            },
            textStyle = TextStyle(fontFamily = Serif, fontSize = 20.sp, color = Sumi),
            shape = RoundedCornerShape(6.dp),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (feedback == null) submit(false) else next() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Shu,
                unfocusedBorderColor = Kin,
                cursorColor = Shu,
                focusedContainerColor = WashiLight,
                unfocusedContainerColor = WashiLight,
            ),
        )

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { stop() },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.5.dp, Sumi),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Sumi),
            ) { Text("止め Stop", fontFamily = Serif, fontSize = 15.sp, maxLines = 1) }

            if (feedback == null) {
                OutlinedButton(
                    onClick = { submit(true) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Kin),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SumiSoft),
                ) { Text("Reveal", fontFamily = Serif, fontSize = 15.sp, maxLines = 1) }
                Button(
                    onClick = { submit(false) },
                    enabled = field.text.isNotBlank(),
                    modifier = Modifier.weight(1.2f).height(56.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Shu, contentColor = WashiLight,
                        disabledContainerColor = Shu.copy(alpha = 0.35f), disabledContentColor = WashiLight,
                    ),
                ) { Text("OK", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 2.sp) }
            } else {
                Button(
                    onClick = { next() },
                    modifier = Modifier.weight(2.2f).height(56.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Shu, contentColor = WashiLight),
                ) {
                    Text(
                        if (done) "結果  Results  →" else "次へ  Next  →",
                        fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(90.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackCard(f: PhraseFeedback) {
    val phrase = f.card.phrase
    val (title, color) = when {
        f.revealed -> "📜 Answer" to Sumi
        f.verdict == Verdict.CORRECT -> "✔️ Correct" to Matcha
        f.verdict == Verdict.CLOSE -> "✔️ Almost — counted as correct" to Matcha
        else -> "❌ Wrong" to Shu
    }
    Column(Modifier.padding(top = 14.dp)) {
        Plaque(Modifier.fillMaxWidth()) {
            Text(title, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = color)
            if (f.verdict == Verdict.CLOSE) {
                Text(
                    f.note ?: if (f.card.toJapanese) "One small slip (a syllable, a long vowel or a small っ). Compare with the answer below." else "Small typo — watch the spelling.",
                    fontSize = 13.sp, color = SumiSoft,
                )
            }
            if (!f.revealed && f.verdict != Verdict.CORRECT) {
                Spacer(Modifier.height(6.dp))
                Text("You wrote: ${f.answer}", fontSize = 14.sp, color = SumiSoft, fontStyle = FontStyle.Italic)
            }
            Spacer(Modifier.height(10.dp))
            Ornament()
            Spacer(Modifier.height(8.dp))
            Text("日本語", fontSize = 11.sp, color = Kin, letterSpacing = 2.sp)
            Text(phrase.jp, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Sumi, lineHeight = 30.sp)
            Text(phrase.romaji, fontSize = 13.sp, color = SumiSoft, fontStyle = FontStyle.Italic)
            Spacer(Modifier.height(8.dp))
            Text("ENGLISH", fontSize = 11.sp, color = Kin, letterSpacing = 2.sp)
            Text(phrase.en, fontFamily = Serif, fontSize = 18.sp, color = Sumi)
            val words = phrase.words.filter { it in V.studied }.distinct()
            if (words.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("WORDS", fontSize = 11.sp, color = Kin, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    words.forEach { WordChip(it) }
                }
            }
        }
    }
}
