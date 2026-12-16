const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const stored = new Map();
const localStorage = {
  getItem(key) { return stored.get(key) ?? null; },
  setItem(key, value) { stored.set(key, String(value)); }
};
function load(page, ids) {
  const elements = Object.fromEntries(ids.map(id => [id, {
    textContent: '', value: '', hidden: false, innerHTML: '',
    focus() {}, addEventListener(event, handler) { this[event] = handler; }
  }]));
  const window = { scrollTo() {} };
  const context = vm.createContext({ window, localStorage, document: { getElementById: id => elements[id] }, setInterval() {}, Date, console });
  vm.runInContext(fs.readFileSync('progress.js', 'utf8'), context);
  context.gameProgress = window.gameProgress;
  const html = fs.readFileSync(page, 'utf8');
  const script = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].at(-1)[1];
  vm.runInContext(script, context);
  return { elements, progress: window.gameProgress };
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

const linkIds = ['number','question','form','answer','result','history','history-text','puzzle-view','archive-view','archive-title','archive-content','open-archive','back-to-puzzle','update-countdown','countdown'];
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
assert.equal(page.elements.question.textContent, 'Coming soon...');
assert.equal(page.elements['update-countdown'].hidden, false);
assert.equal(page.progress.page(), 'links/index.html');
console.log('Progress survives reload at intermediate and completed stages.');
