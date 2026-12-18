(() => {
  const storageKey='gamejj-evidence-bit-board-v1';
  let bits=Array.from({length:4},()=>Array(8).fill(0));
  try {const saved=JSON.parse(sessionStorage.getItem(storageKey));if(Array.isArray(saved)&&saved.length===4&&saved.every(r=>Array.isArray(r)&&r.length===8&&r.every(n=>n===0||n===1)))bits=saved;} catch(_) {}
  const root=document.getElementById('bit-board'),status=document.getElementById('bit-status'),output=document.getElementById('bit-output');
  const buttons=[];
  function save(){try{sessionStorage.setItem(storageKey,JSON.stringify(bits));}catch(_) {}}
  function render(){buttons.forEach((row,r)=>row.forEach((button,c)=>{button.textContent=String(bits[r][c]);button.setAttribute('aria-pressed',String(Boolean(bits[r][c])));button.setAttribute('aria-label',`Row ${r+1}, bit ${c+1}: ${bits[r][c]}. Toggle bit`);}));}
  bits.forEach((row,r)=>{const div=document.createElement('div');div.className='bit-row';const label=document.createElement('strong');label.textContent=`${r+1}.`;div.append(label);buttons[r]=row.map((_,c)=>{const b=document.createElement('button');b.type='button';b.addEventListener('click',()=>{bits[r][c]=1-bits[r][c];save();render();status.textContent='';output.textContent='';});div.append(b);return b});root.append(div)});
  document.getElementById('check-bits').addEventListener('click',()=>{const expected=['01010111','01000001','01010110','01000101'];if(bits.every((r,i)=>r.join('')===expected[i])){status.textContent='All four rows match. Read the reconstructed ASCII letters.';output.textContent=bits.map(r=>String.fromCharCode(parseInt(r.join(''),2))).join('');}else{status.textContent='The board does not match all four records. Check the seal, row order and bit direction.';output.textContent='';}});
  document.getElementById('reset-bits').addEventListener('click',()=>{bits=Array.from({length:4},()=>Array(8).fill(0));save();render();status.textContent='Board reset.';output.textContent='';});render();
})();
