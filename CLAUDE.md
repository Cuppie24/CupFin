# CupFin

Personal expense tracker for Android, one user, Russian UI, amounts in Uzbek sum.

## Read first

- [docs/design/HANDOFF.md](docs/design/HANDOFF.md): every product, design and motion decision, with
  `[USER]` / `[ASSISTANT]` / `[REJECTED]` / `[OPEN]` markers. `[USER]` items don't change without asking;
  `[REJECTED]` items never come back.
- [docs/design/prototype-reference.dc.html](docs/design/prototype-reference.dc.html): the interactive
  prototype, source of truth for exact values, copy and logic. Read it as a spec; it doesn't run outside
  the design canvas it was made in.

## Working with the user

- Top priority: **animation smoothness and performance**. Warn before doing anything that costs
  performance, and say honestly when a requested animation would look excessive.
- Springs on the Expressive motion scheme everywhere (`ui/theme/Motion.kt`). Same component, same motion.
- Simplest control, shortest copy. Small, reversible changes.
- **Commit and push after every step** (standing request). Conventional commit prefixes (`feat(area):`,
  `perf:`, `docs:`). No Claude attribution in commits.
- **Bump the version with every change that ships an APK** (standing request, `app/build.gradle.kts`):
  `versionCode` +1; `versionName` is semver: a `feat` raises the minor (0.2.0 → 0.3.0), a `fix`/`perf`
  the patch (0.2.0 → 0.2.1). Docs-only commits leave it. Send the APK in chat after each change.
- **Every version is a GitHub release**: after the bump commit is pushed, push the tag `v<versionName>`;
  `.github/workflows/release.yml` builds the `release` APK, signs it with the `SIGNING_KEYSTORE` secret
  (base64 of `~/.android/debug.keystore`, the key every CupFin build is signed with) and publishes it.
  The in-app updater (`update/Updater.kt`) reads the latest release. Never lose that key: an update signed
  with another one will not install over the app.

## Stack

Kotlin 2.5, AGP 9.5 (built-in Kotlin), Gradle 9.9, Compose BOM 2026.12, Material 3 Expressive,
Room 2.8 + KSP, compileSdk 37, minSdk 26. Font Manrope (`third_party/manrope`).

Gradle needs a JDK: on Windows use Android Studio's, e.g.
`$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`, then `.\gradlew assembleDebug`.

## Code layout (`app/src/main/java/com/cuppie/cupfin`)

- `data/`: models, categories and default limits, `FinanceStore` (single source of truth; one write channel
  so writes reach the DB in order), Room database in `data/db/`, `SampleData` (demo history).
- `domain/`: pure logic: period, home stats, history filters, subscriptions, number formatting. Unit tests
  in `app/src/test`.
- `ui/`: `shell/` (tab bar, shared header, tab transitions), `home/`, `history/`, `subscriptions/`, `add/`
  (container-transform form, keypad, calendar), `settings/` (settings and monthly limits pages),
  `theme/` (colours, type, `Springs`, `Glyphs`), plus two shared packages:
  - `layer/`: everything that opens over a screen. `Layer.kt` has the building blocks (`Reveal` springs,
    `Scrim`, `consumeTaps`, `backShrink`); then `BackGesture`, `BottomSheet`, `ConfirmDialog`,
    `DropdownOverlay`, `SlidePage`. Every layer registers `BackGesture` only while open, so the one
    opened last takes back first. New sheets go on `BottomSheet`, new floating layers on `Reveal` + `Scrim`.
    Every `SlidePage` and `BottomSheet` reports how far it hides the bottom bar (`BottomBarCover`); the toast
    follows that, so never hand it a list of layers. A hand-built layer that hides the bar calls `HidesBottomBar`.
    Shadows use `castShadow` inside the element's own `graphicsLayer`, never `Modifier.shadow` under a
    fading layer (the fade's off-screen buffer cuts the shadow off at a square edge).
  - `components/`: reusable controls (`PillButton`, `CircleButton`, `RoundIconButton`, `TextInput`,
    `SegmentedSwitch`, `Toggle`, `CategoryToggleTile`, `TransactionRow`, `Calendar` pager and grid).
    Use these before hand-building a button or field.
- `widget/`: the two Glance home-screen widgets (HANDOFF §8.7). The ring is drawn by `CategoryRing.kt`'s
  shared `drawRingSegments` into a bitmap (`WidgetArt`, rims cut out with `BlendMode.Clear`). `Widgets.kt`
  refreshes them only while the app is off screen; taps go through `WidgetLinks` to `MainActivity.openFrom`.
  WorkManager (Glance needs it) starts on demand: its startup initializer is removed in the manifest.
- `CupFinApp` owns the store and starts loading in `onCreate`; `MainActivity` holds the first frame until
  data is loaded.
- Demo data: `BuildConfig.DEMO_DATA`, true for every build type except `release` (release starts empty;
  R8 strips `SampleData`).

## Performance tooling

- `baselineprofile/` module: `BaselineProfileGenerator` (startup + everyday journey) and
  `StartupBenchmark`. Profiles live in `app/src/release/generated/baselineProfiles` and are committed.
  - Regenerate after big UI changes (Android 13+ device or emulator): `.\gradlew :app:generateBaselineProfile`
  - Measure: `.\gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest`
  - Both **uninstall the app** from the device when they finish.
- To judge smoothness install `.\gradlew :app:installBenchmarkRelease` (optimised, with demo data). Debug
  builds stutter by design. Emulator frame times are not representative; use a real phone.
- UiAutomator journeys: sleep ~1.2 s after each swipe; a tap during a Compose fling only stops the list.
- Widgets: `adb shell am force-stop` cancels the app's PendingIntents, so widget taps then do nothing until
  the widget is redrawn (looks like a bug, isn't). To test a cold start use `adb shell "am crash com.cuppie.cupfin; input tap X Y"`.

## Status

**Done:** app shell and tab transitions; Главная (total, budget line, category ring, recent transactions);
История with filters; add form; Подписки with add/edit/delete; Настройки and Месячные лимиты;
Room persistence; home-screen widgets (month ring, templates); baseline and startup profiles (emulator: cold start 628 → 539 ms); tab pages kept alive
(`ui/shell/TabPages.kt`); back through layers and a loop-free tab history, with predictive back everywhere
(`ui/layer/BackGesture.kt`); swipe between tabs; category colours and an editable catalogue (Категории,
Room v2); filter bottom sheet with chips; transaction details sheet with edit, delete and comment;
quick-category edit mode (`ui/add/QuickTileEditor.kt`); swipe-anywhere sheets (`ui/layer/BottomSheet.kt`);
full-width settings pages with swipe back and the gear morph; calendar pager; dollar app icon;
Вход по биометрии (`ui/lock/`: platform BiometricPrompt with PIN fallback, no extra library). Счета tab (`ui/accounts/`): accounts with balances, the account sheet
(icon, main switch, balance fix), transfers, delete or merge an account, the account picker in both forms;
Главная shows the total balance and the selected period's money in and out; monthly limits for any expense category.
Subscriptions record their charges on the charge date and notify (`notify/`, AlarmManager, no WorkManager).
Export and import of all data to a file (`backup/FileBackup.kt`). Шаблоны (`ui/templates/`): hold "+" for the last three, the "Все шаблоны" sheet, Настройки → Шаблоны with the
template form; Настройки has Категории and Шаблоны tiles; "Изменить категории ›" / "Изменить шаблоны ›" shortcuts
whose Back returns to the source (the `ReturnTo` rule in `AppShell`).

The overdraw and off-screen-layer fixes (phone trace): over-budget frames 19 % → 11 %, layer flushes
685 ms → 45 ms over the same journey.

**Measured on the user's phone** (Redmi Note 12, Snapdragon 685, 120 Hz, HyperOS / Android 15), benchmark
build: cold start ≈ 530 ms (debug: 2.7 s); about 3 % janky frames in everyday use, mostly "slow issue draw
commands". The phone is reached over wireless debugging; it blocks `adb shell input` and UiAutomator until
"USB debugging (Security settings)" is turned on.

**Not done:** finding the remaining hitches; regenerating the baseline profile for the new shell code;
persisting the two notification switches; reduced motion (system animation scale); checking the new
gestures (tile drag, tab swipe) on the phone; plus the `[OPEN]` items in HANDOFF §14.
