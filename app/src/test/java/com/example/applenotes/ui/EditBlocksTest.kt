package com.example.applenotes.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditBlocksTest {
    @Test
    fun splitsTextAroundAttachmentsAndKeepsTrailingField() {
        val t = "Trip\n￼\nafter"
        val b = splitAroundAttachments(t)
        assertEquals(EditBlock.TextRun(0, 4), b[0])
        assertEquals(EditBlock.Obj(5, 4, 7, 0), b[1])
        assertEquals(EditBlock.TextRun(7, t.length), b[2])
        // Blocks tile the text exactly.
        var pos = 0
        for (x in b) when (x) {
            is EditBlock.TextRun -> { assertEquals(pos, x.start); pos = x.end }
            is EditBlock.Obj -> { assertEquals(pos, x.start); pos = x.end }
        }
        assertEquals(t.length, pos)
    }

    @Test
    fun drawingOnlyNoteGetsGluedEmptyFieldAfterIt() {
        val b = splitAroundAttachments("￼")
        assertEquals(2, b.size)
        val last = b.last() as EditBlock.TextRun
        assertEquals(1, last.start); assertEquals(1, last.end); assertEquals("\n", last.glue)
    }

    @Test
    fun consecutiveAttachmentsHaveIncreasingOrdinals() {
        val b = splitAroundAttachments("￼\n￼\n")
        val objs = b.filterIsInstance<EditBlock.Obj>()
        assertEquals(listOf(0, 1), objs.map { it.ordinal })
        assertTrue(b.last() is EditBlock.TextRun)
    }
}
