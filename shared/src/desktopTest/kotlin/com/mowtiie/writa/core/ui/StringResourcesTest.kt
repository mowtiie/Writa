package com.mowtiie.writa.core.ui

import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_item_with_count
import com.mowtiie.writa.shared.generated.resources.error_server_unreachable
import com.mowtiie.writa.shared.generated.resources.settings_security
import com.mowtiie.writa.shared.generated.resources.tags_empty_search
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The app's text moved from Android's strings.xml, which escapes quotes, to Compose resources, which don't. These
 * strings read back exactly as Android showed them. Desktop only: on Android, Compose resources need the app's
 * context, which the device tests cover.
 */
class StringResourcesTest {
    @Test
    fun apostrophesQuotesAndEntitiesReadBackAsBefore() =
        runBlocking {
            assertEquals(
                "Can't reach the server, check your connection.",
                getString(Res.string.error_server_unreachable),
            )
            assertEquals("Security & privacy", getString(Res.string.settings_security))
            assertEquals("No tags match \"milk\"", getString(Res.string.tags_empty_search, "milk"))
        }

    @Test
    fun pluralsPickTheFormForTheCount() =
        runBlocking {
            assertEquals("Notes, 1 note", getPluralString(Res.plurals.drawer_item_with_count, 1, "Notes", 1))
            assertEquals("Notes, 8 notes", getPluralString(Res.plurals.drawer_item_with_count, 8, "Notes", 8))
        }
}
