# CupFin: what the app does that HANDOFF.md and the prototype don't yet

Baseline: the HANDOFF and prototype sent on 2026-12-08 (repo commit `4f564bf`). Everything below is
built in the Android app since then and should be folded into HANDOFF.md and the prototype. Section
numbers refer to HANDOFF.md. Markers as in HANDOFF: **[USER]** the user asked for it, **[ASSISTANT]**
a call made while building. Internal work (refactors, crash fixes, performance) is left out.

## 1. Swipe between tabs **[USER]** (§5.2, §6)

- A horizontal swipe anywhere on a tab page goes to the neighbouring tab. Nothing on the tab pages
  scrolls sideways, so it conflicts with nothing.
- **[USER]** The pages simply move with the finger, full width: the current page and its neighbour side
  by side, **no fade or scale** ("on manual tab swipe just swipe pages, don't use appearing animation").
- Release past 22 % of the width, or a flick faster than 500 dp/s, completes the move on the spatial
  spring, carrying the finger's speed; otherwise both pages spring back.
- On the first and last tab, pulling outward rubber-bands (the page moves at 20 % of the finger).
- The tab bar's indicator moves to the new tab when the swipe completes.
- **Tapping** a tab is unchanged: shared axis X, 72 px travel with cross-fade.

## 2. Ring and legend ordered by amount **[USER]** (§8.3)

- Replaces "seven fixed segments, in this order". The ring starts at the top and runs clockwise from the
  **largest category to the smallest**; the legend below lists them in the same order. Ties keep the
  catalogue order. Colours stay with their category.
- The order is the final one from the first frame of an animation and holds while the segments
  spring to their new sizes. (Following the animated values swapped two segments' colours mid-animation
  whenever one grew past the other; the user saw it as colours changing on the ring.)

## 3. Ring icon badges need more room **[USER bug report]** (§8.3)

- An icon badge appeared on a small green segment it did not fit. A segment now shows its badge only if
  the arc is at least **~21°**: the badge's diameter plus the cap's white rim. This replaces "~16° /
  4.5 %". Percentage labels are unchanged (≥ ~14°).

## 4. Predictive back on every layer; the layer opened last closes first **[USER bug report]** (§5.2)

- Every layer answers the back gesture the same way. While the edge swipe is held, it shrinks by up to
  5 % towards where it is anchored; release closes it; cancelling springs it back. The layers are:
  - bottom sheets: details, filter, category editor, "Все категории"; they shrink towards the bottom
    edge;
  - the form's date calendar, towards its top-right corner;
  - the comment field;
  - quick-tile edit mode, where the tiles shrink over the scrim;
  - confirm dialogs;
  - the period dropdown, by 10 % towards its top;
  - sub-pages;
  - the add form itself.
- **Back closes only the layer opened last.** Examples:
  - Настройки → Категории → editor sheet: back closes the sheet, not the page (it used to close the
    page).
  - In the add form, back closes the calendar, "Все категории", the comment field or tile edit mode
    first, and only then the form.
- **[ASSISTANT]** "Все категории" is now the same sheet component as every other sheet. The only
  difference: it adds no scrim of its own, because the form is already behind it. A tap on the strip
  above it closes it, like a tap outside any sheet.
- §14 lists "Edge-swipe back from sub-screens (rely on the system back gesture)" as not built. It is now
  built, through predictive back.

## 5. Closing an edit over the details sheet **[USER bug report]** (§9, §10)

- История → row → Изменить → the form; closing it collapses the form back into Изменить.
- The form's X (the "+" turned grey X) now **fades out together with the form**, because the details
  sheet covers the "+" button's spot. Before, it turned back into the black "+" on top of the sheet and
  vanished in a single frame at the end. Opening from Изменить, the X fades in with the form.
- Rule: nothing that is still on screen when an animation ends may pop. Anything a layer covers fades
  with that layer.

## 6. One trash icon **[ASSISTANT]**

- The prototype has two bin glyphs: a straight-bottom bin in the details sheet and a rounded bin in the
  subscription form. The app uses the **rounded one everywhere**:
  `M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3`.

## 7. App icon **[USER]**

- The user's dollar glyph (`dollar-icon-all-sizes.zip`), dark `#1b1b1f` on white, as an adaptive
  icon with a monochrome layer for Android's themed icons.

## 8. Вход по биометрии **[USER]** (§12)

- Настройки has a new section **Безопасность** (between Уведомления and Общие) with one switch:
  **"Вход по биометрии"**, subtitle "Отпечаток, лицо или код телефона". If the phone has no screen lock
  the subtitle reads "Сначала включите блокировку экрана" and the switch stays off.
- Turning it on shows the system prompt first; the switch turns on only after a successful check.
  Turning it off needs no check.
- When it is on, the app is covered on launch and after being away **for a minute or more**
  **[USER: keep one minute]**: page-coloured screen, a black 72 dp circle with a white lock icon, "CupFin" (22/800)
  in the centre, and a full-width 56 dp **"Разблокировать"** pill at the bottom. The system prompt
  (fingerprint, face, or the phone's PIN as a fallback) opens by itself once; if dismissed, the pill
  opens it again. Success fades the cover out on the effects spring. Back on the cover leaves the app.
- With it on, the recent-apps preview is blank (screenshots still work).

## Still open from HANDOFF, unchanged

- §12a: no shortcut from the "Все категории" sheet to the Категории page.
- §13a / §14: deleting a category; subscriptions creating expenses; notifications; editable settings;
  dark theme; accounts and balance.
