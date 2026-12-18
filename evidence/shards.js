(() => {
  const turns=[1,2,3,1], letters=['N','O','O','M'];
  const board=document.getElementById('tiles'), status=document.getElementById('shard-status');
  const buttons=turns.map((_,i)=>{const b=document.createElement('button');b.type='button';b.className='tile';b.innerHTML='<span class="arrow" aria-hidden="true">↑</span><span class="letter" aria-hidden="true">?</span>';b.addEventListener('click',()=>{turns[i]=(turns[i]+1)%4;render();});board.append(b);return b;});
  function render(){const done=turns.every(n=>n===0);buttons.forEach((b,i)=>{b.querySelector('.arrow').style.transform=`rotate(${turns[i]*90}deg)`;b.querySelector('.letter').textContent=done?letters[i]:'?';b.setAttribute('aria-label',`Shard ${i+1}, arrow ${['up','right','down','left'][turns[i]]}${done ? `, letter ${letters[i]}` : ''}. Rotate clockwise`);});status.textContent=done?'All arrows are upright. Read the four letters.':'';}
  render();
})();
