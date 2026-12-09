# Canvas sync baseline (not a design spec)

This folder is a **copy of the design canvas as it was at the last canvas-to-app sync**. It exists only so
the next sync can diff the live canvas against it and change the app for what differs. It is not a design
document: the decisions already built live in the code, and the rules in `CLAUDE.md`.

- Canvas: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 ("Трекер расходов — главный экран")
- Synced canvas version: `1796841628-ac25`
- Synced on: 2026-12-09 (Удалить все данные: the hold-to-delete sheet, 0.10.0). This version also holds
  1796841555-341a's tap on the money in/out bar → История, which another task builds; it is not in the app
  until that lands.
- Files: the canvas's own files under `project/`, byte for byte (`sha256sum project/*`):
  - `project/HomeHeroLive.dc.html` `d838cec610f971c8b62ad1a4f04e350e92fc5091a5226ff4a194eec959064ca9`
  - `project/canvas.json` `449e86be75301368494ce34e60525c1dc45c31c04281671c1f08cac20c465d3c`

The canvas type's own runtime files (`artifact-type/`, `index.html`, `SKILL.md`) are not copied: they are
the same for every canvas and say nothing about the design.

Do not edit these files by hand. They are replaced only by a sync (see "Design" in `CLAUDE.md`).
