'use strict';
const fs = require('node:fs');
const path = require('node:path');
const { app } = require('electron');

const DEFAULTS = Object.freeze({
  lang: 'fa',            // Wikipedia language edition
  intervalMin: 10,       // minutes between new articles
  alwaysOnTop: true,
  allWorkspaces: true,
  autostart: false,
  pauseOnHover: true,    // don't swap the article while the mouse is over the widget
  showImage: true,
  theme: 'auto',         // auto | light | dark
  opacity: 1,
  topicsEnabled: true,   // pick articles only from the topics below (when there are any)
  topics: {},            // per language: { fa: ['برنامه‌نویسی', ...], en: [...] }
  bounds: null,          // { x, y, width, height }
});

let file;
let current;

function sanitize(s) {
  const out = { ...DEFAULTS, ...s };
  out.lang = /^[a-z][a-z0-9-]{1,15}$/.test(out.lang) ? out.lang : DEFAULTS.lang;
  out.intervalMin = Math.min(1440, Math.max(1, Number(out.intervalMin) || DEFAULTS.intervalMin));
  out.opacity = Math.min(1, Math.max(0.4, Number(out.opacity) || 1));
  if (!['auto', 'light', 'dark'].includes(out.theme)) out.theme = 'auto';
  for (const k of ['alwaysOnTop', 'allWorkspaces', 'autostart', 'pauseOnHover', 'showImage', 'topicsEnabled']) out[k] = Boolean(out[k]);
  const topics = {};
  if (out.topics && typeof out.topics === 'object') {
    for (const [lang, list] of Object.entries(out.topics)) {
      if (!/^[a-z][a-z0-9-]{1,15}$/.test(lang) || !Array.isArray(list)) continue;
      const clean = [...new Set(list.map((t) => String(t).trim().slice(0, 100)).filter(Boolean))].slice(0, 30);
      if (clean.length) topics[lang] = clean;
    }
  }
  out.topics = topics;
  return out;
}

function load() {
  file = path.join(app.getPath('userData'), 'settings.json');
  try {
    current = sanitize(JSON.parse(fs.readFileSync(file, 'utf8')));
  } catch {
    current = { ...DEFAULTS };
  }
  return current;
}

function get() {
  return current ?? load();
}

function set(patch) {
  current = sanitize({ ...get(), ...patch });
  try {
    fs.mkdirSync(path.dirname(file), { recursive: true });
    const tmp = `${file}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(current, null, 2));
    fs.renameSync(tmp, file);
  } catch (err) {
    console.error('Could not save settings:', err);
  }
  return current;
}

module.exports = { get, set, DEFAULTS };
