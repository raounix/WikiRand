'use strict';
/* global I18N, LANGUAGES, RTL_LANGS, SUGGESTED_TOPICS */

const api = window.wikirand;
const $ = (id) => document.getElementById(id);

const HISTORY_LIMIT = 40;
const RETRY_MS = 60_000;

const state = {
  settings: null,
  history: [],
  index: -1,
  prefetch: null,        // { key, promise }
  topicsDirty: false,    // topics changed while settings were open
  reloadQueued: false,   // language/topics changed during a fetch
  loading: false,
  paused: false,
  hover: false,
  hidden: false,
  settingsOpen: false,
  totalMs: 0,
  remainingMs: 0,
};

// ---------- i18n ----------
const uiLang = () => (state.settings.lang === 'fa' ? 'fa' : 'en');
const t = (key, vars = {}) => (I18N[uiLang()][key] ?? I18N.en[key] ?? key).replace(/\{(\w+)\}/g, (_, k) => vars[k]);
const localDigits = (s) => (uiLang() === 'fa' ? s.replace(/\d/g, (d) => '۰۱۲۳۴۵۶۷۸۹'[d]) : s);

function applyI18n() {
  const fa = uiLang() === 'fa';
  document.documentElement.lang = fa ? 'fa' : 'en';
  document.documentElement.dir = fa ? 'rtl' : 'ltr';
  document.querySelectorAll('[data-i18n]').forEach((el) => { el.textContent = t(el.dataset.i18n); });
  const tips = { btnPin: 'pin', btnSettings: 'settings', btnHide: 'hide', btnPrev: 'prev', btnNext: 'next', btnCopy: 'copy' };
  for (const [id, key] of Object.entries(tips)) $(id).title = t(key);
  $('openLabel').textContent = t('open');
  $('btnRetry').textContent = t('retry');
  $('btnDone').textContent = t('done');
  $('sTitle').textContent = t('settingsTitle');
  const n = activeTopics().length;
  $('langChip').textContent = state.settings.lang;
  $('topicChip').hidden = !n;
  $('topicChip').textContent = `# ${localDigits(t('topicCount', { n }))}`;
  $('topicChip').title = activeTopics().join('، ');
  $('sTopicInput').placeholder = t('topicPlaceholder');
  renderPresets();
  renderTopics();
  updatePauseButton();
}

// ---------- theme / settings ----------
function applySettings(s) {
  const prev = state.settings;
  state.settings = s;
  document.documentElement.dataset.theme = s.theme;
  $('btnPin').classList.toggle('on', s.alwaysOnTop);
  applyI18n();
  if (prev && prev.intervalMin !== s.intervalMin) resetTimer();
  if (prev && prev.showImage !== s.showImage) render();
  if (prev && prev.lang !== s.lang) {
    reload();
  } else if (prev && topicsKey(prev) !== topicsKey(s)) {
    state.prefetch = null;
    if (state.settingsOpen) state.topicsDirty = true;
    else reload();
  }
}

function fillSettingsForm() {
  const s = state.settings;
  const sel = $('sLang');
  if (!sel.options.length) {
    for (const [code, name] of LANGUAGES) sel.add(new Option(`${name} (${code})`, code));
  }
  if (![...sel.options].some((o) => o.value === s.lang)) sel.add(new Option(s.lang, s.lang));
  sel.value = s.lang;
  $('sInterval').value = s.intervalMin;
  $('sTop').checked = s.alwaysOnTop;
  $('sAllWs').checked = s.allWorkspaces;
  $('sHover').checked = s.pauseOnHover;
  $('sImage').checked = s.showImage;
  $('sAuto').checked = s.autostart;
  $('sTheme').value = s.theme;
  $('sOpacity').value = s.opacity;
  $('sTopicsOn').checked = s.topicsEnabled;
}

// ---------- topics ----------
function activeTopics(s = state.settings) {
  return s.topicsEnabled ? (s.topics[s.lang] ?? []) : [];
}
const topicsKey = (s) => `${s.lang}|${activeTopics(s).join('\n')}`;

function setTopics(list) {
  const s = state.settings;
  return save({ topics: { ...s.topics, [s.lang]: list } });
}

function addTopic(text) {
  const topic = text.trim().replace(/\s+/g, ' ');
  const list = state.settings.topics[state.settings.lang] ?? [];
  if (!topic || list.includes(topic)) return;
  setTopics([...list, topic]);
}

function renderTopics() {
  const s = state.settings;
  const list = s.topics[s.lang] ?? [];
  const box = $('sTopics');
  box.replaceChildren();
  if (!list.length) {
    const p = document.createElement('p');
    p.className = 'empty';
    p.textContent = t('noTopics');
    box.append(p);
  }
  for (const topic of list) {
    const chip = document.createElement('span');
    chip.className = 'topic-chip' + (s.topicsEnabled ? '' : ' off');
    chip.dir = 'auto';
    const label = document.createElement('span');
    label.textContent = topic;
    const x = document.createElement('button');
    x.type = 'button';
    x.textContent = '×';
    x.title = t('remove', { t: topic });
    x.onclick = () => setTopics(list.filter((v) => v !== topic));
    chip.append(label, x);
    box.append(chip);
  }
  const sug = $('sSuggest');
  sug.replaceChildren();
  for (const topic of (SUGGESTED_TOPICS[s.lang] ?? []).filter((v) => !list.includes(v))) {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'chip-btn dashed';
    b.textContent = `+ ${topic}`;
    b.onclick = () => addTopic(topic);
    sug.append(b);
  }
}

function renderPresets() {
  const box = $('sPresets');
  box.replaceChildren();
  for (const m of [1, 5, 10, 15, 30, 60]) {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'chip-btn' + (state.settings.intervalMin === m ? ' on' : '');
    b.textContent = localDigits(m >= 60 ? `${m / 60}${t('h')}` : `${m}${t('min')}`);
    b.onclick = () => save({ intervalMin: m });
    box.append(b);
  }
}

async function save(patch) {
  applySettings(await api.setSettings(patch));
  fillSettingsForm();
}

function openSettings(open = !state.settingsOpen) {
  state.settingsOpen = open;
  if (open) fillSettingsForm();
  if (!open && state.topicsDirty) {
    state.topicsDirty = false;
    reload();
  }
  $('settings').hidden = !open;
  $('btnSettings').classList.toggle('on', open);
}

// ---------- articles ----------
function preloadImage(url) {
  return new Promise((resolve) => {
    if (!url) return resolve();
    const img = new Image();
    const done = () => resolve();
    img.onload = done; img.onerror = done;
    setTimeout(done, 4000);
    img.src = url;
  });
}

async function fetchArticle(lang, topics) {
  const a = await api.random(lang, topics);
  if (state.settings.showImage) await preloadImage(a.image);
  return a;
}

function startPrefetch() {
  const s = state.settings;
  const promise = fetchArticle(s.lang, activeTopics());
  promise.catch(() => {});
  state.prefetch = { key: topicsKey(s), promise };
}

async function takeArticle() {
  const s = state.settings;
  const pf = state.prefetch;
  state.prefetch = null;
  if (pf && pf.key === topicsKey(s)) {
    try { return await pf.promise; } catch { /* fall through to a fresh fetch */ }
  }
  return fetchArticle(s.lang, activeTopics());
}

// Fetch a fresh article for the current language/topics (after a settings change).
function reload() {
  state.prefetch = null;
  state.index = state.history.length - 1; // a new article, not a step forward in history
  if (state.loading) state.reloadQueued = true;
  else next({ manual: true });
}

async function next({ manual = false } = {}) {
  if (state.loading) return;
  // Walk forward through history first.
  if (state.index < state.history.length - 1) {
    state.index++;
    render();
    resetTimer();
    return;
  }
  state.loading = true;
  const firstLoad = state.history.length === 0;
  if (firstLoad || manual) showLoading(firstLoad);
  try {
    const article = await takeArticle();
    state.history.push(article);
    if (state.history.length > HISTORY_LIMIT) state.history.shift();
    state.index = state.history.length - 1;
    render();
    resetTimer();
    startPrefetch();
  } catch (err) {
    console.error(err);
    const noResults = /NO_RESULTS: (.*)$/.exec(err.message);
    if (state.history.length === 0) {
      showError(noResults ? t('noResults', { t: noResults[1] }) : t('error'));
    } else {
      render();
      toast(noResults ? t('noResults', { t: noResults[1] }) : t('offline'));
      resetTimer(noResults ? undefined : RETRY_MS);
    }
  } finally {
    state.loading = false;
    $('btnNext').classList.remove('spin');
    if (state.reloadQueued) {
      state.reloadQueued = false;
      reload();
    }
  }
}

function prev() {
  if (state.index <= 0) return;
  state.index--;
  render();
  resetTimer();
}

function current() {
  return state.history[state.index];
}

function showLoading(full) {
  $('error').hidden = true;
  $('btnNext').classList.add('spin');
  if (full) {
    $('loading').hidden = false;
    $('body').hidden = true;
    $('media').hidden = true;
  } else {
    $('article').classList.add('fading');
  }
}

function showError(message) {
  $('loading').hidden = true;
  $('body').hidden = true;
  $('media').hidden = true;
  $('errorText').textContent = message;
  $('error').hidden = false;
  updateNav();
}

function render() {
  const a = current();
  const art = $('article');
  art.classList.remove('fading');
  $('loading').hidden = true;
  $('error').hidden = true;
  if (!a) return;

  const body = $('body');
  body.hidden = false;
  body.dir = a.dir || (RTL_LANGS.has(a.lang) ? 'rtl' : 'ltr');
  body.lang = a.lang;
  const tag = $('topicTag');
  tag.hidden = !a.topic;
  if (a.topic) {
    tag.textContent = `# ${a.topic}`;
    tag.title = t('topicTip', { t: a.topic });
  }
  $('title').textContent = a.title;
  $('desc').textContent = a.description;
  $('desc').hidden = !a.description;

  const extract = $('extract');
  extract.replaceChildren(...a.extract.split(/\n+/).filter(Boolean).map((p) => {
    const el = document.createElement('p');
    el.textContent = p;
    return el;
  }));
  body.scrollTop = 0;

  const media = $('media');
  const img = $('image');
  if (state.settings.showImage && a.image) {
    img.onerror = () => { media.hidden = true; };
    img.src = a.image;
    img.alt = a.title;
    media.hidden = false;
  } else {
    media.hidden = true;
    img.removeAttribute('src');
  }

  art.classList.remove('enter');
  void art.offsetWidth; // restart the animation
  art.classList.add('enter');
  updateNav();
}

function updateNav() {
  $('btnPrev').disabled = state.index <= 0;
  $('btnOpen').disabled = !current();
  $('btnCopy').disabled = !current();
}

// ---------- auto-refresh timer ----------
function resetTimer(ms) {
  state.totalMs = ms ?? state.settings.intervalMin * 60_000;
  state.remainingMs = state.totalMs;
  updateCountdown();
}

function effectivelyPaused() {
  return state.paused || state.hidden || state.loading || state.settingsOpen ||
    (state.hover && state.settings.pauseOnHover) || state.history.length === 0;
}

function formatRemaining(ms) {
  const s = Math.max(0, Math.ceil(ms / 1000));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = String(s % 60).padStart(2, '0');
  return localDigits(h ? `${h}:${String(m).padStart(2, '0')}:${sec}` : `${m}:${sec}`);
}

function updateCountdown() {
  const pct = state.totalMs ? 100 * (1 - state.remainingMs / state.totalMs) : 0;
  $('progress').style.width = `${pct}%`;
  const cd = $('countdown');
  let text;
  if (state.paused) text = t('paused');
  else if (state.hover && state.settings.pauseOnHover) text = t('hoverPaused');
  else text = t('nextIn', { t: formatRemaining(state.remainingMs) });
  cd.textContent = text;
  $('progressWrap').classList.toggle('paused', effectivelyPaused());
}

let lastTick = performance.now();
setInterval(() => {
  const now = performance.now();
  const dt = now - lastTick;
  lastTick = now;
  if (!state.settings) return;
  if (!effectivelyPaused()) {
    state.remainingMs -= dt;
    if (state.remainingMs <= 0) next();
  }
  updateCountdown();
}, 250);

function setPaused(p) {
  state.paused = p;
  api.reportPaused(p);
  updatePauseButton();
  updateCountdown();
}

function updatePauseButton() {
  const btn = $('btnPause');
  btn.querySelector('use').setAttribute('href', state.paused ? '#i-play' : '#i-pause');
  btn.title = t(state.paused ? 'resume' : 'pause');
  btn.classList.toggle('on', state.paused);
}

// ---------- misc ----------
let toastTimer;
function toast(msg) {
  const el = $('toast');
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 3500);
}

function openCurrent() {
  const a = current();
  if (a) api.open(a.url);
}

async function copyCurrent() {
  const a = current();
  if (!a) return;
  try {
    await navigator.clipboard.writeText(`${a.title}\n${decodeURI(a.url)}`);
    toast(t('copied'));
  } catch (err) { console.error(err); }
}

// ---------- wiring ----------
function wire() {
  $('btnNext').onclick = () => next({ manual: true });
  $('btnPrev').onclick = prev;
  $('btnOpen').onclick = openCurrent;
  $('btnCopy').onclick = copyCurrent;
  $('btnRetry').onclick = () => next({ manual: true });
  $('btnPause').onclick = () => setPaused(!state.paused);
  $('btnPin').onclick = () => save({ alwaysOnTop: !state.settings.alwaysOnTop });
  $('btnSettings').onclick = () => openSettings();
  $('btnDone').onclick = () => openSettings(false);
  $('btnHide').onclick = () => api.hide();
  $('title').onclick = openCurrent;
  $('image').onclick = openCurrent;

  $('sLang').onchange = (e) => save({ lang: e.target.value });
  $('sInterval').onchange = (e) => save({ intervalMin: Number(e.target.value) });
  $('sTop').onchange = (e) => save({ alwaysOnTop: e.target.checked });
  $('sAllWs').onchange = (e) => save({ allWorkspaces: e.target.checked });
  $('sHover').onchange = (e) => save({ pauseOnHover: e.target.checked });
  $('sImage').onchange = (e) => save({ showImage: e.target.checked });
  $('sAuto').onchange = (e) => save({ autostart: e.target.checked });
  $('sTheme').onchange = (e) => save({ theme: e.target.value });
  $('sOpacity').oninput = (e) => save({ opacity: Number(e.target.value) });
  $('sTopicsOn').onchange = (e) => save({ topicsEnabled: e.target.checked });
  $('sTopicForm').onsubmit = (e) => {
    e.preventDefault();
    addTopic($('sTopicInput').value);
    $('sTopicInput').value = '';
  };
  $('topicTag').onclick = () => openSettings(true);
  $('topicChip').onclick = () => openSettings(true);

  const card = $('card');
  card.addEventListener('mouseenter', () => { state.hover = true; updateCountdown(); });
  card.addEventListener('mouseleave', () => { state.hover = false; updateCountdown(); });

  document.addEventListener('keydown', (e) => {
    if (e.target.closest('input, select')) return;
    const rtl = document.documentElement.dir === 'rtl';
    switch (e.key) {
      case ' ': e.preventDefault(); next({ manual: true }); break;
      case 'ArrowRight': (rtl ? prev : next)({ manual: true }); break;
      case 'ArrowLeft': (rtl ? next : prev)({ manual: true }); break;
      case 'Enter': if (!state.settingsOpen) openCurrent(); break;
      case 'p': case 'P': setPaused(!state.paused); break;
      case 'Escape': state.settingsOpen ? openSettings(false) : api.hide(); break;
      default:
    }
  });

  api.on('cmd', (cmd) => {
    if (cmd === 'next') next({ manual: true });
    else if (cmd === 'toggle-pause') setPaused(!state.paused);
    else if (cmd === 'settings') openSettings(true);
  });
  api.on('visibility', (visible) => { state.hidden = !visible; });
  api.on('settings:changed', (s) => { applySettings(s); if (state.settingsOpen) fillSettingsForm(); });
}

(async function init() {
  applySettings(await api.getSettings());
  wire();
  next({ manual: true });
})();
