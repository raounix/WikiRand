'use strict';
const { net } = require('electron');

// Wikimedia asks API clients to identify themselves.
const USER_AGENT = 'WikiRand/2.0 (desktop widget; Electron)';
const MAX_TRIES = 8;
const MIN_EXTRACT = 220; // skip one-line stubs (e.g. bot-generated village pages)

const LANG_RE = /^[a-z][a-z0-9-]{1,15}$/;

function pickImage(d) {
  const orig = d.originalimage;
  const thumb = d.thumbnail;
  if (!orig && !thumb) return null;
  // Small originals can be used directly; otherwise ask for a 640px thumbnail (sharp on HiDPI).
  if (orig && orig.width <= 800) return orig.source;
  if (thumb && /\/\d+px-/.test(thumb.source)) return thumb.source.replace(/\/\d+px-/, '/640px-');
  return (thumb ?? orig).source;
}

function normalize(d, lang) {
  return {
    id: `${lang}:${d.pageid}`,
    lang,
    dir: d.dir === 'rtl' ? 'rtl' : 'ltr',
    title: d.titles?.normalized ?? String(d.title).replace(/_/g, ' '),
    description: d.description ?? '',
    extract: d.extract,
    image: pickImage(d),
    url: d.content_urls?.desktop?.page ?? `https://${lang}.wikipedia.org/wiki/${encodeURIComponent(d.title)}`,
    fetchedAt: Date.now(),
  };
}

async function random(lang) {
  if (!LANG_RE.test(lang)) throw new Error(`Invalid language code: ${lang}`);
  const endpoint = `https://${lang}.wikipedia.org/api/rest_v1/page/random/summary`;
  let lastErr;
  for (let i = 0; i < MAX_TRIES; i++) {
    try {
      const res = await net.fetch(endpoint, {
        headers: { Accept: 'application/json', 'Api-User-Agent': USER_AGENT },
        signal: AbortSignal.timeout(15000),
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const d = await res.json();
      if (d.type !== 'standard' || !d.extract || d.extract.length < MIN_EXTRACT) continue;
      return normalize(d, lang);
    } catch (err) {
      lastErr = err;
      if (err.name === 'TimeoutError' || /ERR_INTERNET|ERR_NAME|ERR_NETWORK/.test(String(err))) break;
    }
  }
  throw lastErr ?? new Error('No suitable article found');
}

module.exports = { random, LANG_RE };
