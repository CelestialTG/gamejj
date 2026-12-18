(() => {
  'use strict';
  const files = {a:{answers:['ASH','21','3'],letter:'C'},b:{answers:['SEE','DOOR','4'],letter:'L'},c:{answers:['GATE','KEY','GLASS'],letter:'O'},d:{answers:['DARA','ADA','17'],letter:'C'},e:{answers:['ROSE','MOON','STAR'],letter:'K'}};
  const key = 'gamejj-investigation-v1';
  let solved = {};
  try { const value = JSON.parse(localStorage.getItem(key) || '{}'); if (value && typeof value === 'object') solved = value; } catch (_) {}
  const norm = text => text.trim().toUpperCase().replace(/\s+/g, '');
  function render() {
    document.querySelectorAll('form[data-file]').forEach(form => {
      const id = form.dataset.file;
      if (solved[id] === true) form.querySelector('.result').textContent = `FILE CLOSED / LETTER ${files[id].letter}`;
    });
    document.getElementById('case-summary').textContent = Object.keys(files).map(id => solved[id] === true ? files[id].letter : '_').join(' ');
  }
  document.querySelectorAll('form[data-file]').forEach(form => form.addEventListener('submit', event => {
    event.preventDefault();
    const id = form.dataset.file, data = new FormData(form);
    if (!['one','two','three'].every((field, i) => norm(String(data.get(field) || '')) === files[id].answers[i])) {
      form.querySelector('.result').textContent = 'FILE STILL OPEN / CHECK ALL THREE ENTRIES'; return;
    }
    solved[id] = true;
    let saved = true; try { localStorage.setItem(key, JSON.stringify(solved)); } catch (_) { saved = false; }
    render();
    if (!saved) form.querySelector('.result').textContent += ' / STORAGE UNAVAILABLE: RECORD THIS LETTER';
  }));
  render();
})();
