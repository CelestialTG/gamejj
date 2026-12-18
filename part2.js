(() => {
  const releaseTime = Date.parse('2026-12-19T13:11:13Z');
  const partThreeTime = Date.parse('2026-12-20T13:11:13Z');
  if (Number(gameProgress.get('geoStage', 0)) !== 7 || Date.now() < releaseTime) {
    location.replace('geo.html');
    return;
  }
  gameProgress.visit('part2.html');
  const stages = window.partTwoStages;
  const chapters = ['01 / THE RECEIVER', '02 / THE ARCHIVE', '03 / THE ECHO MAP', '04 / THE MEMORY MACHINE', '05 / THE LAST TRANSMISSION'];
  const artwork = [
    `       \\  /     \\  /
        \\/       \\/
      .--.     .--.
     /    \\___/    \\
     \\    /   \\    /
      '--( o o )--'
        /|  ^  |\\
       / |=====| \\
         |=====|
          \\===/
           \\V/`,
    `      ___________
     /__________/|
    |  _ _ _ _ | |
    | | | | | || |
    | |_|_|_|_|| |
    | [  •  ]  | /
    |__________|/`,
    `       .----.
    .-'      '-.
   /   / | \\   \\
  |---(  +  )---|
   \\   \\ | /   /
    '-.______.-'
      .   .`,
    `       _______
      /  ___  \\
     |  |   |  |
     |  |___|  |
     | [1 0 1] |
     |_________|
        |   |
      __|___|__`,
    `         /\\
        /  \\
       / /\\ \\
      / /  \\ \\
     /_/____\\_\\
         ||
      .--||--.
     /___||___\\
         ||`];
  const byId = id => document.getElementById(id);
  const app = byId('app');
  const form = byId('answer-form');
  const answer = byId('answer');
  const result = byId('result');
  const audioPanel = byId('audio-panel');
  const switchPanel = byId('switch-panel');
  const continueButton = byId('continue');
  const hintBox = byId('hint-box');
  const mapBox = byId('map-box');
  const storageWarning = byId('storage-warning');
  const stored = Number(gameProgress.get('part2Stage', 0));
  let stage = Number.isInteger(stored) && stored >= 0 && stored <= stages.length ? stored : 0;
  let panel = [false, false, false, false];
  let playing = false;

  function updatePartThreeClock() {
    const seconds = Math.max(0, Math.ceil((partThreeTime - Date.now()) / 1000));
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    byId('part3-countdown').textContent = [hours, minutes, seconds % 60].map(value => String(value).padStart(2, '0')).join(':');
    byId('part3-link').hidden = stage !== stages.length || seconds > 0;
    byId('part3-clock').hidden = seconds === 0;
  }

  function updateNotes() {
    const notes = byId('notes');
    notes.replaceChildren();
    stages.slice(0, stage).forEach((item, i) => {
      const line = document.createElement('p');
      line.textContent = `${String(i + 1).padStart(2, '0')} / ${item.answer}`;
      notes.append(line);
      if (item.fragment) {
        const fragment = document.createElement('p');
        fragment.textContent = `↳ ${item.fragment}`;
        notes.append(fragment);
      }
    });
    byId('notes-count').textContent = `/ ${String(stage).padStart(2, '0')}`;
  }
  function updatePanel() {
    const target = panel.join('') === 'truefalsetruetrue';
    byId('panel-bits').textContent = panel.map(bit => bit ? '1' : '0').join(' ');
    document.querySelectorAll('[data-switch]').forEach(button => {
      button.setAttribute('aria-pressed', String(panel[Number(button.dataset.switch)]));
    });
    byId('panel-message').textContent = target ? 'TARGET REACHED / FUSE' : 'TARGET: 1 0 1 1';
    return target;
  }
  function render() {
    const complete = stage === stages.length;
    const chapterIndex = complete ? chapters.length - 1 : Math.floor(stage / 7);
    const shown = complete ? stages.length : stage + 1;
    const number = `${String(shown).padStart(2, '0')} / ${stages.length}`;
    byId('stage-index').textContent = number;
    byId('footer-number').textContent = number;
    byId('top-number').textContent = String(shown).padStart(2, '0');
    byId('chapter-name').textContent = chapters[chapterIndex];
    byId('receiver-art').textContent = artwork[chapterIndex];
    byId('chapter-label').textContent = complete ? '// TRANSMISSION COMPLETE' : `// ${chapters[chapterIndex]}`;
    byId('stage-title').textContent = complete ? 'THE RECORD REMAINS' : stages[stage].title;
    byId('story').textContent = complete ? 'The operator was never a single person. It was a relay of listeners.' : stages[stage].story;
    byId('prompt').textContent = complete ? 'They split the record so that no single alteration could erase it. Each listener kept one fragment. Now the signal has reached you.' : stages[stage].prompt;
    byId('artifact').textContent = complete ? stages.filter(item => item.fragment).map(item => item.fragment).join('\n') : stages[stage].artifact;
    const resource = complete ? null : stages[stage].resource;
    byId('resource-wrap').hidden = !resource;
    if (resource) { byId('resource-link').href = resource; byId('resource-link').textContent = stages[stage].resourceLabel; }
    byId('transcript').textContent = complete ? '' : (stages[stage].transcript || '');
    byId('hint').textContent = complete ? '' : stages[stage].hint;
    form.hidden = complete;
    hintBox.hidden = complete;
    mapBox.hidden = complete || stage < 14 || stage > 20;
    audioPanel.hidden = complete || stages[stage].mode !== 'audio';
    switchPanel.hidden = complete || stages[stage].mode !== 'panel';
    continueButton.hidden = true;
    result.textContent = complete ? 'TRANSMISSION COMPLETE.' : '';
    answer.value = '';
    hintBox.open = false;
    panel = [false, false, false, false];
    updatePanel();
    updateNotes();
    storageWarning.hidden = gameProgress.available();
    updatePartThreeClock();
  }
  function normalise(value) {
    let text = value.trim().toUpperCase().replace(/\s+/g, ' ');
    if (stage === 17) text = text.replace(/\s/g, '').replace(/^(AR)(MR)$/, '$1 $2');
    if (stage === 18 || stage === 19) {
      text = text.replace(/\s/g, '').replace(/−/g, '-');
      const coords = text.split(',');
      if (coords.length === 2 && coords.every(part => /^[+-]?\d+(?:\.\d+)?$/.test(part))) {
        text = coords.map(Number).join(',');
      }
    }
    return text;
  }
  form.addEventListener('submit', event => {
    event.preventDefault();
    if (stage >= stages.length) return;
    if (stages[stage].mode === 'panel' && !updatePanel()) {
      result.textContent = 'The circuit has not reached the target.';
      return;
    }
    if (normalise(answer.value) !== stages[stage].answer) {
      result.textContent = 'No match. Check the record and try again.';
      return;
    }
    const fragment = stages[stage].fragment;
    stage += 1;
    gameProgress.set('part2Stage', stage);
    storageWarning.hidden = gameProgress.available();
    if (fragment && stage < stages.length) {
      form.hidden = true;
      audioPanel.hidden = true;
      switchPanel.hidden = true;
      hintBox.hidden = true;
      mapBox.hidden = true;
      byId('stage-title').textContent = 'FRAGMENT RECOVERED';
      byId('story').textContent = 'The receiver stores a piece of the transmission.';
      byId('prompt').textContent = 'Keep this record. It may be needed later.';
      byId('artifact').textContent = fragment;
      result.textContent = '';
      continueButton.hidden = false;
      updateNotes();
      continueButton.focus();
    } else {
      render();
      if (stage < stages.length) answer.focus();
    }
  });
  continueButton.addEventListener('click', () => { render(); answer.focus(); });
  document.querySelectorAll('[data-switch]').forEach(button => {
    button.addEventListener('click', () => {
      const i = Number(button.dataset.switch);
      for (let j = Math.max(0, i - 1); j <= Math.min(3, i + 1); j++) panel[j] = !panel[j];
      updatePanel();
    });
  });
  byId('panel-reset').addEventListener('click', () => { panel = [false, false, false, false]; updatePanel(); });

  const recordings = [ ['.', '-.-.', '?', '---'], ['?', '?', '....', '---'], ['.', '-.-.', '....', '?'] ];
  async function playRecording(index) {
    if (playing) { result.textContent = 'A recording is already playing.'; return; }
    const AudioEngine = window.AudioContext || window.webkitAudioContext;
    if (!AudioEngine) { result.textContent = 'Audio is unavailable. The recording is also shown as text.'; return; }
    playing = true;
    let context;
    try {
      context = new AudioEngine();
      await context.resume();
      const start = context.currentTime + 0.1;
      const unit = 0.1;
      const slotLength = 1.8;
      recordings[index].forEach((group, slot) => {
        if (group === '?') return;
        let at = start + slot * slotLength;
        for (const symbol of group) {
          const length = unit * (symbol === '.' ? 1 : 3);
          const oscillator = context.createOscillator();
          const gain = context.createGain();
          oscillator.frequency.value = 650;
          gain.gain.setValueAtTime(0, at);
          gain.gain.linearRampToValueAtTime(.12, at + .008);
          gain.gain.setValueAtTime(.12, at + length - .008);
          gain.gain.linearRampToValueAtTime(0, at + length);
          oscillator.connect(gain).connect(context.destination);
          oscillator.start(at);
          oscillator.stop(at + length);
          at += length + unit;
        }
      });
      result.textContent = `Playing recording ${'ABC'[index]}…`;
      window.setTimeout(() => {
        playing = false;
        context.close().catch(() => {});
        if (stage === 0) result.textContent = '';
      }, Math.ceil((start + recordings[index].length * slotLength - context.currentTime) * 1000));
    } catch (_) {
      playing = false;
      if (context) context.close().catch(() => {});
      result.textContent = 'Audio could not be played. The recording is also shown as text.';
    }
  }
  document.querySelectorAll('[data-audio]').forEach(button => {
    button.addEventListener('click', () => playRecording(Number(button.dataset.audio)));
  });
  app.hidden = false;
  render();
  setInterval(updatePartThreeClock, 1000);
})();
