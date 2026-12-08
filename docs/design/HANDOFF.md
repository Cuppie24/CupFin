# Expense tracker — design handoff for Claude Code

This document records every product, design and motion decision made while prototyping the app, so you can build it without re-asking. It was written by the assistant that built the prototype with the user (Saidnazar).

**Files that come with it**

- `prototype-reference.dc.html` — the final interactive prototype (one file, ~1,400 lines). It is the source of truth for exact values, copy, layout numbers and logic. It runs only inside the design canvas it was made in (it depends on that host's runtime), so read it as a specification, do not try to run it.
- Live canvas with all artboards: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 (private to the user).

**How to read the status markers**

- **[USER]** — the user asked for this explicitly. Do not change it without asking.
- **[ASSISTANT]** — the assistant's choice; the user saw it and did not object. Reasonable to keep, fine to challenge.
- **[REJECTED]** — tried and explicitly reverted or declined by the user. Do not reintroduce.
- **[OPEN]** — undecided or not built. Ask before assuming.

**One thing to know about verification.** The prototype's logic was tested headlessly (functions called directly in Node, values inspected). Almost nothing was verified visually by the assistant; the user was the one looking at the screen and reporting problems. Treat pixel values as intent, not as proven.

---

## 1. Product in one paragraph

A personal expense tracker for one user, Russian-language UI, currency Uzbek sum ("сум"). Three tabs: **Главная** (overview for a chosen period), **История** (transaction list with filters), **Подписки** (recurring subscriptions). A "+" button adds a transaction (or a subscription when on the Подписки tab). Settings open from a gear in the header. The user's two stated priorities, from the first message: **smoothness** and **design**.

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
- **[USER, later decision]** **Category colour is visible everywhere**: each category has a colour (one of seven: `#257de0 #f47230 #00b894 #f2a600 #ee7fac #008a17 #6a4ce2`) and its **icon is drawn in that colour** wherever the category appears — form tiles, the "Все категории" sheet, History rows, the details sheet, filter chips, limits, subscriptions, the last-transaction card — and the home ring and its legend take their segment colours from the categories. Only the icon is coloured: backgrounds stay grey, text stays dark, and a **selected tile/chip is still black with a white icon**. The user was told this makes the app busier and chose it over "ring only" and "no colours".
- Neutrals in use **[ASSISTANT]**: page ground `#f3f3f9`; card surface `#ffffff`; tonal container `#e3e2ea`; stronger tonal `#d2d1da`; track `#ececf2` / `#dcdbe6`; secondary text `#5c5d68`; tertiary `#45464f`; disabled/handle `#a9aab5`.
- Active/selected states are **black fill with white content** (grey-on-grey was unreadable after the accent change).
- Exceptions to "black only":
  - **[USER]** The **category ring** on Главная is in colour (seven colours, §8.3). Colour appears nowhere else for categories; category icons elsewhere are black on grey.
  - **[USER]** **Delete** is red: icon `#b3261e`; destructive button fill `#b3261e` with white text.
  - **[USER, then removed]** A green "less than previous period" line existed on the Statistics page; that page was replaced, so it is gone. If a comparison line returns, the user wanted it green (`#17753a`) when spending is lower.
- **[REJECTED]** A muted/earthy palette for the charts ("naah, revert").
- **[OPEN]** Dark theme: not designed. Settings shows "Тема: Светлая" as a read-only line.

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
| Spatial, slow (ring segment values) | 200 | 0.8 |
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

## 6. App structure and navigation

- **Bottom bar [USER-approved variant "B"]:** a floating pill with three tab icons on the left, and a separate rounded-square "+" button (72 px, radius 24) on the right. The active tab has a black indicator pill that slides between icons on a fast spring and stretches slightly while moving; the active icon is white.
- **Tabs [USER]:** 1 Главная (home icon), 2 История (clock with back-arrow), 3 Подписки (stack of cards — **[ASSISTANT]** icon choice after the user said "change tab icon" without naming one; confirm).
- History of the third tab, so you do not repeat it: Budgets → **[REJECTED]** → Settings → **[REJECTED]** ("it was a bad idea") → **Subscriptions only [USER]**.
- History of the second tab: Statistics → **[REJECTED]** ("the home page is already statistics") → **История [USER]**.
- **"+" is context-aware [ASSISTANT]:** on Подписки it adds a subscription; elsewhere a transaction.

## 7. Shared header

- **[USER]** One header row shared by Главная and История: **period pill on the left, settings gear on the right**.
- **[USER]** The row **stays in place during the tab switch** (it is not part of the sliding pages).
- **[USER]** The right-hand control is a **gear icon** (light grey round button), not a profile avatar. It opens Настройки as a **full page** (§12). History: avatar circle → avatar opening a context menu **[REJECTED]** → gear opening a full page.
- On Подписки the period pill is hidden (the page has no period); the gear remains. That page shows its own title "Подписки" on the left.
- **[REJECTED]** A sticky/pinned header ("revert sticky bar"). The header **scrolls away with the page**. Because it is now a shared element above the pages, the prototype moves it by the active page's scroll offset. **[OPEN]** If this proves janky, ask the user whether pinning is now acceptable — the assistant suggested it and got no answer.
- The gear rotates ~60° on a spring when settings open.

## 8. Главная (home)

Layout order **[USER]**: big total and budget line → category ring → bar chart → last transaction. The page scrolls.

### 8.1 Period
- **[USER]** The period picker is **"option 2": a list of shortcuts**, opened from the header pill as an overlay (§5.2):
  - Сегодня · Эта неделя · Этот месяц (default **[USER]**) · Прошлый месяц · Этот год · Всё время — each row shows its total on the right; selected row is black.
  - Below a divider: **Свой период…** → switches the same panel to a month calendar: tap first day, then last day (same day twice = one day); days between show as one band; "Назад к списку" returns.
- **[REJECTED]** The five-mode picker (День / Неделя / Месяц / Год / Период with calendar, month grid, swipeable year strip). The user built it up over several requests, then called it "too complicated" and chose option 2. Mockups of the two unchosen alternatives (header stepper; single zooming calendar) remain on the canvas.
- The pill label: shortcut name if one matches, otherwise the dates.
- **Date label rules [USER bug report]:** if the range spans two years, show both years: `1 апр 2025 – 5 дек 2026`. Same year but not the current one: year once at the end (`1 апр – 5 июн 2025`). Current year: no year. Same month: `1–5 дек`.
- **The period is shared between Главная and История [USER].**

### 8.2 Total and budget line
- Caption "Потрачено", then the big number (84 px, weight 800) with the unit beside it (§4.4). The number counts up on an effects spring.
- **For a month period:** a thick progress bar (20 px) of spent vs. monthly budget; left text "из 6 000 000 сум" (**[USER]**: "instead show all balance" — the assistant interpreted this as the full budget; the user resolved the thread without objection, but the wording was ambiguous), right text "осталось N" or "перерасход N". Monthly budget = sum of category limits (§12.2).
- **For any other period:** no bar; left "N дн.", right "в среднем N в день".

### 8.3 Category ring **[USER]**
- Chosen from four chart options; the user picked the ring and supplied a reference image for its style. **[REJECTED]** single stacked bar, ranked bars, treemap (all still on the canvas).
- Thick ring (radius 80, stroke 28 in a 260 px box). Each segment ends in a **rounded cap that overlaps the start of the next segment**, with a thin white edge on the overlapping side only. A **white badge with the category icon** sits on each cap. **Percentages outside** the ring at each segment's mid-angle. Period total in the centre.
- Geometry that took five attempts — keep it: each segment's body starts one cap-radius *before* its start angle (hidden under the previous segment's cap) and ends in a round cap exactly at its end angle, so tiny segments stay visible as crescents. Segments are painted last-to-first, so each cap lies over the start of the next segment. **The closing joint at the top is a cyclic overlap and needs three pieces** (rewritten twice after [USER] bug reports):
  1. an **underlay arc in the first non-zero segment's colour beneath all segments** in the zone of the last cap — it fills the corners around the last cap while small segments near the joint stay on top; the first segment's own body therefore starts exactly at the top (+~2.5 px), not early;
  2. the **last non-zero segment's cap re-drawn on top of everything** (white front-half halo, then the cap in *that segment's* colour), because a small first segment's round cap reaches back past the top and would otherwise sit on the last cap. If the last segment is itself shorter than a cap, draw only the part of its cap not covered by the previous cap (a crescent), or it hides its small neighbours;
  3. the **first segment's white halo is only the front half** of the circle; a full halo would cut into the underlay behind it.
  Test with: one dominant first category + several tiny ones; one dominant *last* category + several tiny ones (the reported case: Досуг 91%); a tiny first + large last; a single category; categories at 0. In a real app prefer building this from arc paths with a proper clip/mask rather than copying the prototype's layering literally.
- **[USER]** Percentage labels and icon badges appear only on segments large enough to hold them (labels ≥ ~14° of arc, icons ≥ ~16°); several tiny adjacent segments otherwise print their labels on top of each other.
- Seven fixed segments, in this order and colour (palette passed a colour-blindness check; four of the colours are light on white, so the legend must stay):

| # | Category | Colour |
|---|---|---|
| 1 | Продукты | `#257de0` |
| 2 | Транспорт | `#f47230` |
| 3 | Кафе | `#00b894` |
| 4 | Дом | `#f2a600` |
| 5 | Связь | `#ee7fac` |
| 6 | Другое (everything else) | `#008a17` |
| 7 | Досуг | `#6a4ce2` |

- Legend under the ring: one row per category (dot, name, amount, small arrow), single column — two columns wrapped the amounts **[USER bug report]**.
- **[USER]** Bars for the **current month show the current week and the four previous weeks, never future weeks** — a rolling five weeks ending with this one, even when earlier weeks belong to the previous month (labels "23–29", "30–6"). Their values are whole-week totals, so they do not add up to the month total shown above. Past months keep their own calendar weeks. **[OPEN]** the same "no future buckets" rule for the current week (future days) and current year (future months) was not requested.
- **[USER]** Ring icons: a segment shows its icon badge **only if the segment is big enough to hold it** (about 4.5% of the ring, 16° of arc); smaller segments keep their colour and percentage but no icon, so badges never overlap. A category with 0 in the period draws nothing on the ring: no end cap, no icon, no "0%" label.
- **[USER]** The legend lists **only categories with spending in the selected period**; a category with 0 is hidden (and returns when the period changes). Legend names and colours come from the category, so renaming or recolouring it in Settings updates the legend.
- **[USER]** Tapping a category — **the whole coloured segment, its cap, the badge, or the legend row** — opens История filtered to that category, keeping the period. "Другое" selects all the categories folded into it. (In the prototype only the badge reliably responded; the user asked for the whole segment. Make the full arc a hit target.)
- Empty period: "За этот период расходов нет" instead of the ring.
- Animation: ring draws in clockwise; values re-spring on period change and save.

### 8.4 Bar chart
- Buckets adapt to the period: week → 7 days; month → weeks (split at Mondays); year → 12 months; all time → years; custom range → days (≤14), weeks (≤84 days), months, or years. A single day has no chart.
- Title "По дням / По неделям / По месяцам / По годам"; the selected bar's label and amount at the top right.
- Tap a bar to select it: it widens slightly and tightens its corners (spatial) and darkens to black (effects). Default selection: the bucket containing today, else the last.

### 8.5 Last transaction
- One row: icon tile, title, "category · time", signed amount. Pops slightly when a new transaction is saved.

### 8.6 Earlier home variants
- Four static variants A–D are on the canvas. **[USER]** chose **B ("Крупная цифра")**; everything above evolved from it.

## 9. Add / edit form

Opens by container transform from "+" (§5.2). Behind it the page darkens (~55%), which the user asked for after disliking the first version; the expanding container keeps rounded corners throughout (24 → 40) **[USER]**.

- **[USER]** The **close button is exactly where "+" was**: the plus rotates 45° into an X in place. **Сохранить** sits to its left, where the navigation pill was.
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
- **Saving:** inserts the transaction into history by date; every screen recalculates from history. **Income is not counted as spending** (no effect on total, ring, bars or limits); it appears in История and as the last transaction.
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
- **Transaction details [USER roadmap item 3]**: tapping a row opens a bottom sheet (same component and swipe rules as the other sheets) with the icon, title, "category · расход/доход", the signed amount, date and time, and the **comment** block — **[USER]** shown only when the transaction has a comment; with no comment the block is absent, not an empty placeholder. **Red trash icon in the top-right corner [USER]**, with the confirm dialog ("Удалить операцию?" / "Это действие нельзя отменить.") **[USER]**. A black **"Изменить"** button opens the add form filled with the transaction, expanding from that button (container transform). **[USER]** The details sheet **stays open underneath** the form: after saving or cancelling you are back on the sheet, which shows the updated transaction. Saving replaces the record (it moves if the date changed); closing the form discards the edit and the next "+" starts clean. Deleting or editing recomputes every screen.
- **Income is green [USER]**: the amount of an income transaction is shown in green (`#0b7a32`, with its "+" sign) in History rows, in the details sheet and on the home "last transaction" card; expenses stay black. The sign stays, so colour is not the only cue.
- **Comment in the list**: when a transaction has a comment it is appended to the row's grey subtitle ("Продукты · 14:20 · обед с Тимуром", one line, ellipsis) and the History search also matches it **[ASSISTANT]**.
- Paging: 40 rows, then "Показать ещё · осталось N".

## 11. Подписки

### 11.1 Page
- Title "Подписки". Black summary card: "Списывается в месяц", total of active subscriptions, and "Ближайшее: <name>, <date>".
- List rows: icon, name, "amount · след. <date>" (or "на паузе"), and a **pause switch**. Paused rows are dimmed and excluded from the total.
- Hint under the list; empty-state text when there are none.

### 11.2 Rules
- **[USER]** **"Subscription" is not a spending category.** Each subscription has an ordinary category (e.g. Досуг, Работа). A "Работа" category was added for this.
- **[OPEN]** Subscriptions are not linked to transactions: they do not create expenses on charge dates. Offered twice, not requested.

### 11.3 Add / edit / delete **[USER]**
- "+" on this tab opens the same form in subscription mode: a **hero title** at the top — "Новая подписка" / "Изменить подписку" **[USER]** — a name field in place of the expense/income switch, and a **day-of-month** date pill ("15-го числа"; any day selectable). Everything below shifts down ~48 px and keypad keys are 62 px instead of 70 to fit.
- **Date pill wording [USER]**: in both form modes the date pill shows a relative word for today, yesterday and tomorrow ("Сегодня", "Вчера", "Завтра"); other days show the date ("Вт, 1 дек" for a transaction, "10-го числа" for a subscription). Tomorrow is reachable only in subscription mode.
- Tapping a row opens it for editing, prefilled.
- **Delete [USER]:** a **red trash icon on the title row** (bare icon, no background, ~24 px from the right edge, 44 px hit area). History: a text button that was cropped → a red icon in a pale red circle ("too close / too big") → bare icon → moved further from the edge.
- **[USER]** Delete asks for **confirmation**: dialog title `Удалить «<name>»?`, body `Это действие нельзя отменить.`, buttons "Отмена" (grey) and "Удалить" (red). **[USER]** rejected a longer body text.

### 11.4 Edit opens from the row **[USER]**
- The edit form expands out of the tapped row (white → page colour, corners round out) and collapses back into it. Adding still expands from "+".

## 12. Настройки

- Opened by the header gear as a full page sliding from the right; the gear becomes the back button and the bottom bar and "+" hide (see §5).
- Content: profile card (name **Саидназар [USER]**, initial "С"); **Бюджет → Месячные лимиты**; **Уведомления** (two working switches: "Напоминание вечером", "Превышение лимита"); **Общие** (Валюта: Сум (UZS); Начало недели: Понедельник; Тема: Светлая — read-only); **О приложении** (Версия 1.0).
- **[USER]** Category limits live behind **one menu item**, "Месячные лимиты", which opens its own sub-screen: black card with the monthly total, then seven categories each with spent/limit and a progress bar; tap a category to expand it in place and change the limit with − / + in steps of 50 000. Over-limit rows say "Превышен на N".
- The monthly budget on Главная is the sum of these limits.
- **[OPEN]** Notifications are not implemented; the read-only settings are not editable; limits always refer to the current month.

## 12a. Категории (category management)
- **Placement [ASSISTANT — the user said "decide"]**: Settings → **"Категории"** row (under "Месячные лимиты") → a sub-screen like the limits page (slides from the right, swipe right to go back). Reason: managing categories is occasional setup; the "Все категории" sheet in the form is for picking fast. **[OPEN]** no shortcut from that sheet to this page yet.
- **Page**: **[USER]** creating a category is rare, so the entry point is small: a **"+" icon button on the right of the title row** (48 px grey circle, same style as the back button). Below, two groups, "Расходы" and "Доходы", each a **4-column grid of tiles [USER]** — the same 80 px tile as in the add form (coloured icon over the name), white on the grey page. Tapping a tile edits it. **[REJECTED]** a list of full-width rows: "taking too much space". **[REJECTED]** (a) a "+ Новая категория" row at the end of each group; (b) a large black full-width button at the top — "too big, as if we are suggesting the user click it".
- **Editor = bottom sheet** (same sheet component and swipe rules): title ("Изменить категорию" / "Новая категория"), **for a new category a Расход / Доход switch [USER]** (same sliding switch as the add form; an existing category cannot change direction), a name field with a live preview of the icon in the chosen colour (max 14 characters so it fits a tile), a **6 × 4 grid of 24 icons** (selected = black with white icon), a row of **7 colour swatches** (selected has a ring), and "Сохранить" (dimmed and inert while the name is empty).
- Saving an edit updates the category everywhere at once; transactions whose title was the old category name are renamed with it. A new category is inserted before "Другое" and appears in the form's "Все категории" list immediately.
- **Limits of the prototype**: the ring still has seven fixed slots (Продукты, Транспорт, Кафе, Дом, Связь, Другое, Досуг); a new category's spending is counted in "Другое" there. **[OPEN]** make the ring "top N by spending + Другое" so user-created categories can get their own segment. Two categories may share a colour (seven colours, more categories).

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
2. **Category management** — **built** (§12a): add, edit, icon and colour. Deleting a category was not requested and is not built **[OPEN]**.
3. History management (details sheet, edit, delete with confirmation) — **built** (§10).

## 14. Not built or unverified — check before relying on it

- Visual verification of almost everything (see the note at the top).
- Spring token values (§5.1) and Compose API names (§2).
- Whole-segment tap on the ring (§8.3).
- Header scroll-following (§7).
- Subscriptions generating expenses; notifications; editable settings; dark theme; reduced motion; accounts or balance (income has no summary anywhere).
- Edge-swipe back from sub-screens (rely on the system back gesture).
- Undo for deletes (the user chose confirmation instead).

## 15. Canvas inventory

- Row 1 — home variants: A · Исходный, **B · Крупная цифра (chosen)**, C · Плитки, D · Лента дней (static).
- Row 2 — **B · Интерактивный**: the final prototype = `prototype-reference.dc.html`.
- Row 3 — category chart options: 1 Одна полоса, **2 Кольцо (chosen)**, 3 Полосы по убыванию, 4 Плитки по размеру (static).
- Row 4 — period picker options: 1 Степпер в шапке, **2 Готовые варианты (chosen)**, 3 Один календарь с уровнями (static).

Static artboards other than the chosen ones were not kept up to date with later decisions (they still show old data and, in A–D, a placeholder avatar).
