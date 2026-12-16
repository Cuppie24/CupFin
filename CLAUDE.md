# CupFin

Personal expense tracker for Android, one user, Russian UI, amounts in Uzbek sum.

## Design

Design comes from the **Claude canvas artifact** https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 (read it
with the claude-artifacts tools). There is no design document in the repo; the decisions already built
live in the code. `design/canvas-snapshot/` is only a **sync baseline**: a byte-for-byte copy of the
canvas's own files (`project/…`) at the last sync, with the synced version id in its `README.md`.

**Canvas-to-app sync**, every time:
1. `list_files` on the canvas; note its live `version`. If it equals the version in
   `design/canvas-snapshot/README.md`, nothing changed: stop.
2. Fetch the canvas's own files (`read_file` with `paths`, never the `of_type` files) and diff each
   against the snapshot (`git diff --no-index design/canvas-snapshot/project <fetched dir>`).
3. Change the app **only for what differs**. Anything in the canvas that already matched the snapshot is
   already built; don't re-port it.
4. Replace the snapshot files with the fetched ones and update the version id, date and hashes in its
   `README.md`. Commit that with the app change (or alone, as `docs:`, if the diff needed no app change).

The rules below came from the user over many rounds and hold for every new screen: change one only when
the user asks.

- **Colour**: every colour is a theme role (light and dark). Ink (black, near-white in dark) is the only
  accent: selected things are ink with onInk content. A category's colour shows only on its icon and on
  the ring; backgrounds stay grey. Delete is red; income is green and keeps its "+". Amounts: space
  between thousands, minus is U+2212.
- **Motion**: position, size, shape on spatial springs; colour and opacity on effects springs, never on
  the same spring as a size change; counting numbers on effects springs. Press shows at once, release
  springs back. Every animation can be interrupted and takes over the finger's velocity. Nothing still on
  screen may pop when an animation ends: whatever a layer covers fades with it. No blur.
- **Layers**: back closes the layer opened last; predictive back shrinks it by up to 5 % towards its
  anchor. Sheets and pages close by a swipe anywhere on them (touch slop tells a tap from a swipe), and
  every drag ends cleanly wherever the finger is let go. Dropdown-like controls open over the content,
  dim it, and an outside tap closes them without reaching what is under it.
- **Back returns to the source**: a page opened by a shortcut ("Изменить категории ›") slides over its
  source, which stays open as it was; Back uncovers it. The normal path (Настройки → tile) goes back to
  Настройки (the `ReturnTo` rule in `AppShell`).
- **Taps on rows**: a press is a tap only if the finger moved ≤ 10 px, no list scrolled under it and no
  swipe ended in the last 350 ms.
- **Toasts** (`ui/layer/Toast.kt`): one at a time, just above the tab bar. Shown when a form, sheet or
  dialog closes with a save or delete; not for changes the screen already shows in place, nor for an edit
  saved with no change. While the bar is out of view the toast takes its place, 24 dp above the
  navigation inset, and moves with the bar (`BottomBarCover`; never a hand-kept list of layers).
- **Copy**: the app never takes money, it records an expense: "Записали в расходы", never "Списано".
- **Rejected, don't bring back**: a pinned header; a fade-through tab transition; "connected button
  group" styling; the five-mode period picker; arrow buttons on calendars; a name or title for an
  operation (it has a category and a comment); live filtering while the filter sheet is open; a profile
  card or user name; a muted chart palette.
- **Still open**: reduced motion (system animation scale); if the scrolling header proves janky, ask
  whether pinning it is acceptable now.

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
- **Every version is a GitHub release, automatically.** The flow from change to release has no manual step:
  1. The change and its version bump land on `main` (a direct push, or a merged PR).
  2. That push touches `app/build.gradle.kts`, which starts `.github/workflows/release.yml`.
  3. The workflow reads `versionName`. If release `v<versionName>` already exists it stops; otherwise it
     builds the `release` APK, signs it with the `SIGNING_KEYSTORE` secret (base64 of
     `~/.android/debug.keystore`, the key every CupFin build is signed with) and publishes
     `CupFin-<versionName>.apk` as release `v<versionName>`, creating the tag itself.
  Don't push tags (the cloud sessions can't, and the workflow doesn't need them). To retry a failed build,
  use "Run workflow" on the Release workflow in Actions.
  The in-app updater (`update/Updater.kt`) reads the latest release. Never lose that key: an update signed
  with another one will not install over the app.

## Stack

Kotlin 2.5, AGP 9.5 (built-in Kotlin), Gradle 9.9, Compose BOM 2026.12, Material 3 Expressive,
Room 2.8 + KSP, compileSdk 37, minSdk 26. Font Manrope (`third_party/manrope`).

Gradle needs a JDK: on Windows use Android Studio's, e.g.
`$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`, then `.\gradlew assembleDebug`.

## Glossary

- **composer** («форма ввода»): the shared add form, `AddFormHost` (`ui/add/AddFormHost.kt`) and
  `FormContent` (`ui/add/AddForm.kt`) with `Keypad`, `QuickTileGrid` and `CategorySheet`, state in
  `AddFormState`. One component for every `FormMode`: `Transaction` (new expense), `Subscription` and
  `Template`. When the user says "composer" or «форма ввода», they mean this.

## Code layout (`app/src/main/java/com/cuppie/cupfin`)

- `data/`: models, categories and default limits, `FinanceStore` (single source of truth; one write channel
  so writes reach the DB in order), Room database in `data/db/`, `SampleData` (demo history).
- `domain/`: pure logic: period, home stats, history filters, subscriptions, number formatting. Amounts are
  `Long` hundredths of a sum (`domain/Amount.kt`: `money()` shows `1 250,50`, decimals only when not zero; the
  composer's four-column keypad has C (clear all), a tall backspace and "," on the right; the amount fields take "." or "," and two decimals; Room v6 multiplied old data by 100). Unit tests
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
- `widget/`: the two Glance home-screen widgets. The ring is drawn by `CategoryRing.kt`'s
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
hidden accounts (the eye in Счета: out of the balance, the statistics, История and the limits; "Баланс · 2 счёта · 1 скрыт" on Главная, Room v5);
Главная shows the total balance and the selected period's money in and out; monthly limits for any expense category.
Subscriptions record their charges on the charge date and notify (`notify/`, AlarmManager, no WorkManager).
Export and import of all data to a file (`backup/FileBackup.kt`; the `.cupfin` file is the SQLite database, shared with Drive). Экспорт в CSV: every operation as a `;`-separated table for reading and Excel, not for import (`backup/CsvExport.kt`, 0.17.0). Удалить все данные is the account's hold-to-delete sheet, held 3 s, with what the Drive copy can and can't save (`ui/settings/WipeAllSheet.kt`, 0.11.0; shared `components/HoldDelete.kt`). Шаблоны (`ui/templates/`): hold "+" for the last three, the "Все шаблоны" sheet, Настройки → Шаблоны with the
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
gestures (tile drag, tab swipe) on the phone.
