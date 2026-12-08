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
- **[USER]** One accent colour for the whole app: **black** (`#1b1b1f`). No blue, no pastel category tiles.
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
- **Sub-screens** (Настройки, Месячные лимиты) slide in from the right ≈72 px with fade; back button reverses it.
- **Overlays** (period list, History filters, form calendar): open above content, **darken the background (~40% black)**, **close on outside tap, and that tap must not trigger what is underneath**. **[USER]** asked for exactly this three times, each time replacing a version that pushed content down. Default to this for any dropdown-like control.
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
- Geometry that took three attempts — keep it: each segment's body starts one cap-radius *before* its start angle (hidden under the previous cap) and its rounded tip ends *exactly* at its end angle, so caps never eat into the neighbour. The last segment's cap must be drawn over the first segment's start, front half only. A segment under ~4% collapses to just its badge; **[OPEN]** fold tiny categories into "Другое".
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
- **Categories:** always two rows of four — seven quick tiles plus **"Ещё N"** **[USER: "think through many categories"]**. "Ещё" raises a bottom sheet with search and a scrollable grid; a category picked there moves to the front of the quick tiles. **[USER]** The sheet closes by dragging its header down (velocity-aware), and **Сохранить hides while it is open**. Tiles have icons **[USER]**; selected tile is black and rounder.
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

## 10. История

- Shared header (§7); the header's period pill is this page's date filter **[USER]**.
- **Filter row [USER chose "option 1"]:** one row — search field plus a single round **filter button**. With active filters the button turns black and shows a count; a slim line below names them ("Расходы · Транспорт, Кафе") with **Сбросить**.
  - **[REJECTED]** The previous three stacked rows (search, direction switch, category pill) — "taking too much space".
- **Filter overlay** (§5.2): Все / Расходы / Доходы switch with a sliding indicator; grid of category tiles with **multiple selection [USER]** and "Все" to clear; **Готово**. Only categories that occur in the history are listed. Tile selection is animated (shape on spatial, colour on effects) **[USER]**.
- **List:** grouped by day ("Сегодня", "Вчера", then dates; year shown when not current), each group with its net total on the right; rows show icon, title, "category · time", signed amount. Empty state "Ничего не найдено".
- Rows are read-only. **[OPEN]** edit/delete a transaction.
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
- Tapping a row opens it for editing, prefilled.
- **Delete [USER]:** a **red trash icon on the title row** (bare icon, no background, ~24 px from the right edge, 44 px hit area). History: a text button that was cropped → a red icon in a pale red circle ("too close / too big") → bare icon → moved further from the edge.
- **[USER]** Delete asks for **confirmation**: dialog title `Удалить «<name>»?`, body `Это действие нельзя отменить.`, buttons "Отмена" (grey) and "Удалить" (red). **[USER]** rejected a longer body text.

### 11.4 Edit opens from the row **[USER]**
- The edit form expands out of the tapped row (white → page colour, corners round out) and collapses back into it. Adding still expands from "+".

## 12. Настройки

- Opened by the header gear as a full page sliding from the right, with a back button. The bottom bar stays visible.
- Content: profile card (name **Саидназар [USER]**, initial "С"); **Бюджет → Месячные лимиты**; **Уведомления** (two working switches: "Напоминание вечером", "Превышение лимита"); **Общие** (Валюта: Сум (UZS); Начало недели: Понедельник; Тема: Светлая — read-only); **О приложении** (Версия 1.0).
- **[USER]** Category limits live behind **one menu item**, "Месячные лимиты", which opens its own sub-screen: black card with the monthly total, then seven categories each with spent/limit and a progress bar; tap a category to expand it in place and change the limit with − / + in steps of 50 000. Over-limit rows say "Превышен на N".
- The monthly budget on Главная is the sum of these limits.
- **[OPEN]** Notifications are not implemented; the read-only settings are not editable; limits always refer to the current month.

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

## 14. Not built or unverified — check before relying on it

- Visual verification of almost everything (see the note at the top).
- Spring token values (§5.1) and Compose API names (§2).
- Whole-segment tap on the ring (§8.3).
- Header scroll-following (§7).
- Editing/deleting transactions; subscriptions generating expenses; notifications; editable settings; dark theme; reduced motion; accounts or balance (income has no summary anywhere).
- Edge-swipe back from sub-screens (rely on the system back gesture).
- Undo for deletes (the user chose confirmation instead).

## 15. Canvas inventory

- Row 1 — home variants: A · Исходный, **B · Крупная цифра (chosen)**, C · Плитки, D · Лента дней (static).
- Row 2 — **B · Интерактивный**: the final prototype = `prototype-reference.dc.html`.
- Row 3 — category chart options: 1 Одна полоса, **2 Кольцо (chosen)**, 3 Полосы по убыванию, 4 Плитки по размеру (static).
- Row 4 — period picker options: 1 Степпер в шапке, **2 Готовые варианты (chosen)**, 3 Один календарь с уровнями (static).

Static artboards other than the chosen ones were not kept up to date with later decisions (they still show old data and, in A–D, a placeholder avatar).
