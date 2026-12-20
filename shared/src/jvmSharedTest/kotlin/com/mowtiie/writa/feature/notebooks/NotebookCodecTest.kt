package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.security.FakeNoteCrypto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class NotebookCodecTest {
    private val codec = NotebookCodec(FakeNoteCrypto(), Json)

    @Test
    fun aNotebookSurvivesTheRoundTripWithItsNameOutOfSight() {
        val notebook = Notebook("n1", "Work", "n0", "2026-12-01T10:00:00Z", null, dirty = true)
        val row = codec.encode(notebook)
        assertFalse("Work" == row.payload)
        assertEquals("n0", row.parentId)
        assertEquals(notebook, codec.decode(row))
    }

    @Test
    fun aDescriptionTravelsWithTheNameAndAnOlderRowHasNone() {
        val notebook = Notebook("n1", "Work", null, "2026-12-01T10:00:00Z", null, description = "Clients and invoices")
        assertEquals(notebook, codec.decode(codec.encode(notebook)))

        // A row written before descriptions existed holds only the name.
        val older =
            codec
                .encode(
                    notebook,
                ).copy(payload = FakeNoteCrypto().encrypt("notebook:n1", """{"name":"Work"}"""))
        assertEquals("", codec.decode(older)?.description)
    }

    @Test
    fun aTagSurvivesTheRoundTrip() {
        val tag = TagRecord("t1", "ideas", "2026-12-01T10:00:00Z", null)
        assertEquals(tag, codec.decode(codec.encode(tag)))
    }

    @Test
    fun aNameMovedToAnotherRowCannotBeRead() {
        val row = codec.encode(Notebook("n1", "Work", null, "2026-12-01T10:00:00Z", null))
        assertNull(codec.decode(row.copy(id = "n2")))
    }

    @Test
    fun aNotebookRowIsNotReadAsATag() {
        val row = codec.encode(Notebook("x", "Work", null, "2026-12-01T10:00:00Z", null))
        val asTag =
            com.mowtiie.writa.core.database
                .TagEntity("x", row.createdAt, null, null, row.payload)
        assertNull(codec.decode(asTag))
    }
}
