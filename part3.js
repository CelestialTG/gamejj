(() => {
  'use strict';
  const stages = window.partThreeStages;
  const $ = id => document.getElementById(id);
  const getStage = () => {
    const stored = Number(gameProgress.get('part3Stage', 0));
    return Number.isInteger(stored) && stored >= 0 && stored <= stages.length ? stored : 0;
  };
  let stageIndex = getStage();
  if (stageIndex === 0 && !gameProgress.get('part3StartedAt', null)) {
    gameProgress.set('part3StartedAt', Date.now());
  }
  let notes = gameProgress.get('part3Notes', []);
  if (!Array.isArray(notes)) notes = [];
  let meridian = Number(gameProgress.get('part3Meridian', 0));
  if (![30, 60, 90, 120, 150].includes(meridian)) {
    const random = new Uint32Array(1);
    if (window.crypto && window.crypto.getRandomValues) window.crypto.getRandomValues(random);
    else random[0] = Math.floor(Math.random() * 10000);
    meridian = [30, 60, 90, 120, 150][random[0] % 5];
    gameProgress.set('part3Meridian', meridian);
  }
  const antipode = meridian - 180;
  const shift = String(Math.abs(antipode)).split('').reduce((n, c) => n + Number(c), 0);
  const shifted = Array.from('THREAD', c => String.fromCharCode(65 + (c.charCodeAt(0) - 65 + shift) % 26)).join(' ');
  function finalCipher() {
    const rails = ['', '', ''];
    let row = 0, direction = 1;
    for (const letter of 'THRESHOLD') {
      rails[row] += letter;
      if (row === 0) direction = 1;
      else if (row === 2) direction = -1;
      row += direction;
    }
    const key = 'SECRET';
    const mapShift = String(meridian).split('').reduce((n, d) => n + Number(d), 0);
    return [...rails.join('')].map((c, i) => String.fromCharCode(65 + (c.charCodeAt(0) - 65 + key.charCodeAt(i % key.length) - 65 + mapShift) % 26)).reverse().join(' ');
  }
  const replace = s => s.replaceAll('{MERIDIAN}', `+${meridian}`).replaceAll('{SHIFT_CIPHER}', shifted).replaceAll('{FINAL_CIPHER}', finalCipher());
  const expected = stage => stage.answer === '{CROSSING}' ? `0,${meridian}` : stage.answer === '{ANTIPODE}' ? `0,${antipode}` : stage.answer;
  const normal = s => s.trim().toUpperCase().replace(/\s+/g, '').replace(/−/g, '-').replace(/\+/g, '');
  const drift = $('drift');
  // Pixel-art item thumbnails are stored locally so they work without a third-party host.
  const icons = ['candle', 'clock', 'book', 'amethyst', 'compass', 'crystal', 'bone', 'diamond', 'chain', 'emerald', 'blue-orchid', 'blue-candle', 'redstone', 'diamond-sword', 'diamond-pickaxe', 'netherite-sword', 'helmet', 'chestplate', 'campfire'];
  function setIcon(image, index) {
    image.src = `assets/minecraft/${icons[index]}.png`;
  }
  icons.forEach((icon, i) => {
    const image = document.createElement('img');
    setIcon(image, i);
    image.alt = '';
    image.style.setProperty('--i', i);
    image.style.setProperty('--left', `${4 + (i * 23) % 92}%`);
    drift.append(image);
  });
  function render() {
    const complete = stageIndex === stages.length;
    drift.style.setProperty('--drift-opacity', String(Math.max(0, Math.min(0.42, (stageIndex - 29) * 0.038))));
    const stage = stages[Math.min(stageIndex, stages.length - 1)];
    const ratio = stageIndex / 39;
    const red = Math.round(255 - 150 * Math.min(ratio, 1));
    const green = Math.round(83 + 150 * Math.min(ratio, 1));
    const blue = Math.round(83 + 172 * Math.min(ratio, 1));
    document.documentElement.style.setProperty('--accent', `rgb(${red},${green},${blue})`);
    $('category').textContent = complete ? 'TRANSMISSION COMPLETE' : stageIndex < 10 ? 'I / EASY' : stageIndex < 20 ? 'II / MEDIUM' : stageIndex < 30 ? 'III / HARD' : stageIndex < 35 ? 'IV / VERY HARD' : 'V / CONTROL';
    $('stage-title').textContent = complete ? 'THE LAST WINDOW' : stage.title;
    $('stage-index').textContent = complete ? '40 / 40' : `${String(stageIndex + 1).padStart(2, '0')} / 40`;
    $('meter-fill').style.width = `${stageIndex / 40 * 100}%`;
    setIcon($('artifact-image'), stageIndex % icons.length); 
    $('story').textContent = complete ? 'The receiver is quiet. Its work is not forgotten.' : stage.story;
    $('prompt').textContent = complete ? '' : stage.prompt;
    $('artifact').textContent = complete ? 'END OF TRANSMISSION' : replace(stage.artifact);
    $('resource-wrap').hidden = complete || !stage.resource;
    if (!complete && stage.resource) { $('resource-link').href = stage.resource; $('resource-link').textContent = stage.resourceLabel; }
    $('hint').textContent = stage.hint;
    const archiveStage = !complete && stage.archiveKeys === true;
    $('answer-form').hidden = complete;
    $('ordinary-entry').hidden = archiveStage;
    $('answer').disabled = archiveStage || complete;
    $('archive-entry').hidden = !archiveStage;
    for (const id of ['archive-key-1', 'archive-key-2', 'archive-key-3']) {
      $(id).disabled = !archiveStage;
      $(id).value = '';
    }
    $('completion').hidden = !complete;
    $('message').textContent = '';
    $('answer').value = '';
    $('note-count').textContent = `(${notes.length})`;
    $('notes').replaceChildren(...notes.map((note, i) => {const li = document.createElement('li'); li.textContent = `${String(i+1).padStart(2,'0')}: ${note}`; return li;}));
  }
  $('answer-form').addEventListener('submit', event => {
    event.preventDefault();
    const stage = stages[stageIndex];
    const valid = stage && (stage.archiveKeys === true
      ? window.archiveKeys.validate(['archive-key-1', 'archive-key-2', 'archive-key-3'].map(id => $(id).value))
      : normal($('answer').value) === normal(expected(stage)));
    if (!valid) { $('message').textContent = 'NO MATCH. The receiver is still listening.'; return; }
    notes[stageIndex] = expected(stage);
    gameProgress.set('part3Notes', notes);
    stageIndex++;
    if (stageIndex === stages.length) {
      const finished = Date.now();
      const started = Number(gameProgress.get('part3StartedAt', 0));
      if (started > 0 && started <= finished) gameProgress.set('part3Result', {startedAt: started, completedAt: finished, durationMs: finished - started});
      const gameStarted = Number(gameProgress.get('gameStartedAt', 0));
      if (Number.isFinite(gameStarted) && gameStarted > 0 && gameStarted <= finished) {
        gameProgress.set('gameResult', {startedAt: gameStarted, completedAt: finished, durationMs: finished - gameStarted});
      }
    }
    gameProgress.set('part3Stage', stageIndex);
    render();
    $('message').textContent = stage.archiveKeys ? 'SIGNAL ACCEPTED. ARCHIVE SEAL RECOVERED: CLOCK.' : stage.fragment ? `RECORD RECOVERED: ${stage.fragment}` : 'SIGNAL ACCEPTED.';
    if (!gameProgress.available()) $('message').textContent += ' Storage is unavailable; progress may not survive a reload.';
  });
  $('completion').querySelector('a').addEventListener('click', event => {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    event.preventDefault();
    const destination = event.currentTarget.href;
    document.body.classList.add('leaving');
    window.setTimeout(() => { window.location.href = destination; }, 850);
  });
  render();
})();
