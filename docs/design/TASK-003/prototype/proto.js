/* amigo TASK-003 — barra do protótipo (fora do design) + transições entre páginas. Sem framework, ≤60 linhas. */
(function () {
  var K = 'amigo-proto3', root = document.documentElement, q = new URLSearchParams(location.search), base, st;
  var sys = { theme: matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light', mode: 'color', wave: 'w2', font: '100', width: '360',
    motion: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'reduce' : 'full', glow: 'auto', annot: 'off' };
  var OPTS = [['theme', 'light', 'Claro', 'dark', 'Escuro'], ['mode', 'color', 'Cor', 'wire', 'Wire'], ['wave', 'w2', 'W2 cake', 'w1', 'W1 cupcake'],
    ['motion', 'full', 'Movimento', 'reduce', 'Reduzido'], ['font', '100', 'Fonte 100%', '200', 'Fonte 200%'], ['width', '360', '360 dp', '320', '320 dp'],
    ['glow', 'auto', 'Brilho', 'flat', 'Sem blur'], ['annot', 'off', 'Sem notas', 'on', 'Notas Compose']];
  function load() { try { base = Object.assign({}, sys, JSON.parse(localStorage.getItem(K) || '{}')); } catch (e) { base = Object.assign({}, sys); }
    st = Object.assign({}, base); Object.keys(sys).forEach(function (k) { if (q.get(k)) st[k] = q.get(k); }); } /* ?theme=dark só nesta página */
  function apply() {
    Object.keys(sys).forEach(function (k) { if (k !== 'mode') root.dataset[k] = st[k]; });
    if (st.mode === 'wire') root.dataset.mode = 'wire'; else delete root.dataset.mode;
    document.querySelectorAll('.pbar [data-k]').forEach(function (b) { var o = OPTS.filter(function (x) { return x[0] === b.dataset.k; })[0];
      b.textContent = st[o[0]] === o[1] ? o[2] : o[4]; b.setAttribute('aria-pressed', st[o[0]] !== o[1]); });
    document.dispatchEvent(new CustomEvent('proto:change', { detail: st }));
  }
  load(); if (window.self !== window.top) root.dataset.embed = '1'; apply();
  addEventListener('storage', function (e) { if (e.key === K) { load(); apply(); } }); /* galeria de estados e outras abas acompanham */
  function bar() {
    var b = document.createElement('nav'), d = document.body.dataset, h; b.className = 'pbar'; b.setAttribute('aria-label', 'Controles do protótipo');
    h = '<button type="button" class="pbar__fold" aria-expanded="false">Protótipo</button><div class="pbar__in"><a href="./index.html">Índice</a><b>' +
      (d.screen || document.title) + '</b><code>' + (d.route || '') + '</code>';
    if (d.states) h += '<select aria-label="Estado da tela">' + d.states.split('|').map(function (s) { s = s.split(':');
      return '<option value="' + s[0] + '"' + ((q.get('estado') || 'padrao') === s[0] ? ' selected' : '') + '>' + s[1] + '</option>'; }).join('') + '</select>';
    if (d.page) h += '<button type="button" data-sysback title="O botão/gesto Voltar do Android">Voltar do sistema</button>';
    OPTS.forEach(function (o) { h += '<button type="button" data-k="' + o[0] + '"></button>'; });
    b.innerHTML = h + '</div>'; document.body.appendChild(b); apply();
    var sel = b.querySelector('select'); if (sel) sel.onchange = function () { if (sel.value === 'padrao') q.delete('estado'); else q.set('estado', sel.value);
      location.replace(location.pathname.split('/').pop() + (String(q) ? '?' + q : '')); };
    b.querySelector('.pbar__fold').onclick = function () { this.setAttribute('aria-expanded', b.classList.toggle('is-open')); };
  }
  function scr() { return document.querySelector('.screen'); }
  function enter(dir) { var s = scr(); if (!s) return; s.className = s.className.replace(/\b(enter|leave)-\w+/g, '').trim(); void s.offsetWidth; s.classList.add('enter-' + dir); }
  function go(url, dir, replace) { try { sessionStorage.setItem('amigo-nav', dir || 'fwd'); } catch (e) {}
    var s = scr(), t = dir === 'none' ? 0 : st.motion === 'reduce' ? 60 : 120; if (s && t) s.classList.add('leave-' + dir);
    setTimeout(function () { if (replace) location.replace(url); else location.assign(url); }, t); }
  document.addEventListener('click', function (e) {
    var t = e.target.closest('[data-k],[data-sysback],a[data-dir]'); if (!t) return;
    if (t.dataset.k) { var o = OPTS.filter(function (x) { return x[0] === t.dataset.k; })[0]; st[o[0]] = base[o[0]] = st[o[0]] === o[1] ? o[3] : o[1];
      try { localStorage.setItem(K, JSON.stringify(base)); } catch (x) {} apply(); return; }
    if (t.hasAttribute('data-sysback')) return document.dispatchEvent(new CustomEvent('proto:back'));
    e.preventDefault(); window.proto.go(t.getAttribute('href'), t.dataset.dir, t.hasAttribute('data-replace'));
  });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') document.dispatchEvent(new CustomEvent('proto:back')); });
  addEventListener('pageshow', function (e) { var d; try { d = sessionStorage.getItem('amigo-nav'); sessionStorage.removeItem('amigo-nav'); } catch (x) {}
    enter(e.persisted ? 'back' : d || 'none'); });
  window.proto = { state: st, go: go, reduce: function () { return st.motion === 'reduce'; } };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', bar); else bar();
})();
