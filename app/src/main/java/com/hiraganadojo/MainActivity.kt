package com.hiraganadojo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT,
            ),
        )
        val prefs = AppPrefs(applicationContext)
        val stores = Mode.entries.associateWith { HistoryStore(applicationContext, it) }
        setContent {
            HiraganaDojoTheme { DojoApp(prefs, stores) }
        }
    }
}

sealed interface Screen {
    data object Home : Screen
    data object Practice : Screen
    data class Result(val session: Session, val isBest: Boolean) : Screen
}

@Composable
fun DojoApp(prefs: AppPrefs, stores: Map<Mode, HistoryStore>) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var mode by remember { mutableStateOf(prefs.mode) }
    var direction by remember { mutableStateOf(prefs.direction) }
    var version by remember { mutableIntStateOf(0) } // bump to reload saved data
    val store = stores.getValue(mode)
    val history = remember(mode, version) { store.load() }
    val boxes = remember(mode, version) { store.loadBoxes() }
    var includeVoiced by remember(mode) { mutableStateOf(store.includeVoiced) }

    Box(Modifier.fillMaxSize().washiBackground()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .align(Alignment.BottomCenter)
                .seigaiha(lineColor = Ai.copy(alpha = 0.16f), fillColor = WashiDeep)
        )

        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen",
            modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding(),
        ) { s ->
            val onStop = { correct: Int, wrong: Int, durationMs: Long ->
                if (correct + wrong == 0) {
                    version++
                    screen = Screen.Home
                } else {
                    val session = Session(System.currentTimeMillis(), correct, wrong, durationMs)
                    val previousBest = history.maxOfOrNull { it.score } ?: -1.0
                    store.add(session)
                    version++
                    screen = Screen.Result(session, session.score > previousBest)
                }
            }
            when (s) {
                Screen.Home -> HomeScreen(
                    mode = mode,
                    onModeChange = { mode = it; prefs.mode = it },
                    history = history,
                    boxes = boxes,
                    includeVoiced = includeVoiced,
                    onToggleVoiced = { includeVoiced = it; store.includeVoiced = it },
                    direction = direction,
                    onDirectionChange = { direction = it; prefs.direction = it },
                    onStart = { screen = Screen.Practice },
                    onClearHistory = { store.clear(); version++ },
                )

                Screen.Practice -> if (mode.isKana) {
                    PracticeScreen(mode = mode, store = store, includeVoiced = includeVoiced, onStop = onStop)
                } else {
                    PhrasePracticeScreen(store = store, direction = direction, onStop = onStop)
                }

                is Screen.Result -> ResultScreen(
                    mode = mode,
                    session = s.session,
                    isBest = s.isBest,
                    onAgain = { screen = Screen.Practice },
                    onHome = { screen = Screen.Home },
                )
            }
        }
    }
}
