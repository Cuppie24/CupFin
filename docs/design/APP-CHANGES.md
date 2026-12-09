# What the app has that HANDOFF.md doesn't yet say

For Claude Design. Baseline: the HANDOFF revision with the "Sync status" note (Счета, Шаблоны, dark
theme), committed with this file. Markers as in HANDOFF.

## 1. Ring order follows the final values **[USER bug report]** (§8.3)

- HANDOFF §8.3 says the order "follows the *animated* values, so … two segments swap places at the
  moment they are equal in size and nothing jumps". On the phone it did jump: the two arcs, and so their
  colours, swap places mid-animation. The user saw it as "some category colors on the ring change".
- The app now sorts by the **final** values, like the legend, and keeps that order for the whole
  animation. On a period change the ring redraws from the top, so the reorder is not seen.

## 2. Вход по биометрии **[USER]** (§12)

- Настройки has a section **Безопасность** (between Уведомления and Общие) with one switch:
  **"Вход по биометрии"**, subtitle "Отпечаток, лицо или код телефона". Without a screen lock on the
  phone the subtitle reads "Сначала включите блокировку экрана" and the switch stays off.
- Turning it on shows the system prompt first; the switch turns on only after a successful check.
  Turning it off needs no check.
- When on, the app is covered on launch and after being away **for a minute or more [USER: keep one
  minute]**: page-coloured screen, a black 72 dp circle with a white lock icon, "CupFin" (22/800) in the
  centre, a full-width 56 dp **"Разблокировать"** pill at the bottom. The system prompt (fingerprint,
  face, or the phone's PIN as a fallback) opens by itself once; if dismissed, the pill opens it again.
  Success fades the cover out on the effects spring. Back on the cover leaves the app.
- With it on, the recent-apps preview is blank (screenshots still work).
- Dark theme: the cover uses the bg / ink / onInk roles.

## 3. The form's × hides in quick-tile edit mode **[USER]** (§9)

- The × (the shell's "+" turned into the form's close button) used to stay on top in quick-tile edit
  mode and cover the white "Готово". Its alpha now follows the edit mode's fade: it goes out as the
  70 % scrim comes in and returns as the mode closes. No motion of its own.

## 4. Главная: «Сегодня» replaces «Последние операции» **[USER]** (§8.5)

- Every operation dated today, newest first, whatever period the header pill shows; no limit, no date
  in the rows. No operations today: no card.
- Header like a day in История: "Сегодня" 17/800 (−0.3 px) left, the day's net (income − expenses)
  13/700 tabular ink2 right ("−77 000", "+8 923 000", "0"); padding 10 top, 8 bottom, 4 sides.
- Rows as in История: one white card, 28 dp corners, 64 dp rows. A tap opens История on that row.

## 5. Shortcut pages slide over their source **[USER]** (§12, "Back returns to where you came from")

- "Изменить категории ›" (form → "Все категории") and "Изменить шаблоны ›" ("Все шаблоны"): the
  page slides in from the right **over the source, which stays open under it, unchanged**; Настройки
  is not opened. Back (arrow, swipe, system back) just slides the page off: the source is already
  there; no tab in between, no second open animation. Predictive back shows the source under the page.
- Opened from Настройки → tile, the pages still go back to Настройки. A template form opened from the
  Шаблоны page still opens over the page.

## 6. The toast follows the tab bar **[USER]** (§5.4)

- While the tab bar and "+" are out of view (Настройки and its pages; a page opened by a shortcut)
  the toast drops 84 dp into the bar's place: 24 dp above the navigation inset instead of 108 dp.
- The offset is tied to the bar's position frame by frame, so a toast shown while the bar is hidden
  rises with the bar when it comes back.

Mockups of §3–6 with the real sizes and colours: [app-changes-2026-12-09.html](app-changes-2026-12-09.html).
