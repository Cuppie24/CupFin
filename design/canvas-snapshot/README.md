# Canvas sync baseline (not a design spec)

This folder is a **copy of the design canvas as it was at the last canvas-to-app sync**. It exists only so
the next sync can diff the live canvas against it and change the app for what differs. It is not a design
document: the decisions already built live in the code, and the rules in `CLAUDE.md`.

- Canvas: https://claude.ai/artifact/RchNXVAahdE7kCufgvrAe9 ("Трекер расходов — главный экран")
- Synced canvas version: `1796841555-341a`
- Synced on: 2026-12-09 (a tap on Главная's Расходы / Доходы bar or label opens История filtered to
  that direction, 0.10.0).
- Files: the canvas's own files under `project/`, byte for byte (`sha256sum project/*`):
  - `project/HomeHeroLive.dc.html` `6c788a162ea0381ec7c5013525e6c0da69776ae77ae13de5653f5909aafa4290`
  - `project/canvas.json` `449e86be75301368494ce34e60525c1dc45c31c04281671c1f08cac20c465d3c`

The canvas type's own runtime files (`artifact-type/`, `index.html`, `SKILL.md`) are not copied: they are
the same for every canvas and say nothing about the design.

Do not edit these files by hand. They are replaced only by a sync (see "Design" in `CLAUDE.md`).
