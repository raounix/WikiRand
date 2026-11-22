'use strict';
const { net } = require('electron');

// Wikimedia asks API clients to identify themselves.
const USER_AGENT = 'WikiRand/2.0 (desktop widget; Electron)';
const MAX_TRIES = 8;
const MIN_EXTRACT = 220;       // skip one-line stubs (e.g. bot-generated village pages)
const MIN_EXTRACT_TOPIC = 120; // topic results are already relevant; be less picky
const TOPIC_DEPTH = 300;       // only pick from the N most relevant search results
const PAGE = 30;

const LANG_RE = /^[a-z][a-z0-9-]{1,15}$/;

class WikiError extends Error {
  constructor(code, message) { super(`${code}: ${message}`); this.code = code; }
}

async function get(url) {
  const res = await net.fetch(url, {
    headers: { Accept: 'application/json', 'Api-User-Agent': USER_AGENT },
    signal: AbortSignal.timeout(15000),
  });
  if (!res.ok) throw new WikiError('HTTP', `HTTP ${res.status}`);
  return res.json();
}

function pickImage(d) {
  const orig = d.originalimage;
  const thumb = d.thumbnail;
  if (!orig && !thumb) return null;
  // Small originals can be used directly; otherwise ask for a 640px thumbnail (sharp on HiDPI).
  if (orig && orig.width <= 800) return orig.source;
  if (thumb && /\/\d+px-/.test(thumb.source)) return thumb.source.replace(/\/\d+px-/, '/640px-');
  return (thumb ?? orig).source;
}

function normalize(d, lang, topic) {
  return {
    id: `${lang}:${d.pageid}`,
    lang,
    topic: topic ?? null,
    dir: d.dir === 'rtl' ? 'rtl' : 'ltr',
    title: d.titles?.normalized ?? String(d.title).replace(/_/g, ' '),
    description: d.description ?? '',
    extract: d.extract,
    image: pickImage(d),
    url: d.content_urls?.desktop?.page ?? `https://${lang}.wikipedia.org/wiki/${encodeURIComponent(d.title)}`,
    fetchedAt: Date.now(),
  };
}

const isNetworkError = (err) => err.name === 'TimeoutError' || /ERR_INTERNET|ERR_NAME|ERR_NETWORK|ERR_CONNECTION/.test(String(err));

// ---------- fully random ----------
// Some wikis (e.g. Persian) are mostly short stubs: prefer a longer article, but if none
// turns up within MAX_TRIES, show the longest one seen rather than failing.
async function randomAny(lang) {
  let best = null;
  let lastErr;
  for (let i = 0; i < MAX_TRIES; i++) {
    try {
      const d = await get(`https://${lang}.wikipedia.org/api/rest_v1/page/random/summary`);
      if (d.type !== 'standard' || !d.extract) continue;
      if (d.extract.length >= MIN_EXTRACT) return normalize(d, lang);
      if (!best || d.extract.length > best.extract.length) best = d;
    } catch (err) {
      lastErr = err;
      if (isNetworkError(err)) break;
    }
  }
  if (best) return normalize(best, lang);
  throw lastErr ?? new WikiError('NONE', 'No suitable article found');
}

// ---------- random within a topic ----------
// 1. The topic is resolved to Wikipedia's own article name through redirects
//    (e.g. Persian "نجوم" -> "اخترشناسی"), which is the word its categories actually use.
// 2. Search also ranks articles that merely mention a word, so we only keep articles whose title
//    or categories contain the topic (e.g. "Programming languages" for "programming"). If that
//    finds too little on the first page, we fall back to the top few search results.
// For each (lang, topic) we keep a shuffled pool of such titles, fetched from random pages of
// the top TOPIC_DEPTH results, and remember what was shown to avoid repeats.
const LOOSE_TOP = 15;     // fallback: trust the first N results when categories don't match
const MIN_MATCHES = 5;    // on-topic hits needed on the first page to use category matching
const pools = new Map();

function shuffle(a) {
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

// Loose comparison: ignore case, spaces, ZWNJ, dashes and Arabic/Persian letter variants.
const fold = (s) => String(s).toLowerCase()
  .replace(/[‌‍\s_\-–—()]+/g, '')
  .replace(/ي/g, 'ی').replace(/ك/g, 'ک').replace(/ة/g, 'ه');

// Languages where the main word of a phrase comes first ("تاریخ ایران", "Histoire de l'Iran");
// elsewhere it comes last ("Computer programming").
const HEAD_FIRST = new Set(['fa', 'ar', 'arz', 'ur', 'ps', 'ckb', 'azb', 'mzn', 'glk', 'he',
  'fr', 'es', 'it', 'pt', 'ro', 'ca', 'gl', 'id', 'ms', 'vi', 'th']);

// A phrase matches text if the whole phrase, all of its words, or its main word appear in it.
function phraseTest(phrase, lang) {
  const words = phrase.split(/\s+/).map(fold).filter((w) => w.length >= 3);
  const whole = fold(phrase);
  const head = words.length > 1 ? words[HEAD_FIRST.has(lang) ? 0 : words.length - 1] : null;
  return (t) => t.includes(whole) ||
    (words.length > 1 && words.every((w) => t.includes(w))) ||
    (head && head.length >= 4 && t.includes(head));
}

function topicMatcher(lang, topic, canonical) {
  const base = canonical.replace(/\s*\([^)]*\)\s*$/, ''); // drop "(disambiguator)"
  const tests = [...new Set([topic, base])].map((p) => phraseTest(p, lang));
  return (text) => {
    const t = fold(text);
    return tests.some((test) => test(t));
  };
}

// The article title a topic redirects to, or the topic itself if there is no such article.
async function resolveTopic(lang, topic) {
  try {
    const params = new URLSearchParams({
      action: 'query', format: 'json', formatversion: '2', redirects: '1', titles: topic,
    });
    const d = await get(`https://${lang}.wikipedia.org/w/api.php?${params}`);
    const page = d.query?.pages?.[0];
    return page && !page.missing && !page.invalid ? page.title : topic;
  } catch (err) {
    if (isNetworkError(err)) throw err;
    return topic;
  }
}

function poolFor(lang, topic) {
  const key = `${lang}\n${topic}`;
  if (!pools.has(key)) {
    pools.set(key, {
      depth: TOPIC_DEPTH, // shrinks once we learn how many results there are
      offsets: [],
      dead: new Set(),    // result pages with nothing on-topic; not fetched again
      titles: [],
      seen: new Set(),
      cycles: 0,
      freshThisCycle: 0,
      query: null,        // search text, resolved on first use
      matches: null,
      loose: null,        // decided after the first page
    });
  }
  return pools.get(key);
}

// One page of search results with each article's (visible) categories.
async function searchPage(lang, query, offset) {
  const base = {
    action: 'query', format: 'json', formatversion: '2',
    generator: 'search', gsrsearch: query, gsrnamespace: '0',
    gsrlimit: String(PAGE), gsroffset: String(offset),
    prop: 'categories', cllimit: 'max', clshow: '!hidden',
  };
  const items = new Map();
  let more = false;
  let cont = {};
  for (let i = 0; i < 4; i++) { // follow category continuation
    const d = await get(`https://${lang}.wikipedia.org/w/api.php?${new URLSearchParams({ ...base, ...cont })}`);
    if (d.error) throw new WikiError('SEARCH', d.error.info ?? d.error.code);
    for (const p of d.query?.pages ?? []) {
      const it = items.get(p.pageid) ?? { title: p.title, index: p.index ?? 0, cats: [] };
      for (const c of p.categories ?? []) it.cats.push(c.title.replace(/^[^:]+:/, ''));
      items.set(p.pageid, it);
    }
    more = more || Boolean(d.continue?.gsroffset);
    if (!d.continue?.clcontinue) break;
    cont = { clcontinue: d.continue.clcontinue, continue: d.continue.continue };
  }
  const list = [...items.values()].sort((a, b) => a.index - b.index);
  list.forEach((it, i) => { it.rank = offset + i; });
  return { list, more };
}

async function nextTitle(lang, topic) {
  const pool = poolFor(lang, topic);
  if (!pool.query) {
    const canonical = await resolveTopic(lang, topic);
    pool.query = canonical;
    pool.matches = topicMatcher(lang, topic, canonical);
  }
  for (let fetches = 0; pool.titles.length === 0; fetches++) {
    if (fetches >= 6) throw new WikiError('NONE', `No new results for ${topic}`);
    if (pool.offsets.length === 0) {
      // Start a new pass over the result pages. If the last pass found nothing new, we've
      // shown everything: forget what was seen and start over.
      if (pool.cycles > 0 && pool.freshThisCycle === 0) pool.seen.clear();
      pool.cycles++;
      pool.freshThisCycle = 0;
      const all = [];
      for (let o = 0; o < pool.depth; o += PAGE) if (!pool.dead.has(o)) all.push(o);
      const rest = shuffle(all.filter((o) => o !== 0));
      pool.offsets = all.includes(0) && pool.cycles === 1 ? [...rest, 0] : shuffle(all); // most relevant page first
    }
    const offset = pool.offsets.pop();
    const { list, more } = await searchPage(lang, pool.query, offset);
    if (offset === 0 && list.length === 0) throw new WikiError('NO_RESULTS', topic);
    if (!more) pool.depth = Math.min(pool.depth, offset + PAGE);

    const isMatch = (it) => pool.matches(it.title) || it.cats.some(pool.matches);
    if (pool.loose === null && offset === 0) pool.loose = list.filter(isMatch).length < MIN_MATCHES;
    const onTopic = list.filter((it) => isMatch(it) || (pool.loose && it.rank < LOOSE_TOP));
    if (onTopic.length === 0) pool.dead.add(offset);
    const fresh = onTopic.map((it) => it.title).filter((t) => !pool.seen.has(t));
    pool.freshThisCycle += fresh.length;
    pool.titles = shuffle(fresh);
  }
  const title = pool.titles.pop();
  pool.seen.add(title);
  return title;
}

// One article from one topic.
async function randomInTopic(lang, topic) {
  let best = null;
  for (let i = 0; i < MAX_TRIES; i++) {
    const title = await nextTitle(lang, topic);
    const d = await get(`https://${lang}.wikipedia.org/api/rest_v1/page/summary/${encodeURIComponent(title.replace(/ /g, '_'))}`);
    if (d.type !== 'standard' || !d.extract) continue;
    if (d.extract.length >= MIN_EXTRACT_TOPIC) return normalize(d, lang, topic);
    if (!best || d.extract.length > best.extract.length) best = d;
  }
  if (best) return normalize(best, lang, topic);
  throw new WikiError('NONE', `No suitable article for ${topic}`);
}

// Each topic gets an equal chance; a topic only gives way to another if it fails.
async function randomInTopics(lang, topics) {
  const empty = [];
  let lastErr;
  for (const topic of shuffle([...topics])) {
    try {
      return await randomInTopic(lang, topic);
    } catch (err) {
      lastErr = err;
      if (isNetworkError(err)) throw err;
      if (err.code === 'NO_RESULTS') empty.push(topic);
    }
  }
  if (empty.length === topics.length) throw new WikiError('NO_RESULTS', empty.join('، '));
  throw lastErr ?? new WikiError('NONE', 'No suitable article found');
}

async function random(lang, topics = []) {
  if (!LANG_RE.test(lang)) throw new WikiError('LANG', `Invalid language code: ${lang}`);
  const list = (Array.isArray(topics) ? topics : [])
    .map((t) => String(t).trim()).filter(Boolean).slice(0, 30);
  return list.length ? randomInTopics(lang, list) : randomAny(lang);
}

module.exports = { random, LANG_RE };
