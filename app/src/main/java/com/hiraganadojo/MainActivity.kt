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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
        val vocabRepo = VocabularyRepo(applicationContext)
        V.current = vocabRepo.loadLocal()
        setContent {
            HiraganaDojoTheme { DojoApp(prefs, stores, vocabRepo) }
        }
    }
}

sealed interface Screen {
    data object Home : Screen
    data object Practice : Screen
    data object Vocabulary : Screen
    data object KanaChart : Screen
    data class Result(val session: Session, val isBest: Boolean) : Screen
}

@Composable
fun DojoApp(prefs: AppPrefs, stores: Map<Mode, HistoryStore>, vocabRepo: VocabularyRepo) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var mode by remember { mutableStateOf(prefs.mode) }
    var lastKanaMode by remember { mutableStateOf(prefs.kanaMode) }
    var direction by remember { mutableStateOf(prefs.direction) }
    var version by remember { mutableIntStateOf(0) } // bump to reload saved data
    val store = stores.getValue(mode)
    val history = remember(mode, version) { store.load() }
    // Kana progress belongs to the script, so the mixed mode reads both
    val kanaStoreFor = remember(stores) {
        { k: Kana -> if (k.char.first() in 'ァ'..'ヶ') stores.getValue(Mode.KATAKANA) else stores.getValue(Mode.HIRAGANA) }
    }
    val boxes = remember(mode, version) {
        if (mode == Mode.BOTH) stores.getValue(Mode.HIRAGANA).loadBoxes() + stores.getValue(Mode.KATAKANA).loadBoxes()
        else store.loadBoxes()
    }

    // Translation vocabulary: refreshed from GitHub once per app session
    var vocab by remember { mutableStateOf(V.current) }
    var vocabNote by remember { mutableStateOf<String?>(null) }
    var vocabChecked by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun refreshVocabulary() {
        if (vocabChecked) return
        checking = true
        val before = V.current
        val result = withTimeoutOrNull(6000) { vocabRepo.refresh() } ?: VocabularyRepo.Refresh.Offline
        vocabNote = when (result) {
            is VocabularyRepo.Refresh.Updated -> {
                val v = result.vocabulary
                val added = v.studied.filter { before.get(it.id) == null }
                V.current = v
                vocab = v
                when {
                    added.isNotEmpty() -> "✨ ${added.size} new: " + added.take(6).joinToString("、") { it.kana } + if (added.size > 6) "…" else ""
                    v.version != before.version -> "Vocabulary updated"
                    else -> "Up to date"
                }
            }
            VocabularyRepo.Refresh.Offline -> "Offline: using the saved word list"
            is VocabularyRepo.Refresh.Rejected -> "New words need an app update"
        }
        vocabChecked = true
        checking = false
    }

    LaunchedEffect(mode) { if (mode == Mode.CONVERSATION) refreshVocabulary() }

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
            val onFinish = { session: Session ->
                if (session.correct + session.wrong == 0) {
                    version++
                    screen = Screen.Home
                } else {
                    val previousBest = history.best()?.score ?: -1.0
                    store.add(session)
                    version++
                    screen = Screen.Result(session, session.finished && session.score > previousBest)
                }
            }
            when (s) {
                Screen.Home -> HomeScreen(
                    mode = mode,
                    lastKanaMode = lastKanaMode,
                    onModeChange = {
                        mode = it
                        prefs.mode = it
                        if (it.isKana) { lastKanaMode = it; prefs.kanaMode = it }
                    },
                    history = history,
                    boxes = boxes,
                    direction = direction,
                    onDirectionChange = { direction = it; prefs.direction = it },
                    vocab = vocab,
                    vocabNote = vocabNote,
                    checking = checking,
                    onStart = {
                        if (mode == Mode.CONVERSATION && !vocabChecked) {
                            scope.launch { refreshVocabulary(); screen = Screen.Practice }
                        } else {
                            screen = Screen.Practice
                        }
                    },
                    onClearHistory = { store.clear(); version++ },
                    onShowVocabulary = { screen = Screen.Vocabulary },
                    onShowKanaChart = { screen = Screen.KanaChart },
                )

                Screen.Practice -> if (mode.isKana) {
                    PracticeScreen(mode = mode, storeFor = kanaStoreFor, onFinish = onFinish)
                } else {
                    PhrasePracticeScreen(store = store, direction = direction, onFinish = onFinish)
                }

                Screen.KanaChart -> KanaChartScreen(
                    mode = mode,
                    hiraganaBoxes = stores.getValue(Mode.HIRAGANA).loadBoxes(),
                    katakanaBoxes = stores.getValue(Mode.KATAKANA).loadBoxes(),
                    onBack = { screen = Screen.Home },
                )

                Screen.Vocabulary -> VocabularyScreen(
                    vocab = vocab,
                    boxes = stores.getValue(Mode.CONVERSATION).loadBoxes(),
                    onBack = { screen = Screen.Home },
                )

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
