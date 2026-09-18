package com.agasthiyar.guard.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowserBlockPolicyTest {
    @Test
    fun `matches a bare domain as shown in a collapsed address bar`() {
        assertEquals("com.instagram.android", BrowserBlockPolicy.matchDomain("instagram.com"))
    }

    @Test
    fun `matches a full url as shown while editing the address bar`() {
        assertEquals(
            "com.instagram.android",
            BrowserBlockPolicy.matchDomain("https://www.instagram.com/direct/inbox/"),
        )
    }

    @Test
    fun `matches every tracked domain`() {
        assertEquals("com.google.android.youtube", BrowserBlockPolicy.matchDomain("m.youtube.com/watch?v=abc"))
        assertEquals("com.google.android.youtube", BrowserBlockPolicy.matchDomain("youtu.be/abc"))
        assertEquals("com.zhiliaoapp.musically", BrowserBlockPolicy.matchDomain("tiktok.com"))
        assertEquals("com.twitter.android", BrowserBlockPolicy.matchDomain("twitter.com"))
        assertEquals("com.twitter.android", BrowserBlockPolicy.matchDomain("x.com"))
        assertEquals("com.reddit.frontpage", BrowserBlockPolicy.matchDomain("reddit.com"))
        assertEquals("com.snapchat.android", BrowserBlockPolicy.matchDomain("snapchat.com"))
    }

    @Test
    fun `no match for an unrelated site`() {
        assertNull(BrowserBlockPolicy.matchDomain("wikipedia.org"))
    }

    @Test
    fun `no match for a second unrelated site`() {
        assertNull(BrowserBlockPolicy.matchDomain("facebook.com"))
    }
}
