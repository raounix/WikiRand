'use strict';
/* exported I18N, LANGUAGES, RTL_LANGS */

const LANGUAGES = [
  ['fa', 'فارسی'], ['en', 'English'], ['ar', 'العربية'], ['de', 'Deutsch'],
  ['fr', 'Français'], ['es', 'Español'], ['it', 'Italiano'], ['tr', 'Türkçe'],
  ['ru', 'Русский'], ['ja', '日本語'], ['zh', '中文'], ['pt', 'Português'],
  ['nl', 'Nederlands'], ['simple', 'Simple English'],
];

const RTL_LANGS = new Set(['fa', 'ar', 'he', 'ur', 'ps', 'ckb', 'arz', 'azb', 'mzn', 'glk', 'yi']);

const I18N = {
  fa: {
    pause: 'توقف تعویض خودکار', resume: 'ادامهٔ تعویض خودکار', pin: 'همیشه رو', settings: 'تنظیمات', hide: 'پنهان کردن (در سینی سیستم)',
    prev: 'مطلب قبلی', next: 'مطلب تصادفی بعدی', copy: 'کپی لینک', copied: 'لینک کپی شد',
    open: 'ادامه در ویکی‌پدیا',
    nextIn: 'مطلب بعدی تا {t}', paused: 'متوقف', hoverPaused: 'تا وقتی ماوس روی ویجت است صبر می‌کنم',
    error: 'نتوانستم مطلبی دریافت کنم. اتصال اینترنت را بررسی کنید.', retry: 'تلاش دوباره',
    offline: 'دریافت مطلب جدید ناموفق بود؛ یک دقیقهٔ دیگر دوباره تلاش می‌کنم',
    settingsTitle: 'تنظیمات', lang: 'زبان ویکی‌پدیا', interval: 'هر چند دقیقه یک مطلب', minutes: 'دقیقه',
    alwaysOnTop: 'همیشه روی پنجره‌ها', allWorkspaces: 'نمایش در همهٔ میزکارها', pauseOnHover: 'توقف وقتی ماوس روی ویجت است',
    showImage: 'نمایش تصویر', autostart: 'اجرا هنگام ورود به سیستم', theme: 'پوسته',
    themeAuto: 'خودکار', themeLight: 'روشن', themeDark: 'تیره', opacity: 'شفافیت', done: 'تمام',
    shortcuts: 'میان‌برها: Space مطلب بعدی · ← → جابه‌جایی · Enter باز کردن · P توقف',
    min: 'د', h: 'س',
  },
  en: {
    pause: 'Pause auto-refresh', resume: 'Resume auto-refresh', pin: 'Always on top', settings: 'Settings', hide: 'Hide to tray',
    prev: 'Previous article', next: 'Next random article', copy: 'Copy link', copied: 'Link copied',
    open: 'Read on Wikipedia',
    nextIn: 'Next in {t}', paused: 'Paused', hoverPaused: 'Waiting while you read',
    error: "Couldn't fetch an article. Check your internet connection.", retry: 'Try again',
    offline: 'Fetching a new article failed; retrying in a minute',
    settingsTitle: 'Settings', lang: 'Wikipedia language', interval: 'New article every', minutes: 'min',
    alwaysOnTop: 'Always on top', allWorkspaces: 'Show on all workspaces', pauseOnHover: 'Pause while hovering',
    showImage: 'Show image', autostart: 'Launch at login', theme: 'Theme',
    themeAuto: 'Auto', themeLight: 'Light', themeDark: 'Dark', opacity: 'Opacity', done: 'Done',
    shortcuts: 'Shortcuts: Space next · ← → history · Enter open · P pause',
    min: 'm', h: 'h',
  },
};
