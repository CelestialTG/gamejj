(() => {
  const result = gameProgress.get('gameResult', null);
  const duration = document.getElementById('duration');
  const note = document.getElementById('duration-note');
  const validDuration = result && Number.isSafeInteger(result.durationMs) && result.durationMs >= 0 && result.durationMs <= 10 * 366 * 86400000;
  if (validDuration) {
    let seconds = Math.floor(result.durationMs / 1000);
    const days = Math.floor(seconds / 86400); seconds %= 86400;
    const hours = Math.floor(seconds / 3600); seconds %= 3600;
    const minutes = Math.floor(seconds / 60); seconds %= 60;
    duration.textContent = `${days ? `${days} д ` : ''}${String(hours).padStart(2,'0')}:${String(minutes).padStart(2,'0')}:${String(seconds).padStart(2,'0')}`;
    note.textContent = 'По данным этого браузера, включая паузы';
  } else { duration.textContent = 'Нет данных'; note.textContent = 'Время начала всей игры не сохранено'; }

  const form = document.getElementById('completion-form');
  const nickname = document.getElementById('completion-nickname');
  const status = document.getElementById('completion-status');
  const confirm = document.getElementById('completion-confirm');
  const preview = document.getElementById('completion-preview');
  const card = document.getElementById('completion-card');
  let candidate = '';
  const validName = name => typeof name === 'string' && /^[\p{L}\p{N}_ -]{1,32}$/u.test(name) && name === name.trim();
  function storedNickname() {
    try {
      const data = JSON.parse(localStorage.getItem('gamejj-progress-v1') || '{}');
      return validName(data.completionNickname) ? data.completionNickname : '';
    } catch (_) { return ''; }
  }
  function showCard(name) {
    form.hidden = true; confirm.hidden = true; card.hidden = false;
    document.getElementById('completion-player').textContent = name;
    document.getElementById('completion-time').textContent = duration.textContent;
    status.textContent = '';
  }
  const savedName = storedNickname();
  if (savedName) showCard(savedName);
  form.addEventListener('submit', event => {
    event.preventDefault();
    const existing = storedNickname();
    if (existing) { showCard(existing); return; }
    candidate = nickname.value.trim();
    if (!validName(candidate)) {
      status.textContent = 'Проверь ник: можно использовать буквы, цифры, пробел, дефис и подчёркивание.';
      nickname.focus(); return;
    }
    status.textContent = ''; preview.textContent = candidate;
    form.hidden = true; confirm.hidden = false;
    document.getElementById('completion-save').focus();
  });
  document.getElementById('completion-edit').addEventListener('click', () => {
    confirm.hidden = true; form.hidden = false; nickname.focus();
  });
  document.getElementById('completion-save').addEventListener('click', () => {
    const existing = storedNickname();
    if (existing) { showCard(existing); return; }
    if (!gameProgress.set('completionNickname', candidate)) {
      status.textContent = 'Не удалось сохранить ник. Разреши сохранение данных сайта в браузере и попробуй снова.';
      return;
    }
    showCard(candidate);
  });
  window.addEventListener('storage', event => {
    if (event.key === 'gamejj-progress-v1') {
      const name = storedNickname();
      if (name) showCard(name);
    }
  });
  window.addEventListener('pageshow', () => {
    const name = storedNickname();
    if (name) showCard(name);
  });
  document.querySelectorAll('[data-copy]').forEach(button => button.addEventListener('click', async () => {
    const status = document.getElementById('copy-status');
    try {
      if (!navigator.clipboard || !navigator.clipboard.writeText) throw new Error('Clipboard unavailable');
      await navigator.clipboard.writeText(button.dataset.copy);
      status.textContent = `Скопировано: ${button.dataset.copy}`;
    } catch (_) { status.textContent = `Не удалось скопировать. Выдели и скопируй вручную: ${button.dataset.copy}`; }
  }));
})();
