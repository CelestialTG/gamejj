(() => {
  'use strict';
  const view = document.getElementById('view'), message = document.getElementById('archive-message');
  const fake = new Set([4, 9, 16, 23, 28]);
  const names = ['The Ash Registry','North Passage','Cold Lantern','The Blue Stair','The Bell Room','Paper Tide','The Red Ledger','The Quiet Floor','The Glass Gate','The Ninth Shelf','Old Meridian','The Long Corridor','The Unlit Office','The Signal Room','The Empty Platform','The Black Door','The First Drawer','Winter Station','The Copper Desk','Salt and Paper','The Silent Clock','The Last Window','The Closed Wing','The Archive Well','The Distant Room','The Receiver','The Locked Gallery','The False Door','The Counting House','The Morning Shelf'];
  const labels = ['ASSI','ABBB'];
  // Client-side prototype: the user will move validation and key material server-side.
  const keys = window.archiveKeys.fragments;
  if (keys.some(key => key.length !== 24)) throw Error('Invalid archive key length');
  const rotate = (text,n) => text.replace(/[A-Z]/g, c => String.fromCharCode(65+(c.charCodeAt(0)-65+n)%26));
  const reverse = text => [...text].reverse().join('');
  const ordinal = (section) => Array.from({length:section},(_,i)=>i+1).filter(n=>!fake.has(n)).length;
  const idOf = (section,book) => (ordinal(section)-1)*200+book;
  const realSections = Array.from({length:30},(_,i)=>i+1).filter(n=>!fake.has(n));
  // A trail of 48 indexed characters, twelve per key in each solvable tier.
  const trail = Array.from({length:48},(_,i) => {
    const part=i%24, section=realSections[(i*11)%25];
    const book=part<12 ? 1+(i*7%10)*20+(i%16) : 17+(i*7%10)*20+(i%3);
    return {section,book};
  });
  const atbash = text => text.replace(/[A-Z]/g, c => String.fromCharCode(90-(c.charCodeAt(0)-65)));
  const authors=['the night porter','a cartographer','the signal operator','the clockmaker','a junior archivist','the keeper of the north door','the last messenger','a visitor without a name','the person who counted the bells','a clerk with red ink'];
  const observations=['The lamps had gone out before the bell sounded.','The corridor was empty, but the ink was still wet.','A second set of footsteps led away from the locked door.','The clock was running slow when the page was copied.','The receiver had recorded a voice no one remembered hearing.','Someone had crossed out a name without damaging the paper.','The book arrived without the seal listed in the register.','A window was open despite the storm outside.','The previous entry had been copied in a different hand.','The librarian counted the same shelf three times.'];
  const consequences=['The next morning the register was missing.','No one could agree which account was original.','The keeper left the page where it had been found.','A second copy was deposited beyond the east stair.','The incident was never added to the public ledger.','The note remained in the wrong drawer for years.','Afterward the receiver was disconnected.','The report was filed under an unrelated name.'];
  // Four independent axes produce distinct, searchable archive entries; they are not extra key fragments.
  const reportActors=['THE PORTER','THE CARTOGRAPHER','THE OPERATOR','THE CLOCKMAKER','THE ARCHIVIST','THE COURIER','THE INSPECTOR','THE WITNESS','THE KEEPER','THE CLERK'];
  const reportObjects=['A TORN PAGE','A BRASS KEY','AN EMPTY FOLDER','A BROKEN SEAL','A CARBON COPY','A STOPPED CLOCK','A SEALED ENVELOPE','AN UNSIGNED NOTE','A RUSTED LANTERN','A RED LEDGER'];
  const reportPlaces=['THE NORTH DOOR','THE WEST STAIR','THE SIGNAL ROOM','THE LOWER HALL','THE OLD PLATFORM','THE LOCKED OFFICE','THE COPPER DESK','THE LAST WINDOW','THE REAR CORRIDOR','THE SILENT FLOOR'];
  const reportActions=['WAS LISTED IN THE INVENTORY','WAS FOUND AFTER THE BLACKOUT','WAS ENTERED WITHOUT A DATE','WAS MOVED BEFORE THE INSPECTION','WAS NOT MENTIONED IN THE ORIGINAL'];
  function backgroundRecord(id){
    const n=id-1,actor=reportActors[n%10],object=reportObjects[Math.floor(n/10)%10],place=reportPlaces[Math.floor(n/100)%10],action=reportActions[Math.floor(n/1000)%5];
    return `${actor} RECORDED ${object} AT ${place}. THE OBJECT ${action}.`;
  }
  const vigenere = text => {let i=0;return text.replace(/[A-Z]/g,c=>String.fromCharCode(65+(c.charCodeAt(0)-65+'LEAF'.charCodeAt(i++%4)-65)%26))};
  const alternate = text => {let i=0;return text.replace(/[A-Z]/g,c=>String.fromCharCode(65+(c.charCodeAt(0)-65+(i++%2?5:2))%26))};
  const pairs = text => {let out='';for(let i=0;i<text.length;i+=2)out+=text.slice(i,i+2).length===2?text[i+1]+text[i]:text[i];return out};
  const rails = text => [...text].filter((_,i)=>i%2===0).join('')+'|'+[...text].filter((_,i)=>i%2===1).join('');
  const methods=[
    {encode:t=>rotate(t,1),hint:'Move each letter one place backwards in the alphabet. Numbers do not change.'},
    {encode:t=>reverse(t),hint:'Read the entire line in reverse, from its last character to its first.'},
    {encode:t=>atbash(t),hint:'Use the reversed alphabet: A becomes Z, B becomes Y, and so on.'},
    {encode:t=>rotate(t,13),hint:'Rotate every letter thirteen places in the alphabet.'},
    {encode:t=>reverse(rotate(t,3)),hint:'First reverse the whole line, then move each letter three places back.'},
    {encode:t=>rotate(atbash(t),2),hint:'First move each letter two places back, then use the reversed alphabet A=Z, B=Y.'},
    {encode:t=>atbash(reverse(t)),hint:'First apply the reversed alphabet A=Z, B=Y; then reverse the whole line.'},
    {encode:t=>reverse(rotate(t,7)),hint:'First reverse the entire line; then move each letter seven places back.'},
    {encode:vigenere,hint:'Vigenere: subtract the repeating key LEAF, A=0 to Z=25. Only letters consume a key letter; numbers and spaces do not.'},
    {encode:alternate,hint:'Move the first letter two places back, the second five places back, then repeat. Count only letters.'},
    {encode:pairs,hint:'Swap each adjacent pair of characters, including spaces and punctuation. Leave a final unpaired character unchanged.'},
    {encode:rails,hint:'Two rails: take characters alternately from the left side and right side of the vertical bar, beginning on the left. Spaces count.'}
  ];
  function getBook(section,book) {
    const id=idOf(section,book), slot=(book-1)%20;
    const tier=slot<16?'easy':slot<19?'medium':'sealed';
    const which=trail.findIndex(x=>x.section===section&&x.book===book);
    let plaintext=backgroundRecord(id);
    if(which>=0){
      const keyIndex=Math.floor(which/24), position=which%24;
      const next=trail[which+1];
      plaintext=`KEY ${labels[keyIndex]} POSITION ${position+1} FRAGMENT ${keys[keyIndex][position]}`;
      plaintext+=next?` NEXT SECTION ${next.section} BOOK ${next.book}`:' END OF THE FRAGMENT TRAIL';
    }
    if(id===2)plaintext='START THE FRAGMENT TRAIL IN SECTION 1 BOOK 1 FOLLOW EACH NEXT REFERENCE';
    if(id===3)plaintext='THE LABEL ASSI PRECEDES THE LABEL ABBB IN THE LOCK';
    const methodIndex=tier==='easy'?id%4:[8,10,4][slot-16] ?? 4, method=methods[methodIndex];
    const original=id<=200?window.archiveBooks[id-1]:null;
    if(original && tier!=='sealed') plaintext=original.pages[1].toUpperCase()+'\n\n'+plaintext;
    const cipher=tier==='sealed'?'':method.encode(plaintext);
    const story=`${window.archiveLore.histories[ordinal(section)-1]}\n\nFrom the account of ${authors[(id+section)%authors.length]}: ${observations[(id*7+section)%observations.length]} ${consequences[(Math.floor(id/7)+section)%consequences.length]}\n\n${window.archiveLore.witnesses[(Math.floor(id/3)+section)%window.archiveLore.witnesses.length]}`;
    const note=which>=0?'A small unbroken seal marks the margin.':'The margin has been annotated in an unfamiliar hand.';
    const filing=window.archiveLore.filing[(id+Math.floor(id/19))%window.archiveLore.filing.length];
    let encryptedPages;
    if(tier==='sealed') encryptedPages=window.archiveSealed[String(id)];
    else {
      const plainPages=original?original.pages.map(x=>x.toUpperCase()):[story.toUpperCase(),'',note.toUpperCase(),filing.toUpperCase()];
      plainPages[1]=plaintext;
      encryptedPages=plainPages.map((text,i)=>i===1?cipher:method.encode(text));
    }
    return {id,tier,cipher:encryptedPages[1],encryptedPages,hint:tier==='sealed'?'THE KEY TO THIS CIPHER IS MISSING. THIRD KEY: BBD / MORSE: -... / -... / -..':method.hint,methodIndex};
  }
  const el = (tag,text) => {const node=document.createElement(tag);if(text!==undefined)node.textContent=text;return node};
  const link = (text,fn) => {const button=el('button',text);button.type='button';button.addEventListener('click',fn);return button};
  function clear(){view.replaceChildren();message.textContent='';}
  function qrFor(target){
    const qr=el('div');qr.id='qr';
    try {const code=qrcode(0,'M');code.addData(target);code.make();qr.innerHTML=code.createSvgTag({cellSize:4,margin:4});}
    catch (_) {qr.textContent='QR unavailable. Use the link below.';}
    return qr;
  }
  function sections(){clear();view.append(el('h2','THE THIRTY DOORS'));const grid=el('div');grid.className='evidence-nav';names.forEach((name,i)=>{const a=el('a',`${String(i+1).padStart(2,'0')} / ${name}`);a.href=`?section=${i+1}`;grid.append(a)});view.append(grid)}
  function fakeSection(n){clear();view.append(el('h2', `${String(n).padStart(2,'0')} / ${names[n-1]}`),el('p','The catalogue ends here. Scan the seal to open this section.'));const url=new URL('troll.html',location.href);view.append(qrFor(url.href));const a=el('a','OPEN WITHOUT SCANNING');a.href=url.href;view.append(a)}
  function troll(){ location.replace('troll.html'); }
  function section(n,page=1){clear();view.append(el('h2',`${String(n).padStart(2,'0')} / ${names[n-1]}`));const start=(page-1)*20+1;view.append(el('p',`Books ${start}–${start+19} / 200`));const grid=el('div');grid.className='evidence-nav';for(let b=start;b<start+20;b++){const data=getBook(n,b), a=el('a',`BOOK ${String(b).padStart(3,'0')} / ${data.tier.toUpperCase()}`);a.href=data.tier==='sealed'?`?section=${n}&sealed=${b}`:`?section=${n}&book=${b}`;grid.append(a)}view.append(grid);const nav=el('div');nav.className='buttons';if(page>1)nav.append(link('PREVIOUS',()=>section(n,page-1)));if(page<10)nav.append(link('NEXT',()=>section(n,page+1)));view.append(nav)}
  function sealedEntry(n,b){
    clear();view.append(el('h2',`SEALED BOOK ${String(b).padStart(3,'0')} / ${names[n-1]}`),el('p','Scan the code to open the encrypted book. A direct link is available below.'));
    const url=new URL('library.html',location.href);url.search=`?section=${n}&book=${b}`;
    view.append(qrFor(url.href));
    const a=el('a','OPEN THE BOOK WITHOUT SCANNING');a.href=url.href;view.append(a);
    const nav=el('div');nav.className='buttons';nav.append(link('BACK TO SECTION',()=>section(n,Math.ceil(b/20))));view.append(nav);
  }
  const pagesFor = data => data.encryptedPages;
  function book(n,b,p=1){clear();try{localStorage.setItem('gamejj-library-last-v1',JSON.stringify({n,b,p}))}catch(_){message.textContent='STORAGE UNAVAILABLE / YOUR LAST BOOK WILL NOT BE SAVED'};const data=getBook(n,b);view.append(el('h2',`BOOK ${String(b).padStart(3,'0')} / ${names[n-1]}`),el('p',`${data.tier.toUpperCase()} / PAGE ${p} OF 4`));const record=el('div');record.className='record';
    record.textContent=pagesFor(data)[p-1];view.append(record);const hint=el('p',data.hint);hint.className='muted';view.append(hint);const direct=el('a','DIRECT LINK TO THIS PAGE');direct.href=`?section=${n}&book=${b}&page=${p}`;view.append(direct);

    const nav=el('div');nav.className='buttons';if(p>1)nav.append(link('PREVIOUS PAGE',()=>book(n,b,p-1)));if(p<4)nav.append(link('NEXT PAGE',()=>book(n,b,p+1)));nav.append(link('BACK TO SECTION',()=>section(n,Math.ceil(b/20))));view.append(nav)}
  function notebook(){clear();view.append(el('h2','YOUR NOTEBOOK'),el('p','Notes stay in this browser. Copy important notes elsewhere as a backup.'));const area=el('textarea');area.rows=14;area.setAttribute('aria-label','Investigation notes');try{area.value=localStorage.getItem('gamejj-library-notes-v1')||''}catch(_){message.textContent='STORAGE UNAVAILABLE / COPY YOUR NOTES ELSEWHERE'};area.addEventListener('input',()=>{try{localStorage.setItem('gamejj-library-notes-v1',area.value);message.textContent='NOTES SAVED IN THIS BROWSER'}catch(_){message.textContent='STORAGE UNAVAILABLE / COPY YOUR NOTES ELSEWHERE'}});view.append(area)}
  document.getElementById('goto-book').addEventListener('submit',event=>{event.preventDefault();const n=Number(document.getElementById('goto-section').value),b=Number(document.getElementById('goto-number').value);if(!Number.isInteger(n)||n<1||n>30||!Number.isInteger(b)||b<1||b>200){message.textContent='ENTER A VALID SECTION AND BOOK NUMBER';return}if(fake.has(n)){fakeSection(n);return}if(getBook(n,b).tier==='sealed'){sealedEntry(n,b);return}book(n,b)});
  document.getElementById('catalog').addEventListener('click',sections);document.getElementById('notebook').addEventListener('click',notebook);document.getElementById('resume').addEventListener('click',()=>{try{const last=JSON.parse(localStorage.getItem('gamejj-library-last-v1'));if(last&&Number.isInteger(last.n)&&last.n>=1&&last.n<=30&&!fake.has(last.n)&&Number.isInteger(last.b)&&last.b>=1&&last.b<=200&&Number.isInteger(last.p)&&last.p>=1&&last.p<=4){book(last.n,last.b,last.p);return}}catch(_){}message.textContent='NO SAVED BOOK AVAILABLE';});
  const q=new URLSearchParams(location.search),n=Number(q.get('section')),b=Number(q.get('book')),sealed=Number(q.get('sealed')),requestedPage=Number(q.get('page'));
  const page=Number.isInteger(requestedPage)&&requestedPage>=1&&requestedPage<=4?requestedPage:1;
  if(fake.has(Number(q.get('troll'))))troll();
  else if(Number.isInteger(n)&&n>=1&&n<=30){if(fake.has(n))fakeSection(n);else if(Number.isInteger(sealed)&&sealed>=1&&sealed<=200&&getBook(n,sealed).tier==='sealed')sealedEntry(n,sealed);else if(Number.isInteger(b)&&b>=1&&b<=200)book(n,b,page);else section(n)}else sections();
})();
