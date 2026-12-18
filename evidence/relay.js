(() => {
  const bits=[false,false,false,false], root=document.getElementById('relay'), status=document.getElementById('relay-status');
  const buttons=bits.map((_,i)=>{const b=document.createElement('button');b.type='button';b.addEventListener('click',()=>{bits[i]=!bits[i];render()});root.append(b);return b});
  function render(){buttons.forEach((b,i)=>{b.textContent=`${i+1}: ${bits[i]?'ON':'OFF'}`;b.setAttribute('aria-pressed',String(bits[i]));});status.textContent=bits.join(',')==='false,true,false,true'?'Relay open / 02:05 / Letter N':'The relay is closed.';}
  render();
})();
