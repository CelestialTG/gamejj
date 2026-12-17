const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

function setup(path, values = {}, clock = Date) {
  const elements = new Map();
  const document = {
    getElementById(id) {
      if (!elements.has(id)) elements.set(id, {value:'', textContent:'', hidden:false, disabled:false, classList:{toggle(){}, remove(){}}, addEventListener(type, fn){this[type] = fn;}});
      return elements.get(id);
    },
    querySelector() { return this.getElementById('lamp'); },
    addEventListener() {}
  };
  for (const id of ['code','answer','result','code-form','answer-form']) document.getElementById(id);
  const location = {href:'', replace(url){this.href=url;}};
  const context = {document, location, window:{matchMedia:()=>({matches:true})}, setInterval(){}, setTimeout(){}, Date: clock, gameProgress:{visit(){}, get(key, fallback){return values[key] ?? fallback;}, set(){}}, console};
  const html = fs.readFileSync(path,'utf8');
  const script = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].at(-1)[1];
  vm.runInNewContext(script, context);
  return {elements, location, context};
}
for (const answer of ['HELL','Hell','hell']) {
  const p = setup('next.html'); p.elements.get('code').value=answer; p.elements.get('code-form').submit({preventDefault(){}});
  assert.equal(p.location.href,'signal.html');
}
{
  const p = setup('next.html'); p.elements.get('code').value='HeLl'; p.elements.get('code-form').submit({preventDefault(){}});
  assert.equal(p.location.href,''); assert.equal(p.elements.get('result').textContent,'Incorrect code');
}
for (const answer of ['SIGNAL','Signal','signal']) {
  const p=setup('signal.html'); p.elements.get('answer').value=answer; p.elements.get('answer-form').submit({preventDefault(){}});
  assert.equal(p.location.href,'book.html');
}
{
  const p=setup('book.html'); p.elements.get('answer').value='SHADOW'; p.elements.get('answer-form').submit({preventDefault(){}});
  assert.equal(p.location.href,'levels.html');
  const html=fs.readFileSync('book.html','utf8');
  const texts=JSON.parse(html.match(/const pages = (\[[^;]+\]);/)[1]);
  const runes=JSON.parse(html.match(/const runes = ("[^"]+");/)[1]);
  const alphabet='ABCDEFGHIJKLMNOPQRSTUVWXYZ';
  const decoded=texts.map(page=>[...page].map(ch=>ch===' '?' ':alphabet[runes.indexOf(ch)]).join(''));
  assert.equal(decoded.join(' ').split(' ').length,24);
  assert.match(decoded[3], /SHADOW/);
}
class BeforeThird extends Date { static now() { return Date.parse('2026-12-20T13:11:12Z'); } }
class AtThird extends Date { static now() { return Date.parse('2026-12-20T13:11:13Z'); } }
assert.equal(setup('part3.html', {part2Stage: 35}, BeforeThird).location.href, 'part2.html');
assert.equal(setup('part3.html', {part2Stage: 34}, AtThird).location.href, 'part2.html');
assert.equal(setup('part3.html', {part2Stage: 35}, AtThird).location.href, '');
console.log('Bee, audio, book and third-part gate verified; book contains 24 decoded words.');
