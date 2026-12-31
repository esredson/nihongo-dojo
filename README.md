# 日本語道場 Nihongo Dojo

A small Android app for practising hiragana, katakana and basic conversation, with an ancient Japanese look:
washi paper, sumi ink, a vermilion torii icon, seigaiha waves, an ensō brush
circle around each character, and red hanko seals for your rank.

## Modes

Practice works like a deck of cards: every item once, and the session ends when
the deck is cleared (a thin bar shows progress). A missed card goes back 3 cards
ahead and needs two correct answers; a correct but slow card goes back once. The
deck never grows, the bar just stalls. Ranks come from cards cleared per minute;
stopping early saves an unfinished session that doesn't count for your best rank.

Each mode has its own history, ranks and flashcard progress.

- **あ Hiragana** and **ア Katakana**: read a character, type its sound.
- **訳 Translation**: translate generated phrases, Japanese → English or
  English → Japanese (or both, mixed). Type Japanese in rōmaji: each word turns
  into kana when you press space (loanwords like ラーメン come out in katakana).
  Phrases are built from a small vocabulary (`Phrases.kt`, object `V`) by
  templates: introductions, "this is…", "where is…?", time, ordering food,
  descriptions. Each word has a flashcard box: new words come first, then weak
  words appear more often. A missed phrase comes back after 3 cards. English answers accept
  synonyms, contractions, missing articles and small typos.

## How it works (kana modes)

1. Tap **始め Start**. A hiragana character appears.
2. Type its sound (`me`, `be`, `shi`…) and tap **OK** (or Enter on the keyboard).
   You get **✔️ Correct** or **❌ Wrong** (with the right answer).
3. Tap **止め Stop** to finish. You get a rank based on **correct answers per minute**.
   Sessions under 30 seconds count as 30 seconds.
4. Characters you have never answered come first, in random order, so you see all of
   them before any repeats. A missed character comes back after 3 other cards, and weak
   ones from earlier sessions are slipped in every few cards. Once you have seen them
   all, Leitner boxes take over: weak characters appear often, known ones less. Your weak characters are listed
   on the home screen under **復習 To review**.
5. Each result is saved on the phone and drawn as a chart on the home screen.

| Rank | Kanji | Correct / min |
|---|---|---|
| Minarai (Apprentice) | 見習 | 0+ |
| Ashigaru (Foot soldier) | 足軽 | 4+ |
| Samurai (Warrior) | 侍 | 8+ |
| Shihan (Master) | 師範 | 14+ |
| Daimyō (Feudal lord) | 大名 | 20+ |
| Shōgun (Supreme general) | 将軍 | 28+ |

Accepted alternatives: `si/shi`, `ti/chi`, `tu/tsu`, `hu/fu`, `zi/ji`, `o/wo`, `nn/n`, `di/du` for ぢ/づ.
A switch on the home screen adds the ゛/゜ characters (が, ぱ…).

## Build without a computer (GitHub Actions)

Every push to `main` runs `.github/workflows/build.yml`, which builds the app and
publishes **HiraganaDojo.apk** under the repository's **Releases**.

1. On your phone, open the repo → **Releases** → newest build → tap `HiraganaDojo.apk`.
2. Open the downloaded file. Android will ask you to allow installs from your
   browser ("Install unknown apps") the first time. Allow it, then install.
3. Play Protect may warn that the app is from an unknown developer. Choose
   *Install anyway*.

The repo includes a fixed debug signing key (`app/debug.keystore`), so new builds
install over old ones **without** erasing your history. It's a public debug key —
fine for personal use, not for publishing on the Play Store.

## Build with a computer

Open the folder in Android Studio and press Run, or run `gradle assembleDebug`
(Gradle 8.11+, JDK 17).

## Tech

Kotlin · Jetpack Compose · Material 3 · minSdk 26 (Android 8.0) · no internet permission.
