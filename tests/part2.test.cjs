const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const data = {};
function load(options = {}) {
  const handlers = {};
  function element(id) {
    return {
      id, hidden: false, open: false, value: '', textContent: '', dataset: {}, attrs: {}, children: [],
      addEventListener(type, fn) { handlers[`${id}:${type}`] = fn; },
      setAttribute(name, value) { this.attrs[name] = value; },
      focus() {}, replaceChildren() { this.children = []; }, append(child) { this.children.push(child); }
    };
  }
  const elements = new Map();
  const document = {
    getElementById(id) { if (!elements.has(id)) elements.set(id, element(id)); return elements.get(id); },
    createElement() { return element('new'); },
    querySelectorAll(query) {
      if (query === '[data-switch]') return switches;
      if (query === '[data-audio]') return audios;
      return [];
    }
  };
  const switches = Array.from({length: 4}, (_, i) => { const item = element(`switch-${i}`); item.dataset.switch = String(i); return item; });
  const audios = Array.from({length: 3}, (_, i) => { const item = element(`audio-${i}`); item.dataset.audio = String(i); return item; });
  const location = {href:'', replace(url) { this.href = url; }};
  const gameProgress = {
    get(key, fallback) { return data[key] ?? fallback; },
    set(key, value) { data[key] = value; return true; },
    visit(page) { data.page = page; },
    available() { return true; }
  };
  const window = {setTimeout() {}};
  const intervals = [];
  class TestDate extends Date { static now() { return options.now ?? Date.parse('2026-12-20T00:00:00Z'); } }
  const context = vm.createContext({document, window, gameProgress, location, Date:TestDate, console, setInterval(fn) { intervals.push(fn); }});
  vm.runInContext(fs.readFileSync('part2-data.js', 'utf8'), context);
  vm.runInContext(fs.readFileSync('part2.js', 'utf8'), context);
  return {elements, handlers, location, stages:window.partTwoStages, intervals};
}
function click(fn) { assert.equal(typeof fn, 'function'); fn({preventDefault(){}}); }
function get(page,id) { return page.elements.get(id); }
data.geoStage = 7;
let page = load({now:Date.parse('2026-12-19T13:11:12Z')});
assert.equal(page.location.href, 'geo.html');
page = load();
assert.equal(page.stages.length, 35);
assert.equal(get(page,'stage-index').textContent, '01 / 35');
get(page,'answer').value = 'wrong'; click(page.handlers['answer-form:submit']);
assert.equal(data.part2Stage, undefined);
for (let i = 0; i < page.stages.length; i++) {
  if (i === 21) {
    get(page,'answer').value='FUSE'; click(page.handlers['answer-form:submit']);
    assert.equal(data.part2Stage, 21, 'panel must be solved first');
    click(page.handlers['switch-0:click']);
    click(page.handlers['switch-2:click']);
    assert.match(get(page,'panel-message').textContent, /FUSE/);
  }
  get(page,'answer').value = page.stages[i].answer.toLowerCase();
  click(page.handlers['answer-form:submit']);
  assert.equal(data.part2Stage, i + 1, `stage ${i + 1} must save`);
  if (page.stages[i].fragment && i < page.stages.length - 1) click(page.handlers['continue:click']);
  if (i === 14) {
    page = load();
    assert.equal(get(page,'stage-index').textContent, '16 / 35', 'reload resumes');
  }
}
assert.equal(get(page,'stage-title').textContent, 'THE RECORD REMAINS');
page = load({now:Date.parse('2026-12-20T13:11:12Z')});
assert.equal(get(page,'stage-title').textContent, 'THE RECORD REMAINS');
assert.equal(get(page,'part3-link').hidden, true);
assert.equal(get(page,'part3-countdown').textContent, '00:00:01');
page = load({now:Date.parse('2026-12-20T13:11:13Z')});
assert.equal(get(page,'part3-link').hidden, false);
assert.equal(data.page, 'part2.html');
console.log('Part 2: gate, 35 submissions, circuit, fragments, progress and part 3 countdown checked.');
