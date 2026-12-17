const fs = require('fs'), vm = require('vm'), assert = require('assert');
const window = {}; vm.runInNewContext(fs.readFileSync('part3-data.js','utf8'), {window});
const s = window.partThreeStages, ans = s.map(x=>x.answer);
assert.equal(s.length,40);
const letters = x => x.replace(/[^A-Z]/g,'');
const uncaesar = (x,n) => [...letters(x)].map(c=>String.fromCharCode(65+(c.charCodeAt(0)-65-n+260)%26)).join('');
const vig = (x,k) => [...letters(x)].map((c,i)=>String.fromCharCode(65+(c.charCodeAt(0)-k.charCodeAt(i%k.length)+26)%26)).join('');
const xor = (x,k) => x.split(' ').map((b,i)=>String.fromCharCode(parseInt(b,16)^k.charCodeAt(i%k.length))).join('');
const col = (x,k) => {let out=Array(k.length), order=[...k].map((c,i)=>({c,i})).sort((a,b)=>a.c.localeCompare(b.c)||a.i-b.i); [...letters(x)].forEach((c,i)=>out[order[i].i]=c);return out.join('')};
assert.equal(uncaesar(s[9].artifact,1),ans[9]);assert.equal(uncaesar(s[10].artifact,2),ans[10]);
assert.equal(vig(s[12].artifact,ans[10]),ans[12]);assert.equal(xor(s[14].artifact,'H'),ans[14]);
assert.equal(vig(s[20].artifact,ans[19]),ans[20]);assert.equal(xor(s[21].artifact,ans[20]),ans[21]);
assert.equal(uncaesar(s[23].artifact,ans[22].length),ans[23]);assert.equal(vig(s[24].artifact,ans[23]),ans[24]);
assert.equal(xor(s[28].artifact,ans[27]),ans[28]);assert.equal(vig(s[29].artifact,ans[28]),ans[29]);
assert.equal(col(s[31].artifact,ans[30]),ans[31]);assert.equal(xor(s[33].artifact,ans[32]),ans[33]);assert.equal(col(s[38].artifact,ans[37]),ans[38]);
const refs=(pairs,offset,reversePair=false)=>pairs.map(([a,b])=>{a-=offset;b-=offset;return reversePair?ans[b-1][a-1]:ans[a-1][b-1]}).join('');
assert.equal(refs([[26,6],[28,12],[16,6],[18,6],[9,7],[23,6]],5),ans[34]);
assert.equal(refs([[8,7],[7,7],[7,8],[11,7],[10,7]],6),ans[35]);
assert.equal(refs([[1,12],[3,6],[2,6],[2,4],[4,6]],0,true),ans[36]);
assert.equal(refs([[6,26],[6,23],[7,26],[11,26],[6,35]],5,true),ans[37]);
const finalKey = refs([[21,1],[23,7],[11,1],[13,1],[4,2],[18,1]],0);
assert.equal(finalKey, ans[34]);
// Independently derive each receiver's ciphertext and reverse every layer.
function railsEncode(text, count) { const rows=Array.from({length:count},()=>[]);let row=0,dir=1;for(const c of text){rows[row].push(c);if(row===0)dir=1;else if(row===count-1)dir=-1;row+=dir;}return rows.flat().join(''); }
function railsDecode(text, count) { let row=0,dir=1,pattern=[];for(const c of text){pattern.push(row);if(row===0)dir=1;else if(row===count-1)dir=-1;row+=dir;}const rows=Array.from({length:count},()=>[]);let cursor=0;for(let i=0;i<count;i++)for(let j=0;j<pattern.filter(x=>x===i).length;j++)rows[i].push(text[cursor++]);return pattern.map(i=>rows[i].shift()).join(''); }
const encodedRail = railsEncode(ans[39], 2 + (ans[37].match(/[AEIOU]/g)||[]).length);
for (const longitude of [30,60,90,120,150]) {
  const shift = [...String(longitude)].reduce((n,c)=>n+Number(c),0);
  const encrypted = [...encodedRail].map((c,i)=>String.fromCharCode(65+(c.charCodeAt(0)-65+finalKey.charCodeAt(i%finalKey.length)-65+shift)%26)).reverse().join('');
  assert.equal(railsDecode(vig(uncaesar([...encrypted].reverse().join(''),shift),finalKey),3),ans[39]);
}
console.log('Part 3: 40 records, ciphers, transpositions and control references verified.');
