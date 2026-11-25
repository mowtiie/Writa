package com.mowtiie.writa.core.ui.markdown

import androidx.compose.ui.platform.UriHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeLinksTest {
    @Test
    fun webAndMailLinksAreAllowed() {
        listOf(
            "https://example.com",
            "http://example.com/path?q=1#x",
            "HTTPS://EXAMPLE.COM",
            "mailto:someone@example.com",
        ).forEach { assertTrue(it, SafeLinks.isAllowed(it)) }
    }

    @Test
    fun dangerousAndUnknownLinksAreBlocked() {
        listOf(
            "javascript:alert(1)",
            "JavaScript:alert(1)",
            "file:///data/data/com.mowtiie.writa/databases/notes.db",
            "content://com.android.contacts/contacts",
            "intent://scan/#Intent;scheme=zxing;end",
            "data:text/html,<script>alert(1)</script>",
            "tel:123",
            "market://details?id=x",
            "relative/path",
            "/absolute/path",
            "#anchor",
            "",
            ":nothing",
            "https:",
            "https://",
            "mailto:",
            " https://example.com",
            "java\tscript:alert(1)",
            "https://exa mple.com",
            "https://example.com\u0000",
            "ja​vascript:alert(1)",
        ).forEach { assertFalse("should block <$it>", SafeLinks.isAllowed(it)) }
    }

    @Test
    fun handlerPassesOnlyAllowedLinksToThePlatform() {
        val opened = mutableListOf<String>()
        val blocked = mutableListOf<String>()
        val handler =
            SafeUriHandler(
                delegate =
                    object : UriHandler {
                        override fun openUri(uri: String) {
                            opened += uri
                        }
                    },
                onBlocked = { blocked += it },
            )

        handler.openUri("https://example.com")
        handler.openUri("javascript:alert(1)")
        handler.openUri("file:///sdcard/x")

        assertEquals(listOf("https://example.com"), opened)
        assertEquals(listOf("javascript:alert(1)", "file:///sdcard/x"), blocked)
    }
}
