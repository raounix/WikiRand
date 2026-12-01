package app.wikirand.data

val LANGUAGES = listOf(
    "fa" to "فارسی", "en" to "English", "ar" to "العربية", "de" to "Deutsch",
    "fr" to "Français", "es" to "Español", "it" to "Italiano", "tr" to "Türkçe",
    "ru" to "Русский", "ja" to "日本語", "zh" to "中文", "pt" to "Português",
    "nl" to "Nederlands", "simple" to "Simple English",
)

val RTL_LANGS = setOf("fa", "ar", "he", "ur", "ps", "ckb", "arz", "azb", "mzn", "glk", "yi")

// Quick-add topic ideas, written in that Wikipedia's language.
val SUGGESTED_TOPICS = mapOf(
    "fa" to listOf("برنامه‌نویسی", "هوش مصنوعی", "ستاره‌شناسی", "تاریخ ایران", "فلسفه", "ریاضیات", "زیست‌شناسی", "ادبیات فارسی"),
    "en" to listOf("Computer programming", "Artificial intelligence", "Astronomy", "History", "Philosophy", "Mathematics", "Biology", "Physics"),
    "simple" to listOf("Computer programming", "Space", "History", "Animals", "Science"),
)

/** UI strings. The interface is Persian when the Wikipedia language is Persian, English otherwise. */
class Strings(val fa: Boolean) {
    private fun s(fa: String, en: String) = if (this.fa) fa else en
    fun digits(x: String) = if (fa) x.map { if (it in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[it - '0'] else it }.joinToString("") else x

    val appName = "WikiRand"
    val pause = s("توقف تعویض خودکار", "Pause auto-refresh")
    val resume = s("ادامهٔ تعویض خودکار", "Resume auto-refresh")
    val settings = s("تنظیمات", "Settings")
    val prev = s("مطلب قبلی", "Previous article")
    val next = s("مطلب تصادفی بعدی", "Next random article")
    val share = s("اشتراک‌گذاری", "Share")
    val copied = s("لینک کپی شد", "Link copied")
    val open = s("ادامه در ویکی‌پدیا", "Read on Wikipedia")
    fun nextIn(t: String) = s("مطلب بعدی تا $t", "Next in $t")
    val paused = s("متوقف", "Paused")
    val manual = s("تعویض خودکار خاموش است", "Auto-refresh is off")
    val error = s("نتوانستم مطلبی دریافت کنم. اتصال اینترنت را بررسی کنید.", "Couldn't fetch an article. Check your internet connection.")
    val errorTitle = s("اتصال برقرار نشد", "No connection")
    val retry = s("تلاش دوباره", "Try again")
    val offline = s("دریافت مطلب جدید ناموفق بود؛ یک دقیقهٔ دیگر دوباره تلاش می‌کنم", "Fetching a new article failed; retrying in a minute")
    val lang = s("زبان ویکی‌پدیا", "Wikipedia language")
    val langCustom = s("کد زبان دیگر، مثلاً ku", "Other language code, e.g. ku")
    val interval = s("هر چند وقت یک مطلب", "New article every")
    val autoAdvance = s("تعویض خودکار مطلب", "Auto-refresh articles")
    val autoAdvanceHint = s("وقتی برنامه باز است، هر چند دقیقه مطلب تازه‌ای نشان می‌دهد", "Shows a fresh article on a timer while the app is open")
    val showImage = s("نمایش تصویر", "Show images")
    val theme = s("پوسته", "Theme")
    val themeAuto = s("خودکار", "Auto")
    val themeLight = s("روشن", "Light")
    val themeDark = s("تیره", "Dark")
    val appearance = s("ظاهر", "Appearance")
    val reading = s("مطالعه", "Reading")
    val topics = s("موضوعات", "Topics")
    val widget = s("ویجت صفحهٔ اصلی", "Home screen widget")
    val widgetInterval = s("به‌روزرسانی ویجت", "Widget refresh")
    val widgetHint = s("ویجت WikiRand را از صفحهٔ اصلی گوشی اضافه کنید. اندروید حداقل هر ۱۵ دقیقه اجازهٔ به‌روزرسانی می‌دهد.", "Add the WikiRand widget from your home screen. Android refreshes widgets at most every 15 minutes.")
    val minutes = s("دقیقه", "min")
    val min = s("د", "m")
    val h = s("س", "h")
    val topicsOnly = s("فقط از موضوعات من", "Only from my topics")
    val add = s("افزودن", "Add")
    val topicPlaceholder = s("موضوع، مثلاً برنامه‌نویسی", "Topic, e.g. Computer programming")
    val topicsHint = s(
        "هر کلمه یا عبارتی بنویسید؛ از میان مرتبط‌ترین مقاله‌هایش یکی تصادفی انتخاب می‌شود. با چند موضوع، هر بار یکی از آن‌ها انتخاب می‌شود. موضوع را به زبان ویکی‌پدیای انتخاب‌شده بنویسید.",
        "Type any word or phrase; a random article is picked from its most relevant results. With several topics, one is chosen each time. Write topics in the selected Wikipedia language.",
    )
    val noTopics = s("موضوعی اضافه نشده؛ مطالب از کل ویکی‌پدیا انتخاب می‌شوند.", "No topics yet; articles come from all of Wikipedia.")
    val suggestions = s("پیشنهادها", "Suggestions")
    fun noResults(t: String) = s("برای «$t» مطلبی پیدا نشد", "Nothing found for “$t”")
    fun remove(t: String) = s("حذف «$t»", "Remove “$t”")
    fun topicCount(n: Int) = digits(s("$n موضوع", "$n topics"))
    val saved = s("ذخیره‌شده‌ها", "Saved")
    val save = s("ذخیره", "Save")
    val unsave = s("حذف از ذخیره‌شده‌ها", "Remove from saved")
    val savedToast = s("ذخیره شد", "Saved")
    val unsavedToast = s("از ذخیره‌شده‌ها حذف شد", "Removed from saved")
    val savedEmptyTitle = s("هنوز چیزی ذخیره نکرده‌اید", "Nothing saved yet")
    val savedEmpty = s("روی نشانک زیر هر مطلب بزنید تا این‌جا بماند.", "Tap the bookmark under an article to keep it here.")
    val back = s("بازگشت", "Back")
    val done = s("تمام", "Done")
    val swipeHint = s("برای مطلب بعدی به چپ و برای قبلی به راست بکشید", "Swipe for the next or previous article")
    val about = s("درباره", "About")
    val aboutText = s("خلاصهٔ مطالب از ویکی‌پدیا، تحت مجوز CC BY-SA.", "Article summaries from Wikipedia, under CC BY-SA.")
    val widgetEmpty = s("برای دریافت مطلب بزنید", "Tap to load an article")
    fun every(m: Int) = digits(if (m >= 60 && m % 60 == 0) s("${m / 60} ساعت", "${m / 60} h") else s("$m دقیقه", "$m min"))
    fun short(m: Int) = digits(if (m >= 60) "${m / 60}$h" else "$m$min")
}
