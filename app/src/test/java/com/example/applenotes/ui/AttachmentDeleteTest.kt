package com.example.applenotes.ui

import com.example.applenotes.proto.NoteAppender
import com.example.applenotes.proto.NoteBodyEditor
import com.example.applenotes.proto.NoteCreator
import org.junit.Assert.assertEquals
import org.junit.Test

class AttachmentDeleteTest {
    private val body = NoteBodyEditor.ParagraphStyle.BODY

    @Test
    fun removesAttachmentSpanAndKeepsLengthsAligned() {
        val text = "Trip\n￼\nafter"
        val spans = listOf(
            NoteBodyEditor.AttrSpan(length = 5, style = NoteBodyEditor.ParagraphStyle.TITLE),
            NoteBodyEditor.AttrSpan(length = 1, style = body, isAttachment = true, attachmentRecordName = "A1"),
            NoteBodyEditor.AttrSpan(length = 6, style = body),
        )
        val pos = text.indexOf('￼')
        val out = removeCharFromSpans(spans, pos)
        assertEquals(2, out.size)
        assertEquals(text.length - 1, out.sumOf { it.length })
        assertEquals(false, out.any { it.isAttachment })
    }

    @Test
    fun deletingMarkerSplicesCleanly() {
        val uuid = ByteArray(16) { it.toByte() }
        val b64 = NoteCreator.buildEmptyNoteB64(uuid, "Trip\n￼\nafter")
        val out = NoteAppender.setBodyBase64(b64, uuid, "Trip\n\nafter", 1_764_460_000L)
        assertEquals("Trip\n\nafter", NoteBodyEditor.readVisibleTextFromBase64(out))
    }
}
