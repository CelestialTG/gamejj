# gamejj

## stick-scene

Agent skill for drawing stick-figure scenes, vendored from <https://github.com/nilbuild/stick-scene> (MIT):

    .claude/skills/stick-scene/

Ask for "a stick figure scene that shows X" and it pitches metaphors, writes a `<stick-scene>` canvas
scene from `templates/scene.js`, and embeds it in the page.

- Live preview of the runtime + one scene written with the skill: `stick-scene-demo/index.html`
  (serve the repo root, e.g. `python3 -m http.server 8123 --bind 0.0.0.0`).
- Offline check when headless Chromium is unavailable: `node tools/stick-smoke.mjs --scene <id> --src <scene.js>`
  (runs the real runtime in Node with a stub canvas; reports errors, NaN coordinates, edge cropping).
- The skill's own checks want playwright: `npm i playwright@1.56.1` in a scratch dir, then
  `NODE_PATH=<dir>/node_modules node .claude/skills/stick-scene/scripts/frames.mjs --scene <id> --src <scene.js> --frames "idle:0,s:1.6,s:2.4" --out /tmp/sheet.png`
  and `scripts/motion.mjs` for the frame-by-frame glitch pass.
