package com.example.applenotes.e2e

import com.example.applenotes.auth.CookieStore
import com.example.applenotes.proto.NoteAppender
import com.example.applenotes.proto.NoteBodyEditor
import com.example.applenotes.proto.NoteCreator
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.content.ByteArrayContent
import io.ktor.content.TextContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import javax.imageio.ImageIO

/**
 * In-memory stand-in for the parts of iCloud the app talks to:
 *   setup.icloud.com /validate, CloudKit records/query, records/lookup,
 *   records/modify (create / update with change-tag oplock / forceDelete),
 *   changes/zone (sync tokens), and asset downloads.
 *
 * Record shapes mirror what was observed on the real service (Dec 2026):
 * Recently Deleted = Folder/Folders → TrashFolder-CloudKit with Deleted=0;
 * a Pencil drawing is an Attachment (UTI com.apple.paper) whose picture lives
 * in FallbackImage / PreviewImages (PNG) next to a non-image PaperDatabase.
 */
class FakeICloud {
    data class Rec(val name: String, val type: String, var tag: String, var fields: JsonObject)

    val records = LinkedHashMap<String, Rec>()
    private val assets = HashMap<String, ByteArray>()
    /** Change log for sync tokens: (sequence, recordName, deleted). */
    private val changes = mutableListOf<Triple<Int, String, Boolean>>()
    private var seq = 0
    private var tagCounter = 0

    // ---- knobs for tests
    @Volatile var validateStatus = 200
    @Volatile var failNextCloudKitWith: Int? = null
    /** When set, records/modify waits for it — lets tests type during a save. */
    @Volatile var modifyGate: CompletableDeferred<Unit>? = null
    @Volatile var modifyWaiting = false
    val requestLog = CopyOnWriteArrayList<String>()
    val downloaded = CopyOnWriteArrayList<String>()

    private val macReplica = ByteArray(16) { (it * 31 + 7).toByte() }.also {
        it[6] = ((it[6].toInt() and 0x0F) or 0x40).toByte(); it[8] = ((it[8].toInt() and 0x3F) or 0x80).toByte()
    }
    private val json = Json { ignoreUnknownKeys = true }

    // ------------------------------------------------------------------ seed

    fun seed(): FakeICloud {
        folder(DEFAULT, "Notes")
        folder(TRASH, "Recently Deleted")
        folder("F-WORK", "Work")
        note("N-SHOP", "Shopping\nmilk\neggs", DEFAULT, minutesAgo = 5)
        note("N-PLAN", "Plan\nship beta", "F-WORK", minutesAgo = 60)
        note("N-OLD", "Old idea\nnot needed", TRASH, minutesAgo = 600)

        // Photo: "Trip\n￼\nafter" — attachment ATT-PNG → Media MEDIA-1 → Asset.
        val png = png(40, 30)
        assets[stored("media1")] = png
        record("MEDIA-1", "Media", buildJsonObject {
            put("Asset", asset(url("media1"), png.size))
        })
        record("ATT-PNG", "Attachment", buildJsonObject {
            put("UTI", typed("STRING", JsonPrimitive("public.png")))
            put("Media", ref("MEDIA-1"))
            put("Note", ref("N-TRIP"))
        })
        note(
            "N-TRIP", "Trip\n￼\nafter", DEFAULT, minutesAgo = 30,
            spans = listOf(
                NoteBodyEditor.AttrSpan(length = 5, style = NoteBodyEditor.ParagraphStyle.TITLE),
                NoteBodyEditor.AttrSpan(
                    length = 1, style = NoteBodyEditor.ParagraphStyle.BODY,
                    isAttachment = true, attachmentRecordName = "ATT-PNG", attachmentType = "public.png",
                ),
                NoteBodyEditor.AttrSpan(length = 6, style = NoteBodyEditor.ParagraphStyle.BODY),
            ),
        )

        // Pencil drawing note: just "￼", attachment ATT-PAPER (com.apple.paper).
        val fallback = png(120, 80)
        assets[stored("fallback")] = fallback
        assets[stored("preview1")] = png(60, 40)
        assets[stored("preview2")] = png(30, 20)
        assets[stored("paperdb")] = "not an image".toByteArray()
        record("ATT-PAPER", "Attachment", buildJsonObject {
            put("UTI", typed("STRING", JsonPrimitive("com.apple.paper")))
            put("UTIEncrypted", typed("ENCRYPTED_BYTES", JsonPrimitive(b64("com.apple.paper"))))
            put("PaperDatabase", asset(url("paperdb"), 12))
            put("FallbackImage", asset(url("fallback"), fallback.size))
            put("PreviewImages", typed("ASSETID_LIST", buildJsonArray {
                add(assetValue(url("preview1"), 100)); add(assetValue(url("preview2"), 50))
            }))
            put("Note", ref("N-DRAW"))
        })
        note(
            "N-DRAW", "￼", DEFAULT, minutesAgo = 120, title = "Handwritten",
            spans = listOf(
                NoteBodyEditor.AttrSpan(
                    length = 1, style = NoteBodyEditor.ParagraphStyle.BODY,
                    isAttachment = true, attachmentRecordName = "ATT-PAPER", attachmentType = "com.apple.paper",
                ),
            ),
        )

        // Checklist note.
        note(
            "N-TODO", "Todo\nbuy milk", DEFAULT, minutesAgo = 200,
            spans = listOf(
                NoteBodyEditor.AttrSpan(length = 5, style = NoteBodyEditor.ParagraphStyle.TITLE),
                NoteBodyEditor.AttrSpan(length = 8, style = NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST),
            ),
        )
        return this
    }

    // -------------------------------------------------------- test helpers

    fun bodyOf(name: String): String? = records[name]?.fields?.get("TextDataEncrypted")
        ?.jsonObject?.get("value")?.jsonPrimitive?.content
        ?.let { NoteBodyEditor.readVisibleTextFromBase64(it) }

    fun spansOf(name: String): List<NoteBodyEditor.AttrSpan> = records[name]?.fields?.get("TextDataEncrypted")
        ?.jsonObject?.get("value")?.jsonPrimitive?.content
        ?.let { NoteBodyEditor.parseAttributeRunsFromBase64(it) }.orEmpty()

    fun folderOf(name: String): String? = records[name]?.fields?.get("Folder")
        ?.jsonObject?.get("value")?.jsonObject?.get("recordName")?.jsonPrimitive?.content

    fun titleOf(name: String): String? = records[name]?.fields?.get("TitleEncrypted")
        ?.jsonObject?.get("value")?.jsonPrimitive?.content?.let { String(Base64.getDecoder().decode(it)) }

    fun noteNamesWithBody(text: String): List<String> =
        records.values.filter { it.type == "Note" && bodyOf(it.name)?.contains(text) == true }.map { it.name }

    /** Simulate an edit made on a Mac: splice [newText] in as another replica. */
    /** A note created on a Mac. */
    @Synchronized
    fun createOnMac(name: String, text: String, folder: String = DEFAULT) = note(name, text, folder, minutesAgo = 0)

    /**
     * Simulate an edit made on a Mac: splice [newText] in as another replica.
     * [keepDate] mimics real Apple Notes, which often leaves ModificationDate
     * unchanged when editing an existing note.
     */
    @Synchronized
    fun editOnMac(name: String, newText: String, keepDate: Boolean = false) {
        val r = records.getValue(name)
        val cur64 = r.fields["TextDataEncrypted"]!!.jsonObject["value"]!!.jsonPrimitive.content
        val out = NoteAppender.setBodyBase64(cur64, macReplica, newText, System.currentTimeMillis() / 1000)
        r.fields = JsonObject(r.fields + mapOf(
            "TextDataEncrypted" to typed("ENCRYPTED_BYTES", JsonPrimitive(out)),
            "TitleEncrypted" to typed("ENCRYPTED_BYTES", JsonPrimitive(b64(newText.substringBefore('\n')))),
            "SnippetEncrypted" to typed("ENCRYPTED_BYTES", JsonPrimitive(b64(newText.substringAfter('\n', "").substringBefore('\n')))),
        ) + if (keepDate) emptyMap() else mapOf(
            "ModificationDate" to typed("TIMESTAMP", JsonPrimitive(System.currentTimeMillis())),
        ))
        touch(r)
    }

    // ------------------------------------------------------------- routing

    suspend fun handle(scope: MockRequestHandleScope, req: HttpRequestData): HttpResponseData {
        val path = req.url.encodedPath
        val body = when (val c = req.body) {
            is TextContent -> c.text
            is ByteArrayContent -> String(c.bytes())
            else -> ""
        }
        requestLog += "${req.method.value} ${req.url.host}$path"
        if (req.url.host == "setup.icloud.com") return validate(scope)
        if (req.url.host == ASSET_HOST) {
            val bytes = assets[req.url.toString().substringBefore('?')]
            downloaded += req.url.encodedPath
            return if (bytes != null) scope.respond(bytes, HttpStatusCode.OK)
            else scope.respond("", HttpStatusCode.NotFound)
        }
        failNextCloudKitWith?.let { code ->
            failNextCloudKitWith = null
            return scope.respond("{}", HttpStatusCode.fromValue(code), jsonHeaders)
        }
        val payload = if (body.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(body).jsonObject
        val out: JsonElement = when {
            path.endsWith("/records/query") -> query(payload)
            path.endsWith("/records/lookup") -> lookup(payload)
            path.endsWith("/records/modify") -> {
                modifyGate?.let { gate -> modifyWaiting = true; gate.await(); modifyWaiting = false }
                modify(payload)
            }
            path.endsWith("/changes/zone") -> zoneChanges(payload)
                ?: return scope.respond("{\"serverErrorCode\":\"BAD_REQUEST\"}", HttpStatusCode.BadRequest, jsonHeaders)
            else -> return scope.respond("{}", HttpStatusCode.NotFound, jsonHeaders)
        }
        return scope.respond(out.toString(), HttpStatusCode.OK, jsonHeaders)
    }

    private fun validate(scope: MockRequestHandleScope): HttpResponseData {
        if (validateStatus != 200) return scope.respond("{}", HttpStatusCode.fromValue(validateStatus), jsonHeaders)
        val body = """{"dsInfo":{"dsid":"12345","locale":"en_US","timezone":"Asia/Jakarta"},
            "webservices":{"ckdatabasews":{"url":"https://p00-ckdatabasews.icloud.com:443","status":"active"}}}"""
        return scope.respond(
            body, HttpStatusCode.OK,
            headersOf(
                HttpHeaders.ContentType to listOf("application/json"),
                HttpHeaders.SetCookie to listOf("X-APPLE-WEBAUTH-TOKEN=\"v=2:t=rotated\"; Domain=.icloud.com; Path=/"),
            ),
        )
    }

    @Synchronized
    private fun query(p: JsonObject): JsonElement {
        val limit = p["resultsLimit"]?.jsonPrimitive?.int ?: 50
        val start = p["continuationMarker"]?.jsonPrimitive?.content?.toInt() ?: 0
        val notes = records.values.filter { it.type == "Note" }
            .sortedByDescending { it.fields["ModificationDate"]?.jsonObject?.get("value")?.jsonPrimitive?.content?.toLong() ?: 0L }
        val page = notes.drop(start).take(minOf(limit, 13)) // real index pages ~13 at a time
        val desired = p["desiredKeys"]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet()
        return buildJsonObject {
            put("records", JsonArray(page.map { toJson(it, desired) }))
            if (start + page.size < notes.size) put("continuationMarker", (start + page.size).toString())
            put("syncToken", "tok-$seq")
        }
    }

    @Synchronized
    private fun lookup(p: JsonObject): JsonElement = buildJsonObject {
        put("records", JsonArray(p["records"]!!.jsonArray.map { e ->
            val rn = e.jsonObject["recordName"]!!.jsonPrimitive.content
            records[rn]?.let { toJson(it, null) } ?: buildJsonObject {
                put("recordName", rn); put("serverErrorCode", "NOT_FOUND")
            }
        }))
    }

    @Synchronized
    private fun modify(p: JsonObject): JsonElement = buildJsonObject {
        put("records", JsonArray(p["operations"]!!.jsonArray.map { op ->
            val type = op.jsonObject["operationType"]!!.jsonPrimitive.content
            val r = op.jsonObject["record"]!!.jsonObject
            val rn = r["recordName"]!!.jsonPrimitive.content
            when (type) {
                "create" -> {
                    if (records.containsKey(rn)) err(rn, "ALREADY_EXISTS")
                    else {
                        val rec = Rec(rn, r["recordType"]?.jsonPrimitive?.content ?: "Note", newTag(), r["fields"]!!.jsonObject)
                        records[rn] = rec; touch(rec, newTag = false); toJson(rec, null)
                    }
                }
                "update" -> {
                    val rec = records[rn]
                    when {
                        rec == null -> err(rn, "NOT_FOUND")
                        r["recordChangeTag"]?.jsonPrimitive?.contentOrNull != rec.tag ->
                            err(rn, "CONFLICT", "oplock error")
                        else -> {
                            val incoming = r["fields"]?.jsonObject ?: JsonObject(emptyMap())
                            val merged = rec.fields + incoming +
                                if ("ModificationDate" in incoming) emptyMap()
                                else mapOf("ModificationDate" to typed("TIMESTAMP", JsonPrimitive(System.currentTimeMillis())))
                            rec.fields = JsonObject(merged)
                            touch(rec); toJson(rec, null)
                        }
                    }
                }
                "forceDelete", "delete" -> {
                    if (records.remove(rn) != null) { changes += Triple(++seq, rn, true) }
                    buildJsonObject { put("recordName", rn); put("deleted", true) }
                }
                else -> err(rn, "BAD_REQUEST")
            }
        }))
    }

    @Synchronized
    private fun zoneChanges(p: JsonObject): JsonElement? {
        val zone = p["zones"]!!.jsonArray[0].jsonObject
        val token = zone["syncToken"]?.jsonPrimitive?.content ?: return null
        val since = token.removePrefix("tok-").toIntOrNull() ?: return null
        val latest = LinkedHashMap<String, Boolean>()
        changes.filter { it.first > since }.forEach { latest[it.second] = it.third }
        val recs = latest.map { (rn, deleted) ->
            val rec = records[rn]
            if (deleted || rec == null) buildJsonObject { put("recordName", rn); put("deleted", true) }
            else toJson(rec, null)
        }
        return buildJsonObject {
            put("zones", buildJsonArray {
                add(buildJsonObject {
                    put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                    put("syncToken", "tok-$seq")
                    put("moreComing", false)
                    put("records", JsonArray(recs))
                })
            })
        }
    }

    // -------------------------------------------------------------- builders

    private fun folder(name: String, title: String) = record(name, "Folder", buildJsonObject {
        put("TitleEncrypted", typed("ENCRYPTED_BYTES", JsonPrimitive(b64(title))))
    })

    private fun note(
        name: String, text: String, folder: String, minutesAgo: Int,
        title: String = text.substringBefore('\n').replace("￼", ""),
        spans: List<NoteBodyEditor.AttrSpan>? = null,
    ) {
        var body64 = NoteCreator.buildEmptyNoteB64(macReplica, text)
        if (spans != null) body64 = NoteAppender.setBodyBase64(body64, macReplica, text, 1_700_000_000L, spans)
        val snippet = text.substringAfter('\n', "").substringBefore('\n')
        record(name, "Note", buildJsonObject {
            put("TextDataEncrypted", typed("ENCRYPTED_BYTES", JsonPrimitive(body64)))
            put("TitleEncrypted", typed("ENCRYPTED_BYTES", JsonPrimitive(b64(title))))
            put("SnippetEncrypted", typed("ENCRYPTED_BYTES", JsonPrimitive(b64(snippet))))
            put("ModificationDate", typed("TIMESTAMP", JsonPrimitive(System.currentTimeMillis() - minutesAgo * 60_000L)))
            put("Deleted", typed("INT64", JsonPrimitive(0)))
            put("Folder", ref(folder))
            put("Folders", typed("REFERENCE_LIST", buildJsonArray { add(refValue(folder)) }))
        })
    }

    private fun record(name: String, type: String, fields: JsonObject) {
        val rec = Rec(name, type, newTag(), fields)
        records[name] = rec
        changes += Triple(++seq, name, false)
    }

    private fun touch(rec: Rec, newTag: Boolean = true) {
        if (newTag) rec.tag = newTag()
        changes += Triple(++seq, rec.name, false)
    }

    private fun newTag() = "tag-${++tagCounter}"

    private fun toJson(r: Rec, desired: Set<String>?): JsonObject = buildJsonObject {
        put("recordName", r.name)
        put("recordType", r.type)
        put("recordChangeTag", r.tag)
        put("fields", JsonObject(if (desired == null) r.fields else r.fields.filterKeys { it in desired }))
    }

    private fun err(rn: String, code: String, reason: String = code) = buildJsonObject {
        put("recordName", rn); put("serverErrorCode", code); put("reason", reason)
    }

    private fun typed(type: String, value: JsonElement) = buildJsonObject { put("type", type); put("value", value) }
    private fun refValue(rn: String) = buildJsonObject {
        put("recordName", rn); put("action", "VALIDATE")
        put("zoneID", buildJsonObject { put("zoneName", "Notes") })
    }
    private fun ref(rn: String) = typed("REFERENCE", refValue(rn))
    private fun assetValue(u: String, size: Int) = buildJsonObject {
        put("downloadURL", "$u/\${f}"); put("size", size); put("wrappingKey", "k"); put("fileChecksum", "c")
    }
    private fun asset(u: String, size: Int) = typed("ASSETID", assetValue(u, size))
    private fun url(id: String) = "https://$ASSET_HOST/B/$id"
    /** Where the app will actually fetch an asset ("${'$'}{f}" filled with "file"). */
    private fun stored(id: String) = url(id) + "/file"
    private fun b64(s: String) = Base64.getEncoder().encodeToString(s.toByteArray())

    companion object {
        const val DEFAULT = "DefaultFolder-CloudKit"
        const val TRASH = "TrashFolder-CloudKit"
        const val ASSET_HOST = "cvws.icloud-content.com"
        private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

        fun png(w: Int, h: Int): ByteArray {
            System.setProperty("java.awt.headless", "true")
            val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
            val g = img.createGraphics()
            g.color = java.awt.Color.BLACK
            g.drawLine(0, 0, w - 1, h - 1)
            g.dispose()
            return ByteArrayOutputStream().also { ImageIO.write(img, "png", it) }.toByteArray()
        }
    }
}

/** Cookie store for tests: starts signed in. */
class MemoryCookieStore(signedIn: Boolean = true) : CookieStore {
    private val cookies = LinkedHashMap<String, String>().apply {
        if (signedIn) {
            put("X-APPLE-WEBAUTH-TOKEN", "\"v=2:t=test\"")
            put("X-APPLE-WEBAUTH-USER", "\"v=1:s=0:d=12345\"")
        }
    }
    override fun getCookie(url: String): String? =
        cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }.ifBlank { null }
    override fun setCookie(url: String, rawSetCookie: String) {
        val nv = rawSetCookie.substringBefore(';')
        cookies[nv.substringBefore('=')] = nv.substringAfter('=')
    }
    override fun flush() {}
    override fun clear() = cookies.clear()
}
