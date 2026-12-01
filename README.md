# Lexivandra WordCrossword

A calm word-puzzle journey for Android. Swipe across a circle of letters to
build words, fill an interlocking crossword, and travel from Kenya to Petra,
Kyoto, Cappadocia, the Andes and the Great Barrier Reef, collecting short facts
and a hidden phrase in each destination.

* Kotlin · Jetpack Compose · Material 3 · Gradle (Kotlin DSL)
* Application ID: `com.mobitech.lexivandrawordcrossword` · minSdk 26 · targetSdk 36
* Puzzles work fully offline. Free with Google AdMob ads; no accounts or in-app purchases.

## Features

* **Letter wheel** – drag across tiles in one gesture with a connecting line and
  live word preview; slide back onto the previous tile to undo a letter. Each
  tile counts once per word, so words with repeated letters need separate tiles.
* **Tap-to-select** – tap tiles one by one, then press **Submit word** (tap the
  last tile again to remove it). Tiles are also exposed to TalkBack as buttons.
* **Crossword grid** – found answers fill in, including shared crossing cells,
  with a brief highlight. Clear feedback for new words, repeats, invalid words
  and bonus words.
* **Shuffle** (free) and **Hint** (25 coins, cost shown on the button and in a
  confirmation dialog) which reveals the next hidden cell.
* **60 levels in six destinations** – wheels grow from 3 to 8 tiles; grids grow
  from 3×3 to 11×10; vocabulary moves from everyday words to less common ones.
* **Rewards** – coins for finishing a level (paid once, never on replays) and a
  bonus-word meter that pays 25 coins every 8 bonus words. Bonus words are
  credited once per level and tracked separately from crossword answers.
* **Hidden phrases** – each destination hides a short phrase whose letters are
  uncovered by completing puzzles 2, 4, 6, 8 and 10 (optional collection goal).
* **Facts & travel notes** on every completion page, plus a chapter fact when a
  destination is finished.
* **Vocabulary journal** with every discovered word, searchable, with original
  short definitions for all 500 crossword answers.
* **Saves** – progress, revealed cells, bonus words, coins, unlocks and settings
  are stored in one JSON document written atomically (temp file + fsync +
  rename). An unfinished puzzle is restored by **Continue** after the app is
  closed or the phone restarts.
* **Settings** – sound, haptics, hint confirmation, reduce motion.
* Original launcher icon, code-drawn destination artwork and synthesised sounds.

## Ads (Google AdMob)

* **Consent first:** Google's User Messaging Platform asks for consent where
  the law requires it. Ads start only once `canRequestAds()` allows it, and
  Settings shows **Ad privacy choices** where required.
* **Banner:** an anchored adaptive banner sits at the bottom of the Home,
  Journey, Completion, Journal, Settings and About screens. It is deliberately
  left off the puzzle screen, where it would sit next to the letter wheel and
  invite accidental taps.
* **Interstitial:** shown only when leaving a completion page. Never during the
  first 3 (tutorial) puzzles, at most once every 3 completed puzzles, and at
  least 2 minutes apart. Change these limits in `ads/AdsManager.kt`.
* **Test vs live IDs:** debug builds use Google's public test IDs; release
  builds use the live Lexivandra IDs (set in `app/build.gradle.kts`). Never tap
  live ads on your own phone; add it as a test device in AdMob if you test a
  release build.
* **Privacy policy:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md). Use its GitHub
  URL as the privacy policy link in Play Console.

## Project layout

```
app/    Android app (Compose UI, sound, haptics, asset loading)
core/   Pure Kotlin game engine – no Android dependencies, fully unit tested
          Json, Model, ContentLoader, GameRules, GameState/SaveCodec,
          Persistence (atomic saves), SelectionPath, PuzzleValidator
app/src/main/assets/content/   destinations, levels, glossary (JSON)
app/src/main/assets/words/     offline word list + licence
tools/  authoring helpers (word-list builder, crossword layout helper)
docs/   ADDING_CONTENT.md, RELEASE.md
```

## Requirements

* JDK 17 or newer (Android Studio's bundled JDK is fine)
* Android SDK with platform 35 (Android Studio installs it; or set `ANDROID_HOME`
  / create `local.properties` with `sdk.dir=/path/to/Android/sdk`)
* Internet access the first time, so Gradle can download the Android Gradle
  Plugin and libraries.

## Build the debug APK

```
git clone https://github.com/robertlangat/LexivandraWordCrossword.git
cd LexivandraWordCrossword
./gradlew assembleDebug
```

The APK is written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install it on a phone with USB debugging enabled:

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

or copy the file to the phone and open it (allow "install unknown apps" for
your file manager when prompted).

**No local setup?** Every push runs the GitHub Actions workflow in
`.github/workflows/android.yml`, which runs the tests and builds the debug APK.
Open the repository's **Actions** tab, pick the latest run, and download the
`lexivandra-debug-apk` artifact (a zip containing `app-debug.apk`).

The same workflow then boots an Android 14 emulator and runs
`ci/smoke_test.py`: it installs the APK, solves Kenya puzzle 1 once by swiping
and once with tap-to-select + Submit, checks the completion page, force-stops
and relaunches the app to confirm the save, and fails on any crash. Its
screenshots are uploaded as the `smoke-test-screenshots` artifact.

## Tests and puzzle validation

```
./gradlew :core:test              # all unit tests + bundled puzzle validation
./gradlew :core:validatePuzzles   # only the puzzle validator
```

The tests cover repeated-letter selection, backtracking, tap selection,
bonus-word validation and once-per-level crediting, bonus milestones, hint
spending (including insufficient coins and failed saves), one-time completion
rewards across replays and restarts, save-and-resume, corrupt-save recovery,
and the validator itself (it is checked against deliberately broken levels).
The bundled-puzzle test validates all 60 levels and also plays every level
through the real game rules to prove each one can be completed.

## Adding destinations and levels

See [docs/ADDING_CONTENT.md](docs/ADDING_CONTENT.md).

## Releasing to Google Play

See [docs/RELEASE.md](docs/RELEASE.md) for creating an upload key, providing it
through a git-ignored `keystore.properties` or environment variables, and
building a signed `app-release.aab` with `./gradlew bundleRelease`, or with
the **Release bundle** GitHub Actions workflow once the upload-key secrets are
set.

## Licences

Game code and content are original to this project. The bundled word list is
derived from SCOWL; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
