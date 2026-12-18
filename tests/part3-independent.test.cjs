const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const window={};vm.runInNewContext(fs.readFileSync('part3-data.js','utf8'),{window});const s=window.partThreeStages,ans=s.map(x=>x.answer),letters=t=>t.replace(/[^A-Z]/g,'');
const reversed=t=>[...letters(t)].reverse().join('');
assert.equal(reversed(s[0].artifact),ans[0]);
const morse={'-...':'B','.-..':'L','..-':'U','.':'E'};assert.equal(s[1].artifact.split(' / ').map(x=>morse[x]).join(''),ans[1]);
assert.equal([...letters(s[2].artifact)].reduce((n,c)=>n+c.charCodeAt(0)-64,0).toString(),ans[2]);
assert.equal(s[3].artifact.split(' ').map(x=>String.fromCharCode(parseInt(x,16))).join(''),ans[3]);assert.equal(reversed(s[4].artifact),ans[4]);
const messages=[...fs.readFileSync('evidence/messages.js','utf8').matchAll(/\{time:'(\d\d:\d\d)',text:'([^']+)'\}/g)].map(m=>({time:m[1],text:m[2]}));assert.equal(messages.length,4);assert.equal(messages.sort((a,b)=>a.time.localeCompare(b.time)).map(x=>x.text[0]).join(''),ans[5]);
assert.equal((letters(s[6].artifact).match(/[AEIOU]/g)||[]).length.toString(),ans[6]);let art=letters(s[7].artifact);assert.equal([2,3,5].map(i=>art[i-1]).join(''),ans[7]);
const shards=fs.readFileSync('evidence/shards.js','utf8').match(/letters=\[([^\]]+)\]/);assert(shards);assert.equal([...shards[1].matchAll(/'([A-Z])'/g)].map(x=>x[1]).reverse().join(''),ans[8]);
assert.equal([...ans[12]].reduce((n,c)=>n+c.charCodeAt(0)-64,0).toString(),ans[13]);
const rails2=letters(s[15].artifact);assert.equal(rails2[0]+rails2[2]+rails2[1]+rails2[3],ans[15]);
assert.equal([...reversed(s[16].artifact)].map(c=>String.fromCharCode(90-(c.charCodeAt(0)-65))).join(''),ans[16]);
const order=[];for(const a of 'ABCD')for(const b of 'ABCD')for(const c of 'ABCD')for(const d of 'ABCD'){const t=a+b+c+d;if(new Set(t).size===4&&t[3]==='D'&&t.indexOf('B')===t.indexOf('C')+1&&t.indexOf('A')<t.indexOf('C'))order.push(t)}assert.deepEqual(order,['ACBD']);assert.equal([...order[0]].map(x=>({A:'T',B:'D',C:'I',D:'E'})[x]).join(''),ans[17]);
assert.equal([[16,2],[5,1],[11,1],[1,4],[15,1],[13,1]].map(([n,p])=>ans[n-1][p-1]).join(''),ans[19]);
function railsDecode(text,n){let row=0,dir=1,pattern=[];for(let i=0;i<text.length;i++){pattern.push(row);if(row===0)dir=1;else if(row===n-1)dir=-1;row+=dir}let off=0,rows=Array.from({length:n},(_,i)=>{let count=pattern.filter(x=>x===i).length,part=text.slice(off,off+count).split('');off+=count;return part});return pattern.map(i=>rows[i].shift()).join('')}
assert.equal(railsDecode(letters(s[22].artifact),3),ans[22]);
const square=['ABCDE','FGHIK','LMNOP','QRSTU','VWXYZ'];function fromSquare(stage,offset){const numbers=stage.artifact.split('\n')[0].match(/\d+/g).map(Number);let out='';for(let i=0;i<numbers.length;i+=2)out+=square[numbers[i]-offset-1][numbers[i+1]-offset-1];return out}
assert.equal(fromSquare(s[25],ans[24].length),ans[25]);assert.equal(fromSquare(s[32],ans[31].length),ans[32]);
const rows=[...s[30].artifact.matchAll(/(\d)\s+([A-Z]+)/g)].map(m=>[+m[1],m[2]]).sort((a,b)=>a[0]-b[0]);assert.equal(rows.map(([n,v])=>v[n-1]).join(''),ans[30]);
console.log('Part 3: independent checks for opening, messages, shards, sums, ordering, rails, reference and grid puzzles passed.');
