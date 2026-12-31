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

// ───────────────────────────── Result ─────────────────────────────

@Composable
fun ResultScreen(
    mode: Mode,
    session: Session,
    isBest: Boolean,
    onAgain: () -> Unit,
    onHome: () -> Unit,
) {
    BackHandler { onHome() }
    val rank = session.rankIn(mode)
    val next = Ranks.next(rank)
    val secs = session.durationMs / 1000

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Text("結果", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = 6.sp)
        Text("RESULT · ${mode.title.uppercase()}", fontFamily = Serif, color = Shu, fontSize = 13.sp, letterSpacing = 6.sp)
        Spacer(Modifier.height(10.dp))
        Ornament(Modifier.padding(horizontal = 40.dp))
        Spacer(Modifier.height(28.dp))

        Hanko(rank.kanji, 120.dp)
        Spacer(Modifier.height(16.dp))
        Text(rank.name, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp)
        Text(rank.meaning, color = SumiSoft, fontSize = 16.sp)
        if (!session.finished) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (mode == Mode.CONVERSATION) "Unfinished · ${session.wordsCleared} of ${session.deckSize} words cleared"
                else "Unfinished · ${session.cleared} of ${session.deckSize} cards cleared",
                color = SumiSoft, fontFamily = Serif, fontSize = 15.sp, textAlign = TextAlign.Center,
            )
            Text("Unfinished decks don't count for your best rank.", color = SumiSoft, fontSize = 12.sp, textAlign = TextAlign.Center)
        } else {
            Spacer(Modifier.height(10.dp))
            Text(
                if (mode == Mode.CONVERSATION) "✓ All ${session.deckSize} words cleared" else "✓ Deck complete · ${session.deckSize} cards",
                color = Matcha, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp,
            )
        }
        if (isBest) {
            Spacer(Modifier.height(10.dp))
            Text(
                "★ New personal best ★",
                color = Kin, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            )
        }

        Spacer(Modifier.height(24.dp))
        Plaque(Modifier.fillMaxWidth()) {
            Stat(scoreLabel(mode), "%.1f".format(session.score), Shu)
            Stat("Correct", "${session.correct}", Matcha)
            Stat("Wrong", "${session.wrong}", Shu)
            Stat("Accuracy", "%.0f%%".format(session.accuracy * 100), Sumi)
            Stat("Time", "%d:%02d".format(secs / 60, secs % 60), Sumi)
            if (next != null) {
                Spacer(Modifier.height(8.dp))
                Ornament()
                Spacer(Modifier.height(8.dp))
                Text(
                    "%.1f more per minute to reach %s %s".format(next.minScore * mode.rankFactor - session.score, next.kanji, next.name),
                    color = SumiSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onAgain,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Shu, contentColor = WashiLight),
        ) { Text("もう一度  Again", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Sumi),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sumi),
        ) { Text("道場へ  Home", fontFamily = Serif, fontSize = 17.sp) }
        Spacer(Modifier.height(90.dp))
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SumiSoft, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = color, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    }
}
