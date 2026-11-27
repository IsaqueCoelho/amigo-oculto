/* amigo TASK-003 — simulação do app para o protótipo (sem framework, sem rede).
   Os dados ficam no localStorage SÓ para o protótipo poder navegar entre páginas: no app real os pares nunca saem do
   domínio (ADR-4) e o nome sorteado só é carregado depois de a revelação ser gravada (ADR-7). Textos = DESIGN.md. */
(function () {
  'use strict';
  var KD = 'amigo-dados-v2', root = document.documentElement, body = document.body, page = body.dataset.page;
  var q = new URLSearchParams(location.search), EST = q.get('estado') || 'padrao', PREVIEW = EST !== 'padrao';
  var $ = function (s, el) { return (el || document).querySelector(s); }, $$ = function (s, el) { return Array.from((el || document).querySelectorAll(s)); };
  var app = $('#app'), ov = $('#ov'), ACT = {}, BACK = function () {}, RENDER = null, ONCHANGE = null, SNACKFN = null, ui = { campo: '', erro: null };
  var esc = function (s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); };
  var w1 = function () { return root.dataset.wave === 'w1'; }, reduce = function () { return root.dataset.motion === 'reduce'; };
  var realGo = window.proto.go, PV = 'Estado de exemplo: nada é guardado. Para seguir o fluxo, abra uma jornada no Índice.';
  var go = function (url, dir, rep) { if (PREVIEW) return snack(PV); realGo(url, dir, rep); };
  if (PREVIEW) window.proto.go = go;
  var U = function (p, o) { return './' + p + '.html' + (o ? '?' + new URLSearchParams(o) : ''); };
  var col = new Intl.Collator('pt-BR', { sensitivity: 'base' }), az = function (a, b) { return col.compare(a.nome, b.nome); };
  var clean = function (s) { return String(s).trim().replace(/\s+/g, ' '); }, norm = function (s) { return clean(s).toLocaleLowerCase('pt-BR'); };

  /* ---------- ícones (Material Symbols Rounded no app; aqui, traço equivalente) ---------- */
  var I = { add: '<path d="M12 5v14M5 12h14"/>', back: '<path d="M19 12H5M11 18l-6-6 6-6"/>', close: '<path d="M6 6l12 12M18 6L6 18"/>',
    'delete': '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>', edit: '<path d="M4 20h4L19 9l-4-4L4 16v4zM13 7l4 4"/>',
    check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>', 'check-circle': '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l3 3 5-6"/>',
    hourglass: '<path d="M7 3h10M7 21h10M8 3v3.5l4 5.5 4-5.5V3M8 21v-3.5l4-5.5 4 5.5V21"/>',
    group: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.5 3-5.5 6.5-5.5s6.5 2 6.5 5.5"/><circle cx="17" cy="9" r="2.5"/><path d="M17 14.5c2.5 0 4.5 1.5 4.5 4.5"/>',
    shuffle: '<path d="M3 7h3.5L17 17h4M3 17h3.5l3-3M14 10l3-3h4M18.5 4.5L21 7l-2.5 2.5M18.5 14.5L21 17l-2.5 2.5"/>',
    lock: '<rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8 10.5V7.5a4 4 0 018 0v3"/>',
    celebration: '<path d="M4 20l4.5-11.5 7 7L4 20zM14 3.5v2M19 9h2M17.5 4l-1.5 2M20.5 13.5l-2 .5"/>',
    error: '<circle cx="12" cy="12" r="9"/><path d="M12 7.5v5.5M12 16.5h.01"/>', warning: '<path d="M12 3.5l9.5 17h-19L12 3.5zM12 10v4.5M12 17.5h.01"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5.5M12 7.5h.01"/>', chevron: '<path d="M9 5.5l6.5 6.5L9 18.5"/>',
    person: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 3.5-6.5 8-6.5s8 2.5 8 6.5"/>',
    event: '<rect x="3.5" y="5" width="17" height="15.5" rx="2.5"/><path d="M3.5 10h17M8 3v4M16 3v4M8 14.5h3"/>',
    place: '<path d="M12 21s-6.5-6-6.5-11a6.5 6.5 0 0113 0c0 5-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.3"/>',
    payments: '<rect x="2.5" y="6" width="19" height="12" rx="2.5"/><circle cx="12" cy="12" r="2.6"/><path d="M6 9.5v5M18 9.5v5"/>',
    more: '<circle cx="12" cy="5.5" r="1.6" fill="currentColor"/><circle cx="12" cy="12" r="1.6" fill="currentColor"/><circle cx="12" cy="18.5" r="1.6" fill="currentColor"/>',
    block: '<circle cx="12" cy="12" r="9"/><path d="M5.7 5.7l12.6 12.6"/>', restart: '<path d="M4.5 12a7.5 7.5 0 107.5-7.5H8M10.5 2L8 4.5 10.5 7"/>',
    'visibility-off': '<path d="M3 3l18 18M10.6 6.1A9.8 9.8 0 0112 6c5 0 9 6 9 6a15 15 0 01-2.7 3.2M6.4 7.4C4.2 9 3 12 3 12s4 6 9 6c1.6 0 3-.4 4.3-1.1M9.9 9.9a3 3 0 004.2 4.2"/>',
    visibility: '<path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="3"/>',
    'lock-clock': '<rect x="3.5" y="10.5" width="11" height="9.5" rx="2"/><path d="M6 10.5V8a3 3 0 016 0v2.5"/><circle cx="17.5" cy="16.5" r="4.5"/><path d="M17.5 14.5v2.2l1.4 1"/>',
    swipe: '<path d="M9.5 12V5.5a1.5 1.5 0 013 0V11m0-1.5a1.5 1.5 0 013 0V11m0-.5a1.5 1.5 0 013 0v4a6.5 6.5 0 01-6.5 6.5h-.5a6 6 0 01-5-2.6L4 15.5a1.5 1.5 0 012.3-1.9l3.2 2.4M3 4.5h5M5.5 2L3 4.5 5.5 7"/>' };
  function ic(n, sz) { return '<svg class="ic' + (sz ? ' ic--' + sz : '') + '" viewBox="0 0 24 24" aria-hidden="true">' + I[n] + '</svg>'; }
  var SUN = '<svg class="empty__art" viewBox="0 0 120 120" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" aria-hidden="true"><path d="M20 78a40 40 0 0180 0M26 64h68M30 56h60M38 48h44M22 72h76M10 78h100M18 88c8-5 14-5 22 0s14 5 22 0 14-5 22 0 14 5 22 0M30 98c6-4 11-4 17 0s11 4 17 0 11-4 17 0M86 78V40M86 40c-6-8-16-10-24-6M86 40c4-10 14-14 22-10M86 40c-10-2-18 4-20 12M86 40c10-3 18 2 22 10"/></svg>';
  var SB = '<div class="statusbar" aria-hidden="true"><span>21:47</span><span>100%</span></div>';
  var FLOOR = '<div class="sky__floor" aria-hidden="true"><div class="sky__sun"></div><div class="sky__sea"></div></div>';

  /* ---------- formatos e plurais (DESIGN.md → Formatos e plurais) ---------- */
  var pessoas = function (n) { return n === 1 ? '1 pessoa' : n + ' pessoas'; }, duplas = function (n) { return n === 1 ? '1 dupla' : n + ' duplas'; };
  var faltam = function (n) { return n === 1 ? 'Falta 1 pessoa para sortear.' : 'Faltam ' + n + ' pessoas para sortear.'; };
  function lista(a, ou) { var c = ou ? ' ou ' : ' e '; if (a.length <= 1) return a.join(''); if (a.length <= 3) return a.slice(0, -1).join(', ') + c + a[a.length - 1];
    return a.slice(0, 3).join(', ') + c + 'mais ' + pessoas(a.length - 3); }
  function fmtData(iso, longa, ano) { if (!iso) return ''; var p = iso.split('-'), d = new Date(+p[0], p[1] - 1, +p[2]);
    var o = longa ? { weekday: 'long', day: 'numeric', month: 'long' } : { weekday: 'short', day: 'numeric', month: 'short' }; if (ano) o.year = 'numeric';
    var s = new Intl.DateTimeFormat('pt-BR', o).format(d); return s.charAt(0).toUpperCase() + s.slice(1); }
  function fmtValor(c) { return 'R$ ' + (c % 100 ? (c / 100).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : (c / 100).toLocaleString('pt-BR')); }
  function lerValor(s) { s = clean(s); if (!s) return 0; if (!/^(\d{1,2}\.?\d{3}|\d{1,5})(,\d{1,2})?$/.test(s)) return -1;
    var v = Math.round(parseFloat(s.replace(/\./g, '').replace(',', '.')) * 100); return v > 0 && v <= 9999900 ? v : -1; }
  /* PIN [W2] — no app: PBKDF2 + sal de 16 B (ADR-13). Aqui um hash de brinquedo, só para o protótipo nunca guardar o PIN em claro (RN14). */
  function hashPin(sal, pin) { var h = 5381, s = sal + ':' + pin; for (var i = 0; i < s.length; i++) h = ((h << 5) + h + s.charCodeAt(i)) >>> 0; return h.toString(36); }
  function mkPin(pin) { var sal = Math.random().toString(36).slice(2, 10); return { sal: sal, hash: hashPin(sal, pin) }; }
  function facil(p) { if (p.length !== 4) return false; var d = p.split('').map(Number), up = true, dn = true;   /* 4 iguais, sequência de 1 em 1, dois pares (114 de 10 000) */
    for (var i = 1; i < 4; i++) { if (d[i] !== d[i - 1] + 1) up = false; if (d[i] !== d[i - 1] - 1) dn = false; } return up || dn || (p[0] === p[2] && p[1] === p[3]); }
  var temPin = function (g, id) { return !w1() && !!(g.sorteio && g.sorteio.pins && g.sorteio.pins[id]); };
  var algumPin = function (g) { return !w1() && !!(g.sorteio && g.sorteio.pins && Object.keys(g.sorteio.pins).length); };
  function espera(ms) { var s = Math.max(0, Math.ceil(ms / 1000)); return s >= 3600 ? Math.floor(s / 3600) + ' h ' + String(Math.floor(s % 3600 / 60)).padStart(2, '0') + ' min' : Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); }
  function hoje() { var d = new Date(); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); }

  /* ---------- dados ---------- */
  function mk(id, nomes) { return nomes.map(function (n, i) { return { id: id + '-p' + (i + 1), nome: n }; }); }
  function demo() {
    var t = Date.now(), d = { seq: 1, grupos: [
      { id: 'praia', nome: 'Turma da praia', atualizadoEm: t - 6e4, participantes: mk('praia', ['Bia', 'Caio', 'Duda', 'Léo', 'Marina', 'Rafa']), restricoes: [], troca: { data: '2026-12-27', local: 'Quiosque do Zeca', valor: 5000 }, sorteio: null },
      { id: 'fam', nome: 'Família 2026', atualizadoEm: t - 36e5, participantes: mk('fam', ['Vó Lurdes', 'Tio Beto', 'Tia Rosa', 'Carla Souza', 'Davi', 'Fernanda Lima', 'Gabi']), restricoes: [['fam-p2', 'fam-p3']], troca: { data: '2026-12-24', local: 'Casa da vó', valor: 10000 }, sorteio: null },
      { id: 'firma', nome: 'Firma', atualizadoEm: t - 2592e5, participantes: mk('firma', ['Alê', 'Bruno', 'Cíntia', 'Diego', 'Elaine', 'Fábio', 'Helena', 'Igor']), restricoes: [], troca: { data: '2026-12-19', local: 'Bar do Píer', valor: 8000 }, sorteio: null }] };
    sortearEm(d.grupos[0]); d.grupos[0].sorteio.revelados = ['praia-p1', 'praia-p4']; d.grupos[0].sorteio.primeira = false; d.grupos[0].sorteio.pins = { 'praia-p1': mkPin('1987') };
    sortearEm(d.grupos[2]); d.grupos[2].sorteio.revelados = d.grupos[2].participantes.map(function (p) { return p.id; }); d.grupos[2].sorteio.pins = { 'firma-p3': mkPin('1987') };
    return d; }
  var D = (function () { if (!PREVIEW) try { var x = JSON.parse(localStorage.getItem(KD)); if (x && x.grupos) return x; } catch (e) {}
    var d = demo(); if (!PREVIEW) localStorage.setItem(KD, JSON.stringify(d)); return d; })();
  function save() { if (!PREVIEW) try { localStorage.setItem(KD, JSON.stringify(D)); } catch (e) {} }
  var G = function (id) { return D.grupos.filter(function (g) { return g.id === id; })[0]; };
  var recentes = function () { return D.grupos.slice().sort(function (a, b) { return b.atualizadoEm - a.atualizadoEm; }); };
  function situ(g) { return !g.sorteio ? 'montando' : g.sorteio.revelados.length >= g.participantes.length ? 'concluido' : 'sorteado'; }
  function touch(g) { g.atualizadoEm = Date.now(); }
  function byId(g, id) { return g.participantes.filter(function (p) { return p.id === id; })[0]; }
  function grupo() { var g = G(q.get('g')) || (PREVIEW ? G('fam') : null); if (!g) { go(U('inicio'), 'none', true); throw 'sem grupo'; } return g; }

  /* ---------- sorteio (o app usa o Sorteador do domínio; aqui, Kuhn + testemunha de Hall para os textos de Falha.motivo) ---------- */
  function mist(a) { a = a.slice(); for (var i = a.length - 1; i > 0; i--) { var j = Math.floor(Math.random() * (i + 1)), t = a[i]; a[i] = a[j]; a[j] = t; } return a; }
  function viab(g) {
    var ps = g.participantes, n = ps.length, idx = {}, proib = ps.map(function () { return {}; });
    if (n < 2) return { ok: false, motivo: 'Precisa de pelo menos 2 pessoas para sortear.' };
    ps.forEach(function (p, i) { idx[p.id] = i; });
    g.restricoes.forEach(function (r) { var a = idx[r[0]], b = idx[r[1]]; if (a != null && b != null) { proib[a][b] = 1; proib[b][a] = 1; } });
    var adj = ps.map(function (_, i) { return mist(ps.map(function (_, j) { return j; }).filter(function (j) { return j !== i && !proib[i][j]; })); });
    for (var i = 0; i < n; i++) if (!adj[i].length) { var x = ps[i].nome; return { ok: false, motivo: 'Com essas restrições, ' + x + ' não tem ninguém para tirar. Desmarque uma dupla de ' + x + ' ou chame mais gente.' }; }
    var mR = ps.map(function () { return -1; }), falhou = -1;
    function aug(u, seen) { for (var k = 0; k < adj[u].length; k++) { var v = adj[u][k]; if (seen[v]) continue; seen[v] = 1; if (mR[v] < 0 || aug(mR[v], seen)) { mR[v] = u; return true; } } return false; }
    mist(ps.map(function (_, i) { return i; })).forEach(function (u) { if (falhou < 0 && !aug(u, {})) falhou = u; });
    if (falhou >= 0) { var S = {}, pilha = [falhou]; S[falhou] = 1;
      while (pilha.length) { adj[pilha.pop()].forEach(function (v) { var w = mR[v]; if (w >= 0 && !S[w]) { S[w] = 1; pilha.push(w); } }); }
      var nomes = Object.keys(S).map(function (k) { return ps[k].nome; }).sort(col.compare), viz = {};
      Object.keys(S).forEach(function (k) { adj[k].forEach(function (v) { viz[v] = 1; }); });
      var alvo = Object.keys(viz).map(function (k) { return ps[k].nome; }).sort(col.compare);
      return { ok: false, motivo: lista(nomes) + ' só podem tirar ' + lista(alvo, true) + ', e cada pessoa só pode ser tirada uma vez. Desmarque uma dupla de um deles ou chame mais gente.' }; }
    var pares = {}; mR.forEach(function (u, v) { pares[ps[u].id] = ps[v].id; }); return { ok: true, pares: pares };
  }
  function sortearEm(g) { var r = viab(g); if (r.ok) g.sorteio = { pares: r.pares, revelados: [], primeira: true, pins: {}, tent: {} }; return r; }
  function impossivel4(g) { g.participantes = mk(g.id, ['Ana', 'Beto', 'Caio', 'Duda']); g.restricoes = [[g.id + '-p1', g.id + '-p2'], [g.id + '-p1', g.id + '-p3'], [g.id + '-p2', g.id + '-p3']]; g.sorteio = null; }

  /* ---------- peças de interface ---------- */
  function appbar(t, nav, navLabel, menu) { return '<header class="appbar" data-c="AmigoTopBar">' + (nav ? '<button class="ic-btn" data-act="back" aria-label="' + navLabel + '">' + ic(nav) + '</button>' : '<span style="width:8px"></span>') +
    '<h1 class="appbar__title">' + esc(t) + '</h1>' + (menu ? '<button class="ic-btn" data-act="menu" aria-label="Mais opções" aria-haspopup="menu">' + ic('more') + '</button>' : '') + '</header>'; }
  function field(o) { return '<label class="field field--notch' + (o.err ? ' is-error' : '') + (o.value ? ' has-value' : '') + (o.disabled ? ' is-disabled' : '') + '" id="fl-' + o.id + '" data-c="AmigoTextField">' +
    '<span class="field__box">' + (o.prefix ? '<span class="field__prefix" aria-hidden="true">' + o.prefix + '</span>' : '') +
    '<input class="field__input" id="f-' + o.id + '" placeholder=" " value="' + esc(o.value || '') + '"' + (o.max ? ' maxlength="' + o.max + '"' : '') + (o.disabled ? ' disabled' : '') + (o.attrs || '') + (o.a11y ? ' aria-label="' + o.a11y + '"' : '') + '>' +
    '<span class="field__label">' + o.label + '</span><fieldset class="field__fs" aria-hidden="true"><legend><span>' + o.label + '</span></legend></fieldset>' +
    '<span class="field__erricon">' + ic('error') + '</span>' + (o.trailing || '') + '</span>' +
    '<span class="field__support"><span class="field__hint">' + (o.hint || '') + '</span><span class="field__err" role="alert">' + (o.err || '') + '</span><span class="count"></span></span></label>'; }
  function setErr(fl, m) { fl.classList.toggle('is-error', !!m); $('.field__err', fl).textContent = m || ''; }
  function cnt(i) { var c = $('.count', i.closest('.field')); if (c && i.maxLength > 0) c.textContent = i.value.length >= 30 ? i.value.length + '/' + i.maxLength : ''; }
  function banner(tone, icon, text, label, act) { return '<div class="banner banner--' + tone + '" role="status" data-c="InlineBanner · ' + tone + '">' + ic(icon, 20) + '<p class="banner__text">' + text + '</p>' +
    (label ? '<button class="btn btn--text banner__act" data-act="' + act + '">' + label + '</button>' : '') + '</div>'; }
  var LS = { montando: 'Montando', sorteado: 'Sorteado', concluido: 'Concluído' };
  function chipSitu(s) { return '<span class="chip chip--' + s + '" data-c="StatusChip">' + ic({ montando: 'edit', sorteado: 'shuffle', concluido: 'celebration' }[s], 18) + LS[s] + '</span>'; }
  function chipCount(n) { return '<span class="chip chip--contagem" data-c="CountChip">' + ic('group', 18) + pessoas(n) + '</span>'; }
  function progress(r, n) { var t = r >= n ? 'Todos revelaram' : r + ' de ' + n + ' revelaram';
    var bar = n <= 12 ? '<div class="bar bar--seg">' + Array.from({ length: n }, function (_, i) { return '<i' + (i < r ? ' class="on"' : '') + '></i>'; }).join('') + '</div>' : '<div class="bar"><div class="bar__fill" style="width:' + (100 * r / n) + '%"></div></div>';
    return '<div class="progress" role="progressbar" aria-valuemin="0" aria-valuemax="' + n + '" aria-valuenow="' + r + '" aria-valuetext="' + t + '" data-c="ProgressCount"><span class="progress__label">' + (r >= n ? ic('check-circle') : '') + t + '</span>' + bar + '</div>'; }
  function temTroca(g) { var t = g.troca; return !!(t && (t.data || t.local || t.valor)); }
  function troca(g, tap, longa) { var t = g.troca || {}; if (!temTroca(g)) return tap ? '<a class="btn btn--text troca-add" href="' + U('novo-grupo', { g: g.id }) + '" data-dir="fwd">' + ic('event', 20) + 'Combinar data, local e valor</a>' : '';
    var rows = (t.data ? '<span class="troca__row">' + ic('event', 20) + '<span>' + fmtData(t.data, longa) + '</span></span>' : '') + (t.local ? '<span class="troca__row">' + ic('place', 20) + '<span>' + esc(t.local) + '</span></span>' : '') +
      (t.valor ? '<span class="troca__row">' + ic('payments', 20) + '<span aria-label="Valor sugerido: ' + fmtValor(t.valor) + '">' + fmtValor(t.valor) + '</span></span>' : '');
    return tap ? '<a class="troca" href="' + U('novo-grupo', { g: g.id }) + '" data-dir="fwd" aria-label="Troca: ' + esc([fmtData(t.data, true), t.local, t.valor ? 'valor sugerido ' + fmtValor(t.valor) : ''].filter(Boolean).join(', ')) + '. Toque para editar." data-c="TrocaResumo">' + rows + '<span class="troca__go">' + ic('chevron') + '</span></a>'
      : '<div class="troca troca--static" data-c="TrocaResumo">' + rows + '</div>'; }
  /* PinField [W2]: o input real (senha, teclado numérico) fica transparente por cima das 4 casas */
  function pinField(mostrar, rotulo, live) { return '<div class="pin" data-c="PinField · BasicSecureTextField(NumberPassword)"><label class="pin__box"><input class="pin__input" id="f-pin" type="password" inputmode="numeric" pattern="[0-9]*" maxlength="4" autocomplete="off" autocorrect="off" autocapitalize="off" spellcheck="false" enterkeyhint="done" aria-label="' + rotulo + '" aria-describedby="pin-help">' +
    '<span class="pin__cells" aria-hidden="true"><i></i><i></i><i></i><i></i></span></label>' + (mostrar ? '<button class="ic-btn pin__eye" type="button" data-act="mostrar" aria-label="Mostrar PIN" aria-pressed="false">' + ic('visibility') + '</button>' : '') + '</div>' +
    '<p class="pin__help" id="pin-help"' + (live ? ' aria-live="polite"' : '') + '></p>'; }
  function pinCells(v, show, tom) { $$('.pin__cells i', app).forEach(function (el, i) { el.textContent = show && v[i] ? v[i] : ''; el.className = (v[i] ? 'on' : '') + (i === v.length ? ' cur' : ''); });
    var b = $('.pin', app); b.classList.toggle('is-error', tom === 'erro'); b.classList.toggle('is-off', tom === 'off'); }
  function pinInput(onv, onEnter) { var i = $('#f-pin'); i.addEventListener('paste', function (e) { e.preventDefault(); }); i.addEventListener('drop', function (e) { e.preventDefault(); });
    i.addEventListener('input', function () { var v = i.value.replace(/\D/g, '').slice(0, 4); i.value = v; onv(v); });
    i.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); onEnter(); } }); return i; }
  function tremer() { var c = $('.pin__cells', app); if (!c || reduce()) return; c.classList.remove('is-shake'); void c.offsetWidth; c.classList.add('is-shake'); }
  function luz() { app.classList.remove('enter-palco', 'enter-back'); void app.offsetWidth; app.classList.add('enter-palco'); }   /* fade-through dentro do destino da vez */
  var PRIV = '<p class="privacy" data-c="PrivacyNote">' + ic('lock', 20) + '<span>Os nomes ficam só neste aparelho. Ninguém, nem quem organiza, vê quem tirou quem.</span></p>';

  /* sobreposições */
  function openOv(html) { closeOv(true); ov.insertAdjacentHTML('afterbegin', html); var o = $('.overlay', ov); void o.offsetWidth; o.classList.add('is-open');
    setTimeout(function () { var f = $('[data-focus]', o) || $('input,.citem,.menu__item', o) || $('.btn', o); if (f) f.focus(); }, 40); annot(); }
  function closeOv(now) { var o = $('.overlay', ov); if (!o) return false; if (now) { o.remove(); return true; } o.classList.remove('is-open'); setTimeout(function () { o.remove(); annot(); }, 240); return true; }
  function dialog(o) { openOv('<div class="overlay"><div class="scrim" data-act="dismiss"></div><div class="dialog" role="' + (o.alert ? 'alertdialog' : 'dialog') + '" aria-modal="true" aria-labelledby="dlg-t" data-c="AmigoDialog">' +
    (o.icon ? '<span class="dialog__icon">' + ic(o.icon) + '</span>' : '') + '<h2 class="dialog__title" id="dlg-t">' + o.title + '</h2><div class="dialog__body">' + o.body + '</div><div class="dialog__actions">' +
    o.actions.map(function (a, i) { return '<button class="btn ' + a[1] + '" data-act="' + a[2] + '"' + (i === (o.focus || 0) ? ' data-focus' : '') + '>' + a[0] + '</button>'; }).join('') + '</div></div></div>'); }
  function sheet(t, inner) { openOv('<div class="overlay"><div class="scrim" data-act="dismiss"></div><div class="sheet" role="dialog" aria-modal="true" aria-labelledby="sh-t" data-c="AmigoSheet"><span class="sheet__handle"></span><h2 class="sheet__t" id="sh-t">' + t + '</h2><div class="sheet__in">' + inner + '</div></div></div>'); }
  function snack(text, label, fn) { var old = $('.snackbar', ov); if (old) old.remove();
    ov.insertAdjacentHTML('beforeend', '<div class="snackbar" role="status" data-c="Snackbar"><span>' + esc(text) + '</span>' + (label ? '<button class="btn btn--text" data-act="snack">' + label + '</button>' : '') + '</div>');
    var s = $('.snackbar', ov), bb = $('.bottombar', app) || $('.calcadao:not(.calcadao--lista)', app); s.style.bottom = ((bb ? bb.offsetHeight : 0) + 16) + 'px'; SNACKFN = fn;
    void s.offsetWidth; s.classList.add('is-open'); clearTimeout(snack.t); snack.t = setTimeout(function () { s.classList.remove('is-open'); }, label ? 10000 : 4000); }
  function snackNext(t) { try { sessionStorage.setItem('amigo-snack', t); } catch (e) {} }
  function say(t) { var l = $('#live'); if (!l) { body.insertAdjacentHTML('beforeend', '<div id="live" class="sr" aria-live="polite"></div>'); l = $('#live'); } l.textContent = ''; setTimeout(function () { l.textContent = t; }, 30); }
  function annot() { $$('.annot').forEach(function (a) { a.remove(); }); if (root.dataset.annot !== 'on') return; var dev = $('.device'), r0 = dev.getBoundingClientRect();
    $$('[data-c]', dev).forEach(function (el) { var r = el.getBoundingClientRect(); if (!r.width || r.bottom < r0.top || r.top > r0.bottom) return; var s = document.createElement('span'); s.className = 'annot'; s.textContent = el.dataset.c;
      s.style.left = Math.max(0, r.left - r0.left) + 'px'; s.style.top = Math.max(0, r.top - r0.top) + 'px'; dev.appendChild(s); }); }

  document.addEventListener('click', function (e) { var t = e.target.closest('[data-act]'); if (!t || t.disabled || t.getAttribute('aria-disabled') === 'true') return; var a = t.dataset.act;
    if (a === 'dismiss') return closeOv(); if (a === 'back') return doBack();
    if (a === 'snack') { $('.snackbar', ov).classList.remove('is-open'); var f = SNACKFN; SNACKFN = null; return f && f(); }
    if (ACT[a]) { e.preventDefault(); ACT[a](t, e); } });
  document.addEventListener('keydown', function (e) { var t = e.target; if ((e.key === ' ' || e.key === 'Enter') && t.getAttribute && t.getAttribute('role') === 'checkbox') { e.preventDefault(); t.click(); } });
  function doBack() { if (closeOv()) return; BACK(); }
  document.addEventListener('proto:back', doBack);
  var lastWave = root.dataset.wave;
  document.addEventListener('proto:change', function () { if (root.dataset.wave !== lastWave) { lastWave = root.dataset.wave; if (RENDER) RENDER(); } if (ONCHANGE) ONCHANGE(); annot(); });
  addEventListener('resize', annot); document.addEventListener('scroll', function () { clearTimeout(annot.t); annot.t = setTimeout(annot, 80); }, true);

  var P = {};
  /* ================= Meus grupos (ListaGrupos / Inicio) ================= */
  P.inicio = function () {
    if (q.get('abrir')) { var g0 = recentes()[0], s0 = g0 && situ(g0);   /* Inicio: sem UI, decide a etapa atual (S9) */
      if (s0 === 'sorteado') return go(U('passagem', { g: g0.id }), 'palco', true); if (s0 === 'montando') return go(U('grupo', { g: g0.id }), 'fwd', true); return go(U('inicio'), 'none', true); }
    if (EST === 'vazio') D.grupos = [];
    BACK = function () { snack('No celular, Voltar aqui fecha o app.'); };
    RENDER = function () {
      var um = w1() || EST === 'w1', gs = recentes().slice(0, um ? 1 : 99);
      if (!gs.length) { app.className = 'screen is-palco';
        app.innerHTML = '<div class="sky sky--palco sky--fill is-playing" data-c="SkyBackdrop(palco)">' + SB + '<div class="palco__body"><h1 class="neon neon--l is-playing" data-c="NeonSign · displayLarge">Amigo Oculto<span class="neon__tube"></span></h1>' +
          '<p class="t-bodyLarge">Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros.</p></div>' + FLOOR + '</div>' +
          '<div class="calcadao" data-c="calçadão"><a class="btn btn--primary btn--l btn--block" href="' + U('novo-grupo') + '" data-dir="fwd" data-c="AmigoButton · Primário L">' + ic('add', 20) + 'Criar grupo</a>' +
          '<p class="calc-note">' + ic('lock', 20) + '<span>Sem conta e sem internet: tudo fica só neste aparelho.</span></p></div>'; return; }
      app.className = 'screen sky sky--orla';
      app.innerHTML = SB + '<header class="home-h"><h1 class="t-headlineMedium">Meus grupos</h1></header><div class="scroll"><ul class="list cards">' + gs.map(card).join('') + '</ul></div>' +
        '<div class="bottombar">' + (um ? '<button class="btn btn--secondary btn--l btn--block" data-act="outro" data-c="AmigoButton · Secundário L">Começar outro grupo</button>'
          : '<a class="btn btn--primary btn--l btn--block" href="' + U('novo-grupo') + '" data-dir="fwd" data-c="AmigoButton · Primário L">' + ic('add', 20) + 'Novo grupo</a>') + '</div>';
    };
    ACT.outro = function () { var g = recentes()[0]; dialog({ icon: 'warning', alert: true, title: 'Começar outro grupo?', body: '<p>' + esc(g.nome) + ' vai ser apagado deste aparelho, com os nomes e o sorteio. Não dá para desfazer.</p>',
      actions: [['Cancelar', 'btn--text', 'dismiss'], ['Apagar e começar', 'btn--danger', 'outroOk']] }); };
    ACT.outroOk = function () { D.grupos = []; save(); go(U('novo-grupo'), 'fwd'); };
    RENDER(); if (EST === 'apagado') snack('Família 2026 foi apagado.'); if (EST === 'w1-dialogo') ACT.outro();
  };
  function card(g) { var s = situ(g), n = g.participantes.length, r = g.sorteio ? g.sorteio.revelados.length : 0, t = g.troca || {};
    var meta = !w1() && (t.data || t.local) ? [fmtData(t.data), t.local].filter(Boolean).join(' · ') : '';
    var lab = g.nome + ', ' + pessoas(n) + ', ' + LS[s].toLowerCase() + (s === 'sorteado' ? ', ' + r + ' de ' + n + ' revelaram' : '') + (meta ? ', troca ' + [fmtData(t.data, true), t.local].filter(Boolean).join(', ') : '');
    return '<li><a class="card card--tap" href="' + U('grupo', { g: g.id }) + '" data-dir="fwd" aria-label="' + esc(lab) + '" data-c="GrupoCard"><h2 class="card__title">' + esc(g.nome) + '</h2><div class="card__chips">' + chipCount(n) + chipSitu(s) + '</div>' +
      (s === 'sorteado' ? progress(r, n) : '') + (meta ? '<p class="card__meta">' + esc(meta) + '</p>' : '') + '</a></li>'; }

  /* ================= Novo grupo / Editar grupo ================= */
  P['novo-grupo'] = function () {
    var ed = q.get('g') || (EST === 'editar' ? 'fam' : null), g = ed ? G(ed) : null; if (ed && !g) return go(U('inicio'), 'none', true);
    if (g) { body.dataset.screen = 'Editar grupo'; body.dataset.route = 'Troca(grupoId)'; document.title = 'Editar grupo — Amigo Oculto (protótipo)'; }
    var t = (g && g.troca) || {}, F = { nome: g ? g.nome : '', data: t.data || '', local: t.local || '', valor: t.valor ? String(t.valor / 100).replace('.', ',') : '' };
    if (/preenchido|passado|descartar|valor|falha/.test(EST)) F = { nome: 'Amigo oculto da firma', data: EST === 'passado' ? '2025-12-19' : '2026-12-19', local: 'Bar do Píer', valor: EST === 'valor' ? '80,999' : '80' };
    var F0 = g ? JSON.stringify(F) : JSON.stringify({ nome: '', data: '', local: '', valor: '' });
    RENDER = function () {
      app.className = 'screen sky sky--orla';
      app.innerHTML = SB + appbar(g ? 'Editar grupo' : 'Novo grupo', 'close', g ? 'Fechar sem salvar' : 'Fechar') + '<div class="scroll form">' +
        field({ id: 'nome', label: 'Nome do grupo', hint: 'Ex.: Família 2026, Firma', value: F.nome, max: 40, attrs: ' autocapitalize="words" autocomplete="off" enterkeyhint="next"' }) +
        (w1() ? '' : '<div class="sec"><h2 class="sec__t">A troca</h2></div><p class="form__sub">Opcional. Dá para combinar depois.</p>' +
          field({ id: 'data', label: 'Data', hint: 'Toque para escolher', value: F.data ? fmtData(F.data, false, true) : '', attrs: ' readonly data-act="data"', trailing: '<button class="ic-btn" type="button" data-act="' + (F.data ? 'limparData' : 'data') + '" aria-label="' + (F.data ? 'Tirar a data' : 'Escolher a data') + '">' + ic(F.data ? 'close' : 'event') + '</button>' }) +
          field({ id: 'local', label: 'Local', hint: 'Ex.: casa da vó', value: F.local, max: 60, attrs: ' autocapitalize="sentences" autocomplete="off"' }) +
          field({ id: 'valor', label: 'Valor sugerido', hint: 'Por presente', value: F.valor, prefix: 'R$', a11y: 'Valor sugerido, em reais', attrs: ' inputmode="decimal" autocomplete="off"' })) +
        (EST === 'falha' ? banner('error', 'error', 'Não deu para guardar. Tente de novo.', 'Tentar de novo', 'criar') : '') + '</div>' +
        '<div class="bottombar"><p class="reason" id="why"></p><button class="btn btn--primary btn--l btn--block" data-act="criar" aria-describedby="why" data-c="AmigoButton · Primário L">' + (g ? 'Salvar' : 'Criar grupo') + '</button></div>';
      ['nome', 'local', 'valor'].forEach(function (k) { var i = $('#f-' + k); if (!i) return; i.addEventListener('input', function () { if (k === 'valor') i.value = i.value.replace(/[^\d.,]/g, ''); F[k] = i.value; i.closest('.field').classList.toggle('has-value', !!i.value); if (k !== 'valor') setErr(i.closest('.field'), ''); cnt(i); upd(); }); });
      $('#f-nome').addEventListener('blur', function () { if (F.nome && !clean(F.nome)) setErr($('#fl-nome'), 'Dá um nome para o grupo.'); });
      var vi = $('#f-valor'); if (vi) vi.addEventListener('blur', function () { setErr($('#fl-valor'), lerValor(F.valor) < 0 ? 'Use só números, como 50 ou 49,90.' : ''); });
      var di = $('#f-data'); if (di) di.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); ACT.data(); } });
      upd(); if (EST === 'valor') vi.dispatchEvent(new Event('blur')); if (EST === 'erro') { F.nome = '   '; $('#f-nome').value = '   '; setErr($('#fl-nome'), 'Dá um nome para o grupo.'); upd(); }
      if (!g && !PREVIEW) setTimeout(function () { $('#f-nome').focus(); }, 60);
    };
    function dirty() { return JSON.stringify(F) !== F0; }
    function upd() { var ok = !!clean(F.nome), why = !ok ? 'Escreva o nome do grupo para continuar.' : g && !dirty() ? 'Nada mudou ainda.' : '', b = $('[data-act=criar]', app), r = $('#why');
      b.disabled = !!why; r.textContent = why; r.hidden = !why;
      var fl = $('#fl-data'); if (fl) { var w = F.data && F.data < hoje(); $('.field__hint', fl).textContent = w ? 'Essa data já passou.' : 'Toque para escolher'; $('.field__hint', fl).classList.toggle('field__warn', !!w); } }
    ACT.data = function () { dialog({ title: 'Data da troca', body: '<input type="date" class="date-native" id="f-date" value="' + (F.data || hoje()) + '" aria-label="Data da troca" data-c="AmigoDatePicker (M3 DatePickerDialog)">',
      actions: [['Cancelar', 'btn--text', 'dismiss'], ['Ok', 'btn--primary', 'dataOk']], focus: 1 }); };
    ACT.dataOk = function () { var v = $('#f-date').value; closeOv(); if (v) { F.data = v; keep(); } };
    ACT.limparData = function () { F.data = ''; keep(); };
    function keep() { var sc = $('.scroll', app).scrollTop; RENDER(); $('.scroll', app).scrollTop = sc; }
    ACT.criar = function () { if (!clean(F.nome)) return; var v = lerValor(F.valor); if (v < 0) { setErr($('#fl-valor'), 'Use só números, como 50 ou 49,90.'); $('#f-valor').focus(); return; }
      var tr = w1() ? null : { data: F.data || null, local: clean(F.local) || null, valor: v || null }; if (tr && !tr.data && !tr.local && !tr.valor) tr = null;
      if (g) { g.nome = clean(F.nome); g.troca = tr; touch(g); save(); return go(U('grupo', { g: g.id }), 'back', true); }
      var n = { id: 'g' + Date.now().toString(36), nome: clean(F.nome), atualizadoEm: Date.now(), participantes: [], restricoes: [], troca: tr, sorteio: null };
      D.grupos.push(n); save(); go(U('grupo', { g: n.id }), 'fwd', true); };
    BACK = function () { if (!dirty()) return go(g ? U('grupo', { g: g.id }) : U('inicio'), 'back');
      dialog({ title: g ? 'Descartar as mudanças?' : 'Descartar o novo grupo?', body: '<p>' + (g ? 'O grupo continua como estava.' : 'O que você escreveu não vai ser guardado.') + '</p>',
        actions: [['Continuar editando', 'btn--text', 'dismiss'], ['Descartar', 'btn--danger', 'descartar']] }); };
    ACT.descartar = function () { closeOv(true); go(g ? U('grupo', { g: g.id }) : U('inicio'), 'back'); };
    RENDER(); if (EST === 'descartar') BACK();
  };

  /* ================= Grupo (Participantes) ================= */
  var NOMES50 = (function () { var a = []; ['Ana', 'Bruno', 'Carla', 'Davi', 'Elisa', 'Felipe', 'Gabi', 'Heitor', 'Iara', 'João'].forEach(function (f) { ['Lima', 'Souza', 'Rocha', 'Alves', 'Costa'].forEach(function (s) { a.push(f + ' ' + s); }); }); return a; })();
  P.grupo = function () {
    var g = grupo(), EDIT = null;
    if (PREVIEW) { switch (EST) {
      case 'vazio': g.participantes = []; g.restricoes = []; break; case 'poucos': g.participantes = g.participantes.slice(0, 2); g.restricoes = []; break;
      case 'limite': g.participantes = mk('fam', NOMES50); g.restricoes = []; break; case 'impossivel': case 'falha-sorteio': impossivel4(g); break;
      case 'sorteado': case 'refazer': case 'apagar': case 'menu': sortearEm(g); g.sorteio.revelados = ['fam-p1', 'fam-p4', 'fam-p6']; g.sorteio.pins = { 'fam-p1': mkPin('1987'), 'fam-p4': mkPin('1987') }; break;
      case 'concluido': sortearEm(g); g.sorteio.revelados = g.participantes.map(function (p) { return p.id; }); g.sorteio.pins = { 'fam-p1': mkPin('1987'), 'fam-p4': mkPin('1987') }; break;
      case 'desfeito': g.desfeito = true; break; case 'falha-salvar': ui.falha = true; break;
      case 'repetido': ui.campo = 'davi'; ui.erro = '“Davi” já está no grupo.'; ui.flash = 'fam-p5'; break; } }
    var nm = function (id) { var p = byId(g, id); return p ? p.nome : '?'; };
    RENDER = function () {
      var s = situ(g), n = g.participantes.length, W2 = !w1(), v = W2 && g.restricoes.length && n >= 3 ? viab(g) : { ok: true }, sc = $('.scroll', app), top = sc ? sc.scrollTop : 0;
      var h = SB + appbar(g.nome, 'back', 'Voltar para Meus grupos', W2) + '<div class="scroll">';
      if (g.desfeito && s === 'montando') h += banner('info', 'info', 'Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo.', 'Entendi', 'desfeitoOk');
      if (ui.falha) h += banner('error', 'error', 'Não deu para guardar a última mudança. Confira se o aparelho tem espaço.', 'Tentar de novo', 'falhaOk');
      if (W2) h += troca(g, true);
      if (s !== 'montando') { var r = g.sorteio.revelados.length;
        h += '<section class="status" data-c="bloco de status"><h2 class="status__t">Sorteio feito</h2>' + progress(r, n) + (s === 'concluido' ? '<p class="t-bodyMedium">Agora é guardar segredo até a troca.</p>' : '') +
          '<p class="lock">' + ic('lock', 20) + '<span>' + (W2 ? 'A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio.' : 'A lista ficou travada com o sorteio.') + '</span></p>' +
          (algumPin(g) ? '<p class="lock">' + ic('lock', 20) + '<span>Quem criou PIN pode rever o seu amigo: toque no nome.</span></p>' : '') +
          (W2 ? '<button class="btn btn--text" data-act="refazer">' + ic('restart', 20) + 'Refazer sorteio</button>' : '') + '</section>'; }
      h += '<div class="sec"><h2 class="sec__t">Participantes</h2>' + chipCount(n) + '</div>';
      if (s === 'montando') { var cheio = n >= 50;
        h += field({ id: 'part', label: 'Nome de quem participa', hint: cheio ? 'O grupo chegou a 50 pessoas, o máximo.' : 'Toque em Adicionar no teclado', value: cheio ? '' : ui.campo, max: 40, err: cheio ? null : ui.erro, disabled: cheio,
          attrs: ' enterkeyhint="done" autocapitalize="words" autocomplete="off"', trailing: '<button class="ic-btn" type="button" data-act="add" aria-label="Adicionar"' + (cheio ? ' disabled' : '') + '>' + ic('add') + '</button>' }) + PRIV;
        h += !n ? '<div class="empty empty--compacto" data-c="EmptyState (compacto)">' + SUN + '<h3 class="empty__title">Quem vai participar?</h3><p class="empty__body">Adicione pelo menos 3 nomes. Você também pode entrar na lista.</p></div>'
          : '<ul class="list">' + g.participantes.slice().reverse().map(function (p) { return '<li class="item item--tap' + (ui.novo === p.id ? ' is-new' : '') + (ui.flash === p.id ? ' is-flash' : '') + '" data-id="' + p.id + '" data-c="ParticipanteItem · montagem">' +
            '<span class="item__lead">' + ic('person') + '</span><button class="item__body item__btn" data-act="editar" data-id="' + p.id + '" aria-label="' + esc(p.nome) + '. Toque para editar."><span class="item__title">' + esc(p.nome) + '</span></button>' +
            '<span class="item__end" style="padding:0"><button class="ic-btn" data-act="remover" data-id="' + p.id + '" aria-label="Remover ' + esc(p.nome) + '">' + ic('delete') + '</button></span></li>'; }).join('') + '</ul>';
      } else h += '<ul class="list">' + g.participantes.slice().sort(az).map(function (p) { var ok = g.sorteio.revelados.indexOf(p.id) >= 0;
        if (ok && temPin(g, p.id)) return itemRever(g, p, 'grupo');
        return '<li class="item" aria-label="' + esc(p.nome) + (ok ? ', já revelou' : ', pendente') + '" data-c="ParticipanteItem · status"><span class="item__lead">' + ic(ok ? 'check-circle' : 'hourglass') + '</span><span class="item__body"><span class="item__title">' + esc(p.nome) + '</span></span><span class="item__end">' +
          (ok ? '<span class="chip chip--revelou">' + ic('check', 18) + 'Revelou</span>' : '<span class="chip chip--pendente">' + ic('hourglass', 18) + 'Pendente</span>') + '</span></li>'; }).join('') + '</ul>';
      if (W2) { var k = g.restricoes.length, ns = g.restricoes.map(function (x) { return [nm(x[0]), nm(x[1])].sort(col.compare).join(' e '); }), tap = s === 'montando';
        var sup = !v.ok ? 'Do jeito que está, não dá para sortear' : !k ? 'Ninguém marcado' : k <= 2 ? ns.join(', ') : duplas(k);
        h += '<' + (tap ? 'a href="' + U('restricoes', { g: g.id }) + '" data-dir="fwd"' : 'div') + ' class="item restr' + (tap ? ' item--tap' : '') + '" data-c="AmigoListItem · Quem não se tira"><span class="item__lead' + (!v.ok ? ' is-warn' : '') + '">' + ic(!v.ok ? 'warning' : 'block') + '</span>' +
          '<span class="item__body"><span class="item__title">Quem não se tira</span><span class="item__sub">' + esc(sup) + '</span></span>' + (tap ? '<span class="item__end">' + ic('chevron') + '</span>' : '') + '</' + (tap ? 'a' : 'div') + '>'; }
      h += '</div>';
      if (s === 'montando') { var why = n < 3 ? faltam(3 - n) : !v.ok ? 'As restrições travam o sorteio. Ajuste em Quem não se tira.' : '';
        h += '<div class="bottombar">' + (why ? '<p class="reason" id="why">' + why + '</p>' : '') + '<button class="btn btn--primary btn--l btn--block" data-act="sortear"' + (why ? ' disabled aria-describedby="why"' : '') + ' data-c="AmigoButton · Primário L">' + ic('shuffle', 20) + 'Sortear</button></div>'; }
      else if (s === 'sorteado') h += '<div class="bottombar"><a class="btn btn--primary btn--l btn--block" href="' + U('passagem', { g: g.id }) + '" data-dir="palco" data-c="AmigoButton · Primário L">' + (g.sorteio.revelados.length ? 'Continuar a passagem' : 'Começar a passagem') + '</a></div>';
      app.className = 'screen sky sky--orla'; app.innerHTML = h; $('.scroll', app).scrollTop = top;
      var i = $('#f-part'); if (i) { i.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); ACT.add(); } });
        i.addEventListener('input', function () { ui.campo = i.value; i.closest('.field').classList.toggle('has-value', !!i.value); if (ui.erro) { ui.erro = null; setErr($('#fl-part'), ''); } cnt(i); }); cnt(i); }
      var fl = $('.is-flash', app); if (fl) fl.scrollIntoView({ block: 'nearest' }); ui.novo = ui.flash = null; annot();
    };
    function focusCampo() { var i = $('#f-part'); if (i) { i.focus({ preventScroll: true }); i.setSelectionRange(i.value.length, i.value.length); } }
    ACT.add = function () { var i = $('#f-part'), val = clean(i.value); ui.campo = i.value;
      if (!val) { ui.erro = 'Escreva um nome.'; RENDER(); return focusCampo(); }
      var dup = g.participantes.filter(function (p) { return norm(p.nome) === norm(val); })[0];
      if (dup) { ui.erro = '“' + dup.nome + '” já está no grupo.'; ui.flash = dup.id; RENDER(); return focusCampo(); }
      var p = { id: g.id + '-n' + Date.now().toString(36), nome: val }; g.participantes.push(p); ui.campo = ''; ui.erro = null; ui.novo = p.id; delete g.desfeito; touch(g); save(); RENDER(); focusCampo(); say(pessoas(g.participantes.length)); };
    ACT.remover = function (t) { var id = t.dataset.id, ix = g.participantes.findIndex(function (p) { return p.id === id; }), p = g.participantes[ix], rs = g.restricoes.filter(function (r) { return r.indexOf(id) >= 0; });
      var com = rs.map(function (r) { return nm(r[0] === id ? r[1] : r[0]); }); t.closest('.item').classList.add('is-leaving');
      setTimeout(function () { g.participantes.splice(ix, 1); g.restricoes = g.restricoes.filter(function (r) { return r.indexOf(id) < 0; }); touch(g); save(); RENDER();
        snack(rs.length ? p.nome + ' saiu do grupo e da dupla com ' + lista(com) + '.' : p.nome + ' saiu do grupo.', 'Desfazer', function () { g.participantes.splice(ix, 0, p); g.restricoes = g.restricoes.concat(rs); touch(g); save(); RENDER(); }); }, reduce() ? 0 : 220); };
    ACT.editar = function (t) { EDIT = byId(g, t.dataset.id);
      sheet('Editar nome', field({ id: 'ed', label: 'Nome', value: EDIT.nome, max: 40, attrs: ' autocapitalize="words" autocomplete="off" enterkeyhint="done"' }) +
        '<div class="sheet__actions"><button class="btn btn--text" data-act="dismiss">Cancelar</button><button class="btn btn--primary" data-act="salvarNome" disabled>Salvar</button></div>');
      var i = $('#f-ed'); setTimeout(function () { i.focus(); i.select(); }, 80);
      i.addEventListener('input', function () { $('[data-act=salvarNome]', ov).disabled = clean(i.value) === EDIT.nome; setErr($('#fl-ed'), ''); cnt(i); });
      i.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); ACT.salvarNome(); } }); };
    ACT.salvarNome = function () { var v = clean($('#f-ed').value); if (!v) return setErr($('#fl-ed'), 'Escreva um nome.'); if (v === EDIT.nome) return closeOv();
      var d = g.participantes.filter(function (x) { return x !== EDIT && norm(x.nome) === norm(v); })[0]; if (d) return setErr($('#fl-ed'), '“' + d.nome + '” já está no grupo.');
      EDIT.nome = v; touch(g); save(); closeOv(); RENDER(); };
    ACT.sortear = function () { dialog({ icon: 'shuffle', title: 'Sortear agora?', body: '<p>' + pessoas(g.participantes.length) + ' entram no sorteio. Depois dele, a lista fica travada. ' + (w1() ? 'Para mudar alguém, só começando outro grupo.' : 'Para mudar alguém, é preciso refazer o sorteio.') + '</p>',
      actions: [['Revisar', 'btn--text', 'dismiss'], ['Sortear', 'btn--primary', 'sortearOk']], focus: 1 }); };
    ACT.sortearOk = function (t) { t.classList.add('is-loading'); t.setAttribute('aria-busy', 'true'); t.innerHTML = '<span class="spinner" aria-hidden="true"></span>Sorteando…'; if (EST === 'sorteando') return;
      setTimeout(function () { var r = viab(g); if (!r.ok) { closeOv(true); return falha(r.motivo); }
        g.sorteio = { pares: r.pares, revelados: [], primeira: true, pins: {}, tent: {} }; delete g.desfeito; touch(g); save(); go(U('passagem', { g: g.id }), 'palco'); }, 350); };
    function falha(m) { var k = g.restricoes.length && !w1(); dialog({ icon: 'info', title: 'Não deu para sortear', body: '<p>' + esc(m) + '</p>',
      actions: k ? [['Fechar', 'btn--text', 'dismiss'], ['Ajustar restrições', 'btn--primary', 'ajustar']] : [['Entendi', 'btn--primary', 'dismiss']], focus: k ? 1 : 0 }); }
    ACT.ajustar = function () { closeOv(true); go(U('restricoes', { g: g.id }), 'fwd'); };
    ACT.menu = function () { var s = situ(g); openOv('<div class="overlay"><div class="scrim scrim--clear" data-act="dismiss"></div><div class="menu" role="menu" data-c="OverflowMenu">' +
      '<a class="menu__item" role="menuitem" href="' + U('novo-grupo', { g: g.id }) + '" data-dir="fwd">' + ic('edit') + 'Editar grupo</a>' +
      (s !== 'montando' ? '<button class="menu__item" role="menuitem" data-act="refazer">' + ic('restart') + 'Refazer sorteio</button>' : '') +
      '<button class="menu__item menu__item--danger" role="menuitem" data-act="apagar">' + ic('delete') + 'Apagar grupo</button></div></div>'); };
    ACT.refazer = function () { var r = g.sorteio.revelados.length, n = g.participantes.length;
      var b = !r ? 'Ninguém revelou ainda. O grupo volta para a montagem e você sorteia de novo.' : r >= n ? 'Todo mundo já revelou. Refazendo, cada um vai raspar de novo e quem tirou quem vai mudar.'
        : 'Quem já revelou (' + r + ' de ' + n + ') perde o que viu: todo mundo volta para pendente e quem tirou quem vai mudar. O grupo volta para a montagem e você sorteia de novo.';
      if (r && algumPin(g)) b += ' Os PINs criados deixam de valer.';
      dialog({ icon: 'warning', alert: true, title: 'Refazer o sorteio de ' + esc(g.nome) + '?', body: '<p>' + b + '</p>', actions: [['Cancelar', 'btn--text', 'dismiss'], ['Refazer sorteio', 'btn--danger', 'refazerOk']] }); };
    ACT.refazerOk = function () { g.sorteio = null; g.desfeito = true; delete g.aviso; touch(g); save(); closeOv(); RENDER(); };
    ACT.apagar = function () { var pend = g.sorteio ? g.participantes.length - g.sorteio.revelados.length : 0;
      dialog({ icon: 'warning', alert: true, title: 'Apagar o grupo ' + esc(g.nome) + '?', body: '<p>Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer.' + (pend > 0 ? ' Ainda tem ' + pessoas(pend) + ' sem revelar.' : '') + '</p>',
        actions: [['Cancelar', 'btn--text', 'dismiss'], ['Apagar grupo', 'btn--danger', 'apagarOk']] }); };
    ACT.apagarOk = function () { D.grupos = D.grupos.filter(function (x) { return x !== g; }); save(); snackNext(g.nome + ' foi apagado.'); closeOv(true); go(U('inicio'), 'back'); };
    ACT.desfeitoOk = function () { delete g.desfeito; save(); RENDER(); };
    ACT.falhaOk = function () { ui.falha = false; RENDER(); snack('Mudança guardada.'); };
    BACK = function () { go(U('inicio'), 'back'); };
    RENDER(); focusOnErr();
    function focusOnErr() { if (ui.erro) focusCampo(); }
    var open = { 'editar-nome': function () { ACT.editar({ dataset: { id: 'fam-p5' } }); }, 'confirmar-sorteio': ACT.sortear, sorteando: function () { ACT.sortear(); setTimeout(function () { ACT.sortearOk($('[data-act=sortearOk]', ov)); }, 60); },
      'falha-sorteio': function () { falha(viab(g).motivo); }, refazer: ACT.refazer, apagar: ACT.apagar, menu: ACT.menu }[EST]; if (open) open();
  };

  /* ================= Quem não se tira (Restricoes) ================= */
  P.restricoes = function () {
    var g = grupo(), SEL = [], novo = -1;
    if (PREVIEW) { if (EST === 'vazio' || /^sheet/.test(EST)) g.restricoes = []; if (EST === 'impossivel') impossivel4(g); if (EST === 'poucos') { g.participantes = g.participantes.slice(0, 2); g.restricoes = []; } if (EST === 'sheet-dupla') g.restricoes = [['fam-p2', 'fam-p3']]; }
    if (situ(g) !== 'montando') return go(U('grupo', { g: g.id }), 'back', true);
    var nm = function (id) { var p = byId(g, id); return p ? p.nome : '?'; }, dupla = function (r) { return [nm(r[0]), nm(r[1])].sort(col.compare); };
    var ja = function (a, b) { return g.restricoes.some(function (r) { return (r[0] === a && r[1] === b) || (r[0] === b && r[1] === a); }); };
    RENDER = function () {
      var n = g.participantes.length, k = g.restricoes.length, v = k && n >= 3 ? viab(g) : { ok: true }, poucos = n < 3;
      var h = SB + appbar('Quem não se tira', 'back', 'Voltar ao grupo') + '<div class="scroll"><p class="intro">' + (poucos ? 'Adicione pelo menos 3 pessoas antes de marcar quem não se tira.' : 'Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra.') + '</p>';
      if (!v.ok) h += banner('warning', 'warning', '<b>Do jeito que está, não dá para sortear.</b> ' + esc(v.motivo));
      h += !k ? '<div class="empty" data-c="EmptyState">' + SUN + '<h3 class="empty__title">Ninguém marcado ainda</h3><p class="empty__body">Casais costumam preferir não se tirar. Marque duas pessoas e o sorteio respeita.</p></div>'
        : '<ul class="list" style="margin-top:var(--space-4)">' + g.restricoes.map(function (r, i) { var d = dupla(r); return '<li class="item' + (i === novo ? ' is-new' : '') + '" data-c="AmigoListItem · dupla"><span class="item__lead">' + ic('block') + '</span>' +
          '<span class="item__body"><span class="item__title">' + esc(d[0]) + ' e ' + esc(d[1]) + '</span><span class="item__sub">não se tiram</span></span><span class="item__end" style="padding:0"><button class="ic-btn" data-act="desmarcar" data-i="' + i + '" aria-label="Desmarcar ' + esc(d[0] + ' e ' + d[1]) + '">' + ic('close') + '</button></span></li>'; }).join('') + '</ul>';
      h += '</div><div class="bottombar">' + (poucos ? '<p class="reason" id="why">Adicione pelo menos 3 pessoas antes de marcar quem não se tira.</p>' : '') + '<button class="btn btn--primary btn--l btn--block" data-act="marcar"' + (poucos ? ' disabled aria-describedby="why"' : '') + ' data-c="AmigoButton · Primário L">' + ic('add', 20) + 'Marcar duas pessoas</button></div>';
      app.className = 'screen sky sky--orla'; app.innerHTML = h; novo = -1; annot();
    };
    function inner() { var ps = g.participantes.slice().sort(az), why = SEL.length === 2 ? '' : SEL.length === 1 ? 'Escolha mais 1 pessoa.' : 'Escolha 2 pessoas.';
      return '<p class="sheet__sub"><span>Uma não vai tirar a outra.</span><span class="t-labelMedium" aria-live="polite">' + SEL.length + ' de 2</span></p><ul class="list sheet__list">' + ps.map(function (p) {
        var on = SEL.indexOf(p.id) >= 0, jd = SEL.length === 1 && !on && ja(SEL[0], p.id), dis = !on && (SEL.length === 2 || jd);
        return '<li class="item item--tap citem" role="checkbox" tabindex="' + (dis ? -1 : 0) + '" aria-checked="' + on + '" aria-disabled="' + dis + '" data-act="sel" data-id="' + p.id + '" data-c="CheckboxItem"><span class="item__body"><span class="item__title">' + esc(p.nome) + '</span>' +
          (jd ? '<span class="item__sub">Já não se tiram</span>' : '') + '</span><span class="item__end"><span class="cbox">' + (on ? ic('check', 18) : '') + '</span></span></li>'; }).join('') + '</ul>' +
        '<div class="sheet__actions">' + (why ? '<p class="reason">' + why + '</p>' : '') + '<button class="btn btn--text" data-act="dismiss">Cancelar</button><button class="btn btn--primary" data-act="salvarDupla"' + (why ? ' disabled' : '') + '>Salvar</button></div>'; }
    ACT.marcar = function () { SEL = []; sheet('Quem não deve se tirar?', inner()); };
    ACT.sel = function (t) { var id = t.dataset.id, i = SEL.indexOf(id); if (i >= 0) SEL.splice(i, 1); else SEL.push(id); var l = $('.sheet__list', ov), sc = l.scrollTop; $('.sheet__in', ov).innerHTML = inner(); $('.sheet__list', ov).scrollTop = sc; var f = $('[data-id="' + id + '"]', ov); if (f) f.focus({ preventScroll: true }); };
    ACT.salvarDupla = function () { g.restricoes.unshift([SEL[0], SEL[1]]); novo = 0; touch(g); save(); closeOv(); RENDER(); };
    ACT.desmarcar = function (t) { var i = +t.dataset.i, r = g.restricoes[i], d = dupla(r); g.restricoes.splice(i, 1); touch(g); save(); RENDER();
      snack(d[0] + ' e ' + d[1] + ' podem se tirar de novo.', 'Desfazer', function () { g.restricoes.splice(i, 0, r); touch(g); save(); RENDER(); }); };
    BACK = function () { go(U('grupo', { g: g.id }), 'back'); };
    RENDER(); if (/^sheet/.test(EST)) { ACT.marcar(); if (EST === 'sheet-dupla') setTimeout(function () { ACT.sel({ dataset: { id: 'fam-p2' } }); }, 60); }
  };

  /* ================= Passagem — Quem revela agora? ================= */
  function fixtureSorteio(g, revs, pins) { sortearEm(g); g.sorteio.primeira = false; g.sorteio.revelados = revs; (pins || []).forEach(function (id) { g.sorteio.pins[id] = mkPin('1987'); }); }
  function itemRever(g, p, de) { return '<li><a class="item item--tap" href="' + U('rever', { g: g.id, p: p.id, de: de }) + '" data-dir="palco" aria-label="' + esc(p.nome) + ', já revelou. Toque para rever com PIN." data-c="ParticipanteItem · revelado com PIN">' +
    '<span class="item__lead">' + ic('check-circle') + '</span><span class="item__body"><span class="item__title">' + esc(p.nome) + '</span><span class="item__sub">Revelou · rever com PIN</span></span><span class="item__end">' + ic('chevron') + '</span></a></li>'; }
  P.passagem = function () {
    var g = grupo();
    if (PREVIEW) { fixtureSorteio(g, ['fam-p1', 'fam-p6'], ['fam-p1']); if (EST === 'primeira') { g.sorteio.revelados = []; g.sorteio.primeira = true; g.sorteio.pins = {}; }
      if (EST === 'interrompida-depois-pin') { g.aviso = { nome: 'Carla Souza', depois: true, pin: true }; g.sorteio.revelados.push('fam-p4'); g.sorteio.pins['fam-p4'] = mkPin('1987'); }
      if (EST === 'um') g.sorteio.revelados = g.participantes.slice(0, 6).map(function (p) { return p.id; });
      if (EST === 'interrompida-antes') g.aviso = { nome: 'Carla Souza', depois: false };
      if (EST === 'interrompida-depois') { g.aviso = { nome: 'Carla Souza', depois: true }; g.sorteio.revelados.push('fam-p4'); } }
    if (!g.sorteio) return go(U('grupo', { g: g.id }), 'back', true);
    if (situ(g) === 'concluido') return go(U('fim', { g: g.id }), 'palco', true);
    var just = null; try { just = sessionStorage.getItem('amigo-revelou'); sessionStorage.removeItem('amigo-revelou'); } catch (e) {}
    RENDER = function () {
      var prim = g.sorteio.primeira, revs = g.sorteio.revelados, ps = g.participantes.slice().sort(az), pend = ps.filter(function (p) { return revs.indexOf(p.id) < 0; }), rev = ps.filter(function (p) { return revs.indexOf(p.id) >= 0; });
      var h = '<div class="sky sky--palco sky--compacto sky--head' + (prim ? ' is-playing' : '') + '" data-c="SkyBackdrop(palco compacto) · template Palco + lista">' + SB +
        '<div class="palco__top"><button class="ic-btn" data-act="back" aria-label="Voltar ao grupo">' + ic('close') + '</button></div><div class="palco__body"><p class="kicker">' + (prim ? 'Sorteio feito! · ' : '') + esc(g.nome) + '</p>' +
        '<h1 class="neon neon--s' + (prim ? ' is-playing' : '') + '" data-c="NeonSign · displaySmall">Quem revela agora?</h1><p class="t-bodyLarge">Pegou o celular? Toque no seu nome.</p></div>' + FLOOR + '</div><div class="calcadao calcadao--lista" data-c="calçadão">';
      if (g.aviso && !w1()) h += banner('info', 'info', g.aviso.depois ? 'A tela de ' + esc(g.aviso.nome) + ' foi escondida porque o app saiu da frente. Como a raspadinha já tinha sido tocada, conta como revelado.' + (g.aviso.pin ? ' Para ver o nome, use o PIN em Já revelaram.' : ' Se não deu tempo de ver, só refazendo o sorteio.')
        : esc(g.aviso.nome) + ' ainda não revelou: a tela foi fechada antes de começar.', 'Entendi', 'avisoOk');
      else if (g.aviso) h += banner('info', 'info', g.aviso.depois ? 'A tela de ' + esc(g.aviso.nome) + ' foi escondida porque o app saiu da frente. Como a raspadinha já tinha sido tocada, conta como revelado.' : esc(g.aviso.nome) + ' ainda não revelou: a tela foi fechada antes de começar.', 'Entendi', 'avisoOk');
      h += progress(just ? revs.length - 1 : revs.length, ps.length) + '<ul class="list">' + pend.map(function (p) { return '<li><a class="item item--tap" href="' + U('confirmar', { g: g.id, p: p.id }) + '" data-dir="palco" aria-label="' + esc(p.nome) + ', pendente. Toque para revelar." data-c="ParticipanteItem · pendente">' +
        '<span class="item__lead">' + ic('hourglass') + '</span><span class="item__body"><span class="item__title">' + esc(p.nome) + '</span></span><span class="item__end">' + ic('chevron') + '</span></a></li>'; }).join('') + '</ul>';
      if (rev.length) h += '<h2 class="sec__t sec__t--muted">Já revelaram</h2><ul class="list">' + rev.map(function (p) { if (temPin(g, p.id)) return itemRever(g, p, 'passagem'); return '<li class="item' + (just === p.id ? ' is-new' : '') + '" aria-label="' + esc(p.nome) + ', já revelou" data-c="ParticipanteItem · revelado">' +
        '<span class="item__lead">' + ic('check-circle') + '</span><span class="item__body"><span class="item__title">' + esc(p.nome) + '</span></span><span class="item__end"><span class="chip chip--revelou">' + ic('check', 18) + 'Revelou</span></span></li>'; }).join('') + '</ul>';
      h += '<p class="calc-note">' + ic('info', 20) + '<span>Alguém não veio? Tudo bem: o nome fica pendente e a pessoa revela quando pegar o celular, mesmo em outro dia.</span></p></div>';
      app.className = 'screen is-scroll'; app.innerHTML = h;
      if (just) setTimeout(function () { var segs = $$('.bar--seg i', app); if (segs[revs.length - 1]) segs[revs.length - 1].classList.add('on'); var l = $('.progress__label', app); l.style.opacity = 0;
        setTimeout(function () { l.textContent = revs.length + ' de ' + ps.length + ' revelaram'; l.style.opacity = 1; say(l.textContent); }, 120); just = null; }, 260);
      if (prim) { g.sorteio.primeira = false; save(); } annot();
    };
    ACT.avisoOk = function () { delete g.aviso; save(); RENDER(); };
    BACK = function () { go(U('grupo', { g: g.id }), 'back'); };
    RENDER(); if (EST === 'ja-revelou') snack('Carla Souza já revelou.');
  };

  /* ================= Confirmar — Só você pode olhar ================= */
  P.confirmar = function () {
    var g = grupo(); if (PREVIEW) fixtureSorteio(g, ['fam-p1', 'fam-p6'], ['fam-p1']);
    var p = byId(g, q.get('p') || 'fam-p4'); if (!g.sorteio || !p) return go(U('grupo', { g: g.id }), 'back', true);
    if (g.sorteio.revelados.indexOf(p.id) >= 0) { snackNext(p.nome + ' já revelou.'); return go(U('passagem', { g: g.id }), 'back', true); }
    try { sessionStorage.removeItem('amigo-vez'); } catch (e) {}
    var nome = EST === 'longo' ? 'Maria Eduarda dos Santos Albuquerque' : p.nome, tb = EST === 'talkback';
    /* [W2] dois passos no mesmo destino (ADR-14): identidade → Crie um PIN. O PIN só existe nesta variável até virar hash ao tocar Revelar. */
    var passo = /^pin/.test(EST) ? 'pin' : 'id', pin = { 'pin-parcial': '19', 'pin-pronto': '1987', 'pin-mostrar': '1987', 'pin-facil': '1234' }[EST] || '', ver = EST === 'pin-mostrar';
    RENDER = function () { app.className = 'screen is-palco'; if (w1()) passo = 'id'; if (passo === 'pin') return rPin(); rId(); };
    function rId() { var W2 = !w1();
      app.innerHTML = '<div class="sky sky--palco sky--fill is-playing" data-c="SkyBackdrop(palco)">' + SB + '<div class="palco__top"><button class="ic-btn" data-act="back" aria-label="Voltar à lista">' + ic('back') + '</button></div>' +
        '<div class="palco__body"><p class="kicker">Passe o celular para</p><h1 class="t-headlineLarge conf-name' + (nome.length > 20 ? ' is-m' : '') + '" tabindex="-1">' + esc(nome) + '</h1><p class="t-bodyLarge">Só você pode olhar a próxima tela.</p>' +
        '<p class="sky-note">' + ic('visibility-off', 20) + '<span>' + (W2 ? 'Tocar na raspadinha já conta como revelado.' : 'O nome aparece uma vez só, e tocar na raspadinha já conta como revelado.') + '</span></p>' +
        (tb ? '<p class="sky-note">' + ic('info', 20) + '<span>O leitor de tela vai falar o nome. Use fone se tiver gente perto.</span></p>' : '') + '</div>' + FLOOR + '</div>' +
        '<div class="calcadao" data-c="calçadão">' + (W2 ? '<button class="btn btn--primary btn--l btn--block btn--glow" data-act="souEu" data-c="AmigoButton · Primário L + glow.soft">Sou eu</button>'
          : '<a class="btn btn--primary btn--l btn--block btn--glow" href="' + U('revelacao', { g: g.id, p: p.id }) + '" data-dir="palco" data-replace data-c="AmigoButton · Primário L + glow.soft">Sou eu, revelar</a>') +
        '<a class="btn btn--text btn--block" href="' + U('passagem', { g: g.id }) + '" data-dir="back" data-replace>Escolher outro nome</a></div>';
      setTimeout(function () { var n = $('.conf-name', app); if (n) n.focus({ preventScroll: true }); }, 250); annot(); }
    function rPin() {
      app.innerHTML = '<div class="sky sky--palco sky--compacto sky--fill" data-c="SkyBackdrop(palco compacto) · TelaSegura (FLAG_SECURE)">' + SB + '<div class="palco__top"><button class="ic-btn" data-act="back" aria-label="Voltar">' + ic('back') + '</button></div>' +
        '<div class="palco__body pin-body"><p class="kicker">' + esc(nome) + '</p><h1 class="t-headlineSmall pin-t" tabindex="-1">Crie um PIN para rever depois</h1>' +
        '<p class="sky-note">' + ic('visibility-off', 20) + '<span>Opcional. Sem PIN, o nome aparece uma vez só.</span></p></div>' + FLOOR + '</div>' +
        '<div class="calcadao" data-c="calçadão">' + pinField(true, 'PIN para rever, opcional', true) +
        '<button class="btn btn--primary btn--l btn--block btn--glow" data-act="revelarPin" aria-describedby="pin-help" data-c="AmigoButton · Primário L">Revelar</button>' +
        '<button class="btn btn--text btn--block" data-act="pular" data-c="AmigoButton · Texto">Pular</button></div>';
      var i = pinInput(function (v) { pin = v; updPin(true); }, function () { ACT.revelarPin(); }); i.value = pin; updPin(false);
      if (!PREVIEW) setTimeout(function () { i.focus({ preventScroll: true }); }, 260); else if (EST !== 'pin-facil') setTimeout(function () { var t = $('.pin-t', app); if (t) t.focus({ preventScroll: true }); }, 250); annot(); }
    function updPin(vivo) { var f = facil(pin), ok = pin.length === 4 && !f, h = $('#pin-help'), i = $('#f-pin'), e = $('[data-act=mostrar]', app), n = 4 - pin.length;
      pinCells(pin, ver, f ? 'erro' : ''); h.classList.toggle('is-error', f);
      h.innerHTML = f ? ic('error', 20) + '<span>Esse PIN é fácil de adivinhar. Tente outro.</span>' : !n ? 'Pronto. O PIN passa a valer no primeiro toque na raspadinha.'
        : !pin.length ? '4 números que só você sabe. Não dá para trocar depois.' : n === 1 ? 'Falta 1 número.' : 'Faltam ' + n + ' números.';
      $('[data-act=revelarPin]', app).disabled = !ok; i.setAttribute('aria-label', 'PIN para rever, opcional, ' + pin.length + ' de 4 números');
      e.innerHTML = ic(ver ? 'visibility-off' : 'visibility'); e.setAttribute('aria-label', ver ? 'Esconder PIN' : 'Mostrar PIN'); e.setAttribute('aria-pressed', String(ver));
      if (f && vivo) tremer(); if (ok && vivo) i.blur(); }
    ACT.souEu = function () { passo = 'pin'; pin = ''; ver = false; RENDER(); luz(); };
    ACT.mostrar = function () { ver = !ver; updPin(false); };
    ACT.revelarPin = function () { if (pin.length !== 4 || facil(pin)) return; var v = { p: p.id, pin: mkPin(pin) }; pin = '';   /* o hash nasce aqui (nota 10); selado só no 1º toque */
      if (!PREVIEW) try { sessionStorage.setItem('amigo-vez', JSON.stringify(v)); } catch (e) {} go(U('revelacao', { g: g.id, p: p.id }), 'palco', true); };
    ACT.pular = function () { try { sessionStorage.removeItem('amigo-vez'); } catch (e) {} go(U('revelacao', { g: g.id, p: p.id }), 'palco', true); };
    BACK = function () { if (passo === 'pin') { passo = 'id'; pin = ''; ver = false; RENDER(); app.classList.remove('enter-palco'); void app.offsetWidth; app.classList.add('enter-back'); return; } go(U('passagem', { g: g.id }), 'back', true); };
    document.addEventListener('visibilitychange', function () { if (document.visibilityState === 'hidden' && passo === 'pin' && !PREVIEW) { pin = ''; passo = 'id'; RENDER(); } });   /* ON_STOP: PIN apagado */
    RENDER();
  };

  /* ================= Revelação — raspadinha (TelaSegura / FLAG_SECURE) ================= */
  P.revelacao = function () {
    var g = grupo(); if (PREVIEW) fixtureSorteio(g, ['fam-p1', 'fam-p6']);
    var p = byId(g, q.get('p') || 'fam-p4'); if (!g.sorteio || !p) return go(U('grupo', { g: g.id }), 'back', true);
    if (g.sorteio.revelados.indexOf(p.id) >= 0) { snackNext(p.nome + ' já revelou.'); return go(U('passagem', { g: g.id }), 'back', true); }  /* rota velha, recarregar, histórico */
    var est = 'repouso', tb = EST === 'talkback', falhas = EST === 'erro' ? 1 : 0, amigo = null, vez = null;
    try { vez = JSON.parse(sessionStorage.getItem('amigo-vez') || 'null'); } catch (e) {} if (!vez || vez.p !== p.id || w1()) vez = null;   /* [W2] o hash do PIN, vindo do passo 2 */
    if (PREVIEW) vez = EST === 'revelado-pin' ? { p: p.id, pin: mkPin('1987') } : null;
    var limparVez = function () { try { sessionStorage.removeItem('amigo-vez'); } catch (e) {} };
    app.className = 'screen is-palco';
    app.innerHTML = '<div class="sky sky--palco sky--compacto sky--fill" data-c="SkyBackdrop(palco compacto) · TelaSegura (FLAG_SECURE)">' + SB +
      '<div class="palco__top"><button class="ic-btn" data-act="back" id="rv-x" aria-label="Sair sem revelar">' + ic('close') + '</button></div><div class="palco__body rv-body">' +
      '<h1 class="neon neon--s neon--tertiary" id="rv-sign" data-c="NeonSign · tertiary">Raspe e descubra</h1>' +
      '<div class="scratch" id="rasp" data-c="ScratchCard (arma no 1º toque, ADR-7)"><div class="scratch__wrap"><div class="scratch__halo ticket" aria-hidden="true"></div>' +
      '<div class="scratch__card ticket" role="button" tabindex="0" aria-label="Raspadinha. Raspe com o dedo ou use Revelar sem raspar"><div class="scratch__content" aria-hidden="true" inert></div>' +
      '<canvas class="scratch__foil" aria-hidden="true"></canvas><div class="foil-wait" aria-hidden="true"><span class="spinner"></span><span>Só um instante…</span></div><span class="scratch__hint" aria-hidden="true"></span></div></div></div>' +
      '<p class="t-bodyLarge rv-after" hidden>Decore bem: o nome não aparece de novo.</p></div>' + FLOOR + '</div><div class="calcadao" id="rv-cal" data-c="calçadão"></div>';
    var rasp = $('#rasp'), card = $('.scratch__card', rasp), cv = $('canvas', rasp), content = $('.scratch__content', rasp), ctx, cells, W, H, GX = 24, GY = 18, down = false, last = null;
    var swipe = new Path2D('M9.5 12V5.5a1.5 1.5 0 013 0V11m0-1.5a1.5 1.5 0 013 0V11m0-.5a1.5 1.5 0 013 0v4a6.5 6.5 0 01-6.5 6.5h-.5a6 6 0 01-5-2.6L4 15.5a1.5 1.5 0 012.3-1.9l3.2 2.4M3 4.5h5M5.5 2L3 4.5 5.5 7');
    function v(n) { return getComputedStyle(card).getPropertyValue(n).trim(); }
    function font(r) { return v('--type-' + r).replace(/\/[\d.]+px/, '').replace('var(--font-body)', v('--font-body')); }
    function draw() { var r = card.getBoundingClientRect(), d = devicePixelRatio || 1; W = r.width; H = r.height; if (!W) return; cv.width = W * d; cv.height = H * d; ctx = cv.getContext('2d'); ctx.setTransform(d, 0, 0, d, 0, 0);
      ctx.globalCompositeOperation = 'source-over'; ctx.globalAlpha = 1; ctx.fillStyle = v('--raspadinha-foil'); ctx.fillRect(0, 0, W, H);
      var gr = ctx.createLinearGradient(0, 0, W, H); gr.addColorStop(0, v('--raspadinha-sheen-a')); gr.addColorStop(0.5, 'rgba(0,0,0,0)'); gr.addColorStop(1, v('--raspadinha-sheen-b')); ctx.fillStyle = gr; ctx.fillRect(0, 0, W, H);
      ctx.strokeStyle = v('--raspadinha-label'); ctx.globalAlpha = 0.08; ctx.lineWidth = 6; for (var y = -10; y < H + 20; y += 22) { ctx.beginPath(); for (var x = 0; x <= W; x += 4) ctx.lineTo(x, y + Math.sin(x / 18 + y / 22 * 3.1) * 6); ctx.stroke(); }
      ctx.globalAlpha = 1; if (est === 'salvando') return; ctx.fillStyle = v('--raspadinha-label'); ctx.textAlign = 'center';
      ctx.save(); ctx.translate(W / 2 - 16, H / 2 - 62); ctx.scale(32 / 24, 32 / 24); ctx.lineWidth = 2; ctx.lineCap = 'round'; ctx.lineJoin = 'round'; ctx.strokeStyle = v('--raspadinha-label'); ctx.stroke(swipe); ctx.restore();
      ctx.font = font('titleLarge'); ctx.fillText(tb ? 'Toque duas vezes para revelar' : 'Raspe aqui', W / 2, H / 2 + 6); ctx.font = font('bodyMedium'); ctx.fillText(tb ? 'Leitor de tela ligado' : 'Use o dedo', W / 2, H / 2 + 34);
      cells = new Uint8Array(GX * GY); }
    function cal() { var c = $('#rv-cal');
      c.innerHTML = est === 'revelado' ? '<button class="btn btn--primary btn--l btn--block" data-act="esconder" data-c="AmigoButton · Primário L">Esconder e passar</button>'
        : est === 'erro' ? banner('error', 'error', 'Não deu para guardar a revelação, então o nome continua escondido.') + '<button class="btn btn--primary btn--l btn--block" data-act="retry">Tentar de novo</button><button class="btn btn--text btn--block" data-act="back">Voltar à lista</button>'
          : '<button class="btn btn--text btn--block" data-act="semRaspar" data-c="AmigoButton · Texto (alvo 48 dp)">Revelar sem raspar</button>'; annot(); }
    function gravar(cb) { /* RevelarAmigo: grava "revelou" ANTES de o nome existir na tela (ADR-7) */
      if (EST === 'salvando') return; setTimeout(function () { if (falhas-- > 0) return cb(false);
        if (!PREVIEW) { g.sorteio.revelados.push(p.id); if (vez) { g.sorteio.pins = g.sorteio.pins || {}; g.sorteio.pins[p.id] = vez.pin; } touch(g); save(); limparVez(); }   /* "revelou" + PIN na mesma gravação (RN12) */
        cb(true); }, 60); }
    function primeiroToque(origem) { if (est !== 'repouso' && est !== 'erro') return; est = 'salvando'; rasp.classList.add('is-scratching'); cal();
      var t = setTimeout(function () { if (est === 'salvando') { rasp.classList.add('is-saving'); draw(); } }, 150);
      gravar(function (ok) { clearTimeout(t); var lento = rasp.classList.contains('is-saving'); rasp.classList.remove('is-saving');
        if (!ok) { est = 'erro'; down = false; rasp.classList.remove('is-scratching'); draw(); cal(); return; }
        amigo = EST === 'longo' ? 'Maria Eduarda dos Santos Albuquerque' : byId(g, g.sorteio.pares[p.id]).nome;
        content.innerHTML = '<span class="scratch__caption">Você tirou</span><span class="scratch__name' + (amigo.length > 24 ? ' is-s' : amigo.length > 14 ? ' is-m' : '') + '">' + esc(amigo) + '</span>';
        est = 'armado'; $('#rv-x').hidden = true; if (lento) draw(); if (origem !== 'raspar' && origem !== 'retry') revelar(); else cal(); }); }
    function marcar(x, y) { var cw = W / GX, ch = H / GY, rr = 22; for (var gy = Math.max(0, Math.floor((y - rr) / ch)); gy <= Math.min(GY - 1, Math.floor((y + rr) / ch)); gy++)
      for (var gx = Math.max(0, Math.floor((x - rr) / cw)); gx <= Math.min(GX - 1, Math.floor((x + rr) / cw)); gx++) { var cx = (gx + 0.5) * cw, cy = (gy + 0.5) * ch; if ((cx - x) * (cx - x) + (cy - y) * (cy - y) <= rr * rr) cells[gy * GX + gx] = 1; } }
    function raspar(x, y) { ctx.globalCompositeOperation = 'destination-out'; ctx.lineWidth = 44; ctx.lineCap = 'round'; ctx.beginPath(); var a = last || { x: x, y: y }; ctx.moveTo(a.x, a.y); ctx.lineTo(x + 0.01, y); ctx.stroke();
      var n = Math.max(1, Math.ceil(Math.hypot(x - a.x, y - a.y) / 8)); for (var i = 0; i <= n; i++) marcar(a.x + (x - a.x) * i / n, a.y + (y - a.y) * i / n); last = { x: x, y: y };
      var s = 0; for (var k = 0; k < cells.length; k++) s += cells[k]; if (s / cells.length >= 0.55) revelar(); }
    function revelar() { if (est === 'revelado') return; est = 'revelado'; rasp.classList.add('is-revealed'); content.removeAttribute('aria-hidden'); content.inert = false; content.tabIndex = -1;
      content.setAttribute('role', 'text'); content.setAttribute('aria-label', 'Você tirou ' + amigo); card.removeAttribute('role'); card.removeAttribute('aria-label'); card.tabIndex = -1;
      $('#rv-sign').classList.add('neon--off'); var af = $('.rv-after'); af.textContent = vez ? 'Se esquecer, dá para rever com o seu PIN.' : 'Decore bem: o nome não aparece de novo.'; af.hidden = false; cal(); content.focus({ preventScroll: true }); }
    function esconder() { content.innerHTML = ''; rasp.style.visibility = 'hidden'; amigo = null; /* o nome sai no mesmo quadro, antes de qualquer transição */
      try { sessionStorage.setItem('amigo-revelou', p.id); } catch (e) {} go(U(situ(g) === 'concluido' ? 'fim' : 'passagem', { g: g.id }), 'palco', true); }
    function pos(e) { var r = cv.getBoundingClientRect(); return { x: e.clientX - r.left, y: e.clientY - r.top }; }
    cv.addEventListener('pointerdown', function (e) { if (est === 'revelado' || tb) return; down = true; last = null; cv.setPointerCapture(e.pointerId); if (est === 'repouso' || est === 'erro') primeiroToque('raspar'); if (est === 'armado') { var a = pos(e); raspar(a.x, a.y); } });
    cv.addEventListener('pointermove', function (e) { if (!down || est !== 'armado') return; var a = pos(e); raspar(a.x, a.y); });
    cv.addEventListener('pointerup', function () { down = false; last = null; });
    card.addEventListener('dblclick', function () { if (tb) primeiroToque('a11y'); });
    card.addEventListener('keydown', function (e) { if ((e.key === 'Enter' || e.key === ' ') && est !== 'revelado') { e.preventDefault(); if (est === 'armado') revelar(); else primeiroToque('a11y'); } });
    ACT.semRaspar = function () { if (est === 'armado') return revelar(); primeiroToque('botao'); };
    ACT.retry = function () { primeiroToque('retry'); };
    ACT.esconder = esconder;
    BACK = function () { if (est === 'repouso' || est === 'erro') { limparVez(); return go(U('passagem', { g: g.id }), 'back', true); } if (est === 'salvando') return; esconder(); };
    function sair() { if (PREVIEW || est === 'saiu') return; var depois = est !== 'repouso' && est !== 'erro'; content.innerHTML = ''; rasp.style.visibility = 'hidden'; est = 'saiu'; limparVez();
      g.aviso = { nome: p.nome, depois: depois, pin: depois && !!vez }; save(); location.replace(U('passagem', { g: g.id })); }   /* ON_STOP: Home, recentes, tela apagada */
    document.addEventListener('visibilitychange', function () { if (document.visibilityState === 'hidden') sair(); });
    addEventListener('pagehide', function () { content.innerHTML = ''; });
    addEventListener('pageshow', function (e) { if (e.persisted) location.replace(U('passagem', { g: g.id })); });
    ONCHANGE = function () { if (est === 'repouso' || est === 'erro' || est === 'salvando') draw(); };
    cal(); (document.fonts ? document.fonts.ready : Promise.resolve()).then(function () { draw(); if (EST === 'revelado' || EST === 'longo' || EST === 'revelado-pin') primeiroToque('botao'); if (EST === 'salvando') primeiroToque('raspar'); if (EST === 'erro') primeiroToque('raspar'); });
    addEventListener('resize', function () { if (est !== 'armado' && est !== 'revelado') draw(); });
  };

  /* ================= Fim — Todos revelaram! ================= */
  P.fim = function () {
    var g = grupo(); if (PREVIEW) { fixtureSorteio(g, g.participantes.map(function (p) { return p.id; }), EST === 'sem-troca' ? [] : ['fam-p1']); if (EST === 'sem-troca') g.troca = null; }
    if (!g.sorteio) return go(U('grupo', { g: g.id }), 'back', true); if (situ(g) !== 'concluido') return go(U('passagem', { g: g.id }), 'palco', true);
    var n = g.participantes.length;
    RENDER = function () { app.className = 'screen is-palco';
      app.innerHTML = '<div class="sky sky--palco sky--fill is-playing" data-c="SkyBackdrop(palco)">' + SB + '<div class="palco__body"><p class="kicker">' + esc(g.nome) + '</p><h1 class="neon is-playing" data-c="NeonSign · displayMedium" tabindex="-1">Todos revelaram!<span class="neon__tube"></span></h1>' +
        '<p class="t-titleMedium">' + n + ' de ' + n + '</p><p class="t-bodyLarge">Agora é guardar segredo até a troca.</p></div>' + FLOOR + '</div><div class="calcadao" data-c="calçadão">' + (!w1() && temTroca(g) ? troca(g, false, true) : '') + (algumPin(g) ? '<p class="calc-note">' + ic('lock', 20) + '<span>Esqueceu quem tirou? Com o PIN, dá para rever no grupo.</span></p>' : '') +
        '<a class="btn btn--primary btn--l btn--block" href="' + U('inicio') + '" data-dir="back" data-replace data-c="AmigoButton · Primário L">Concluir</a></div>'; annot(); };
    BACK = function () { go(U('inicio'), 'back', true); };
    RENDER(); setTimeout(function () { var h = $('.neon', app); if (h) h.focus({ preventScroll: true }); }, 300);
  };

  /* ================= Rever — Digite seu PIN [W2] (TelaSegura / FLAG_SECURE) ================= */
  P.rever = function () {
    var g = grupo(); if (PREVIEW) fixtureSorteio(g, ['fam-p1', 'fam-p4', 'fam-p6'], ['fam-p1']);
    var de = q.get('de') === 'grupo' ? 'grupo' : 'passagem', origem = function () { return U(de, { g: g.id }); };
    if (!g.sorteio) { snackNext('Os PINs deixaram de valer com o novo sorteio.'); return go(U('grupo', { g: g.id }), 'back', true); }   /* rota velha depois de refazer */
    var p = byId(g, q.get('p') || 'fam-p1'); if (!p || !temPin(g, p.id)) return go(origem(), 'back', true);
    var T = g.sorteio.tent = g.sorteio.tent || {}, t = T[p.id] = T[p.id] || { erros: 0, ate: 0 };
    if (PREVIEW) t = T[p.id] = { erros: { 'erro-2': 1, 'erro-1': 2, bloqueado: 3 }[EST] || 0, ate: EST === 'bloqueado' ? Date.now() + 30000 : 0 };   /* no app: relógio monotônico (ADR-13) */
    var est = EST === 'revisto' || EST === 'longo' ? 'revisto' : EST === 'conferindo' ? 'conferindo' : 'digitando', v = EST === 'conferindo' ? '1987' : '', tb = EST === 'talkback', lento = EST === 'conferindo';
    var msg = { 'erro-2': 'PIN incorreto. Faltam 2 tentativas.', 'erro-1': 'PIN incorreto. Falta 1 tentativa.' }[EST] || null, tom = msg ? 'erro' : '', amigo = null, wasB = t.ate > Date.now();
    var bloq = function () { return t.ate > Date.now(); };
    if (est === 'revisto') amigo = EST === 'longo' ? 'Maria Eduarda dos Santos Albuquerque' : byId(g, g.sorteio.pares[p.id]).nome;
    RENDER = function () { app.className = 'screen is-palco'; if (est === 'revisto') return rOk();
      app.innerHTML = '<div class="sky sky--palco sky--compacto sky--fill" data-c="SkyBackdrop(palco compacto) · TelaSegura (FLAG_SECURE)">' + SB + '<div class="palco__top"><button class="ic-btn" data-act="back" aria-label="Voltar">' + ic('close') + '</button></div>' +
        '<div class="palco__body pin-body"><p class="kicker">' + esc(p.nome) + '</p><h1 class="t-headlineSmall pin-t" tabindex="-1">Digite seu PIN</h1><p class="t-bodyMedium">Para ver de novo quem você tirou.</p>' +
        (tb ? '<p class="sky-note">' + ic('info', 20) + '<span>O leitor de tela vai falar o nome. Use fone se tiver gente perto.</span></p>' : '') + '</div>' + FLOOR + '</div>' +
        '<div class="calcadao" data-c="calçadão">' + (EST === 'falha' ? banner('error', 'error', 'Não deu para conferir agora. Tente de novo.') : '') + pinField(false, 'PIN', false) +
        '<button class="btn btn--text btn--block" data-act="esqueci" data-c="AmigoButton · Texto">Esqueci o PIN</button></div>';
      var i = pinInput(function (x) { if (est !== 'digitando' || bloq()) return; v = x; tom = ''; upd(); if (v.length === 4) conferir(); }, function () {}); i.value = v; upd();
      if (!PREVIEW && !bloq()) setTimeout(function () { i.focus({ preventScroll: true }); }, 260); annot(); };
    function upd() { var i = $('#f-pin'), h = $('#pin-help'), b = bloq(), off = b || est === 'conferindo';
      i.disabled = off; pinCells(v, false, off ? 'off' : tom); h.classList.toggle('is-error', !off && !!msg && tom === 'erro' || b);
      h.innerHTML = est === 'conferindo' ? (lento ? '<span class="spinner" aria-hidden="true"></span><span>Conferindo…</span>' : '&nbsp;')
        : b ? ic('lock-clock', 20) + '<span>Muitas tentativas. Tente de novo em <b class="tnum" id="espera">' + espera(t.ate - Date.now()) + '</b>.</span>' : msg ? (tom === 'erro' || /incorreto/.test(msg) ? ic('error', 20) : '') + '<span>' + msg + '</span>' : 'O PIN que você criou na sua vez.';
      h.classList.toggle('is-error', b || /incorreto/.test(msg || '')); $('[data-act=esqueci]', app).disabled = est === 'conferindo'; i.setAttribute('aria-label', 'PIN, ' + v.length + ' de 4 números'); }
    function conferir() { est = 'conferindo'; lento = false; upd(); var tl = setTimeout(function () { lento = true; upd(); }, 150);
      setTimeout(function () { clearTimeout(tl); var pp = g.sorteio.pins[p.id];
        if (hashPin(pp.sal, v) === pp.hash) { t.erros = 0; t.ate = 0; save(); amigo = byId(g, g.sorteio.pares[p.id]).nome; v = ''; est = 'revisto'; return RENDER(); }
        t.erros++; v = ''; $('#f-pin').value = ''; est = 'digitando'; tom = 'erro';
        if (t.erros % 3 === 0) { t.ate = Date.now() + 30000 * Math.pow(2, t.erros / 3 - 1); msg = null; wasB = true; say('Muitas tentativas. Tente de novo em ' + espera(t.ate - Date.now()) + '.'); }
        else { var l = 3 - t.erros % 3; msg = 'PIN incorreto. ' + (l === 1 ? 'Falta 1 tentativa.' : 'Faltam ' + l + ' tentativas.'); say(msg); }
        save(); upd(); tremer(); if (!bloq()) $('#f-pin').focus({ preventScroll: true }); else $('#f-pin').blur(); }, 650); }   /* o PBKDF2 do app leva 0,5–1,5 s */
    setInterval(function () { if (est === 'revisto') return; if (bloq()) { var e = $('#espera'); if (e) e.textContent = espera(t.ate - Date.now()); }
      else if (wasB) { wasB = false; msg = 'Pode tentar de novo.'; tom = ''; say(msg); upd(); if (!PREVIEW) $('#f-pin').focus({ preventScroll: true }); } }, 250);
    function rOk() { var s = amigo.length > 24 ? ' is-s' : amigo.length > 14 ? ' is-m' : '';
      app.innerHTML = '<div class="sky sky--palco sky--compacto sky--fill" data-c="SkyBackdrop(palco compacto) · TelaSegura (FLAG_SECURE)">' + SB + '<div class="palco__top"></div><div class="palco__body rv-body">' +
        '<div class="scratch is-revealed rever-in" data-c="ScratchCard · revelado, sem película"><div class="scratch__wrap"><div class="scratch__halo ticket" aria-hidden="true"></div><div class="scratch__card ticket">' +
        '<div class="scratch__content" role="text" tabindex="-1" aria-label="Você tirou ' + esc(amigo) + '"><span class="scratch__caption" aria-hidden="true">Você tirou</span><span class="scratch__name' + s + '" aria-hidden="true">' + esc(amigo) + '</span></div></div></div></div>' +
        '<p class="t-bodyLarge">Esconda antes de passar o celular.</p></div>' + FLOOR + '</div><div class="calcadao" data-c="calçadão"><button class="btn btn--primary btn--l btn--block" data-act="esconder" data-c="AmigoButton · Primário L">Esconder e passar</button></div>';
      setTimeout(function () { var c = $('.scratch__content', app); if (c) c.focus({ preventScroll: true }); }, 120); annot(); }
    function esconder() { var c = $('.scratch', app); if (c) { c.innerHTML = ''; c.style.visibility = 'hidden'; } amigo = null; go(origem(), 'palco', true); }   /* o nome sai no mesmo quadro */
    ACT.esconder = esconder;
    ACT.esqueci = function () { dialog({ icon: 'info', title: 'Esqueceu o PIN?', body: '<p>O PIN não pode ser trocado nem recuperado, nem por quem organiza. Se você não lembra quem tirou, o jeito é refazer o sorteio no grupo, e aí todo mundo revela de novo.</p>',
      actions: [['Entendi', 'btn--primary', 'dismiss']] }); };
    BACK = function () { if (est === 'revisto') return esconder(); if (est === 'conferindo') return; go(origem(), 'back', true); };
    document.addEventListener('visibilitychange', function () { if (document.visibilityState !== 'hidden' || PREVIEW) return; v = ''; if (est === 'revisto') { var c = $('.scratch', app); if (c) c.innerHTML = ''; amigo = null; location.replace(origem()); } });
    addEventListener('pageshow', function (e) { if (e.persisted && est === 'revisto') location.replace(origem()); });
    RENDER(); if (EST === 'esqueci') ACT.esqueci();
  };

  try { var sn = sessionStorage.getItem('amigo-snack'); if (sn) { sessionStorage.removeItem('amigo-snack'); setTimeout(function () { snack(sn); }, 320); } } catch (e) {}
  try { if (P[page]) P[page](); } catch (e) { if (e !== 'sem grupo') throw e; }
  window.amigo = { reset: function (k) { if (k === 'zero') localStorage.setItem(KD, JSON.stringify({ seq: 1, grupos: [] })); else localStorage.removeItem(KD); } };
})();
