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
