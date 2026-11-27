/* amigo — barra do protótipo (fora do design): tema, wire, movimento, brilho; persiste entre páginas. ≤60 linhas. */
(function () {
  var K = 'amigo-proto', root = document.documentElement, st;
  var sys = { theme: matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light',
    mode: 'color', motion: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'reduce' : 'full', glow: 'auto' };
  try { st = Object.assign(sys, JSON.parse(localStorage.getItem(K) || '{}')); } catch (e) { st = sys; }
  location.search.replace(/[?&](\w+)=(\w+)/g, function (_, k, v) { if (k in sys) st[k] = v; }); /* ?theme=dark&motion=reduce */
  var OPTS = [['theme', [['light', 'Claro'], ['dark', 'Escuro']]], ['mode', [['color', 'Cor'], ['wire', 'Wire']]],
    ['motion', [['full', 'Movimento'], ['reduce', 'Reduzido']]], ['glow', [['auto', 'Brilho'], ['flat', 'Sem blur']]]];
  function apply() {
    root.dataset.theme = st.theme; root.dataset.motion = st.motion; root.dataset.glow = st.glow;
    if (st.mode === 'wire') root.dataset.mode = 'wire'; else delete root.dataset.mode;
    try { localStorage.setItem(K, JSON.stringify(st)); } catch (e) {}
    document.querySelectorAll('.pbar [data-k]').forEach(function (b) { b.setAttribute('aria-pressed', st[b.dataset.k] === b.dataset.v); });
    document.dispatchEvent(new CustomEvent('proto:change', { detail: st }));
  }
  apply();
  function bar() {
    var b = document.createElement('nav'); b.className = 'pbar'; b.setAttribute('aria-label', 'Controles do protótipo');
    var css = 'position:fixed;z-index:99;left:8px;right:8px;bottom:8px;display:flex;flex-wrap:wrap;gap:4px;align-items:center;' +
      'padding:6px 8px;border-radius:12px;background:Canvas;color:CanvasText;border:1px solid GrayText;font:12px/1.2 system-ui,sans-serif;' +
      'box-shadow:0 4px 16px #0004;max-width:760px;margin:0 auto';
    b.style.cssText = css;
    var h = '<b style="margin-right:6px">' + (document.body.dataset.screen || document.title) + '</b><code style="opacity:.7;margin-right:auto">' +
      (document.body.dataset.route || location.pathname.split('/').pop()) + '</code>';
    OPTS.forEach(function (o) { o[1].forEach(function (v) {
      h += '<button type="button" data-k="' + o[0] + '" data-v="' + v[0] + '" style="font:inherit;padding:6px 8px;border-radius:8px;' +
        'border:1px solid GrayText;background:Canvas;color:CanvasText;cursor:pointer">' + v[1] + '</button>'; }); });
    b.innerHTML = h; document.body.appendChild(b);
    var s = document.createElement('style'); s.textContent = '.pbar [aria-pressed=true]{background:CanvasText!important;color:Canvas!important}';
    document.head.appendChild(s); apply();
  }
  function replay(el) { if (!el) return; el.classList.remove('is-playing'); void el.offsetWidth; el.classList.add('is-playing'); }
  document.addEventListener('click', function (e) {
    var t = e.target.closest('[data-k],[data-replay],[data-open],[data-close]'); if (!t) return;
    if (t.dataset.k) { st[t.dataset.k] = t.dataset.v; apply(); return; }
    if (t.dataset.replay) document.querySelectorAll(t.dataset.replay).forEach(replay);
    if (t.dataset.open) { var o = document.querySelector(t.dataset.open); o.classList.add('is-open');
      var f = o.querySelector('[autofocus],.btn'); if (f) setTimeout(function () { f.focus(); }, 30);
      if (o.dataset.autoclose) { clearTimeout(o._t); o._t = setTimeout(function () { o.classList.remove('is-open'); }, +o.dataset.autoclose); } }
    if (t.dataset.close !== undefined) { var c = t.closest('.is-open'); if (c) c.classList.remove('is-open'); }
  });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') document.querySelectorAll('.overlay.is-open').forEach(function (o) { o.classList.remove('is-open'); });
  });
  window.proto = { state: st, replay: replay, reduce: function () { return st.motion === 'reduce'; } };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', bar); else bar();
})();
