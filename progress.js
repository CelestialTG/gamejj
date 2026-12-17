/* Convenience persistence only. This does not restrict access to any page. */
window.gameProgress = (() => {
  const key = 'gamejj-progress-v1';
  const allowedPages = ['index.html', 'next.html', 'signal.html', 'book.html', 'levels.html', 'links/index.html', 'geo.html', 'part2.html', 'part3.html', 'final.html'];
  let data = {};
  let available = true;
  try {
    const stored = localStorage.getItem(key);
    if (stored) {
      const parsed = JSON.parse(stored);
      if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) data = parsed;
    }
  } catch (_) { available = false; }
  function save() {
    try { localStorage.setItem(key, JSON.stringify(data)); return true; }
    catch (_) { available = false; return false; }
  }
  return {
    get(name, fallback) { return Object.prototype.hasOwnProperty.call(data, name) ? data[name] : fallback; },
    set(name, value) { data[name] = value; return save(); },
    visit(page) {
      const next = allowedPages.indexOf(page);
      const previous = allowedPages.indexOf(data.page);
      if (next >= 0 && next > previous) { data.page = page; save(); }
    },
    page() { return allowedPages.includes(data.page) ? data.page : 'index.html'; },
    available() { return available; }
  };
})();
