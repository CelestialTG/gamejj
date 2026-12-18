(() => {
  const records = [
    {time:'04:10',text:'Records begin again.'},
    {time:'02:15',text:'The cold receiver waits.'},
    {time:'01:00',text:'Silent instruments wake.'},
    {time:'03:40',text:'A distant light appears.'}
  ];
  const container=document.getElementById('cards'), status=document.getElementById('card-status');
  function render(focusIndex, direction) {
    container.replaceChildren();
    records.forEach((record,i)=>{
      const card=document.createElement('section'); card.className='paper';
      const time=document.createElement('span'); time.className='time'; time.textContent=record.time;
      const line=document.createElement('p'); line.textContent=record.text;
      const buttons=document.createElement('div'); buttons.className='buttons';
      for(const [label,delta] of [['Earlier',-1],['Later',1]]) {
        const button=document.createElement('button');button.type='button';button.textContent=label;button.disabled=i+delta<0||i+delta>=records.length;button.setAttribute('aria-label',`${label}: ${record.time}`);
        button.addEventListener('click',()=>{const n=i+delta;[records[i],records[n]]=[records[n],records[i]];render(n,label);status.textContent=`${record.time} moved ${label.toLowerCase()}.`;});buttons.append(button);
      }
      card.append(time,line,buttons);container.append(card);
    });
    if (focusIndex !== undefined) { const buttons=container.children[focusIndex].querySelectorAll('button'); const preferred=buttons[direction==='Earlier'?0:1]; (preferred.disabled ? buttons[direction==='Earlier'?1:0] : preferred).focus(); }
  }
  render();
})();
