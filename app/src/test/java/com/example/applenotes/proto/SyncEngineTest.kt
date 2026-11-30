package com.example.applenotes.proto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Offline checks of the write path that syncs to Apple Notes: everything we
 * send to CloudKit goes through NoteCreator / NoteAppender, so if these
 * protos are self-consistent and preserve what Mac wrote, the bytes on the
 * wire are right. (Whether Mac *accepts* them still needs a device test.)
 */
@OptIn(ExperimentalEncodingApi::class)
class SyncEngineTest {

    private val uuid = ByteArray(16) { (it * 7 + 3).toByte() }.also {
        it[6] = ((it[6].toInt() and 0x0F) or 0x40).toByte()
        it[8] = ((it[8].toInt() and 0x3F) or 0x80).toByte()
    }
    private val otherUuid = ByteArray(16) { (it * 13 + 1).toByte() }
    private val now = 1_764_460_000L

    // ---- CRDT invariant checker -------------------------------------------------

    private data class Sub(val replica: Long, val clock: Long, val length: Long, val tombstone: Boolean, val children: List<Int>)

    private fun topotext(b64: String): List<ProtobufWire.Field> {
        val proto = Gzip.decompress(Base64.decode(b64))
        val version = ProtobufWire.decode(proto).single { it.fieldNumber == 2 }
        val data = ProtobufWire.decode(version.payload).single { it.fieldNumber == 3 }
        return ProtobufWire.decode(data.payload)
    }

    private fun subs(b64: String): List<Sub> = topotext(b64).filter { it.fieldNumber == 3 }.map { f ->
        val fs = ProtobufWire.decode(f.payload)
        val cid = ProtobufWire.decode(fs.first { it.fieldNumber == 1 }.payload)
        Sub(
            replica = cid.firstOrNull { it.fieldNumber == 1 }?.let { ProtobufWire.decodeVarint(it) } ?: 0,
            clock = cid.firstOrNull { it.fieldNumber == 2 }?.let { ProtobufWire.decodeVarint(it) } ?: 0,
            length = fs.firstOrNull { it.fieldNumber == 2 }?.let { ProtobufWire.decodeVarint(it) } ?: 0,
            tombstone = fs.firstOrNull { it.fieldNumber == 4 }?.let { ProtobufWire.decodeVarint(it) != 0L } ?: false,
            children = fs.filter { it.fieldNumber == 5 }.map { ProtobufWire.decodeVarint(it).toInt() },
        )
    }

    private fun rawFlat(b64: String): String =
        topotext(b64).first { it.fieldNumber == 2 }.payload.decodeToString()

    /** Invariants Apple's clients rely on (see README "Invariants"). */
    private fun assertWellFormed(b64: String, expectedVisible: String) {
        val s = subs(b64)
        assertTrue("needs doc-start + sentinel", s.size >= 2)
        assertEquals("doc-start charID", 0L to 0L, s.first().replica to s.first().clock)
        assertEquals("doc-start length", 0L, s.first().length)
        assertEquals("sentinel last", 0L to 0xFFFFFFFFL, s.last().replica to s.last().clock)
        // child[0] chain visits every substring exactly once and ends at the sentinel.
        val seen = mutableSetOf<Int>()
        var cur = 0
        while (true) {
            assertTrue("cycle in substring chain at $cur", seen.add(cur))
            val next = s[cur].children.firstOrNull() ?: break
            assertTrue("child index $next out of range", next in s.indices)
            cur = next
        }
        assertEquals("chain must end at sentinel", s.lastIndex, cur)
        assertEquals("chain must reach every substring", s.size, seen.size)
        // No two substrings may claim the same (replica, clock) character IDs.
        val ids = mutableSetOf<Pair<Long, Long>>()
        for (x in s) for (k in 0 until x.length) {
            assertTrue("duplicate charID (${x.replica},${x.clock + k})", ids.add(x.replica to x.clock + k))
        }
        // Flat string = live chars only.
        assertEquals(s.filter { !it.tombstone }.sumOf { it.length }.toInt(), rawFlat(b64).length)
        assertEquals(expectedVisible, NoteBodyEditor.readVisibleTextFromBase64(b64))
    }

    // ---- Create / append / splice ------------------------------------------------

    @Test
    fun createdNoteIsWellFormed() {
        val b64 = NoteCreator.buildEmptyNoteB64(uuid, "Shopping\nmilk\neggs")
        assertEquals(NoteProtoKind.NOTE_STORE_PROTO, NoteBodyEditor.probeBase64(b64))
        assertWellFormed(b64, "Shopping\nmilk\neggs")
    }

    @Test
    fun appendThenMidEditThenDeleteStayConsistent() {
        var b64 = NoteCreator.buildEmptyNoteB64(uuid, "Plan\nfirst line")
        b64 = NoteAppender.appendBase64(b64, uuid, "\nsecond line", now)
        assertWellFormed(b64, "Plan\nfirst line\nsecond line")

        b64 = NoteAppender.setBodyBase64(b64, uuid, "Plan\nfirst EDITED line\nsecond line", now + 1)
        assertWellFormed(b64, "Plan\nfirst EDITED line\nsecond line")

        b64 = NoteAppender.setBodyBase64(b64, uuid, "Plan\nsecond line", now + 2)
        assertWellFormed(b64, "Plan\nsecond line")

        b64 = NoteAppender.setBodyBase64(b64, uuid, "New title\nPlan\nsecond line!", now + 3)
        assertWellFormed(b64, "New title\nPlan\nsecond line!")
    }

    @Test
    fun editByASecondReplicaPromotesItToSlotOne() {
        var b64 = NoteCreator.buildEmptyNoteB64(otherUuid, "From Mac\nhello")
        b64 = NoteAppender.setBodyBase64(b64, uuid, "From Mac\nhello from Android", now)
        assertWellFormed(b64, "From Mac\nhello from Android")
        // Our UUID must now be the first VectorTimestamp clock (slot 1), like iCloud.com.
        val vt = ProtobufWire.decode(topotext(b64).first { it.fieldNumber == 4 }.payload)
        val firstClock = ProtobufWire.decode(vt.first { it.fieldNumber == 1 }.payload)
        assertTrue(firstClock.first { it.fieldNumber == 1 }.payload.contentEquals(uuid))
        assertEquals(2, vt.count { it.fieldNumber == 1 })
    }

    @Test
    fun unicodeAndEmojiSurviveSplice() {
        var b64 = NoteCreator.buildEmptyNoteB64(uuid, "Café ☕️\nnaïve 👩‍💻 text")
        b64 = NoteAppender.setBodyBase64(b64, uuid, "Café ☕️\nnaïve 👩‍💻 text — edited", now)
        assertWellFormed(b64, "Café ☕️\nnaïve 👩‍💻 text — edited")
    }

    @Test
    fun cjkNoteIsEditable() {
        val text = "购物清单\n牛奶、鸡蛋、面包\n日本語のメモ\n한국어 메모"
        var b64 = NoteCreator.buildEmptyNoteB64(otherUuid, text)
        assertEquals(NoteProtoKind.NOTE_STORE_PROTO, NoteBodyEditor.probeBase64(b64))
        b64 = NoteAppender.setBodyBase64(b64, uuid, text.replace("面包", "面包和咖啡"), now)
        assertWellFormed(b64, text.replace("面包", "面包和咖啡"))
    }

    // ---- Soft line breaks (U+2028 / U+2029) -------------------------------------

    @Test
    fun softLineBreaksArePreservedWhenEditingElsewhere() {
        val original = "Groceries\nmilk whole, not skim\nbread sourdough\nend"
        val b64 = NoteCreator.buildEmptyNoteB64(otherUuid, original)
        // The UI sees soft breaks as '\n'.
        val visible = NoteBodyEditor.readVisibleTextFromBase64(b64)!!
        assertEquals(original.replace(' ', '\n').replace(' ', '\n'), visible)

        val edited = visible.replace("end", "the end")
        val out = NoteAppender.setBodyBase64(b64, uuid, edited, now)
        val flat = rawFlat(out)
        assertTrue("U+2028 lost: $flat", flat.contains("milk whole"))
        assertTrue("U+2029 lost: $flat", flat.contains("bread sourdough"))
        assertEquals(edited, NoteBodyEditor.readVisibleTextFromBase64(out))
        // Only the edit region may be tombstoned; the soft-break text stays live.
        val tombstoned = subs(out).filter { it.tombstone }.sumOf { it.length }
        assertTrue("too much tombstoned ($tombstoned chars)", tombstoned <= 3)
        assertWellFormed(out, edited)
    }

    @Test
    fun checkboxToggleOnNoteWithSoftBreaksDoesNotTouchText() {
        val original = "To do\nbuy milk (oat)\ncall mom"
        val b64 = NoteCreator.buildEmptyNoteB64(otherUuid, original)
        val visible = NoteBodyEditor.readVisibleTextFromBase64(b64)!!
        val spans = listOf(
            NoteBodyEditor.AttrSpan(length = 6, style = NoteBodyEditor.ParagraphStyle.TITLE),
            NoteBodyEditor.AttrSpan(length = visible.length - 6, style = NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST),
        )
        val out = NoteAppender.setBodyBase64(b64, uuid, visible, now, spans)
        assertEquals("text must be untouched by a format-only save", rawFlat(b64), rawFlat(out))
        assertFalse(subs(out).any { it.tombstone })
    }

    // ---- Conflict merge ----------------------------------------------------------

    @Test
    fun mergeKeepsBothNonOverlappingEdits() {
        val base = "Title\nline one\nline two\nline three"
        val mine = "Title\nline one (android)\nline two\nline three"
        val theirs = "Title\nline one\nline two\nline three (mac)"
        assertEquals("Title\nline one (android)\nline two\nline three (mac)", TextMerge.merge3(base, mine, theirs))
        assertEquals("Title\nline one (android)\nline two\nline three (mac)", TextMerge.merge3(base, theirs, mine))
    }

    @Test
    fun mergeRefusesOverlappingEdits() {
        val base = "Title\nshared line"
        assertNull(TextMerge.merge3(base, "Title\nshared line A", "Title\nshared line B"))
        // Both inserting at the very same spot is ambiguous too.
        assertNull(TextMerge.merge3("ab", "aXb", "aYb"))
    }

    @Test
    fun mergeTrivialCases() {
        assertEquals("x", TextMerge.merge3("base", "x", "base"))     // only we changed
        assertEquals("y", TextMerge.merge3("base", "base", "y"))     // only they changed
        assertEquals("same", TextMerge.merge3("base", "same", "same"))
    }

    @Test
    fun mergedTextSplicesOntoTheirVersion() {
        val base = "Notes\nalpha\nbeta"
        val theirsB64 = NoteCreator.buildEmptyNoteB64(otherUuid, "Notes\nalpha\nbeta\ngamma (mac)")
        val theirs = NoteBodyEditor.readVisibleTextFromBase64(theirsB64)!!
        val merged = TextMerge.merge3(base, "Notes\nALPHA\nbeta", theirs)
        assertNotNull(merged)
        val out = NoteAppender.setBodyBase64(theirsB64, uuid, merged!!, now)
        assertWellFormed(out, "Notes\nALPHA\nbeta\ngamma (mac)")
    }
}
