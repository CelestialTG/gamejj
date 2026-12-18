const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const elements = new Map();
function makeElement() {
  return {value:'', hidden:false, disabled:false, textContent:'', style:{setProperty(){}},
    addEventListener(type,fn){this[type]=fn}, append(){}, replaceChildren(){},
    querySelector(){return makeElement()}, classList:{add(){}}};
}
const document={getElementById(id){if(!elements.has(id))elements.set(id,makeElement());return elements.get(id)},
  createElement:makeElement,documentElement:{style:{setProperty(){}}},body:makeElement()};
const window={crypto:{getRandomValues(a){a[0]=1}},matchMedia(){return {matches:true}}};
const values={part3Stage:10,part3Meridian:30,part3Notes:[]};
const gameProgress={get(key,fallback){return values[key]??fallback},set(key,v){values[key]=v},available(){return true}};
const context={window,document,gameProgress,Date,Uint32Array,console};
for(const name of ['archive-keys.js','part3-data.js','part3.js'])vm.runInNewContext(fs.readFileSync(name,'utf8'),context);
const get=id=>elements.get(id),submit=()=>get('answer-form').submit({preventDefault(){}});
assert.equal(get('ordinary-entry').hidden,true);assert.equal(get('answer').disabled,true);assert.equal(get('archive-entry').hidden,false);
get('answer').value='CLOCK';submit();assert.equal(values.part3Stage,10);
get('archive-key-1').value=window.archiveKeys.fragments[1];get('archive-key-2').value=window.archiveKeys.fragments[0];get('archive-key-3').value='BBD';submit();assert.equal(values.part3Stage,10);
get('archive-key-1').value=window.archiveKeys.fragments[0];get('archive-key-2').value=window.archiveKeys.fragments[1];get('archive-key-3').value='bad';submit();assert.equal(values.part3Stage,10);
get('archive-key-3').value='bbd';submit();assert.equal(values.part3Stage,11);assert.equal(values.part3Notes[10],'CLOCK');assert.equal(get('archive-entry').hidden,true);assert.equal(get('answer').disabled,false);
get('answer').value='WAVE';submit();assert.equal(values.part3Stage,12);
console.log('Part 3: three main-page keys required; shortcut and swapped keys rejected; archive seal and later stage preserved.');
for (const stored of [2.5, -1, 41, Infinity, 'invalid']) {
  const el = new Map();
  const doc = {getElementById(id){if(!el.has(id))el.set(id,makeElement());return el.get(id)},createElement:makeElement,documentElement:{style:{setProperty(){}}},body:makeElement()};
  const win = {crypto:{getRandomValues(a){a[0]=1}},matchMedia(){return {matches:true}}};
  const corrupt={part3Stage:stored,part3Meridian:30,part3Notes:[]};
  const progress={get(k,f){return corrupt[k]??f},set(k,v){corrupt[k]=v},available(){return true}};
  const ctx={window:win,document:doc,gameProgress:progress,Date,Uint32Array,console};
  for(const name of ['archive-keys.js','part3-data.js','part3.js'])vm.runInNewContext(fs.readFileSync(name,'utf8'),ctx);
  assert.equal(el.get('stage-title').textContent,'FIRST LIGHT',`invalid stage ${stored}`);
}
console.log('Part 3: corrupt out-of-range and fractional progress does not crash or grant completion.');
