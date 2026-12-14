// Offline smoke test for a stick-scene: loads the real runtime + a scene in Node with a stub canvas,
// steps the idle loop and the whole action at 60 fps, and reports exceptions / NaN coordinates / NaN joints.
// usage: node tools/stick-smoke.mjs [--skill <dir>] --scene <id> --src <scene.js> [--src more.js]
import { readFileSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
import { createContext, runInContext } from 'node:vm';

const here = dirname(new URL(import.meta.url).pathname);
const args = process.argv.slice(2);
const opt = { src: [] };
for (let i = 0; i < args.length; i += 2) {
  const k = args[i].replace(/^--/, '');
  if (k === 'src') opt.src.push(args[i + 1]);
  else opt[k] = args[i + 1];
}
if (!opt.scene || !opt.src.length) {
  console.error('need --scene <id> and --src <scene.js>');
  process.exit(1);
}
const skillDir = resolve(here, opt.skill || '../.claude/skills/stick-scene');

const problems = [];
const crops = [];
const NUMERIC = { moveTo: 2, lineTo: 2, quadraticCurveTo: 4, bezierCurveTo: 6, arc: 5, arcTo: 4, ellipse: 6, rect: 4, fillRect: 4, clearRect: 4, translate: 2, scale: 2, rotate: 1, setTransform: 6 };
const CW = 380, CH = 230;
const PTS = { moveTo: [[0, 1]], lineTo: [[0, 1]], quadraticCurveTo: [[2, 3]], bezierCurveTo: [[4, 5]], arc: [[0, 1]], arcTo: [[0, 1], [2, 3]], rect: [[0, 1]], fillRect: [[0, 1]], translate: [[0, 1]] };
PTS.fillText = [[1, 2]];
function makeCtx() {
  const ctx = {
    canvas: { width: CW, height: CH },
    fillStyle: '#000', strokeStyle: '#000', lineWidth: 1, lineCap: 'round', lineJoin: 'round',
    globalAlpha: 1, font: '10px sans-serif', textAlign: 'center', textBaseline: 'alphabetic',
    measureText: (s) => ({ width: String(s).length * 5.2 }),
    m: [1, 0, 0, 1, 0, 0], stack: [], bbox: null,
  };
  const mul = (a, b) => [a[0] * b[0] + a[2] * b[1], a[1] * b[0] + a[3] * b[1], a[0] * b[2] + a[2] * b[3], a[1] * b[2] + a[3] * b[3], a[0] * b[4] + a[2] * b[5] + a[4], a[1] * b[4] + a[3] * b[5] + a[5]];
  const pt = (x, y) => {
    if (!Number.isFinite(x) || !Number.isFinite(y)) return;
    const m = ctx.m;
    const px = m[0] * x + m[2] * y + m[4], py = m[1] * x + m[3] * y + m[5];
    if (!ctx.bbox) ctx.bbox = [px, py, px, py];
    else ctx.bbox = [Math.min(ctx.bbox[0], px), Math.min(ctx.bbox[1], py), Math.max(ctx.bbox[2], px), Math.max(ctx.bbox[3], py)];
  };
  const noop = (name) => (...vals) => {
    const n = NUMERIC[name] || 0;
    for (let i = 0; i < n; i++) {
      if (typeof vals[i] !== 'number' || !Number.isFinite(vals[i])) {
        problems.push(`g.${name} got non-finite arg #${i}: ${vals[i]}`);
        return;
      }
    }
    for (const pair of PTS[name] || []) pt(vals[pair[0]], vals[pair[1]]);
    if (name === 'scale') ctx.m = mul(ctx.m, [vals[0], 0, 0, vals[1], 0, 0]);
    if (name === 'translate') ctx.m = mul(ctx.m, [1, 0, 0, 1, vals[0], vals[1]]);
    if (name === 'rotate') ctx.m = mul(ctx.m, [Math.cos(vals[0]), Math.sin(vals[0]), -Math.sin(vals[0]), Math.cos(vals[0]), 0, 0]);
    if (name === 'setTransform') ctx.m = vals.slice(0, 6);
    if (name === 'save') ctx.stack.push(ctx.m.slice());
    if (name === 'restore') ctx.m = ctx.stack.pop() || [1, 0, 0, 1, 0, 0];
    if (name === 'clearRect') ctx.bbox = null;
  };
  for (const k of Object.keys(NUMERIC)) ctx[k] = noop(k);
  for (const k of ['beginPath', 'closePath', 'fill', 'stroke', 'save', 'restore', 'fillText', 'strokeText', 'clip', 'setLineDash', 'drawImage']) {
    ctx[k] = noop(k);
  }
  return ctx;
}

const g = makeCtx();
const el = () => ({ style: {}, dataset: {}, classList: { add() {}, remove() {} }, setAttribute() {}, getAttribute: () => null, appendChild() {}, addEventListener() {}, querySelectorAll: () => [], getContext: () => g, getBoundingClientRect: () => ({ width: 380, height: 230, left: 0, top: 0 }) });
class HTMLElementStub {
  constructor() {
    this.style = {};
    this.dataset = {};
    this.attrs = {};
    this.classList = { add() {}, remove() {}, toggle() {} };
  }
  setAttribute(k, v) { this.attrs[k] = v; }
  getAttribute(k) { return this.attrs[k] ?? null; }
  removeAttribute(k) { delete this.attrs[k]; }
  addEventListener() {} removeEventListener() {}
  appendChild(c) { return c; } removeChild() {}
  querySelector() { return null; } querySelectorAll() { return []; }
  getBoundingClientRect() { return { width: 380, height: 230, left: 0, top: 0 }; }
}
const sandbox = {
  console,
  HTMLElement: HTMLElementStub,
  devicePixelRatio: 1,
  document: { hidden: false, head: el(), body: el(), documentElement: el(), createElement: el, getElementById: () => null, querySelector: () => null, querySelectorAll: () => [], addEventListener() {}, fonts: { ready: Promise.resolve(), add() {} } },
  customElements: { _m: new Map(), get(n) { return this._m.get(n); }, define(n, c) { this._m.set(n, c); } },
  matchMedia: () => ({ matches: false, addEventListener() {}, addListener() {} }),
  requestAnimationFrame: () => 0,
  cancelAnimationFrame() {},
  ResizeObserver: class { observe() {} unobserve() {} disconnect() {} },
  setTimeout, clearTimeout, Math, Date, Object, Array, JSON, Number, String, Boolean, Map, Set, Promise,
};
sandbox.window = sandbox;
sandbox.globalThis = sandbox;
createContext(sandbox);
runInContext(readFileSync(resolve(skillDir, 'runtime/stick.js'), 'utf8'), sandbox, { filename: 'stick.js' });
// Watch every figure the scene draws, so we can check arm reach. Must happen before scenes load,
// because scenes destructure `fig` from RIG at load time.
const R0 = sandbox.RIG;
const REACH = 42 * R0.FS; // UARM + FARM, scaled by the figure scale
const figs = [];
const origFig = R0.fig;
R0.fig = function (...a) {
  const J = origFig.apply(this, a);
  if (J && J.w) figs.push(J.w);
  return J;
};
for (const f of opt.src) {
  runInContext(readFileSync(resolve(f), 'utf8'), sandbox, { filename: f });
}

const R = sandbox.RIG;
const def = sandbox.SCENES[opt.scene];
if (!def) {
  console.error(`scene "${opt.scene}" not registered. Registered: ${Object.keys(sandbox.SCENES).join(', ') || '(none)'}`);
  process.exit(1);
}
const H = R.H, GY = R.GY, E = R.E, seg = R.seg;
const S = Math.min(230 / H, 380 / (def.width || 380));
const gy = 230 - (H - GY) * S;

const TOL = 2;
function checkFrame(label) {
  const b = g.bbox;
  if (!b) return;
  if (b[0] < -TOL || b[1] < -TOL || b[2] > CW + TOL || b[3] > CH + TOL) {
    crops.push(`${label}: drawing reaches ${(b[0]).toFixed(0)},${(b[1]).toFixed(0)} → ${(b[2]).toFixed(0)},${(b[3]).toFixed(0)} (canvas is ${CW}x${CH})`);
  }
}
const state = (t, on, u, n) => ({ t, on, u, w: on ? E.sm(seg(u, 0, 0.07)) * E.sm(1 - seg(u, 0.93, 1)) : 0, n: n || 0, since: on ? 0 : 3, st: {}, wave: 0, wt: -1, hover: false });

// idle loop: 12 s at 60 fps
for (let f = 0; f < 12 * 60; f++) {
  const t = f / 60;
  g.setTransform(1, 0, 0, 1, 0, 0);
  g.clearRect(0, 0, 380, 230);
  g.save();
  g.translate(190, gy);
  g.scale(S, S);
  R.setSettle(1);
  try {
    def.draw(g, state(t, false, 0, 0));
  } catch (e) {
    problems.push(`idle threw at t=${t.toFixed(2)}: ${e.message}`);
    break;
  }
  checkFrame(`idle t=${t.toFixed(2)}`);
  g.restore();
}
// one full action at 60 fps
for (let f = 0; f <= 60 * (def.dur || 6); f++) {
  const u = f / (60 * (def.dur || 6));
  g.setTransform(1, 0, 0, 1, 0, 0);
  g.clearRect(0, 0, 380, 230);
  g.save();
  g.translate(190, gy);
  g.scale(S, S);
  R.setSettle(1);
  try {
    def.draw(g, state(u * (def.dur || 6), true, Math.min(0.9999, u), 0));
  } catch (e) {
    problems.push(`action threw at u=${u.toFixed(3)} (T=${(u * def.dur).toFixed(2)}s): ${e.message}`);
    break;
  }
  checkFrame(`action T=${(u * def.dur).toFixed(2)}s`);
  g.restore();
}
let maxRatio = 0, worstHand = null;
for (const w of figs) {
  const r = Math.hypot(w.handF[0] - w.sh[0], w.handF[1] - w.sh[1]) / REACH;
  if (r > maxRatio) { maxRatio = r; worstHand = w.handF.map((v) => Math.round(v)); }
}
if (maxRatio > 1.005) {
  console.log(`NOTE: the near arm is stretched past its ${REACH.toFixed(0)}u limit (${(maxRatio * 100).toFixed(1)}%) at world ${JSON.stringify(worstHand)} — the hand falls short of what it is aiming at.`);
}
if (crops.length) {
  console.log(`NOTE: ${crops.length} frame(s) may be cropped at the edges, first few:`);
  for (const c of [...new Set(crops)].slice(0, 5)) console.log(' - ' + c);
}
if (problems.length) {
  console.log(`FAIL: ${problems.length} problem(s) in "${opt.scene}"`);
  for (const p of [...new Set(problems)].slice(0, 20)) console.log(' - ' + p);
  process.exit(2);
}
console.log(`OK: "${opt.scene}" drew (arm load max ${(maxRatio * 100).toFixed(0)}%) idle (12 s) + full action (${def.dur}s) at 60 fps with no errors and no non-finite coordinates.`);
