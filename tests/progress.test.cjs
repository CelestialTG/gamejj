const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const stored = new Map();
const localStorage = {
  getItem(key) { return stored.get(key) ?? null; },
  setItem(key, value) { stored.set(key, String(value)); }
};
function load(page, ids, clock = Date) {
  const elements = Object.fromEntries(ids.map(id => [id, {
    textContent: '', value: '', hidden: false, innerHTML: '',
    focus() {}, addEventListener(event, handler) { this[event] = handler; }
  }]));
  const window = { scrollTo() {} };
  const timers = [];
  const context = vm.createContext({ window, localStorage, document: { getElementById: id => elements[id] }, setInterval(fn) { timers.push(fn); }, Date: clock, console });
  vm.runInContext(fs.readFileSync('progress.js', 'utf8'), context);
  context.gameProgress = window.gameProgress;
  const html = fs.readFileSync(page, 'utf8');
  const script = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].at(-1)[1];
  vm.runInContext(script, context);
  return { elements, progress: window.gameProgress, timers };
}
const levelIds = ['number', 'question', 'face', 'answer-form', 'answer', 'result', 'history', 'history-text', 'continuation'];
let page = load('levels.html', levelIds);
page.elements.answer.value = 'WRONG';
page.elements['answer-form'].submit({ preventDefault() {} });
page = load('levels.html', levelIds);
assert.equal(page.elements.number.textContent, '2 / 10');
assert.match(page.elements['history-text'].textContent, /WRONG/);
for (const answer of ['MIRROR','CIPHER','BEACON','THREAD','PLANET','ORBIT','NORTH','SILENT','THRESHOLD']) {
  page.elements.answer.value = answer;
  page.elements['answer-form'].submit({ preventDefault() {} });
}
page = load('levels.html', levelIds);
assert.equal(page.elements.number.textContent, '10 / 10');
assert.equal(page.elements.continuation.hidden, false);

const linkIds = ['number','question','form','answer','result','history','history-text','puzzle-view','archive-view','archive-title','archive-content','open-archive','back-to-puzzle','next-stage'];
page = load('links/index.html', linkIds);
page.elements.answer.value = 'ECHO';
page.elements.form.submit({ preventDefault() {} });
page = load('links/index.html', linkIds);
assert.equal(page.elements.number.textContent, '2 / 5');
for (const answer of ['VEIL', 'ORBIT', 'NORTH', 'IRON']) {
  page.elements.answer.value = answer;
  page.elements.form.submit({ preventDefault() {} });
}
page = load('links/index.html', linkIds);
assert.equal(page.elements['next-stage'].hidden, false);
assert.equal(page.progress.page(), 'links/index.html');
const geoIds = ['number','question','answer-form','answer','result','history','history-text','countdown-block','countdown','continue-block'];
page = load('geo.html', geoIds);
for (const answer of ['PERU', 'STONEHENGE', 'SYDNEY', 'P', 'OS PS', '0,30']) {
  page.elements.answer.value = answer;
  page.elements['answer-form'].submit({ preventDefault() {} });
}
page = load('geo.html', geoIds);
assert.equal(page.elements.number.textContent, '7 / 7');
assert.equal(page.elements['history-text'].textContent, 'O · R · I · G · I · N');
page.elements.answer.value = 'ORIGIN';
page.elements['answer-form'].submit({ preventDefault() {} });
page = load('geo.html', geoIds);
assert.equal(page.elements.question.textContent, 'Coming soon...');
assert.equal(page.elements['countdown-block'].hidden, false);
assert.equal(page.progress.page(), 'geo.html');
class BeforeDeadline extends Date { static now() { return Date.parse('2026-12-19T13:11:12Z'); } }
class AfterDeadline extends Date { static now() { return Date.parse('2026-12-19T13:11:13Z'); } }
assert.equal(load('geo.html', geoIds, BeforeDeadline).elements['continue-block'].hidden, true);
assert.equal(load('geo.html', geoIds, AfterDeadline).elements['continue-block'].hidden, false);
let now = Date.parse('2026-12-19T13:11:12Z');
class AdvancingClock extends Date { static now() { return now; } }
const live = load('geo.html', geoIds, AdvancingClock);
assert.equal(live.elements['continue-block'].hidden, true);
now += 1000;
live.timers[0]();
assert.equal(live.elements['continue-block'].hidden, false);
console.log('Progress survives reload at intermediate and completed stages.');
