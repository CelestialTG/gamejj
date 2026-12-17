(() => {
  const result = gameProgress.get('part3Result', null);
  const duration = document.getElementById('duration');
  const note = document.getElementById('duration-note');
  if (result && Number.isFinite(result.durationMs) && result.durationMs >= 0) {
    let seconds = Math.floor(result.durationMs / 1000);
    const days = Math.floor(seconds / 86400); seconds %= 86400;
    const hours = Math.floor(seconds / 3600); seconds %= 3600;
    const minutes = Math.floor(seconds / 60); seconds %= 60;
    duration.textContent = `${days ? `${days} д ` : ''}${String(hours).padStart(2,'0')}:${String(minutes).padStart(2,'0')}:${String(seconds).padStart(2,'0')}`;
  } else { duration.textContent = 'Нет данных'; note.textContent = 'Время начала не сохранено'; }
  document.querySelectorAll('[data-copy]').forEach(button => button.addEventListener('click', async () => {
    const status = document.getElementById('copy-status');
    try {
      if (!navigator.clipboard || !navigator.clipboard.writeText) throw new Error('Clipboard unavailable');
      await navigator.clipboard.writeText(button.dataset.copy);
      status.textContent = `Скопировано: ${button.dataset.copy}`;
    } catch (_) { status.textContent = `Не удалось скопировать. Выдели и скопируй вручную: ${button.dataset.copy}`; }
  }));
})();
