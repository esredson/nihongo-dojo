package com.hiraganadojo

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

// ───────────────────────────── Practice ─────────────────────────────

private data class Feedback(val ok: Boolean, val kana: Kana, val slow: Boolean = false, val seconds: Double = 0.0)

@Composable
fun PracticeScreen(
    mode: Mode,
    storeFor: (Kana) -> HistoryStore,
    includeVoiced: Boolean,
    onFinish: (Session) -> Unit,
) {
    val deck = remember { Deck(storeFor, KanaSet.pool(mode, includeVoiced)) }
    var current by remember { mutableStateOf(deck.current) }
    var progress by remember { mutableFloatStateOf(0f) }
    var answer by remember { mutableStateOf("") }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Feedback?>(null) }
    val clock = rememberActiveClock() // pauses while the app is in the background
    var now by remember { mutableLongStateOf(0L) }
    var shownAt by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        while (true) {
            now = clock.elapsedMs()
            delay(250)
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun session(finished: Boolean) = Session(
        System.currentTimeMillis(), correct, wrong, clock.elapsedMs(),
        cleared = deck.cleared, deckSize = deck.size, finished = finished,
    )

    fun stop() = onFinish(session(finished = deck.finished))
    BackHandler { stop() }

    fun submit() {
        if (feedback != null || answer.isBlank()) return
        val ok = current.accepts(answer)
        if (ok) correct++ else wrong++
        val responseMs = clock.elapsedMs() - shownAt
        val slow = deck.record(ok, responseMs)
        progress = deck.progress
        feedback = Feedback(ok, current, slow, responseMs / 1000.0)
        scope.launch {
            delay(if (!ok) 1700 else if (slow) 1200 else 650) // a little longer to learn from mistakes
            if (deck.finished) {
                onFinish(session(finished = true))
                return@launch
            }
            current = deck.current
            shownAt = clock.elapsedMs()
            answer = ""
            feedback = null
        }
    }

    val inkColor by animateColorAsState(
        when (feedback?.ok) {
            true -> Matcha
            false -> Shu
            null -> Sumi
        },
        animationSpec = tween(250),
        label = "ink",
    )

    val elapsed = now / 1000
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Status bar: timer and tallies
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "%02d:%02d".format(elapsed / 60, elapsed % 60),
                fontFamily = Serif, fontSize = 22.sp, color = Sumi, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(10.dp))
            Text(mode.jp, fontFamily = Serif, fontSize = 15.sp, color = Shu)
            Spacer(Modifier.weight(1f))
            Tally("○", correct, Matcha)
            Spacer(Modifier.width(10.dp))
            Tally("×", wrong, Shu)
        }
        Spacer(Modifier.height(10.dp))
        DeckProgressBar(progress)

        // The character inside an ensō. It takes whatever height is left, so the
        // text field and buttons keep their full size when the keyboard is open.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = minOf(260.dp, maxHeight - 8.dp, maxWidth * 0.8f).coerceAtLeast(80.dp)
            val scale = side / 260.dp
            Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                Enso(inkColor, Modifier.fillMaxSize())
                AnimatedContent(
                    targetState = current,
                    transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.85f)) togetherWith fadeOut(tween(150)) },
                    label = "kana",
                ) { k ->
                    Text(k.char, fontFamily = Serif, fontSize = (120 * scale).sp, color = inkColor, lineHeight = (130 * scale).sp)
                }
            }
        }

        // Feedback line (fixed height so nothing jumps)
        Box(Modifier.height(64.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val f = feedback
            if (f != null) {
                if (f.ok) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "✔️ Correct",
                            fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Matcha,
                        )
                        if (f.slow) {
                            Text(
                                "%.1f s · a little slow, it will come back".format(f.seconds),
                                fontFamily = Serif, fontSize = 14.sp, color = SumiSoft,
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "❌ Wrong",
                            fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Shu,
                        )
                        Text(
                            "${f.kana.char} is “${f.kana.romaji}”",
                            fontFamily = Serif, fontSize = 16.sp, color = Sumi,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = answer,
            onValueChange = { v ->
                if (feedback == null) answer = v.filter { it.isLetter() }.lowercase().take(4)
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            singleLine = true,
            placeholder = { Text("Type the sound… (e.g. me)", color = SumiSoft.copy(alpha = 0.7f)) },
            textStyle = TextStyle(fontFamily = Serif, fontSize = 24.sp, textAlign = TextAlign.Center, color = Sumi),
            shape = RoundedCornerShape(6.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Shu,
                unfocusedBorderColor = Kin,
                cursorColor = Shu,
                focusedContainerColor = WashiLight,
                unfocusedContainerColor = WashiLight,
            ),
        )

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { stop() },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Sumi),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Sumi),
            ) {
                Text("止め  Stop", fontFamily = Serif, fontSize = 17.sp)
            }
            Button(
                onClick = { submit() },
                enabled = feedback == null && answer.isNotBlank(),
                modifier = Modifier.weight(1.4f).height(56.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Shu,
                    contentColor = WashiLight,
                    disabledContainerColor = Shu.copy(alpha = 0.35f),
                    disabledContentColor = WashiLight,
                ),
            ) {
                Text("OK", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 2.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun Tally(mark: String, count: Int, color: Color) {
    Row(
        Modifier
            .background(WashiLight, RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(mark, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        Text("$count", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Sumi)
    }
}

