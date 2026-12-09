# Canvas sync baseline (not a design spec)

This folder is a **copy of the design canvas as it was at the last canvas-to-app sync**. It exists only so
the next sync can diff the live canvas against it and change the app for what differs. It is not a design
document: the decisions already built live in the code, and the rules in `CLAUDE.md`.

- Canvas: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 ("Трекер расходов — главный экран")
- Synced canvas version: `1796837028-f34a`
- Synced on: 2026-12-09 (after the swipe-down-to-close form and the toast that follows the bar). Re-checked the
  same day: the canvas was unchanged, but its hidden accounts had never been built; they are now (0.9.0).
- Files: the canvas's own files under `project/`, byte for byte (`sha256sum project/*`):
  - `project/HomeHeroLive.dc.html` `6db633e8f4c16596a7fab891f2e03667356c5c8185100942af5f2c42f8750555`
  - `project/canvas.json` `449e86be75301368494ce34e60525c1dc45c31c04281671c1f08cac20c465d3c`

The canvas type's own runtime files (`artifact-type/`, `index.html`, `SKILL.md`) are not copied: they are
the same for every canvas and say nothing about the design.

Do not edit these files by hand. They are replaced only by a sync (see "Design" in `CLAUDE.md`).
