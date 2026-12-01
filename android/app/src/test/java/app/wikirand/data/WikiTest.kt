package app.wikirand.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WikiTest {
    @Test fun foldIgnoresCaseSpacesZwnjAndLetterVariants() {
        assertEquals("برنامهنویسی", Wiki.fold("برنامه‌نویسی"))
        assertEquals("computerprogramming", Wiki.fold("Computer_Programming"))
        assertEquals(Wiki.fold("تاریخ ایران"), Wiki.fold("تاريخ ايران"))
    }

    @Test fun phraseMatchesHeadWordByLanguage() {
        // English: the main word is last.
        val en = Wiki.phraseTest("Computer programming", "en")
        assertTrue(en(Wiki.fold("Programming languages")))
        assertFalse(en(Wiki.fold("Computer hardware")))
        // Persian: the main word is first.
        val fa = Wiki.phraseTest("تاریخ ایران", "fa")
        assertTrue(fa(Wiki.fold("تاریخ معاصر")))
    }

    @Test fun topicMatcherUsesCanonicalTitleWithoutDisambiguator() {
        val m = Wiki.topicMatcher("fa", "نجوم", "اخترشناسی (علم)")
        assertTrue(m("تاریخ اخترشناسی"))
        assertTrue(m("نجوم رصدی"))
        assertFalse(m("فیزیک"))
    }

    @Test fun pickImagePrefersSmallOriginalElseResizedThumbnail() {
        val small = JSONObject("""{"originalimage":{"source":"https://u/a.png","width":500},"thumbnail":{"source":"https://u/thumb/a.png/320px-a.png"}}""")
        assertEquals("https://u/a.png", Wiki.pickImage(small))
        val big = JSONObject("""{"originalimage":{"source":"https://u/a.jpg","width":4000},"thumbnail":{"source":"https://u/thumb/a.jpg/320px-a.jpg"}}""")
        assertEquals("https://u/thumb/a.jpg/640px-a.jpg", Wiki.pickImage(big))
        assertNull(Wiki.pickImage(JSONObject("{}")))
    }

    @Test fun normalizeReadsSummary() {
        val d = JSONObject(
            """{"pageid":42,"title":"A_B","titles":{"normalized":"A B"},"dir":"rtl","description":"d","extract":"e",
               "content_urls":{"mobile":{"page":"https://fa.m.wikipedia.org/wiki/A_B"}}}""",
        )
        val a = Wiki.normalize(d, "fa", "t")
        assertEquals("fa:42", a.id)
        assertEquals("A B", a.title)
        assertTrue(a.rtl)
        assertEquals("t", a.topic)
        assertEquals("https://fa.m.wikipedia.org/wiki/A_B", a.url)
    }

    @Test fun settingsSanitizeAndRoundTrip() {
        val s = Settings(lang = "BAD!", intervalMin = 0, theme = "x", widgetIntervalMin = 1,
            topics = mapOf("en" to listOf(" a ", "a", ""), "??" to listOf("x"))).sanitized()
        assertEquals("fa", s.lang)
        assertEquals(1, s.intervalMin)
        assertEquals("auto", s.theme)
        assertEquals(15, s.widgetIntervalMin)
        assertEquals(mapOf("en" to listOf("a")), s.topics)
        assertEquals(s, Settings.fromJson(s.toJson()))
    }

    @Test fun articleJsonRoundTrip() {
        val a = Article("en:1", "en", null, false, "T", "D", "E", null, "https://x", 5)
        assertEquals(a, Article.fromJson(a.toJson()))
    }
}
