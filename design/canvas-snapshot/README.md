# Canvas sync baseline (not a design spec)

This folder is a **copy of the design canvas as it was at the last canvas-to-app sync**. It exists only so
the next sync can diff the live canvas against it and change the app for what differs. It is not a design
document: the decisions already built live in the code, and the rules in `CLAUDE.md`.

- Canvas: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 ("Трекер расходов — главный экран")
- Synced canvas version: `1796886179-7695`
- Synced on: 2026-12-10 (the keypad's right column is 0.6 of a digit column, 0.15.1). Before that, 1796885931-3565 (keypad keys on a light grey square, 0.15.0). Before that, 1796885681-30c8 (the prototype keypad matches 0.14.0: C, a tall backspace and ","; 0 and 000
  share the bottom row). Before that, 1796884955-e551 (Запятая · варианты: five layouts for the "," key; variant C, the four-column
  keypad, built in 0.13.0). Earlier: 1796841628-ac25, the hold-to-delete sheet (0.11.0).
- Files: the canvas's own files under `project/`, byte for byte (`sha256sum project/*`):
  - `project/HomeHeroLive.dc.html` `444dcda25bcb35210c24f49cd2b45606fab0d2a78a3d946c2d8da5f83c6bf994`
  - `project/KeypadComma.dc.html` `48a2d3a72138f51407499e2ef210815c3a19731cb246a097f92bce1e5537c0cb`
  - `project/canvas.json` `74d9f5a7c1f9713b44c0a78b0e24781712dbb617256c03fa303e2149f1aa58ad`

The canvas type's own runtime files (`artifact-type/`, `index.html`, `SKILL.md`) are not copied: they are
the same for every canvas and say nothing about the design.

Do not edit these files by hand. They are replaced only by a sync (see "Design" in `CLAUDE.md`).
