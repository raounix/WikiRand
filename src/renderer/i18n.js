'use strict';
/* exported I18N, LANGUAGES, RTL_LANGS, SUGGESTED_TOPICS */

const LANGUAGES = [
  ['fa', 'فارسی'], ['en', 'English'], ['ar', 'العربية'], ['de', 'Deutsch'],
  ['fr', 'Français'], ['es', 'Español'], ['it', 'Italiano'], ['tr', 'Türkçe'],
  ['ru', 'Русский'], ['ja', '日本語'], ['zh', '中文'], ['pt', 'Português'],
  ['nl', 'Nederlands'], ['simple', 'Simple English'],
];

const RTL_LANGS = new Set(['fa', 'ar', 'he', 'ur', 'ps', 'ckb', 'arz', 'azb', 'mzn', 'glk', 'yi']);

// Quick-add topic ideas, written in that Wikipedia's language.
const SUGGESTED_TOPICS = {
  fa: ['برنامه‌نویسی', 'هوش مصنوعی', 'ستاره‌شناسی', 'تاریخ ایران', 'فلسفه', 'ریاضیات', 'زیست‌شناسی', 'ادبیات فارسی'],
  en: ['Computer programming', 'Artificial intelligence', 'Astronomy', 'History', 'Philosophy', 'Mathematics', 'Biology', 'Physics'],
  simple: ['Computer programming', 'Space', 'History', 'Animals', 'Science'],
};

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
    topicsOnly: 'فقط از موضوعات من', add: 'افزودن', topicPlaceholder: 'موضوع، مثلاً برنامه‌نویسی',
    topicsHint: 'هر کلمه یا عبارتی بنویسید؛ از میان مرتبط‌ترین مقاله‌هایش یکی تصادفی انتخاب می‌شود. با چند موضوع، هر بار یکی از آن‌ها انتخاب می‌شود. موضوع را به زبان ویکی‌پدیای انتخاب‌شده بنویسید.',
    noTopics: 'موضوعی اضافه نشده؛ مطالب از کل ویکی‌پدیا انتخاب می‌شوند.',
    noResults: 'برای «{t}» مطلبی پیدا نشد', remove: 'حذف «{t}»', topicCount: '{n} موضوع', topicTip: 'مطلب از موضوع «{t}»',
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
    topicsOnly: 'Only from my topics', add: 'Add', topicPlaceholder: 'Topic, e.g. Computer programming',
    topicsHint: 'Type any word or phrase; a random article is picked from its most relevant results. With several topics, one is chosen each time. Write topics in the selected Wikipedia language.',
    noTopics: 'No topics yet; articles come from all of Wikipedia.',
    noResults: 'Nothing found for “{t}”', remove: 'Remove “{t}”', topicCount: '{n} topics', topicTip: 'From topic “{t}”',
  },
};
