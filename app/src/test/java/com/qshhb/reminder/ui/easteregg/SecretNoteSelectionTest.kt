package com.qshhb.reminder.ui.easteregg

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecretNoteSelectionTest {
    @Test
    fun `each round visits every note without repeating at round boundaries`() {
        val ids = listOf("first", "second", "third", "fourth")
        val random = Random(42)
        var seen = emptySet<String>()
        var previousId: String? = null

        repeat(8) {
            val round = mutableListOf<String>()
            repeat(ids.size) {
                val selection = requireNotNull(selectNextSecretNote(ids, seen, previousId, random))
                assertNotEquals(previousId, selection.noteId)
                round += selection.noteId
                seen = selection.seenIds
                previousId = selection.noteId
            }
            assertEquals(ids.size, round.distinct().size)
            assertEquals(ids.toSet(), round.toSet())
        }
    }

    @Test
    fun `saved reading progress can continue with a new random source`() {
        val ids = listOf("first", "second", "third")
        val first = requireNotNull(selectNextSecretNote(ids, emptySet(), null, Random(1)))
        val second = requireNotNull(selectNextSecretNote(ids, first.seenIds, first.noteId, Random(2)))
        val afterRestart = requireNotNull(
            selectNextSecretNote(ids, second.seenIds, second.noteId, Random(3))
        )

        assertEquals(ids.toSet() - second.seenIds, setOf(afterRestart.noteId))
        assertEquals(ids.toSet(), afterRestart.seenIds)
    }

    @Test
    fun `updated content drops deleted ids and visits newly added notes`() {
        val selection = requireNotNull(
            selectNextSecretNote(
                noteIds = listOf("kept", "new"),
                seenIds = setOf("removed", "kept"),
                lastNoteId = "removed",
                random = Random(7)
            )
        )

        assertEquals("new", selection.noteId)
        assertEquals(setOf("kept", "new"), selection.seenIds)
    }

    @Test
    fun `one remaining note can be shown again after the round ends`() {
        val selection = requireNotNull(
            selectNextSecretNote(listOf("only"), setOf("only", "removed"), "only", Random(5))
        )

        assertEquals("only", selection.noteId)
        assertEquals(setOf("only"), selection.seenIds)
    }

    @Test
    fun `empty content has no selection`() {
        assertNull(selectNextSecretNote(emptyList(), setOf("removed"), "removed"))
    }

    @Test
    fun `built in notes have stable unique ids and displayable content`() {
        val notes = SecretNotes.entries
        assertEquals(notes.size, notes.map { it.id }.distinct().size)
        notes.forEach { note ->
            org.junit.Assert.assertTrue(note.id.isNotBlank())
            org.junit.Assert.assertTrue(note.title.isNotBlank())
            org.junit.Assert.assertTrue(note.body.isNotBlank())
        }
    }
}
