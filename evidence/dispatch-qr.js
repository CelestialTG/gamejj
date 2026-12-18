(() => {
  const target=new URL('dispatch-note.html',location.href).href;
  document.getElementById('qr-link').href=target;
  try {const code=qrcode(0,'M');code.addData(target);code.make();document.getElementById('qr').innerHTML=code.createSvgTag({cellSize:4,margin:16,scalable:true});}
  catch(_){document.getElementById('qr').textContent='QR unavailable. Use the link below.';}
})();
