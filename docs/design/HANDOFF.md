# Expense tracker — design handoff for Claude Code

This document records every product, design and motion decision made while prototyping the app, so you can build it without re-asking. It was written by the assistant that built the prototype with the user (Saidnazar).

**Files that come with it**

- `prototype-reference.dc.html` — the final interactive prototype (one file, ~2,100 lines). It is the source of truth for exact values, copy, layout numbers and logic. It runs only inside the design canvas it was made in (it depends on that host's runtime), so read it as a specification, do not try to run it.
- Live canvas with all artboards: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 (private to the user).

**How to read the status markers**

- **[USER]** — the user asked for this explicitly. Do not change it without asking.
- **[ASSISTANT]** — the assistant's choice; the user saw it and did not object. Reasonable to keep, fine to challenge.
- **[REJECTED]** — tried and explicitly reverted or declined by the user. Do not reintroduce.
- **[OPEN]** — undecided or not built. Ask before assuming.

**Sync status.** This revision folds in `APP-CHANGES.md` (what the Android app, CupFin, built after repo commit `4f564bf`): tab swiping, ring ordered by amount, the larger icon-badge threshold, predictive back, the edit-over-details close, the single trash icon and the app icon. Items marked **[APP]** exist in the app; where the prototype does not show them, that is said.

**One thing to know about verification.** The prototype's logic was tested headlessly (functions called directly in Node, values inspected). Almost nothing was verified visually by the assistant; the user was the one looking at the screen and reporting problems. Treat pixel values as intent, not as proven.

---

## 1. Product in one paragraph

A personal expense tracker for one user, Russian-language UI, currency Uzbek sum ("сум"). Three tabs: **Главная** (balance and an overview for a chosen period), **История** (transaction list with filters) and **Счета** (accounts and their balances). A "+" button adds a transaction. Settings open from a gear in the header; **Подписки** (recurring subscriptions) live inside Settings, next to Месячные лимиты and Категории. The user's two stated priorities, from the first message: **smoothness** and **design**.

- **Name and icon [USER] [APP]**: the app is **CupFin**. App icon: the user's dollar glyph (`dollar-icon-all-sizes.zip`), dark `#1b1b1f` on white, shipped as an adaptive icon with a monochrome layer for Android's themed icons.

## 2. Platform and stack

- **[OPEN]** The user never chose a platform. The assistant recommended **native Android: Kotlin + Jetpack Compose**, because (a) smoothness was the top criterion and (b) the chosen visual language, Material 3 Expressive, ships as Compose components. The user did not object and all later work assumed Android. Confirm before starting.
- If Compose: Material 3 Expressive components live in `androidx.compose.material3`; motion via `MaterialTheme.motionScheme`; shared-element/container transitions via `SharedTransitionLayout`; back gesture via Predictive Back. These API names are from the assistant's memory — verify against current docs.

## 3. Standing instructions from the user

- **[USER]** "Warn me about any decision of mine that worsens performance." Do this proactively, before implementing.
- **[USER]** "Tell me if I'm asking to animate something that will look excessive." Give an honest opinion on animation requests.
- **[USER]** Use **motion physics (springs)** for animation everywhere, on the **Expressive** scheme. The user noticed and objected twice when new elements were animated without it, and once when two instances of the same component animated differently. Same component ⇒ same motion, always.
- The user dislikes complicated components ("too complicated component") and wordy copy ("bad too long description"). Prefer the simplest control and the shortest text.
- The user reviews by looking and reacts quickly; several features were built and reverted within minutes. Keep changes small and reversible.

## 4. Visual language

### 4.1 Style
- **[USER]** Material 3 Expressive: large, readable elements; content grouped in rounded containers; pill and rounded-square shapes; floating bottom toolbar.
- **[ASSISTANT]** Font: **Manrope** (weights 500–800). Tabular numerals for all amounts.

### 4.2 Colour
- **[USER]** One accent colour for controls: **black** (`#1b1b1f`) — buttons, selected states, switches. No blue, no pastel category tiles.
- **[USER, later decision]** **Category colour is visible everywhere**: each category has a colour (one of fourteen: the original seven `#257de0 #f47230 #00b894 #f2a600 #ee7fac #008a17 #6a4ce2`, plus seven added [USER, 2026-12-09: "добавить больше цветов"] `#e53935 #00a5c8 #8d6e63 #7cb342 #c2185b #3949ab #9e9d24`; the editor shows them as two rows of seven) and its **icon is drawn in that colour** wherever the category appears — form tiles, the "Все категории" sheet, History rows, the details sheet, filter chips, limits, subscriptions, Главная's recent transactions — and the home ring and its legend take their segment colours from the categories. Only the icon is coloured: backgrounds stay grey, text stays dark, and a **selected tile/chip is still black with a white icon**. The user was told this makes the app busier and chose it over "ring only" and "no colours".
- Neutrals in use **[ASSISTANT]**: page ground `#f3f3f9`; card surface `#ffffff`; tonal container `#e3e2ea`; stronger tonal `#d2d1da`; track `#ececf2` / `#dcdbe6`; secondary text `#5c5d68`; tertiary `#45464f`; disabled/handle `#a9aab5`.
- Active/selected states are **black fill with white content** (grey-on-grey was unreadable after the accent change).
- Exceptions to "black only":
  - **[USER]** The **category ring** on Главная is in colour (seven colours, §8.3). Colour appears nowhere else for categories; category icons elsewhere are black on grey.
  - **[USER]** **Delete** is red: icon `#b3261e`; destructive button fill `#b3261e` with white text.
  - **[USER, then removed]** A green "less than previous period" line existed on the Statistics page; that page was replaced, so it is gone. If a comparison line returns, the user wanted it green (`#17753a`) when spending is lower.
- **[REJECTED]** A muted/earthy palette for the charts ("naah, revert").
- **Dark theme [USER: roadmap 7, 2026-12-08; palette ASSISTANT]**. Every colour is a **role**, and light/dark are two values of the same roles. The prototype sets them as CSS variables on the app root; native: one `ColorScheme`-like object.

  | Role | Light | Dark | Used for |
  |---|---|---|---|
  | ink | `#1b1b1f` | `#e9e8f2` | text **and the accent fill** (black buttons, selected chips/rows, switches on, the black cards) |
  | onInk | `#ffffff` | `#16161a` | text/icons on the accent |
  | onInk2 | `#e3e2ea` | `#45464f` | secondary text on a selected (accent) row |
  | surface | `#ffffff` | `#1f1f25` | cards, sheets, dialogs, banner |
  | bg | `#f3f3f9` | `#111115` | page; inputs inside sheets |
  | s2 | `#e3e2ea` | `#2d2d35` | tonal containers: fields, unselected chips, nav bar, category tile backs |
  | ink2 / ink3 | `#5c5d68` / `#45464f` | `#a3a4b1` / `#c3c4cf` | secondary / tertiary text |
  | line | `#a9aab5` | `#5e5f6b` | handles, dashed outlines, chevrons |
  | track, knob | `#d2d1da`, `#ffffff` | `#45454e`, `#16161a` | switch off-track, switch thumb |
  | ece, dcd | `#ececf2`, `#dcdbe6` | `#2a2a31`, `#3a3a43` | progress tracks, empty in/out bar |
  | red, green | `#b3261e`, `#0b7a32` | `#ffb4ab`, `#78dc94` | delete/negative, income/positive |
  | onInkRed, onInkGreen | `#ff9b93`, `#7ee2a0` | `#b3261e`, `#0b7a32` | red/green text on a selected (accent) row |
  | wk | `#cc3d33` | `#ff8a80` | weekend day numbers |
  | warnBg / warnInk / holdBg | `#fbe9e7` / `#8c1d18` / `#f4c7c3` | `#3a1b19` / `#ffdad6` / `#5a2622` | red alert box, hold-to-delete button |
  | scrim | `#1b1b1f` | `#000000` | dimming behind sheets and dialogs (same opacities) |

  - **"Black is the only accent" becomes "ink is the only accent"**: in dark theme the accent is the near-white ink, so selected things are light with dark content. Category colours (ring, icons) are the same in both themes.
  - Shadows keep their light-theme values; in dark they are barely visible, which is intended.

### 4.3 Shape and size
- Design frame 390×844. Corner radii: cards 28–32, pills = half height, small tiles 14–20, screen/expanded container 40.
- Touch targets ≥ 44 px.
- **Top inset:** the prototype reserves a fixed 56 px for the status bar. **[ASSISTANT]** In the real app use the system inset (`WindowInsets`), not a constant. The user asked why the gap exists and accepted the explanation.
- **[REJECTED]** "Connected button group" styling (tiny gaps, small inner radii, large outer radii) on the keypad and calendar. The user asked for it, saw it, and reverted both.

### 4.4 Number formatting
- Thousands separated by a space: `1 640 000`. Minus is U+2212 `−`; income shows `+`.
- Headline total: ≥ 1 000 000 → millions with two decimals and "млн сум" (`5,38 млн сум`); ≥ 100 млн → one decimal (`181,5`); below a million → whole thousands and "тыс сум" (`981 тыс сум`). Decimal comma.

## 5. Motion

### 5.1 System
- **[USER]** Material 3 **motion physics**, **Expressive** scheme as the base. The prototype had an Expressive/Standard switch for comparison; the user chose Expressive.
- Spring values used in the prototype (stiffness, damping ratio; mass 1). **These are from the assistant's memory of the M3 tokens and were never checked against the documentation — verify them:**

| Use | Stiffness | Damping |
|---|---|---|
| Spatial, fast (small things: keys, switches, tab indicator, bars) | 800 | 0.6 |
| Spatial, default (sheets, panels, form expansion, page slides) | 380 | 0.8 |
| Spatial, slow (other slow values) | 200 | 0.8 |
| **Ring** (segment values and the opening sweep) **[USER: "make the ring animation slower"]** | 90 | 0.9 |
| Effects, fast (colour, opacity) | 1600 | 1.0 |
| Effects, slow (counting numbers, page cross-fades) | 800 | 1.0 |

- Rules that were established the hard way:
  - Position, size, shape → **spatial** springs (may overshoot).
  - Colour, opacity → **effects** springs (no overshoot), on a **separate** spring from any size change of the same element.
  - **Counting numbers use effects springs.** On spatial springs they visibly overshoot and come back.
  - **Press feedback:** pressed state appears instantly; release springs back. (A spring on press-in is invisible during fast typing.)
  - Animations must be interruptible and hand off gesture velocity to the spring (drag-to-dismiss, flicks).
  - Entrance: bars grow in staggered (≈45 ms apart; ≈28 ms when more than 8 bars).
- **[OPEN]** No reduced-motion handling exists. Add it (respect the system animation scale).

### 5.2 Transition patterns in use
- **Container transform** — "+" expands into the add form; a subscription row expands into its edit form (§11.4). Collapses back to the same origin.
- **Shared axis X** between tabs — **[USER]** horizontal, direction depends on which tab you came from: moving right, the new page enters from the right and the old leaves left; reverse when moving left. Travel ≈72 px with cross-fade (not a full-width swipe). Jumping two tabs goes straight there. **[REJECTED]** the earlier fade-and-scale ("fade through") tab transition.
- **Swipe between tabs [USER] [APP + prototype]**: a horizontal swipe anywhere on a tab page goes to the neighbouring tab (nothing on the tab pages scrolls sideways, so nothing conflicts). **The pages simply move with the finger, full width — current page and neighbour side by side, no fade or scale** ("on manual tab swipe just swipe pages, don't use appearing animation"). Release past 22% of the width, or a flick faster than 500 dp/s, completes the move on the spatial spring carrying the finger's speed; otherwise both pages spring back. On the first and last tab, pulling outward rubber-bands (the page moves at 20% of the finger; the prototype uses 25%). The tab bar's indicator moves when the swipe completes. **Tapping a tab is unchanged**: shared axis X, 72 px travel with cross-fade. Swiping is ignored while any overlay, sheet, the form or Settings is open.
- **Predictive back on every layer; the layer opened last closes first [USER bug report] [APP only — the web prototype has no system back gesture]**:
  - Every layer answers the back gesture the same way: while the edge swipe is held it shrinks by up to 5% towards where it is anchored; release closes it; cancelling springs it back.
  - Layers and anchors: bottom sheets (details, filter, category editor, "Все категории") shrink towards the bottom edge; the form's date calendar towards its top-right corner; the comment field; quick-tile edit mode (the tiles shrink over the scrim); confirm dialogs; the period dropdown (by 10%, towards its top); sub-pages; the add form itself.
  - **Back closes only the layer opened last.** Настройки → Категории → editor sheet: back closes the sheet, not the page. In the add form, back closes the calendar, "Все категории", the comment field or tile edit mode first, and only then the form.
  - **[ASSISTANT, app]** "Все категории" is the same sheet component as every other sheet; the only difference is that it adds no scrim of its own, because the form is already behind it. A tap on the strip above it closes it, like a tap outside any sheet.
  - **[USER] Auto height**: the "Все категории" sheet is as tall as its content (title, search, grid, "Изменить категории ›"), anchored to the bottom, at most 756 px; the grid scrolls past 520 px. While searching, the grid keeps the height of the full list so the sheet does not jump as tiles are filtered out.
  - **[USER]** While "Все категории" is open, the **"×" FAB is hidden** (it fades out as the sheet rises). The sheet closes by swiping down or tapping the dimmed form above it (scrim 0.3).
- **Nothing still on screen may pop when an animation ends [USER bug report]**: anything a layer covers fades with that layer. Case that prompted it: История → row → Изменить → form; on close the form collapses back into "Изменить" and the form's X (the "+" turned grey X) **fades out together with the form**, because the details sheet covers the "+" button's spot; opening from "Изменить", the X fades in with the form. Before, it turned back into the black "+" on top of the sheet and vanished in one frame.
- **Back returns to where you came from — global rule [USER, 2026-12-08: "this should be the global rule for the future pages and sources too"]**: when a page is opened through a **shortcut from somewhere else** (e.g. "Изменить категории ›" in the form's "Все категории" sheet, "Изменить шаблоны ›" in the "Все шаблоны" sheet), Back — the arrow, swipe right or the system back gesture — returns **to that source, in the state it was left** (the form with its draft, the same edit target, and the sheet reopened on top), **not** to the parent page in the hierarchy (Настройки). Settings close together with the page in one slide. Opening the same page the normal way (Настройки → tile) keeps the normal Back to Настройки. Native: navigate with the source on the back stack (Compose Navigation: `navigate(route)` from the source; don't `popUpTo` Настройки), and restore the sheet from saved state.
- **Back-arrow direction [USER]**: only the **root Настройки** back button (the gear that turned into an arrow) points **right** — the page leaves to the right. **Every page inside Настройки** (Месячные лимиты, Подписки, Категории, Шаблоны) has a back button pointing **left**.
- **Sub-screens** (Настройки, Месячные лимиты) **[USER]**: the page slides in from the right edge across the full width and leaves the same way — **a pure slide, no fade**. **[REJECTED]** the earlier short 72 px slide with fade ("disappearing"). **[USER]** Swiping right anywhere on the page goes back (the page follows the finger; release past ~120 px or faster than ~700 px/s closes, otherwise it springs back). The back button plays the same slide. On Месячные лимиты a swipe returns to Настройки only.
- **Gear → back button [USER]**: opening Настройки, the header's gear button itself travels from the top-right to the back-button position at the top-left and its icon turns into the back arrow: the two icons cross-fade while turning together through 180°. **[USER]** The back arrow **points right, not left**, because these pages close by sliding to the right; the same right-pointing arrow is used on Месячные лимиты and Категории. It is one shared element driven by the same progress as the page slide, so it also follows the finger during the swipe-back and reverses on close. The settings page has no separate back button of its own.
- **Bottom bar hidden in Настройки [USER]**: the navigation bar (tabs) and the "+" button (FAB) are not visible on the settings page or its sub-screens. They slide down off-screen with the same progress as the page and come back on close. **[REJECTED]** the earlier "bottom bar stays visible".
- **Swipe-to-dismiss rule [USER]**: bottom sheets and sub-screens are dismissed by swiping **anywhere on them**, not only on a handle or header — the "Ещё" category sheet closes on swipe down, pages on swipe right. The app must **tell taps from swipes over buttons**: a touch that moves less than the platform touch slop (~8 dp on Android; use the system value, do not hard-code) is a tap and the control under it fires; once it moves further along the dismiss axis the container takes the gesture and the control must **not** fire on release. Movement mostly along the other axis (vertical scroll on a page, horizontal on the sheet) is left alone. If the sheet's list is scrolled, a downward drag scrolls it first and dismisses only from the top (standard nested-scroll bottom sheet). Use the platform's gesture arena / nested scroll for this rather than the prototype's hand-written recogniser.
- **Weekends in red [USER: "highlight holidays with light red so it's easier to navigate"]**: in both calendars Saturday and Sunday — the "Сб"/"Вс" column labels and the day numbers — are **red `#cc3d33` [USER: tried a lighter `#e5857c`, then asked for this one back — "previous red was good"]**; a selected day stays white on black. **[ASSISTANT interpretation — confirm]** "holidays" was read as weekends; public holidays are not marked.
- **Calendars swipe between months [USER]**: both calendars — the one in the period picker ("Свой период") and the date calendar in the add form — change month on a horizontal swipe over the day grid: swipe right for the previous month, left for the next (never past the current month). **[USER]** The previous/next **arrow buttons are removed as redundant**; the header shows only the month name, and the swipe also works on that header. **[ASSISTANT caution]** swiping is then the only way to change month — keep an accessible alternative for screen-reader and switch users in the real app (e.g. accessibility actions on the month title). The day under the finger must not be selected by the swipe. **[USER]** With the buttons gone the header row is **compact** (28 px: just the month name). **[USER]** The calendar is a **pager that follows the finger**: while dragging, the day grid moves with the finger and the **neighbouring month is visible beside it**; releasing past about a fifth of the width, or with a flick, completes the turn on a spring that carries the finger's velocity, otherwise it springs back. At the current month, pulling toward the future rubber-bands. The window's height animates to the new month's number of weeks. **[REJECTED]** an animation that only starts after release (the new month sliding in by itself).
- **Every drag must end cleanly wherever the finger is released [USER bug report: "if I release outside the calendar it's stuck"]**: sheets, pages, the calendar pager and tile dragging all finish their gesture (complete or spring back) even when the release happens outside the element. Platform gesture recognisers do this for you; do not hand-roll it the way the prototype had to.
- **Overlays** (period list, form calendar; the History filter is now a bottom sheet with the same scrim rules): open above content, **darken the background (~40% black)**, **close on outside tap, and that tap must not trigger what is underneath**. **[USER]** asked for exactly this three times, each time replacing a version that pushed content down. Default to this for any dropdown-like control.
- **Dialogs:** scrim ~50%, card fades in and scales 0.9 → 1 on a fast spatial spring.

### 5.3 Performance notes already given to the user
- Darkening scrims are a single layer changing opacity — cheap. **Blur was deliberately avoided** as expensive on low-end Android.
- The **category ring** is the heaviest animation: geometry is recomputed per frame for ~0.5 s on open, period change and save. If it stutters, animate only the clockwise reveal and switch proportions without animation.
- The shared header follows page scroll by moving one element per scroll event (§7). A pinned header would be cheaper.
- History must be a lazily loaded list; the prototype renders 40 rows at a time for this reason.

- **Tap vs swipe [USER bug report: "sometimes when i'm swiping it triggers open row detail"]**: a press counts as a tap only if the finger moved **≤ 10 px** in total during the press, **no list scrolled under it** while it was down, and no swipe ended in the last 350 ms. Otherwise the release opens nothing. Applies to every tappable row (История rows, period rows, legend rows, account rows, settings rows). On Android Compose this is what `detectTapGestures` + touch slop + scroll-consumption give you by default; do not hand-roll `onClick` on rows inside swipeable pagers without it.

### 5.4 Toasts
- **[USER, 2026-12-09: "after operation create show success toast … add toast notification to all kind of operations when you decide it's appropriate"]** One toast at a time (`ui/layer/Toast.kt`, `vm.toasts`): a dark pill (accent colour, white 15 px text) with a 36 dp round badge, a green check for a save or a red bin for a delete. It sits just above the floating tab bar, where Material puts snackbars; at the top it covered the period pill and the gear.
- Motion: rises in from below on the spatial spring (with its small overshoot), scaling up from 90 %, while it fades in on the effects spring; stays 2.2 s, then sinks away the same way. A tap dismisses it. A new toast while one is shown swaps the text with a quick 94 % → 100 % pop on the fast spatial spring.
- **[ASSISTANT]** Which actions show one: whatever closes a form, sheet or dialog. Операция: "Расход добавлен" / "Доход добавлен", "Операция изменена", "Операция удалена"; "Перевод выполнен", "Перевод удалён"; Подписка, Шаблон, Категория: добавлена/изменена/удалена; "Лимит добавлен", "Лимит удалён"; Счёт: "Счёт добавлен", "Счёт сохранён", "Счёт удалён", "Счёт перенесён в «…»"; "Все данные удалены"; "Файл сохранён" after an export. No toast for changes the screen already shows in place: pausing a subscription, the limit steppers, filters, the ring. **[USER, 2026-12-09]** An edit saved without any change shows no toast (operation, subscription, template, category, account).

## 6. App structure and navigation

- **Bottom bar [USER-approved variant "B"]:** a floating pill with **three** tab icons (276 px wide) on the left, and a separate rounded-square "+" button (72 px, radius 24) on the right. The active tab has a black indicator pill that slides between icons on a fast spring and stretches slightly while moving; the active icon is white.
- **Tabs [USER]:** 1 Главная (home icon), 2 История (clock with back-arrow), **3 Счета (wallet icon) [USER, 2026-12-08]**. Earlier the third tab was Подписки; it was moved into Settings (§11, §12), and the third slot is now Счета. Swiping between tabs rubber-bands at Счета.
- History of the third tab, so you do not repeat it: Budgets → **[REJECTED]** → Settings → **[REJECTED]** ("it was a bad idea") → Subscriptions → **removed**: subscriptions are a Settings page now, and there is no third tab. Do not bring one back without asking.
- History of the second tab: Statistics → **[REJECTED]** ("the home page is already statistics") → **История [USER]**.
- **"+" always adds a transaction.** (It used to add a subscription when on the Подписки tab; that tab is gone.) New subscriptions are added with the small "+" on the Подписки page in Settings.

## 7. Shared header

- **[USER]** One header row shared by Главная and История: **period pill on the left, settings gear on the right**.
- **[USER]** The row **stays in place during the tab switch** (it is not part of the sliding pages).
- **[USER]** The right-hand control is a **gear icon** (light grey round button), not a profile avatar. It opens Настройки as a **full page** (§12). History: avatar circle → avatar opening a context menu **[REJECTED]** → gear opening a full page.
- On Подписки the period pill is hidden (the page has no period); the gear remains. That page shows its own title "Подписки" on the left.
- **[REJECTED]** A sticky/pinned header ("revert sticky bar"). The header **scrolls away with the page**. Because it is now a shared element above the pages, the prototype moves it by the active page's scroll offset. **[OPEN]** If this proves janky, ask the user whether pinning is now acceptable — the assistant suggested it and got no answer.
- The gear rotates ~60° on a spring when settings open.

## 8. Главная (home)

Layout order **[USER]**: big total and budget line → category ring → recent transactions. The page scrolls. **[USER, 2026-12-09]** the bar chart was removed and the single last transaction became a short list (§8.4, §8.5).

### 8.1 Period
- **[USER]** The period picker is **"option 2": a list of shortcuts**, opened from the header pill as an overlay (§5.2):
  - Сегодня · Эта неделя · Этот месяц (default **[USER]**) · Прошлый месяц · Этот год · Всё время — each row shows on the right the **period's net result, income minus expenses [USER]**: "+7 769 000" in **green** when positive, "−436 000" in **red** when negative, grey when zero (on the black selected row, lighter green/red so it stays readable); selected row is black. **[REJECTED]** showing the period's expenses there.
  - Below a divider: **Свой период…** → switches the same panel to a month calendar: tap first day, then last day (same day twice = one day); days between show as one band; "Назад к списку" returns.
- **[REJECTED]** The five-mode picker (День / Неделя / Месяц / Год / Период with calendar, month grid, swipeable year strip). The user built it up over several requests, then called it "too complicated" and chose option 2. Mockups of the two unchosen alternatives (header stepper; single zooming calendar) remain on the canvas.
- The pill label: shortcut name if one matches, otherwise the dates.
- **Date label rules [USER bug report]:** if the range spans two years, show both years: `1 апр 2025 – 5 дек 2026`. Same year but not the current one: year once at the end (`1 апр – 5 июн 2025`). Current year: no year. Same month: `1–5 дек`.
- **The period is shared between Главная and История [USER].**

### 8.2 Balance and the period's money in / out **[USER, 2026-12-08]**
- **[USER, 2026-12-09]** A **negative balance is red**: on Главная the big number and its unit in red (`#b3261e` / dark `#ffb4ab`), the colour changing on the effects spring; on Счета the total in the black card in onInkRed, as the account rows already were.
- Caption **"Баланс ›"**, then the big number (84 px, weight 800, unit beside it, §4.4): the **current sum of all account balances** (§10a). It does not depend on the selected period. Negative balances get a "−". It counts on an effects spring. **Tapping the caption or the number opens the Счета tab.**
- **Minimum size [USER]**: when one side is much smaller, it never becomes a sliver — it stays at least a **20 px circle** (the bar's height); the other side gives way. A side that is exactly zero disappears together with the gap.
- Under it, caption for the **selected period** ([USER, 2026-12-08]: the bar follows the date filter like the rest of Главная; a month reads "В декабре", other periods their pill label, e.g. "Эта неделя"), then a 20 px **split bar**: the left part (black, the accent) is the period's **expenses**, the right part (green `#0b7a32`) is the period's **income**, sized by their shares, 3 px gap, both ends rounded. Labels under it: "Расходы 1,23 млн" (black) on the left, "Доходы 9 млн" (green) on the right. With no money in or out, both halves are grey and equal.
- **[REJECTED / replaced]** "Потрачено" for the period as the big number, and the bar of spending vs the monthly budget ("из 6 000 000 сум" / "осталось N"). Period spending is still shown in the ring's centre (§8.3); budgets are in Настройки → Месячные лимиты.

### 8.3 Category ring **[USER]**
- **Legend rows show the percent too [USER]**: colour dot, name, amount (grey), then the category's **share in %** (dark, right-aligned in a 40 px column so the percents line up), then the chevron.
- **Расходы / Доходы switch [USER]** at the top of the card, **full width; the "Категории" heading was removed [USER: "unnecessary and taking precious space"]** (sliding black thumb, like the other switches). It changes what the ring, its centre total and the list show for the selected period; the segments flow to the new shares on the slow spring. Default: Расходы. Empty state per direction ("За этот период доходов нет").
- **Every category [USER, 2026-12-08: "show all categories"]** — replaces the eight fixed places (seven expense categories with everything else folded into "Другое", six income ones plus "Другие доходы"). The ring has a segment for **every category** with money in the period, both directions alike, in the category's own colour and icon. **Only when two or more categories are each under 3 % of the total** do those share one grey segment, **"Остальное"**, last on the ring (`domain/RingParts.kt`); a single small one keeps its own. The legend always lists **every category**, one row each; the ones grouped on the ring have the grey dot.
- Chosen from four chart options; the user picked the ring and supplied a reference image for its style. **[REJECTED]** single stacked bar, ranked bars, treemap (all still on the canvas).
- Thick ring (radius 80, stroke 28 in a 260 px box). Each segment ends in a **rounded cap that overlaps the start of the next segment**, with a thin white edge on the overlapping side only. A **white badge with the category icon** sits on each cap. **Percentages outside** the ring at each segment's mid-angle. Period total in the centre.
- **Small segments keep a full-width body [USER, 2026-12-09: the 4 % ones looked like beads; a straight-piece version was tried and dropped in favour of this]**: a body narrows away only below ~6.5° (where it would show as hairline slivers around the previous rim) and is full width from 10°, so the ring's edge runs straight through small segments; full width only from 15° had pinched 3–4 % segments into beads.
- **The gaps are the card colour [USER, 2026-12-09: "between two categories should be just empty space"]**: the cap rims are drawn in the card's colour, so they read as empty space in both themes (the dark theme had drawn them in onInk, a near-black outline).
- Geometry that took five attempts — keep it: each segment's body starts one cap-radius *before* its start angle (hidden under the previous segment's cap) and ends in a round cap exactly at its end angle, so tiny segments stay visible as crescents. Segments are painted last-to-first, so each cap lies over the start of the next segment. **The closing joint at the top is a cyclic overlap and needs three pieces** (rewritten twice after [USER] bug reports):
  1. an **underlay arc in the first non-zero segment's colour beneath all segments** in the zone of the last cap — it fills the corners around the last cap while small segments near the joint stay on top; the first segment's own body therefore starts exactly at the top (+~2.5 px), not early;
  2. the **last non-zero segment's cap re-drawn on top of everything** (white front-half halo, then the cap in *that segment's* colour), because a small first segment's round cap reaches back past the top and would otherwise sit on the last cap. If the last segment is itself shorter than a cap, draw only the part of its cap not covered by the previous cap (a crescent), or it hides its small neighbours;
  3. the **first segment's white halo is only the front half** of the circle; a full halo would cut into the underlay behind it.
  Test with: one dominant first category + several tiny ones; one dominant *last* category + several tiny ones (the reported case: Досуг 91%); a tiny first + large last; a single category; categories at 0. In a real app prefer building this from arc paths with a proper clip/mask rather than copying the prototype's layering literally.
- **[USER]** Percentage labels and icon badges appear only on segments large enough to hold them: **labels ≥ ~14° of arc, icon badges ≥ ~21°** (the badge's diameter plus the cap's white rim). **[USER bug report]** the earlier ~16° / 4.5% let a badge appear on a small segment it did not fit. Several tiny adjacent segments otherwise print their labels on top of each other.
- **Order [USER] — replaces "seven fixed segments, in this order"**: the ring starts at the top and runs clockwise from the **largest category to the smallest**, and the legend below lists them in the same order; ties keep the catalogue order; **colours stay with their category**. The order follows the *animated* values, so when the period changes two segments swap places at the moment they are equal in size and nothing jumps. The fresh-install colours of the seven original categories (palette passed a colour-blindness check; four of the colours are light on white, so the legend must stay):

| # | Category | Colour |
|---|---|---|
| 1 | Продукты | `#257de0` |
| 2 | Транспорт | `#f47230` |
| 3 | Кафе | `#00b894` |
| 4 | Дом | `#f2a600` |
| 5 | Связь | `#ee7fac` |
| 6 | Другое | `#008a17` |
| 7 | Досуг | `#6a4ce2` |

- Legend under the ring: one row per category (**the category icon on a grey tile, in its ring colour [USER, 2026-12-08]** — it replaced the colour dot; name, amount, small arrow), single column — two columns wrapped the amounts **[USER bug report]**.
- **[USER]** Bars for the **current month show the current week and the four previous weeks, never future weeks** — a rolling five weeks ending with this one, even when earlier weeks belong to the previous month (labels "23–29", "30–6"). Their values are whole-week totals, so they do not add up to the month total shown above. Past months keep their own calendar weeks. **[OPEN]** the same "no future buckets" rule for the current week (future days) and current year (future months) was not requested.
- **[USER]** Ring icons: a segment shows its icon badge **only if the segment is big enough to hold it** (≥ ~21° of arc, see above); smaller segments keep their colour and percentage but no icon, so badges never overlap. A category with 0 in the period draws nothing on the ring: no end cap, no icon, no "0%" label.
- **[USER]** The legend lists **only categories with spending in the selected period**; a category with 0 is hidden (and returns when the period changes). Legend names and colours come from the category, so renaming or recolouring it in Settings updates the legend.
- **[USER]** Tapping a **legend row** opens История filtered to that category, keeping the period. **Tapping the ring [USER, 2026-12-08: "при нажатии на категорию в диаграмме выделять её и показывать название"]** — replaces the earlier "the ring itself is not interactive": a tap on a segment, its cap or its percentage selects it; the other segments fade towards the card (a colour blend on the effects spring, so overlapping caps stay solid) and their percentages dim; the centre shows the category's name above its amount, counting from the total. Tapping it again, the hole, or anywhere else on the ring card that has no tap of its own (around the ring, the padding, between legend rows) clears the choice [USER, 2026-12-09: "expand click to unselect area"]; a new period or direction starts with none, and so does leaving Главная for another tab [USER, 2026-12-09: "selection shouldn't survive tab switch"]. The ring does not open История; the list rows do.
- Empty period: "За этот период расходов нет" instead of the ring.
- Animation: ring draws in clockwise; values re-spring on period change and save.

### 8.4 Bar chart: removed
- **[USER, 2026-12-09: "remove week select under diagram list"]** Главная no longer has the bar chart; the notes below describe what it was.
- Buckets adapt to the period: week → 7 days; month → weeks (split at Mondays); year → 12 months; all time → years; custom range → days (≤14), weeks (≤84 days), months, or years. A single day has no chart.
- Title "По дням / По неделям / По месяцам / По годам"; the selected bar's label and amount at the top right.
- Tap a bar to select it: it widens slightly and tightens its corners (spatial) and darkens to black (effects). Default selection: the bucket containing today, else the last.

### 8.5 Recent transactions
- **[USER, 2026-12-09: "instead of showing last operations show today's operations with income - expenses next to title like history page does"]** "Сегодня": **all of today's transactions**, whatever period is selected, headed like a day in История — "Сегодня" on the left, the day's net (income − spending, always signed: `+9 000`, `−184 000`) in grey on the right. Rows as in История (one card, 28 dp corners). No operations today → the block is absent. Transfers are not listed (they add nothing to the net). The row just saved pops slightly. **[REJECTED]** "Последние операции", the period's five newest transactions (the earlier [USER, 2026-12-09: "show the last operations not one"] version).
- **[USER, 2026-12-09: "instead opening details just go to history page and highlight row for a while"]** A tap opens История (filters and search cleared, so the row is in its list), scrolls to the row if it is not in view, and highlights it: the row is already grey when История arrives (no fade-in: it would play behind the tab slide), holds ≈1.2 s, then fades out slowly (`Springs.fadeAway`, ≈1 s, no bounce) [USER, 2026-12-09: the first fade-out was too fast]. No details sheet.

### 8.6 Earlier home variants
- Four static variants A–D are on the canvas. **[USER]** chose **B ("Крупная цифра")**; everything above evolved from it.

## 9. Add / edit form

Opens by container transform from "+" (§5.2). Behind it the page darkens (~55%), which the user asked for after disliking the first version; the expanding container keeps rounded corners throughout (24 → 40) **[USER]**.

- **[USER]** The **close button is exactly where "+" was**: the plus rotates 45° into an X in place. **Создать** (anything new: operation, subscription, template) or **Сохранить** (an edit) [USER, 2026-12-09: "better to name button create not save"] sits to its left, where the navigation pill was.
- **Top row:** Расход / Доход switch (left) **[USER]**; date pill (right).
- **Amount:** large number on the page background with "сум"; income shows a leading "+". **[USER bug report]** it must never wrap: font steps down 64 → 56 → 49 → 43 px for 7, 8, 9 digits (max 9 digits), animated.
- **Categories:** always two rows of four — seven quick tiles plus **"Ещё N"** **[USER: "think through many categories"]**. "Ещё" raises a bottom sheet with search and a scrollable grid; a category picked there moves to the front of the quick tiles. **[USER]** The sheet closes by swiping down **anywhere on it** (velocity-aware; see the swipe-to-dismiss rule in §5 — earlier only the header was draggable), and **Сохранить hides while it is open**. Tiles have icons **[USER]**; selected tile is black and rounder.
- **Which categories are in the two rows [USER]**: slot 1 is the **last used** category (the most recent one chosen that is not pinned — in practice the one last picked from "Ещё"); slots 2–7 are **pinned by the user**; slot 8 is always "Ещё N". No "most used" logic: pinned tiles never move on their own.
- **Quick-category edit mode [USER]**:
  - **Enter** by pressing and holding any quick tile (~450 ms) **or the "Ещё N" tile [USER]** — the latter so the mode is reachable when nothing is pinned. The release after the hold must not select the tile or open the "Ещё" sheet.
  - **Layout**: the background darkens (scrim ~70%); the current tiles **move up** to the top of the screen and **all other categories rise from below** into a grid under them. A white "Готово" button at the bottom, or a tap on the dark area, leaves the mode and everything travels back. **[USER]** The form's big close button (the × where "+" was) is **hidden while editing** and returns afterwards.
  - **Unpin**: every tile in the top group has a small **× badge**.
  - **Last-selected tile [USER]**: in edit mode the first slot is a **generic tile named "Последняя" ("Last selected") with a clock icon — not the name of whichever category was used last**, because that changes every time. The category that happens to be last used sits in the lower grid like any other and can be pinned. The tile has its own ×: remove it and the next expense has no last-selected tile, and its slot becomes one more pin slot. (**[ASSISTANT]** once removed, the same "Последняя" tile appears first in the lower grid; tapping it puts the slot back.)
  - **Empty slots are outlined [USER]**: any free place in the top group shows a dashed outline, so it is clear where a category can go. **[USER]** While a tile is being dragged, the slot it is hovering over **keeps its outline** (the tile is under the finger, the slot beneath is still empty) — do not hide it.
  - **"Ещё N" stays visible but inactive** (dimmed) in the last slot while editing, so the top grid never shows a gap there. **[USER]** Tapping it does nothing — in particular it must **not** close edit mode.
  - **Pin by tap**: tapping a category in the lower grid pins it to the **first free slot**, if there is one; with no free slot nothing happens.
  - **Pin by drag**: drag a lower category over the top grid; **the tile under it and every tile after it shift right** to open a place — only if there was a free slot. Dropping commits.
  - **Reorder**: pinned tiles can be dragged to any order; the others make room live while dragging. Dragging a pinned tile down into the lower grid unpins it. The "Последняя" tile is not draggable (its position is a rule, not a choice).
  - A lifted tile is slightly larger with a shadow; the tiles making room move on the fast spatial spring. Pins and the last-used switch are kept **separately for expenses and income**.
  - **Entering and leaving must be continuous [USER: "exiting doesn't feel smooth"]** — nothing may pop at the start or end of the transition. Everything is tied to one progress value: the × badges **fade and scale** in and out (never appear/disappear at once); the "Последняя" tile **cross-fades into the actual last-used category** (icon, name) as the mode closes and back as it opens; a tile that is the currently selected category **blends between edit-mode grey and its selected black/white look**; "Ещё N" blends between its normal dark text and the dimmed edit-mode look; outlines fade.
  - **Prototype limit**: after the hold fires you must lift and press again to start dragging; in the real app the same gesture should continue into the drag.
- **Expense and income have different category sets [USER]** (§13). Each direction remembers its own selection.
- **Custom keypad** (1–9, 000, 0, backspace) instead of the system keyboard.
  - **[USER]** Keys have **no background at all**; the only visual is the press animation (a soft grey shape appears instantly as a rounded square and springs out to a pill while fading).
  - **[USER]** **Holding backspace keeps clearing**: first delete on touch-down, then after 400 ms one digit every 90 ms.
- **Date pill → calendar [USER: "calendar, not a days list"]**, opening as an overlay over the form:
  - **[USER]** Large month-navigation buttons (72×48 filled pills) on their own row, month name centred.
  - **[USER]** The pill's own "selected date" row is hidden while open.
  - **[USER]** Outside tap closes it without triggering what is underneath; background darkens.
  - Selected day = black rounded square; today = black outline; future days dimmed and disabled.
- **Saving:** inserts the transaction into history by date; every screen recalculates from history. **Income is not counted as spending** (no effect on total, ring, bars or limits); it appears in История and among Главная's recent transactions.
- **Comment [USER roadmap item 1]**: a transaction can carry an optional comment (max 80 characters; not offered for subscriptions, which have a name). **[USER]** It has its own row between the category tiles and the keypad, and the **keypad keys are shorter to make room** (58 px instead of 70 px). **[USER]** The row is a **full-width button**: "+ Добавить комментарий" when empty; once a comment exists it shows the comment text (speech-bubble icon, one line, ellipsis). **[USER]** Tapping it does **not** transform the button: a **floating text field appears above the form with everything behind darkened** (scrim ~70% black — **[USER]** asked for it darker than the first 50%). The field is a white pill, ~60 px high, in the upper half so the system keyboard does not cover it; it fades and scales in like the dialog; placeholder "Комментарий"; a round black check button on its right. **No title [REJECTED twice]**: a white title on the scrim had bad visibility, and a white card holding a title plus the field was disliked — the placeholder alone says what the field is. Enter, the check button or a tap on the dark area closes it. An empty or whitespace-only comment is discarded and the button returns to "+ Добавить комментарий". **[REJECTED]** (a) a small pill in the "Категория" label row; (b) an always-visible empty text field; (c) the button widening into an inline field.


## 10. История

- Shared header (§7); the header's period pill is this page's date filter **[USER]**.
- **Filter row [USER chose "option 1"]:** one row — search field plus a single round **filter button**. With active filters the button turns black and shows a count; a slim line below names them ("Расходы · Транспорт, Кафе") with **Сбросить**.
  - **[REJECTED]** The previous three stacked rows (search, direction switch, category pill) — "taking too much space".
- **Filter = bottom sheet [USER]**: the filter opens as a bottom sheet ("mini app"), the same component as the "Ещё" category sheet — slides up from the bottom over a scrim, drag handle and title "Фильтр", **fixed height [USER]** (sized for the tallest view, "Все"; switching direction must not change the sheet height — the shorter lists just leave empty space above "Готово", which stays pinned at the bottom), closes by swiping down anywhere or tapping outside (both cancel), or by "Готово" (applies). **[REJECTED]** the earlier floating panel that dropped from the filter button (and, before that, an inline panel that pushed content down).
- **Active filters row [USER: "the active filter is hard to spot"]**: under the search field the applied filters are shown as **black chips with white text and a ×** (the direction first, then each category). Chips are small (32 px high, 12 px text) and **wrap onto further lines [USER: three or more did not fit one row]**; "Сбросить" is a plain text button that follows the last chip. Tapping a chip removes just that filter at once (this is the one place a filter changes without "Готово"). The row is absent when no filter is applied. **[REJECTED]** a line of small grey text listing the filters.
- **Apply on "Готово" only [USER]**: the sheet edits a draft (direction + categories). The History list, the filter badge and the summary row change **only when "Готово" is tapped**. Swiping the sheet down or tapping outside discards the draft **[ASSISTANT: dismiss = cancel; confirm with the user if in doubt]**; reopening shows the applied filter again. **[REJECTED]** live filtering while the sheet is open. This also avoids re-filtering the list on every chip tap.
- **Chips animate on direction change [USER]**: when the Все / Расходы / Доходы switch changes, the new set of chips slides in ~40 px from the side the switch moved towards (spatial fast spring) and fades in (effects spring) — the same shared-axis X idea as the tab transition, only smaller.
- **Filter sheet contents**: Все / Расходы / Доходы switch with a sliding indicator; category **chips** with **multiple selection [USER]**; a **"Все" chip** that clears the selection; **Готово**.
  - **[USER]** categories are **chips**, not the 80 px tiles of the add form: the tile grid made the panel too tall (640 px). Chip = 40 px high pill, 16 px icon + 13 px bold name, 8 px gaps, wrapping rows; **chips size to their text — a name must never be cropped [USER bug report]**; unselected `#e3e2ea` with 12 px radius, selected `#1b1b1f` / white text with 20 px radius (radius on a spatial spring, colour on an effects spring). **[REJECTED]** five smaller tiles per row (names do not fit).
  - **[USER]** "Все" is a chip exactly like the category chips. **[REJECTED]** a full-width "Все категории / Все расходы / Все доходы" button: it looked like a button yet was already selected and did nothing when tapped. With one direction chosen, "Все" is the first chip in the row; with "Все" direction it sits on its own line above the two groups.
  - **[USER]** Selected chips **survive switching the direction tab**: choosing Зарплата under Доходы, going to Расходы and back leaves Зарплата selected. Keep one selection set for all directions; only the categories of the current direction are applied to the list, counted in the badge/summary and shown as selected. **[REJECTED]** dropping the other direction's categories on switch (the earlier behaviour).
  - **[USER]** Invariant: whenever no category *of the current direction* is selected, "Все" is shown selected — in every direction. Derive it from the selection, never from separate state. Tapping "Все" clears only the current direction's categories (everything in the "Все" direction).
  - **[ASSISTANT]** The prototype sets chip widths from the letter count only so that it can precompute the panel height; in the real app let chips size to their text and let the panel size to its content.
  - **[USER bug report]** Expense and income categories must **not be mixed**. With "Все" they are shown as two headed groups, "Расходы" and "Доходы". With "Расходы" only expense categories are shown; with "Доходы" only income ones. Switching direction keeps the selection (see above): hidden categories stay chosen but are not applied. The sheet height is fixed (see above); the chip area scrolls if the categories ever exceed it.
- **List:** grouped by day ("Сегодня", "Вчера", then dates; year shown when not current), each group with its net total on the right; rows show icon, title, "category · time", signed amount. Empty state "Ничего не найдено".
- **Transaction details [USER roadmap item 3]**: tapping a row opens a bottom sheet (same component and swipe rules as the other sheets) with the icon, title, "category · расход/доход", the signed amount, date and time, (the title is the comment, see below; there is no separate comment block). **Red trash icon in the top-right corner [USER]**, with the confirm dialog ("Удалить операцию?" / "Это действие нельзя отменить.") **[USER]**. **Editing [USER, 2026-12-09: "edit as icon next to delete button"]**: a **pencil icon left of the trash** opens the add form filled with the transaction, expanding from the pencil (container transform, from white). **"Повторить" [USER, 2026-12-09]**: the black full-width button (it replaced "Изменить") opens a **new** operation prefilled with the same direction, category, amount, account and comment, dated today; everything can be changed. It grows from that button; saving it adds the operation ("Расход добавлен" toast) and closes the details sheet; closing the form returns to the sheet, and the next "+" starts clean. **[USER]** For editing, the details sheet **stays open underneath** the form: after saving or cancelling you are back on the sheet, which shows the updated transaction. Saving replaces the record (it moves if the date changed); closing the form discards the edit and the next "+" starts clean. Deleting or editing recomputes every screen.
- **Income is green [USER]**: the amount of an income transaction is shown in green (`#0b7a32`, with its "+" sign) in History rows, in the details sheet and on the home "last transaction" card; expenses stay black. The sign stays, so colour is not the only cue.
- **Row text [USER]**: the row's title is always the **category name**; the grey line under it is "<time> · <comment>" (just "<time>" without a comment). There is **no "name" for an operation** — only category and comment. Same in the details sheet (title = category, under it "Расход"/"Доход", then the "Комментарий" block only when there is a comment) and on the home "last operation" card. Search matches the comment and the category name. **[REJECTED]** using the comment as the title (tried and reverted: "naaah, revert it"); a separate "Название" field.
- Sample data has **no store names** **[USER]**: earlier the prototype showed invented titles (Korzinka, Makro, Havas, Yandex Go…) that no user could enter; they were removed.
- Paging: 40 rows, then "Показать ещё · осталось N".

## 10a. Счета (accounts) **[USER, 2026-12-08]**
- **Third tab.** Title "Счета" in the header row (the period pill is hidden on this tab; the gear stays). Black summary card "Всего на счетах" with the total. Then a white card listing accounts: wallet icon, name, balance on the right (red with "−" if negative). The last row of the card is a quiet grey "+ Добавить счёт" **[ASSISTANT]**.
- **Default: one account, "Наличные" [USER].** Every operation belongs to an account; the prototype now has **four test accounts [USER: "add initial test accounts for test"]** (prototype sample data only — a real install starts with one empty "Наличные"):
  - Наличные (banknotes, main) 1,24 млн · Карта Humo (card) 3,86 млн · Payme (phone) 185 тыс · Вклад (percent, no operations) 15 млн — total 20,29 млн.
  - Salary → Карта Humo; taxi and phone/internet → Payme; utilities → card; other expenses split between cash and card. Every month: on the 2nd a transfer Карта Humo → Наличные 800 тыс, on the 15th Карта Humo → Payme 250 тыс (71 transfers in all). Starting balances are back-calculated so today's balances come out as above.
- **Balance** = starting balance + income − expenses of that account's operations.
- **Account sheet** (bottom sheet, same component and swipe rules as the others), opened by tapping an account: title "Счёт", name field, "Баланс" with the current value and a round grey **pencil (edit) icon button** beside it **[USER: icon instead of the word "Исправить"]**, labelled "Исправить баланс" for screen readers, and "Сохранить".
- **Correcting the balance [USER]**: the pencil first shows a warning — "Исправить баланс?" / "Лучше добавить пропущенные операции. Исправляйте, только если не помните, куда ушли деньги." **[USER-chosen wording]** / Отмена · Исправить (black). Confirming replaces the value with an input "Новый баланс" **pre-filled with the current balance [USER]**, so the user edits it rather than typing from scratch; **the field is focused and the phone's numeric keyboard opens immediately [USER]** (Android: `KeyboardType.Number` and request focus as the field appears, cursor at the end; the prototype uses `inputmode="numeric"` and focuses inside the confirming tap, which is what mobile browsers require). The same numeric keyboard applies to "Начальный баланс" for a new account; saving sets the account to that amount. **[ASSISTANT — confirm]** the correction adjusts the account's starting balance; it creates **no operation**, so categories, the ring and monthly totals are unaffected. (The alternative — a visible "Корректировка" row in История — was not built.)
- **New account**: the same sheet titled "Новый счёт" with name and "Начальный баланс".
- **Account dropdowns open upward when needed [USER]**: the transfer fields and the delete sheet's merge field measure the space between the field and the bottom of the screen when tapped; if the list (54 px per account + padding) would not fit, it opens **above** the field (springing from its bottom edge) instead of below. Native: use a popup that flips automatically (Compose `DropdownMenu`/`ExposedDropdownMenu` already does).
- **Account picker in the form [USER approved the assistant's proposal]**: only when there are 2+ accounts, the "Добавить комментарий" button shrinks (label becomes "Комментарий") and an account pill (wallet icon + name, 172 px; the comment button is 178 px, same grey as the comment button) sits to its right. Tapping it darkens the form (scrim 0.4) and springs open a small white card just above the pill (scale 0.9→1 from its bottom-right corner + fade) listing the accounts with their balances; the selected one is black. Tap a row or outside to close; the "×" FAB closes this card first.
  - New operation: starts on the **main account ("Основной счёт") [USER]**, not the last used one (the last-used rule was removed at the user's request). After saving, the next new operation starts on the main account again. Editing: starts on the operation's own account and can be moved to another.
  - **Choosing the main account [USER]**: in the account sheet, with 2+ accounts (or when adding a second), a switch row "Основной счёт · Выбран в новой операции" (same spring switch as in Уведомления). Turning it on makes this account the main one on "Сохранить"; turning it off on the current main account hands the role to the first other account [ASSISTANT]. The Счета list shows a grey "Основной" under the main account's name (only with 2+ accounts). Default: Наличные; "Удалить все данные" resets it.
  - With 2+ accounts the account name also appears in History rows ("<time> · Карта Humo · comment") and in the details sheet under the title ("Расход · Карта Humo"). With one account nothing about accounts is shown anywhere in the form or rows.
- **Deleting an account [USER]**: a red trash icon in the account sheet's title row (only for an existing account and only when there are 2+ accounts — **the last account can't be deleted**). It closes the account sheet and opens a bottom sheet "Удалить «<name>»?" with a grey line "<N операций> · <balance> сум". **No radio buttons, no option cards [USER]**: the sheet shows the merge path directly, and permanent deletion is a small red text button under it.
  - **Merge (what the sheet always opens with — the previous choice is never remembered [USER])**: an uppercase grey section label "ПЕРЕНЕСТИ ОПЕРАЦИИ И БАЛАНС В" (same style as "Откуда"/"Сумма" labels) — the sheet title stays the only big text [USER: "visual hierarchy is broken"] — under it, a **dropdown field "Куда" identical to the transfer sheet's** [USER] (icon, caption, name, balance, chevron; tap → sheet dims, list of the other accounts springs open under it; pick closes it). The field sits right under the label (grey field, white icon disc, account name without an inner caption, balance, chevron). Below: the black "Перенести и удалить" button, then a small red text button **"Удалить навсегда"**. Button "Перенести в «<target>»". Tapping it first shows the standard confirm dialog, **calm version [USER: "less aggressive"]**: title "Перенести «Payme»?", text "<N операций> и баланс перейдут в «Наличные». Счёт «Payme» исчезнет из списка.", buttons "Отмена" (grey) / "Перенести" (**black**, not red; plain tap, no hold). Result: every operation of the deleted account moves to the target; the target's balance = sum of both (the deleted account's starting balance is added to the target's); transfers between the two accounts are removed (they would be "X → X"); if it was the main account, the target becomes main. Total balance does not change.
  - **"Удалить навсегда"** (small red text button): tapping it springs the merge heading + field closed and a red alert box open: "Операции счёта (N) пропадут из истории и статистики. Его баланс исчезнет из общего. Отменить нельзя." The button becomes a **hold-to-delete** button [ASSISTANT — the user allowed "multi step verification"]: pale red, "Удерживайте, чтобы удалить"; holding fills it with red left-to-right over **1.6 s** (label "Не отпускайте…", button scales to 0.97); releasing early drains the fill back on a spring and nothing happens; reaching the end deletes. Keyboard: holding Space/Enter works the same. The small button under it now reads "Отмена" (grey) and springs back to the merge view.
  - Permanent delete removes the account and all its income/expense operations. **Transfers with accounts that still exist are kept** so the other account's balance doesn't jump; they show "Удалённый счёт → Наличные". If it was the main account, the first remaining account becomes main.
  - The sheet can't be swiped down while the delete button is being held.
- "Удалить все данные" resets accounts to a single empty "Наличные".
- **New account [USER]**: "Добавить счёт" puts focus in the name field immediately, so the keyboard opens together with the sheet (in the prototype the focus happens inside the same tap, which mobile browsers require; native: request focus + show IME when the sheet opens).
- **Account icon [USER]**: in the account sheet, under the name field, a single row of 8 finance icons; the black highlight springs to the tapped one, and the icon left of the name updates. Set [ASSISTANT]: кошелёк, купюры, карта, банк, телефон (Payme/Click), процент (вклад), сейф, рост (инвестиции). Defaults: Наличные = купюры, a new account = кошелёк. The chosen icon is used in the Счета list and on the form's account pill.
- **Transfers between accounts [USER]**: on Счета, under the accounts card, a white button "⇄ Перевести между счетами" (shown only when there are at least two accounts). It opens a bottom sheet "Перевод" with two stacked **dropdown fields [USER: "use dropdown list" instead of chips]**: each shows the account icon, a small caption ("Откуда" / "Куда"), the account name, its balance and a chevron. Tapping a field dims the rest of the sheet (scrim 0.3), turns the chevron 180° and springs open a white list right under that field (scale 0.92→1 from the top + fade) with every account (icon, name, balance; current one black). Picking the account already chosen in the other field swaps the two. Tap outside the list to close it; the sheet cannot be swiped down while a list is open. "Откуда" starts on the main account, "Куда" on the first other one. Then **Сумма** (numeric keyboard opens at once), and "Перевести" (inactive until there is an amount). Date = today **[ASSISTANT]**.
  - A transfer is its **own kind of operation**, neither income nor expense: it moves the amount from one balance to the other, leaves the total balance unchanged, and is **excluded from** the ring, the month expense/income bar, the period list's net, day totals, limits and the home "last operation" card.
  - In История it shows as "Перевод" with a two-arrow icon, grey line "<time> · Наличные → Карта Humo", amount without a sign in black. It has no filter chip; the Расходы/Доходы filters hide it. Its details sheet shows "Наличные → Карта Humo" and only the delete icon (no "Изменить" **[ASSISTANT]**); deleting it restores both balances.

## 11. Подписки (a page inside Настройки)

### 11.1 Page
- **Where [USER]**: Настройки → **"Подписки"** row, placed between "Месячные лимиты" and "Категории"; its subtitle shows "<n> активных · <total> в месяц" (or "Пока нет"). The page is a sub-screen like Категории: slides in from the right, swipe right to go back, back arrow at the top left pointing right, and a **small grey "+" icon button at the right of the title row** to add a subscription (same pattern as Категории — adding is occasional, so it is not a big button).
- The add / edit form opens **over** the Settings page, expanding from that "+" or from the tapped row; its close button (the X in the FAB spot) fades in and out with the form, because the bottom bar is hidden in Settings.
- Title "Подписки". Black summary card: "Списывается в месяц", total of active subscriptions, and "Ближайшее: <name>, <date>".
- List rows: icon, name, "amount · след. <date> · <account>" (or "на паузе"), and a **pause switch**. **The account the expense will be recorded on is shown in the row [USER]** (only when there are 2+ accounts, like everywhere else). Paused rows are dimmed and excluded from the total.
- Hint under the list; empty-state text when there are none.

### 11.2 Rules
- **[USER]** **"Subscription" is not a spending category.** Each subscription has an ordinary category (e.g. Досуг, Работа). A "Работа" category was added for this.
- **Subscriptions become expenses on their date [USER: roadmap 6]**. Each active subscription keeps a **next charge date**. When it arrives, the app creates an ordinary expense: the subscription's category and amount, on **the subscription's own account** (§11.3; a new subscription starts on the main account), dated that day at 09:00, with the comment **"Подписка: <name>"** [USER, 2026-12-08] (so the History row reads "Досуг · 09:00 · Наличные · Подписка: Музыка"). It is then a normal operation: editable, deletable, counted everywhere.
  - Then the next date moves one month ahead. **Day 29–31 in a shorter month → the month's last day** (31 → 28 Feb).
  - **Missed dates are all caught up** (if the app wasn't opened for two months, both charges are created, each on its own date).
  - **A new subscription never charges today**: its first charge is the next future date (day = today → next month). Changing the day recomputes the next date the same way. **Paused** subscriptions are skipped, and **resuming does not backfill** the paused months.
  - A subscription whose category was deleted keeps charging into "Без категории" and remembers the old name, so recreating the category relinks these expenses too (§12b).
  - Native: run the check on app start **and** in a daily `WorkManager` job (around 09:00), so charges and notifications happen without opening the app.
  - Prototype: "Музыка" is due today (5 Dec), so it is charged on load and its notification appears.
- **Notification on each charge [USER]**: a phone notification **"Записали в расходы: «Музыка»" / "Сегодня день оплаты · 29 000 сум · Наличные"** (several at once → "Записали в расходы подписки: N" and their names). **Wording rule [USER]: the app never takes money, it only records an expense — no "Списано/Списана", no minus sign that reads like a bank debit.** Tapping it opens that operation's details. Controlled by a new switch in Настройки → Уведомления: **"Подписки в расходах · Когда наступает день оплаты подписки"** (on by default). Native: `NotificationManager`, channel "Подписки", posted by the same WorkManager job; needs the Android 13+ notification permission. The prototype imitates it with a system-style banner sliding down from the top (spring), auto-hiding after 5 s, swipe up to dismiss, tap to open.

### 11.3 Add / edit / delete **[USER]**
- "+" on this tab opens the same form in subscription mode: a **hero title** at the top — "Новая подписка" / "Изменить подписку" **[USER]** — a name field in place of the expense/income switch, and a **day-of-month** date pill ("15-го числа"; any day selectable). Everything below shifts down ~48 px and keypad keys are 62 px instead of 70 to fit.
- **Date pill wording [USER]**: in the **transaction** form the date pill shows "Сегодня" / "Вчера" for those days and the date ("Вт, 1 дек") otherwise. In the **subscription** form it **always shows the day of the month** ("15-го числа"), never a relative word, because the day is what matters for a subscription **[USER, later decision]**. **[REJECTED]** relative words ("Сегодня", "Завтра") in the subscription form.
- Tapping a row opens it for editing, prefilled.
- **Delete [USER]:** a **red trash icon on the title row** (bare icon, no background, ~24 px from the right edge, 44 px hit area). History: a text button that was cropped → a red icon in a pale red circle ("too close / too big") → bare icon → moved further from the edge.
- **One trash icon everywhere [ASSISTANT, app; prototype now matches]**: the rounded bin `M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3` — in the subscription form and in the transaction details sheet. The prototype used to have a second, straight-bottom bin in the details sheet.
- **[USER]** Delete asks for **confirmation**: dialog title `Удалить «<name>»?`, body `Это действие нельзя отменить.`, buttons "Отмена" (grey) and "Удалить" (red). **[USER]** rejected a longer body text.

- **Account picker in the subscription form [USER: "just like in new expense page"]**: the same account pill + dropdown as the expense form (§10a), only when there are 2+ accounts. Placement **[USER: same place as in the expense form]**: **under the category tiles**, where the expense form has its comment + account row — **the very same component [USER: "they should reuse the same component"]**: one `AccountPicker` (pill 172 × 48, right-aligned, + its dropdown list) used by both forms; in the subscription form the left half of that row is simply empty (no comment). **[REJECTED]** a full-width variant. Its list opens **upward**, as in the expense form. To fit above the save button, the keypad starts lower and its keys are 50 px tall in this case (with one account the subscription form keeps its old layout: no row, 62 px keys). **[REJECTED]** a compact pill on the "Категория" label row. New subscription → main account; editing → the subscription's account.

### 11.4 Edit opens from the row **[USER]**
- The edit form expands out of the tapped row (white → page colour, corners round out) and collapses back into it. Adding still expands from "+".

## 12. Настройки

- Opened by the header gear as a full page sliding from the right; the gear becomes the back button and the bottom bar and "+" hide (see §5).
- Content: **no profile card and no user name anywhere in the app [USER]** — asking for a name is redundant and gives nothing (it was removed; earlier the card showed "Саидназар" with an initial). The page starts directly with **Бюджет → Месячные лимиты, Подписки (§11), Категории (§12a)**; **Уведомления** (two working switches: "Напоминание вечером", "Превышение лимита"); **Общие** (Валюта: Сум (UZS); Начало недели: Понедельник; Тема: Светлая — read-only); **О приложении** (Версия 1.0).
- **Updates from GitHub Releases [USER, 2026-12-09: "app auto update through GitHub releases … before getting google developer account"]**: the last row of Настройки is "Версия 0.4.0" with a status line: "Последняя версия · проверено …", "Доступна версия X · нажмите, чтобы обновить" (green, plus a green dot on the header gear), "Загрузка… N %", or a red error. The app asks GitHub (`api.github.com/repos/Cuppie24/CupFin/releases/latest`) at most once a day, 5 s after start; a tap on the row checks now or downloads the APK and opens Android's installer, which always asks the user to confirm (no silent updates outside a store). The first time Android sends the user to "Install unknown apps" for CupFin; the row then asks for another tap. Releases are built by `.github/workflows/release.yml` on a `v*` tag, signed with the same key as every build so far, so data stays.
- **Fast navigation [USER, roadmap 11]**: right under the "Настройки" title, **two large tiles side by side — "Категории" and "Шаблоны"** (icon in a grey square, name, a grey count such as "7 шаблонов"), so both are one tap away; the old "Категории" row in Бюджет was removed (Бюджет now has Месячные лимиты and Подписки). The "Все шаблоны" sheet's link "Изменить шаблоны ›" (under its list) also jumps straight to Настройки → Шаблоны. **Same for categories [USER]**: the "Все категории" sheet in the add form has a small grey text link **"Изменить категории ›" centred under the grid** → the form closes (its draft is kept, as always) and Настройки opens directly on Категории. **[REJECTED]** a "Настроить" button in the sheet's title row ("I don't like big Настроить button on the top"); also considered: an extra dashed tile at the end of the grid, a pencil icon in the title row, long-press on a tile.
- **[USER]** Category limits live behind **one menu item**, "Месячные лимиты", which opens its own sub-screen: black card with the monthly total, then seven categories each with spent/limit and a progress bar; tap a category to expand it in place and change the limit with − / + in steps of 50 000. Over-limit rows say "Превышен на N".
- **Creating and deleting limits [USER, 2026-12-08]**. Limits are now a **list of "category → monthly amount"** for **any expense category** (no longer fixed to the seven ring categories). Each limit counts the month's expenses **of exactly that category** (so "Другое" no longer includes the categories folded into it on the ring).
  - **Create**: a "+" button in the page's title row (like Подписки; hidden when every category already has a limit) opens a bottom sheet **"Новый лимит"**: КАТЕГОРИЯ — a 4-column grid of expense categories **without** a limit (selected tile black), ЛИМИТ НА МЕСЯЦ — a numeric field (keyboard opens at once), "Добавить" (inactive until a category and at least 1 000 are set). New limits go to the end of the list.
  - **Delete**: expanding a row shows a **red trash icon on the left** of the −/+ stepper (the "Лимит на месяц" label was removed to make room). It asks: "Удалить лимит «Кафе»?" / "Расходы по категории останутся, просто без лимита. Общий бюджет месяца уменьшится." (red "Удалить").
  - The monthly budget = sum of the limits; with no limits the page shows "Лимитов пока нет. Нажмите «+» вверху…", the Settings row says "Пока нет" (otherwise "7 лимитов · всего 6 050 000"), and nothing divides by zero. Deleting a category drops its limit. "Удалить все данные" restores the default seven.
- The monthly budget on Главная is the sum of these limits.
- **Общие: Валюта, Начало недели, Тема are editable [USER: roadmap 7]**. Each row shows its value and a chevron; tapping opens **one shared bottom sheet** (title + option rows, the selected row black; tap an option → it applies and the sheet closes; swipe down / tap outside to close).
  - **Валюта [USER: "add more currencies with search"]**: 38 currencies — first the ones popular in the region (сум, $, €, ₽, ₸), then the CIS neighbours (KGS, TJS, TMT, AZN, AMD, GEL, BYN, UAH) and the main world currencies (TRY, GBP, CHF, CNY, JPY, KRW, INR, AED, SAR, ILS, PLN, CZK, CAD, AUD, BRL, MXN, THB, VND, IDR, EGP, SGD, HKD, MNT, AFN, PKR). Each row: Russian name, ISO code under it, the sign on the right. A **search field** ("Поиск: название, код или значок") at the top of this sheet filters by name, code or sign ("дол", "gbp", "₽"); no matches → "Ничего не найдено". The list scrolls (max 392 px); the query is cleared each time the sheet opens. Currencies without a common sign use their code as the sign. Row value e.g. "Сум (UZS)". **Only the sign changes — amounts are not converted** (a grey note in the sheet says so). The sign follows numbers everywhere, after the number (Russian convention: "1 240 000 $"), including "млн $" / "тыс $".
  - **Начало недели**: Понедельник / Воскресенье. Changes the weekday header and the grid of every calendar, "Эта неделя", week selections, the weekly bars ("Эта неделя" in the period list, the five current-month weeks) and History's week grouping. Weekends stay red whatever their column. An already selected week is moved to the new week start.
  - **Тема**: Светлая / Тёмная / Как в системе ("Следует за настройкой телефона"; follows the phone live). Palette in §4.2.
  - **Theme switch animation [ASSISTANT — "outstanding" moment]**: the new theme **spreads as a circle from the finger** over the old one (~650 ms, emphasized decelerate), like Telegram. Cost: one screenshot of the screen at the switch, then a clip animation — cheap, one-off. Native: draw the old screen to a bitmap, switch the theme, reveal with an expanding circular clip. Prototype: View Transitions API; where it isn't available (and for "Как в системе" changes) the colours cross-fade quickly instead.
- **[OPEN]** Limits always refer to the current month.

## 11a. Шаблоны (payment templates) **[USER, roadmap 10 — 2026-12-08]**

A template is a ready-made operation: **name, type (расход/доход), category, amount (optional), account** (no comment of its own [USER, 2026-12-08]). It is never saved as an operation by itself — choosing it opens the normal new-operation form already filled in, so the user can change anything and then saves as usual.

### 11a.1 Quick access: hold "+" **[USER]**
- **Press and hold the "+" FAB (180 ms; [USER] shortened from 380 ms to 250 ms on 2026-12-08, then to 180 ms on 2026-12-09 — shorter would let a slow tap open the templates)** → a short vibration, the page dims (scrim 0.45), the "+" turns into "×" (45°), and **pills fan out upward above the button**, right-aligned with it: the **three most recently used templates** (nearest to the button = most recent), and **the last, top-most one is "Все шаблоны"** (dots icon) **[USER]**. Each pill: white, 56 px tall, category icon (in its colour) in a grey circle, name, amount in grey (no amount → just the name).
- Motion **[ASSISTANT]**: the pills spring in one after another (35 ms stagger, fast spring): from 26 px lower, scale 0.86 → 1 from their right edge, fading in. Closing: all together, effects spring.
- A quick tap on "+" still opens the empty form; a hold never opens it. The release that ends the hold does nothing (menu stays open). Moving the finger > 10 px cancels the hold. Close the menu: tap "×", tap outside.
- Tap a template pill → the menu closes and the **new-operation form expands out of that pill** (the same container transform as from "+"), prefilled: type, category, amount, account; date = today; the comment reads "Шаблон: <name>" [USER, 2026-12-08]. Closing it without saving leaves nothing behind; the next plain "+" opens an empty form.
- "Used" = picked from the menu or the list; that moves it to the front of the fan.
- No templates yet → the fan shows a single "Создать шаблон" pill that opens the template form.

### 11a.2 "Все шаблоны" sheet
- Bottom sheet "Шаблоны" with a small grey text link **"Изменить шаблоны ›" centred under the list** (→ Настройки → Шаблоны, roadmap 11; same pattern as "Изменить категории ›"). Rows sorted by last use: icon, name, grey line "45 000 сум · кафе · Карта Humo" (account only with 2+ accounts). Tap → the prefilled form expands out of the row. Swipe down / tap outside closes.

### 11a.3 Managing: Настройки → Шаблоны **[USER: "of course the menu item in settings"]**
- A page like Подписки (slides from the right, swipe right to go back): title + "+" button, a grey hint ("Зажмите «+» на главной…"), then the list (same row as in the sheet, with a chevron). Tap a row → the template form; "+" → a new one.
- **Template form** = the add form in template mode, laid out like the subscription form: hero title "Новый шаблон" / "Изменить шаблон" (+ red trash icon when editing → confirm "Удалить шаблон «…»?" / "Операции, добавленные по нему, останутся."), name field, and **a compact Расход/Доход switch where the subscription has its date** (158 px; templates have no date). Then amount, category tiles, the account pill under the categories as in the subscription form (no comment field [USER, 2026-12-08]), keypad (50 px keys with 2+ accounts), "Сохранить". **Saving with no amount is allowed** (the template then fills everything except the amount). An empty name takes the category name.
- Deleting a category → its templates fall back to "Другое"; deleting an account → they use the main account. "Удалить все данные" removes templates too.
- Prototype seeds: Обед, Такси на работу, Продукты на неделю, Интернет, Аренда квартиры, Зарплата (income), Кофе (no amount).

## 12a. Категории (category management)
- **Placement [ASSISTANT — the user said "decide"]**: Settings → **"Категории"** row (under "Месячные лимиты") → a sub-screen like the limits page (slides from the right, swipe right to go back). Reason: managing categories is occasional setup; the "Все категории" sheet in the form is for picking fast. **[OPEN]** no shortcut from that sheet to this page yet.
- **Page**: **[USER]** creating a category is rare, so the entry point is small: a **"+" icon button on the right of the title row** (48 px grey circle, same style as the back button). Below, two groups, "Расходы" and "Доходы", each a **4-column grid of tiles [USER]** — the same 80 px tile as in the add form (coloured icon over the name), white on the grey page. Tapping a tile edits it. **[REJECTED]** a list of full-width rows: "taking too much space". **[REJECTED]** (a) a "+ Новая категория" row at the end of each group; (b) a large black full-width button at the top — "too big, as if we are suggesting the user click it".
- **Editor = bottom sheet** (same sheet component and swipe rules): title ("Изменить категорию" / "Новая категория"), **for a new category a Расход / Доход switch [USER]** (same sliding switch as the add form; an existing category cannot change direction), a name field with a live preview of the icon in the chosen colour (max 14 characters so it fits a tile), a **6 × 5 grid of 30 icons** (selected = black with white icon; the fifth row [USER, 2026-12-09: "add pet and health icons"]: paw, fish, pill, first-aid kit, tooth, pulse), **14 colour swatches** in two rows of seven (selected has a ring); icons and colours scroll when the keyboard leaves too little room, and "Сохранить" (dimmed and inert while the name is empty).
- Saving an edit updates the category everywhere at once; transactions whose title was the old category name are renamed with it. A new category is inserted before "Другое" and appears in the form's "Все категории" list immediately.
- **Ring**: every category has its own segment now (§8.3). Two categories may still share a colour (fourteen colours, more categories).

## 12b. Deleting a category **[USER]** (roadmap item 4)
- **Where**: the category editor sheet (Настройки → Категории → a tile) has a **red trash icon at the right of its title row** (same rounded bin and placement as in the details sheet). It is shown only for an existing category, and **not for «Другое»** **[ASSISTANT]** — «Другое» is the catch-all the ring folds small categories into.
- **Warning before deleting [USER]**: confirm dialog "Удалить «<name>»?" / "Операции не удалятся: в истории они останутся «Без категории»." / Отмена · Удалить (red).
- **What deletion does**: the category leaves the Категории page, the form's tiles and "Все категории" list, pins and the last-used slot. **Its operations are not deleted [USER]**: they show **"Без категории"** (grey question-mark-in-circle icon, `#8e8f99`) in История, the details sheet and filters ("Без категории" appears as its own chip in the right direction group). Subscriptions in that category become "Без категории" too. **On Главная, uncategorized spending is its own grey segment and list row, "Без категории" [USER]** (colour `#8e8f99`, question-mark badge), placed by size like any other; its row opens История filtered to it. **[REJECTED]** folding it into «Другое». It is not part of any monthly limit, but it counts in the total. If it was one of the seven ring categories, its monthly limit stops counting (the limits list and total shrink).
- Implementation used in the prototype: two pseudo-categories `none_out` / `none_in` (so filters know the direction), each operation keeps the deleted category's **name** (`lost`) and id (`lostId`). Editing such an operation opens the form on «Другое» (income: the first income category) because "Без категории" cannot be picked.
- **Re-creating a category with the same name [USER]**: when a new category is saved whose name matches (case-insensitive, same direction) the name kept on "Без категории" operations or subscriptions, a dialog asks: "Найдены операции «<name>»" / "От удалённой категории с этим именем остались <n> операций (и <m> подписки). Привязать к новой?" / **Не надо · Привязать** (black). The category is created either way; **Привязать** moves those operations and subscriptions to it, **Не надо** leaves them "Без категории" **[USER: the user can deny it]**. **[ASSISTANT]** If the deleted category was one of the seven ring categories, linking gives the new one its old identity back, so it regains its ring slot and its monthly limit.

## 12c. Clear all data **[USER]** (roadmap item 3)
- Настройки → new section **"Данные"** at the bottom (above О приложении) → **"Удалить все данные"** in red text.
- Confirm: "Удалить все данные?" / "Все операции, подписки, шаблоны и лимиты удалятся, категории вернутся к исходным. Отменить нельзя." **[USER, 2026-12-08]** monthly limits are deleted too, not reset to the defaults (they were a bug report: "не удалил месячные лимиты"). / Отмена · **Удалить всё** (red).
- Effect **[ASSISTANT — confirm]**: all operations and subscriptions are removed; categories, monthly limits and quick tiles go back to the fresh-install defaults; filters reset. The app stays open in Settings. Empty states then show (История: nothing found; Подписки: "Пока нет").

## 13. Data

- **Everything is derived from one transaction list** — totals, ring, bars, limits usage, history. Keep that single source of truth.
- Transaction: date (day), time, title, category, amount, direction (out/in).
- **Expense categories (15):** Продукты, Кафе, Транспорт, Связь, Досуг, Дом, Здоровье, Одежда, Подарки, Учёба, Спорт, Работа, Поездки, Коммуналка, Другое.
- **Income categories (9):** Зарплата, Подработка, Подарок, Возврат, Проценты, Продажа, Кэшбэк, Вернули долг, Другое.
- Ring segments: Продукты, Транспорт, Кафе, Дом, Связь, Досуг have their own segment; every other expense category is summed into "Другое".
- Default limits (сум): Продукты 2 000 000 · Транспорт 700 000 · Кафе 800 000 · Дом 600 000 · Связь 350 000 · Другое 1 150 000 · Досуг 400 000 (total 6 000 000).
- Subscription: name, amount, day of month, category, active flag.
- The prototype's data is **fake**: "today" is fixed at Saturday 5 December 2026; ~2,350 transactions are generated from January 2024 by a seeded generator; 15 hand-written ones cover 30 Nov – 5 Dec. Replace with real persistence (e.g. Room) and a real clock.
- Weeks start on Monday.

## 13a. Roadmap from the user
1. Comment on a transaction — **built** (§9).
2. **Category management** — **built** (§12a): add, edit, icon and colour. Deleting a category: built later (§12b).
3. History management (details sheet, edit, delete with confirmation) — **built** (§10).

## 14. Not built or unverified — check before relying on it

- Visual verification of almost everything (see the note at the top).
- Spring token values (§5.1) and Compose API names (§2).
- Header scroll-following (§7).
- Subscriptions generating expenses; notifications; editable settings; dark theme; reduced motion; accounts or balance (income has no summary anywhere).
- ~~Edge-swipe back from sub-screens~~ — **built in the app** through predictive back (§5).
- Undo for deletes (the user chose confirmation instead).

## 13b. Roadmap v2 from the user (2026-12-08) — also on the canvas as a sticky next to the prototype
1. Remove the user name from the app — **done** (§12).
2. Move monthly limits next to subscriptions — **done**, the other way round: subscriptions moved into Settings next to monthly limits and categories, and the third tab was removed (§6, §11).
3. Clear all account data — **done** (§12c).
4. Handle category deletion — **done** (§12b).
5. Make notifications really work — **marked done by the user; it is app-side work** (scheduling and delivering system notifications), not part of the design prototype.
6. Subscriptions create a transaction row when their date arrives — **done** (§11.2), with a phone notification per charge.
7. Make currency, week start and theme actually editable — **done** (§12, dark theme §4.2).
8. Multiple asset accounts, with editing of the current balance — **done** (§10a), except choosing the account when adding an operation.
9. Show current balance instead of expenses — **done** (§8.2).
10. Payment templates: opened by press-and-hold on the "+" FAB; managed next to subscriptions and monthly limits — **done** (§11a).
11. Fast navigation in Settings to categories and templates — **done** (§12: tiles at the top of Настройки) **[ASSISTANT interpretation — the user did not describe it; confirm]**.
12. Google Drive — **done**: Настройки → Данные, above "Удалить все данные": a row with a cloud-upload icon, "Google Drive" / "Резервная копия · не подключено" and a chevron. Decided [USER, 2026-12-08]: **backup & restore** (not two-way sync), **daily if the data changed + "Создать копию сейчас"**, one file in Drive's **hidden app folder** (drive.appdata scope). The row opens a sheet: "Подключить Google Drive"; once connected, the last copy's time, "Создать копию сейчас", "Восстановить из копии" (confirm; replaces the phone's data and restarts the app), "Отключить". Needs an Android OAuth client in Google Cloud (package com.cuppie.cupfin + the signing SHA-1).
13. Export and import — **done** [USER, 2026-12-09: "add manual data export and import"]: Настройки → Данные, under Google Drive, two rows like it: **"Экспорт в файл"** (arrow up out of a tray; status "Все данные одним файлом", then "Последний: сегодня, 00:30") opens the system "save as" picker with "CupFin 2026-12-09.cupfin"; **"Импорт из файла"** (arrow down; "Заменит данные на телефоне") opens the file picker, checks the file (an SQLite file with CupFin's tables and a schema no newer than the app's; otherwise a red status "Это не файл данных CupFin" / "Файл сделан более новой версией CupFin…"), then asks "Загрузить данные из файла?" / "Данные на телефоне заменятся данными из «…». Приложение перезапустится." / Отмена · **Загрузить**. The file is the whole database, the same as the Drive copy (`backup/DatabaseFile.kt`), **with the settings written into it as one extra table [USER: "don't forget include everything"]**: theme, currency, week start, the three notification switches and Вход по биометрии. Importing or restoring takes them over (a file from before keeps the phone's). Left out as belonging to the phone: the Google account link, the last export's time, whether the notification permission was asked. A biometric lock restored onto a phone with no screen lock stays off rather than locking the user out. **[OPEN]** a readable export (CSV) for spreadsheets was not asked for.
Work through these one at a time; items 1–11 are done; only Google Drive (12) remains, so ask about the others before building.

## 14a. Still open, unchanged by the app
- §12a: no shortcut from the "Все категории" sheet to the Категории page.
- §13a / §14:  subscriptions creating expenses; notifications; editable settings; dark theme.

## 15. Canvas inventory

- Home variants A · Исходный, B · Крупная цифра (static), C · Плитки and D · Лента дней were **removed from the canvas by the user** on 2026-12-08; B was the chosen one and lives on as the interactive prototype.
- **B · Интерактивный**: the final prototype = `prototype-reference.dc.html`.
- Category chart options: 1 Одна полоса, **2 Кольцо (chosen)**, 3 Полосы по убыванию, 4 Плитки по размеру (static).
- Period picker options: 1 Степпер в шапке, **2 Готовые варианты (chosen)**, 3 Один календарь с уровнями (static).

The remaining static artboards (chart and period-picker options) were not kept up to date with later decisions.
