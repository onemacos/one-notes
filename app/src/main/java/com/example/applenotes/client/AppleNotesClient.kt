package com.example.applenotes.client

import android.util.Log
import com.example.applenotes.auth.AppleNotesSession
import com.example.applenotes.auth.CookieReader
import com.example.applenotes.auth.ICloudSession
import com.example.applenotes.auth.SessionExpiredException
import com.example.applenotes.auth.LENIENT_JSON
import com.example.applenotes.auth.USER_AGENT
import com.example.applenotes.proto.NoteBodyEditor
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.jsonPrimitive

private const val TAG = "AppleNotesClient"

/** Lightweight summary returned by recents(). title is decoded base64 → UTF-8 best effort. */
data class NoteSummary(
    val recordName: String,
    val title: String?,
    val snippet: String?,
    val modificationTimestampMs: Long?,
    val deleted: Boolean,
    /**
     * The recordName of the Folder this note lives in. Apple's special folders:
     *  - "DefaultFolder-CloudKit"  → the standard "Notes" folder
     *  - "TrashFolder-CloudKit"    → "Recently Deleted"
     *  - any other UUID            → user-created folder
     */
    val folderRecordName: String?,
)

/** A folder the user has created (or one of Apple's special folders). */
data class FolderSummary(
    val recordName: String,
    val displayName: String?,
    val isTrash: Boolean,
    val isDefault: Boolean,
)

/** Full record for the note detail view. */
data class NoteRecord(
    val recordName: String,
    val recordType: String?,
    val recordChangeTag: String?,
    val rawFields: Map<String, JsonElement>,
) {
    fun stringField(name: String): String? = rawFields[name]?.let { extractStringValue(it) }
    fun decodedTitle(): String? = rawFields["TitleEncrypted"]?.let { decodeEncryptedString(it) }
}

/**
 * Minimal CloudKit JSON client for `com.apple.notes` (private DB). Mirrors the
 * request shape pyicloud uses post-cookie-bootstrap.
 *
 * `*Encrypted` fields come back as base64 of plaintext when authenticated via
 * the web cookies (the X-APPLE-WEBAUTH-PCS-Notes cookie carries the unwrapped
 * Notes PCS key, so the server pre-decrypts).
 */
class AppleNotesClient(
    private val httpClient: HttpClient,
    initialSession: ICloudSession,
) {
    /** May be replaced by [revalidate] if iCloud rotates the session mid-use. */
    private var session: ICloudSession = initialSession
    private val cookies = CookieReader()

    /**
     * CloudKit zone sync token captured from the most recent records/query
     * (we always send getCurrentSyncToken=true). Feed it to [fetchZoneChanges]
     * to get only what changed since — the mechanism iCloud.com uses to stay live.
     */
    var lastSyncToken: String? = null
        private set

    suspend fun fetchRecents(limit: Int = 50): List<NoteSummary> {
        // CloudKit's "recents" SearchIndex paginates aggressively (returns ~13
        // records per page even when we ask for more). It hands back a
        // `continuationMarker` whenever there's another page. We loop until
        // we've collected `limit` notes or run out of continuation markers.
        val all = mutableListOf<NoteSummary>()
        var continuation: String? = null
        var page = 0
        val tStart = System.currentTimeMillis()
        while (all.size < limit) {
            val remaining = limit - all.size
            val payload: JsonObject = buildJsonObject {
                put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                put("resultsLimit", remaining)
                if (continuation != null) put("continuationMarker", continuation!!)
                put("query", buildJsonObject {
                    put("recordType", "SearchIndexes")
                    putJsonArray("filterBy") {
                        add(buildJsonObject {
                            put("comparator", "EQUALS")
                            put("fieldName", "indexName")
                            put("fieldValue", buildJsonObject {
                                put("type", "STRING")
                                put("value", "recents")
                            })
                        })
                    }
                    putJsonArray("sortBy") {
                        add(buildJsonObject {
                            put("fieldName", "modTime")
                            put("ascending", false)
                        })
                    }
                })
                putJsonArray("desiredKeys") {
                    listOf("TitleEncrypted", "SnippetEncrypted", "ModificationDate", "Deleted", "Folder")
                        .forEach { add(JsonPrimitive(it)) }
                }
            }
            Log.i(TAG, "fetchRecents page=$page: requesting up to $remaining (have ${all.size}/$limit)")
            val t0 = System.currentTimeMillis()
            val (status, raw) = postJson("/records/query", payload)
            val elapsed = System.currentTimeMillis() - t0
            Log.i(TAG, "fetchRecents page=$page response: HTTP $status, ${raw.length}B in ${elapsed}ms")
            if (status !in 200..299) {
                Log.e(TAG, "fetchRecents page=$page FAILED body=${raw.take(800)}")
                error("CloudKit records/query HTTP $status: ${raw.take(800)}")
            }
            val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
            if (page == 0 && parsed.syncToken != null) lastSyncToken = parsed.syncToken
            val pageResults = (parsed.records ?: emptyList()).map { rec ->
                NoteSummary(
                    recordName = rec.recordName ?: "",
                    title = rec.fields?.get("TitleEncrypted")?.let(::decodeEncryptedString),
                    snippet = rec.fields?.get("SnippetEncrypted")?.let(::decodeEncryptedString),
                    modificationTimestampMs = rec.fields?.get("ModificationDate")
                        ?.let(::extractStringValue)?.toLongOrNull(),
                    deleted = rec.fields?.get("Deleted")?.let(::extractStringValue) == "1",
                    folderRecordName = rec.fields?.get("Folder")?.let(::extractReferenceRecordName),
                )
            }
            all.addAll(pageResults)
            continuation = parsed.continuationMarker
            page++
            // Stop if the server signalled "no more pages" or returned an empty
            // page (defensive — should not happen if continuationMarker says
            // there is more).
            if (continuation == null || pageResults.isEmpty()) break
        }
        val totalElapsed = System.currentTimeMillis() - tStart
        Log.i(TAG, "fetchRecents: returning ${all.size} records across $page pages in ${totalElapsed}ms")
        for ((i, n) in all.withIndex()) {
            Log.i(
                TAG,
                "  [$i] ${n.recordName} title='${n.title?.take(40)}' " +
                    "snippet='${n.snippet?.take(40)}' " +
                    "mod=${n.modificationTimestampMs} deleted=${n.deleted}",
            )
        }
        return all
    }

    /**
     * Query all Folder records in the user's Notes zone. We iterate the
     * "folders" SearchIndex (same paginated pattern as fetchRecents) and
     * decode each folder's TitleEncrypted as the display name. Apple's two
     * special folders ("Notes" / DefaultFolder-CloudKit and
     * "Recently Deleted" / TrashFolder-CloudKit) come back too.
     */
    /**
     * Look up folders by their CloudKit recordNames. CloudKit refuses to
     * "query" Folder records ("Type is not marked indexable") and there's no
     * "folders" SearchIndex either ("No index of this name exists"), so we
     * use /records/lookup with the specific recordNames the caller provides
     * (typically derived from the `Folder` reference field of every fetched
     * note). Returns one FolderSummary per requested recordName, with a
     * decoded display name when present.
     */
    suspend fun lookupFolders(recordNames: Collection<String>): List<FolderSummary> {
        if (recordNames.isEmpty()) return emptyList()
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("records") {
                for (rn in recordNames.distinct()) {
                    add(buildJsonObject { put("recordName", rn) })
                }
            }
        }
        Log.i(TAG, "lookupFolders: ${recordNames.size} ids")
        val (status, raw) = postJson("/records/lookup", payload)
        if (status !in 200..299) {
            Log.e(TAG, "lookupFolders FAILED body=${raw.take(800)}")
            error("CloudKit folder lookup HTTP $status: ${raw.take(800)}")
        }
        val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
        val out = (parsed.records ?: emptyList()).mapNotNull { rec ->
            val rn = rec.recordName ?: return@mapNotNull null
            // A record can come back with serverErrorCode=NOT_FOUND if the
            // ref points at a folder we can't see (rare). Skip those.
            if (rec.serverErrorCode != null) {
                Log.w(TAG, "lookupFolders: skipping $rn (${rec.serverErrorCode})")
                return@mapNotNull null
            }
            FolderSummary(
                recordName = rn,
                displayName = rec.fields?.get("TitleEncrypted")?.let(::decodeEncryptedString),
                isTrash = rn == "TrashFolder-CloudKit",
                isDefault = rn == "DefaultFolder-CloudKit",
            )
        }
        Log.i(TAG, "lookupFolders: ${out.size} resolved")
        for ((i, f) in out.withIndex()) {
            Log.i(TAG, "  [$i] ${f.recordName} display='${f.displayName}' trash=${f.isTrash} default=${f.isDefault}")
        }
        return out
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun lookupNote(recordName: String): NoteRecord {
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("records") {
                add(buildJsonObject { put("recordName", recordName) })
            }
        }
        Log.i(TAG, "lookupNote: $recordName")
        val t0 = System.currentTimeMillis()
        val (status, raw) = postJson("/records/lookup", payload)
        val elapsed = System.currentTimeMillis() - t0
        Log.i(TAG, "lookupNote response: HTTP $status, ${raw.length}B in ${elapsed}ms")
        if (status !in 200..299) {
            Log.e(TAG, "lookupNote FAILED body=${raw.take(800)}")
            error("CloudKit records/lookup HTTP $status: ${raw.take(800)}")
        }
        val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
        val rec = parsed.records?.firstOrNull()
            ?: error("records/lookup returned no record for $recordName")
        rec.serverErrorCode?.let { code ->
            Log.e(TAG, "lookupNote per-record error: $code reason=${rec.reason}")
            error("lookup per-record error: $code reason=${rec.reason ?: "?"}")
        }
        val record = NoteRecord(
            recordName = rec.recordName ?: recordName,
            recordType = rec.recordType,
            recordChangeTag = rec.recordChangeTag,
            rawFields = rec.fields ?: emptyMap(),
        )
        Log.i(TAG, "lookupNote: tag=${record.recordChangeTag} fields=${record.rawFields.keys}")
        record.stringField("TitleEncrypted")?.let {
            val decoded = runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
            Log.i(TAG, "lookupNote TitleEncrypted decoded='${decoded?.take(60)}'")
        }
        record.stringField("SnippetEncrypted")?.let {
            val decoded = runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
            Log.i(TAG, "lookupNote SnippetEncrypted decoded='${decoded?.take(60)}'")
        }
        record.stringField("ModificationDate")?.let {
            Log.i(TAG, "lookupNote ModificationDate=$it")
        }
        logRecordSummary("lookupNote", record)
        return record
    }

    /**
     * Modify arbitrary fields on a Note record in one call. Each entry is
     * (fieldName, value, type) where type matches CloudKit's wire type
     * (e.g. "ENCRYPTED_BYTES" for body proto, "STRING" for arbitrary text).
     */
    suspend fun modifyFields(
        recordName: String,
        recordChangeTag: String,
        fields: Map<String, Pair<String, String>>, // fieldName -> (value, type)
    ): NoteRecord {
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("operations") {
                add(buildJsonObject {
                    put("operationType", "update")
                    put("record", buildJsonObject {
                        put("recordName", recordName)
                        put("recordType", "Note")
                        put("recordChangeTag", recordChangeTag)
                        put("fields", buildJsonObject {
                            for ((name, vt) in fields) {
                                put(name, buildJsonObject {
                                    put("type", vt.second)
                                    put("value", vt.first)
                                })
                            }
                        })
                    })
                })
            }
        }
        Log.i(TAG, "modifyFields: $recordName tag=$recordChangeTag fields=${fields.keys}")
        val (status, raw) = postJson("/records/modify", payload)
        Log.i(TAG, "modifyFields response: HTTP $status, body[0..400]=${raw.take(400)}")
        if (status !in 200..299) error("CloudKit records/modify HTTP $status: ${raw.take(800)}")
        val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
        val rec = parsed.records?.firstOrNull() ?: error("records/modify returned no record")
        rec.serverErrorCode?.let { code ->
            error("modifyFields per-record error: $code reason=${rec.reason ?: "?"}")
        }
        val record = NoteRecord(
            recordName = rec.recordName ?: recordName,
            recordType = rec.recordType,
            recordChangeTag = rec.recordChangeTag,
            rawFields = rec.fields ?: emptyMap(),
        )
        Log.i(TAG, "modifyFields returned tag=${record.recordChangeTag} fieldKeys=${record.rawFields.keys}")
        return record
    }

    /**
     * Delete a note via a hard CloudKit delete operation. Mac/iOS Notes
     * surface this as moving the note to "Recently Deleted" (server-managed).
     */
    /**
     * Download a CKAsset's binary body via its `downloadURL`. iCloud signs the
     * URL with the session's auth so we just GET it with our cookie jar.
     */
    suspend fun fetchAssetBytes(downloadUrl: String): ByteArray? = runCatching {
        // CloudKit hands back URLs with a `${f}` filename placeholder; the
        // download 404s unless it's filled in.
        val url = AttachmentAssets.resolveUrl(downloadUrl)
        val response: HttpResponse = httpClient.get(url) {
            headers {
                append(HttpHeaders.UserAgent, USER_AGENT)
                cookies.cookieHeader()?.let { append(HttpHeaders.Cookie, it) }
            }
        }
        if (response.status.value !in 200..299) {
            Log.w(TAG, "fetchAssetBytes HTTP ${response.status.value} for ${url.take(120)}")
            return@runCatching null
        }
        response.body<ByteArray>()
    }.getOrNull()

    /**
     * Permanently delete an attachment's iCloud records — the Attachment
     * itself plus the picture records it owns (Media, preview / fallback
     * images) — so the file stops using iCloud storage. Call only AFTER the
     * note text no longer contains the attachment's U+FFFC anchor.
     * Returns how many records were deleted.
     */
    suspend fun deleteAttachment(attachmentRecordName: String): Int {
        val att = lookupNote(attachmentRecordName)
        val owned = AttachmentAssets.references(att.rawFields)
            .filter { AttachmentAssets.isPictureRef(it.field) }
            .map { it.recordName }
            .distinct()
            .filter { it != attachmentRecordName }
        val records = listOf(att) + owned.mapNotNull { rn -> runCatching { lookupNote(rn) }.getOrNull() }
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("operations") {
                for (r in records) {
                    add(buildJsonObject {
                        put("operationType", "forceDelete")
                        put("record", buildJsonObject {
                            put("recordName", r.recordName)
                            r.recordType?.let { put("recordType", it) }
                            r.recordChangeTag?.let { put("recordChangeTag", it) }
                        })
                    })
                }
            }
        }
        Log.i(TAG, "deleteAttachment: ${records.map { "${it.recordType}:${it.recordName}" }}")
        val (status, raw) = postJson("/records/modify", payload)
        Log.i(TAG, "deleteAttachment response: HTTP $status body[0..400]=${raw.take(400)}")
        if (status !in 200..299) error("CloudKit deleteAttachment HTTP $status: ${raw.take(400)}")
        val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
        return parsed.records.orEmpty().count { it.serverErrorCode == null }
    }

    /**
     * Plain text of many notes at once (for full-text search): records/lookup
     * restricted to TextDataEncrypted, in batches. Notes that can't be read
     * are skipped.
     */
    suspend fun fetchNoteTexts(recordNames: List<String>, batchSize: Int = 100): Map<String, String> {
        val out = HashMap<String, String>()
        for (batch in recordNames.chunked(batchSize)) {
            val payload: JsonObject = buildJsonObject {
                put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                putJsonArray("records") { batch.forEach { rn -> add(buildJsonObject { put("recordName", rn) }) } }
                putJsonArray("desiredKeys") { add(JsonPrimitive("TextDataEncrypted")) }
            }
            val (status, raw) = postJson("/records/lookup", payload)
            if (status !in 200..299) error("CloudKit text lookup HTTP $status: ${raw.take(300)}")
            for (r in LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw).records.orEmpty()) {
                val rn = r.recordName ?: continue
                val b64 = r.fields?.get("TextDataEncrypted")?.let(::extractStringValue) ?: continue
                NoteBodyEditor.readVisibleTextFromBase64(b64)?.let { out[rn] = it }
            }
        }
        return out
    }

    /**
     * Everything that changed in the Notes zone since [syncToken] (iCloud.com's
     * live-sync mechanism). Returns full records for changed Notes,
     * Attachments, etc., plus the next token. Throws
     * [SyncTokenExpiredException] when the token is no longer accepted.
     */
    suspend fun fetchZoneChanges(syncToken: String, resultsLimit: Int = 200): ZoneChanges {
        val payload: JsonObject = buildJsonObject {
            putJsonArray("zones") {
                add(buildJsonObject {
                    put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                    put("syncToken", syncToken)
                    put("resultsLimit", resultsLimit)
                })
            }
        }
        val (status, raw) = postJson("/changes/zone", payload)
        if (status == 400 || status == 410) throw SyncTokenExpiredException("changes/zone HTTP $status: ${raw.take(200)}")
        if (status !in 200..299) error("CloudKit changes/zone HTTP $status: ${raw.take(400)}")
        val zone = LENIENT_JSON.decodeFromString(ZoneChangesResponse.serializer(), raw).zones?.firstOrNull()
            ?: error("changes/zone returned no zone")
        zone.serverErrorCode?.let { code ->
            if (code.contains("TOKEN", ignoreCase = true) || code == "BAD_REQUEST" || code == "ZONE_NOT_FOUND") {
                throw SyncTokenExpiredException("changes/zone: $code ${zone.reason ?: ""}")
            }
            error("changes/zone: $code ${zone.reason ?: ""}")
        }
        val records = zone.records.orEmpty().mapNotNull { r ->
            val rn = r.recordName ?: return@mapNotNull null
            ChangedRecord(
                NoteRecord(rn, r.recordType, r.recordChangeTag, r.fields ?: emptyMap()),
                deleted = r.deleted == true,
            )
        }
        if (records.isNotEmpty()) Log.i(TAG, "zone changes: ${records.size} records (${records.groupingBy { it.record.recordType }.eachCount()})")
        return ZoneChanges(records, zone.syncToken ?: syncToken, zone.moreComing == true)
    }

    /**
     * Move a note to another folder — exactly how Apple's apps do it, which
     * also covers "Delete" (move to TrashFolder-CloudKit = Recently Deleted)
     * and "Recover" (move back out). Updates Folder, Folders and
     * FoldersModificationDate; retries once on a change-tag CONFLICT.
     */
    suspend fun moveNote(record: NoteRecord, targetFolderRecordName: String): NoteRecord {
        var current = record
        repeat(2) { attempt ->
            val existingRef = current.rawFields["Folder"] as? JsonObject
            val existingValue = existingRef?.get("value") as? JsonObject
            val refValue = buildJsonObject {
                put("recordName", targetFolderRecordName)
                put("action", (existingValue?.get("action") as? JsonPrimitive)?.content ?: "VALIDATE")
                val zone = existingValue?.get("zoneID")
                if (zone != null) put("zoneID", zone)
                else put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            }
            val payload: JsonObject = buildJsonObject {
                put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                putJsonArray("operations") {
                    add(buildJsonObject {
                        put("operationType", "update")
                        put("record", buildJsonObject {
                            put("recordName", current.recordName)
                            put("recordType", current.recordType ?: "Note")
                            current.recordChangeTag?.let { put("recordChangeTag", it) }
                            put("fields", buildJsonObject {
                                put("Folder", buildJsonObject {
                                    put("type", "REFERENCE"); put("value", refValue)
                                })
                                put("Folders", buildJsonObject {
                                    put("type", "REFERENCE_LIST")
                                    putJsonArray("value") { add(refValue) }
                                })
                                put("FoldersModificationDate", buildJsonObject {
                                    put("type", "TIMESTAMP"); put("value", System.currentTimeMillis())
                                })
                            })
                        })
                    })
                }
            }
            Log.i(TAG, "moveNote ${current.recordName} → $targetFolderRecordName (attempt ${attempt + 1})")
            val (status, raw) = postJson("/records/modify", payload)
            if (status !in 200..299) error("CloudKit moveNote HTTP $status: ${raw.take(400)}")
            val rec = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw).records?.firstOrNull()
                ?: error("moveNote returned no record")
            val err = rec.serverErrorCode
            if (err == null) {
                return NoteRecord(rec.recordName ?: current.recordName, rec.recordType, rec.recordChangeTag, rec.fields ?: emptyMap())
                    .let { moved -> if (moved.rawFields.containsKey("TextDataEncrypted")) moved else lookupNote(moved.recordName) }
            }
            if (err == "CONFLICT" && attempt == 0) {
                current = lookupNote(current.recordName)
            } else {
                error("moveNote: $err ${rec.reason ?: ""}")
            }
        }
        error("moveNote: conflict persisted")
    }

    suspend fun deleteNote(recordName: String, recordChangeTag: String): String {
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("operations") {
                add(buildJsonObject {
                    put("operationType", "forceDelete")
                    put("record", buildJsonObject {
                        put("recordName", recordName)
                        put("recordType", "Note")
                        put("recordChangeTag", recordChangeTag)
                    })
                })
            }
        }
        Log.i(TAG, "deleteNote: $recordName tag=$recordChangeTag")
        val (status, raw) = postJson("/records/modify", payload)
        Log.i(TAG, "deleteNote response: HTTP $status, ${raw.length}B body[0..400]=${raw.take(400)}")
        if (status !in 200..299) error("CloudKit deleteNote HTTP $status: ${raw.take(800)}")
        return raw
    }

    /**
     * Create a brand-new Note record with the given title + body. We need a
     * Folder reference (CKReference) to attach it under — easiest is to copy
     * one from any existing note. The TextDataEncrypted body is a bare
     * topotext.String registering us as the sole replica with one substring
     * covering the entire content.
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun createNote(
        title: String,
        body: String,
        folderRef: JsonElement,
        ourReplicaUuid: ByteArray,
    ): NoteRecord {
        val recordName = java.util.UUID.randomUUID().toString().uppercase()
        // Combine title and body into a single note_text where line 1 = title.
        val noteText = if (title.isNotEmpty() && body.isNotEmpty()) "$title\n$body"
            else if (title.isNotEmpty()) title
            else body
        val textDataB64 = com.example.applenotes.proto.NoteCreator.buildEmptyNoteB64(
            ourReplicaUuid, noteText,
        )
        val nowMs = System.currentTimeMillis()
        val payload: JsonObject = buildJsonObject {
            put("zoneID", buildJsonObject { put("zoneName", "Notes") })
            putJsonArray("operations") {
                add(buildJsonObject {
                    put("operationType", "create")
                    put("record", buildJsonObject {
                        put("recordName", recordName)
                        put("recordType", "Note")
                        put("fields", buildJsonObject {
                            put("TextDataEncrypted", buildJsonObject {
                                put("type", "ENCRYPTED_BYTES")
                                put("value", textDataB64)
                            })
                            put("TitleEncrypted", buildJsonObject {
                                put("type", "ENCRYPTED_STRING")
                                put("value", kotlin.io.encoding.Base64.encode(title.encodeToByteArray()))
                            })
                            put("SnippetEncrypted", buildJsonObject {
                                put("type", "ENCRYPTED_STRING")
                                put("value", kotlin.io.encoding.Base64.encode(body.take(120).encodeToByteArray()))
                            })
                            // Reuse Folder reference structure verbatim from the sample note.
                            put("Folder", folderRef)
                            // CRITICAL: without ModificationDate + CreationDate
                            // CloudKit defaults them to .NET DateTime.MinValue
                            // (year 1, encoded as -62135769600000 ms). Mac's
                            // notesync sees that sentinel and skips syncing
                            // the record to local — the user creates a note
                            // from Android, iCloud has it, Mac never shows it.
                            put("ModificationDate", buildJsonObject {
                                put("type", "TIMESTAMP")
                                put("value", nowMs)
                            })
                            put("CreationDate", buildJsonObject {
                                put("type", "TIMESTAMP")
                                put("value", nowMs)
                            })
                            // PaperStyleType / AttachmentViewType / Deleted /
                            // Folders / FoldersModificationDate are
                            // server-derived or default-zero — iCloud.com
                            // doesn't send them on create and Mac fills them
                            // in via notesync. Sending zeros made the record
                            // look "edited" relative to defaults, which can
                            // race the post-merge recordChangeTag bump and
                            // cause CONFLICT on the very next edit.
                        })
                    })
                })
            }
        }
        Log.i(TAG, "createNote: $recordName title='${title.take(40)}' body.len=${body.length}")
        val (status, raw) = postJson("/records/modify", payload)
        Log.i(TAG, "createNote response: HTTP $status, ${raw.length}B body[0..400]=${raw.take(400)}")
        if (status !in 200..299) error("CloudKit createNote HTTP $status: ${raw.take(800)}")
        val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
        val rec = parsed.records?.firstOrNull() ?: error("createNote returned no record")
        rec.serverErrorCode?.let { code ->
            error("createNote per-record error: $code reason=${rec.reason ?: "?"}")
        }
        val record = NoteRecord(
            recordName = rec.recordName ?: recordName,
            recordType = rec.recordType,
            recordChangeTag = rec.recordChangeTag,
            rawFields = rec.fields ?: emptyMap(),
        )
        Log.i(TAG, "createNote returned tag=${record.recordChangeTag} fields=${record.rawFields.keys}")
        return record
    }

    /**
     * Replace TextDataEncrypted on a Note record, AND optionally update the
     * sibling TitleEncrypted / SnippetEncrypted fields. Apple's clients seem
     * to use Title and Snippet as the "did this note visibly change?" signal —
     * iCloud.com sets them whenever it edits. Skipping them is what kept Mac
     * from refreshing earlier (and the Android list view from updating, since
     * fetchRecents reads only Title/Snippet).
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun modifyNoteBody(
        recordName: String,
        recordChangeTag: String,
        newTextDataEncryptedB64: String,
        newTitle: String? = null,
        newSnippet: String? = null,
        // The encrypted-bytes value of `ReplicaIDToNotesVersionDataEncrypted`
        // from the lookupNote that produced [recordChangeTag]. Pass it through
        // unchanged in the modify request — Mac's notesync seems to use a
        // change to this field as the "refresh local cache from iCloud" signal.
        // Without it, Mac's local cache can diverge from iCloud (we observed
        // duplication after Android append on multi-substring typed notes).
        replicaVersionPassThroughB64: String? = null,
        // Called on CONFLICT with the freshly fetched record. Must return
        // body bytes re-derived from the FRESH base (keeping the other
        // device's edit), or throw NoteConflictException if the edits can't
        // be merged. When null we fall back to the old tag-only retry.
        rebase: (suspend (fresh: NoteRecord) -> String)? = null,
    ): NoteRecord {
        // Try once with the caller's tag; on CONFLICT (oplock — Mac's
        // notesync silently bumped the tag after merging the previous
        // op) re-lookup to get a fresh tag + replicaVersion, then retry
        // once more. Two attempts max so we never loop on a real bug.
        //
        // KNOWN LIMITATION: this retry refreshes only the tag, not the
        // base body. If a real concurrent edit happened between the
        // caller's base lookup and this retry, we'll overwrite it with
        // bytes computed against the stale base (last-writer-wins).
        // The dominant case we hit is post-create housekeeping where
        // Mac bumps the tag without changing user-visible text, which
        // is safe. A proper fix is to bubble the conflict to the
        // splice caller so it can re-splice against the fresh base.
        var attempt = 0
        var tag = recordChangeTag
        var replicaB64 = replicaVersionPassThroughB64
        var bodyB64 = newTextDataEncryptedB64
        while (true) {
            attempt++
            val payload: JsonObject = buildJsonObject {
                put("zoneID", buildJsonObject { put("zoneName", "Notes") })
                putJsonArray("operations") {
                    add(buildJsonObject {
                        put("operationType", "update")
                        put("record", buildJsonObject {
                            put("recordName", recordName)
                            put("recordType", "Note")
                            put("recordChangeTag", tag)
                            put("fields", buildJsonObject {
                                put("TextDataEncrypted", buildJsonObject {
                                    put("type", "ENCRYPTED_BYTES")
                                    put("value", bodyB64)
                                })
                                if (newTitle != null) {
                                    put("TitleEncrypted", buildJsonObject {
                                        put("type", "ENCRYPTED_STRING")
                                        put("value", kotlin.io.encoding.Base64.encode(newTitle.encodeToByteArray()))
                                    })
                                }
                                if (newSnippet != null) {
                                    put("SnippetEncrypted", buildJsonObject {
                                        put("type", "ENCRYPTED_STRING")
                                        put("value", kotlin.io.encoding.Base64.encode(newSnippet.encodeToByteArray()))
                                    })
                                }
                                if (replicaB64 != null) {
                                    put("ReplicaIDToNotesVersionDataEncrypted", buildJsonObject {
                                        put("type", "ENCRYPTED_BYTES")
                                        put("value", replicaB64)
                                    })
                                }
                            })
                        })
                    })
                }
            }
            Log.i(
                TAG,
                "modifyNoteBody[a$attempt]: rec=$recordName tag=$tag b64.len=${bodyB64.length} " +
                    "title=${newTitle?.let { "'${it.take(40)}'" } ?: "<unchanged>"} " +
                    "snippet=${newSnippet?.let { "'${it.take(40)}'" } ?: "<unchanged>"}",
            )
            Log.i(TAG, "modifyNoteBody SENT proto: ${NoteBodyEditor.summarizeBase64(bodyB64)}")
            val t0 = System.currentTimeMillis()
            val (status, raw) = postJson("/records/modify", payload)
            val elapsed = System.currentTimeMillis() - t0
            Log.i(TAG, "modifyNoteBody response: HTTP $status, ${raw.length}B in ${elapsed}ms")
            Log.i(TAG, "modifyNoteBody response body[0..600]=${raw.take(600)}")
            if (status !in 200..299) {
                Log.e(TAG, "modifyNoteBody FAILED body=${raw.take(800)}")
                error("CloudKit records/modify HTTP $status: ${raw.take(800)}")
            }
            val parsed = LENIENT_JSON.decodeFromString(QueryResponse.serializer(), raw)
            val rec = parsed.records?.firstOrNull() ?: error("records/modify returned no record")
            val serverErr = rec.serverErrorCode
            if (serverErr != null) {
                val isConflict = serverErr == "CONFLICT" ||
                    (rec.reason?.contains("oplock", ignoreCase = true) == true)
                if (isConflict && attempt == 1) {
                    Log.w(TAG, "modifyNoteBody CONFLICT (oplock) — refetching tag and retrying. reason=${rec.reason}")
                    val fresh = lookupNote(recordName)
                    val newTag = fresh.recordChangeTag
                        ?: error("modifyNoteBody refetch returned no recordChangeTag for $recordName")
                    tag = newTag
                    replicaB64 = fresh.stringField("ReplicaIDToNotesVersionDataEncrypted") ?: replicaB64
                    if (rebase != null) {
                        // Re-derive our bytes against the fresh body so a
                        // concurrent Mac/iPhone edit isn't overwritten.
                        bodyB64 = rebase(fresh)
                    }
                    Log.i(TAG, "modifyNoteBody retry with fresh tag=$tag")
                    continue
                }
                Log.e(TAG, "modifyNoteBody per-record error: $serverErr reason=${rec.reason}")
                error("modifyNoteBody per-record error: $serverErr reason=${rec.reason ?: "?"}")
            }
            // Success — fall through to record handling below.
            return finishModifyNoteBody(recordName, rec, bodyB64)
        }
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private suspend fun finishModifyNoteBody(
        recordName: String,
        rec: RecordSummary,
        newTextDataEncryptedB64: String,
    ): NoteRecord {
        val record = NoteRecord(
            recordName = rec.recordName ?: recordName,
            recordType = rec.recordType,
            recordChangeTag = rec.recordChangeTag,
            rawFields = rec.fields ?: emptyMap(),
        )
        Log.i(TAG, "modifyNoteBody returned tag=${record.recordChangeTag} fieldKeys=${record.rawFields.keys}")
        // Decoded values for the human-readable fields if echoed.
        record.stringField("TitleEncrypted")?.let {
            val decoded = runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
            Log.i(TAG, "modifyNoteBody returned TitleEncrypted.b64='${it.take(60)}' decoded='${decoded?.take(40)}'")
        }
        record.stringField("SnippetEncrypted")?.let {
            val decoded = runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
            Log.i(TAG, "modifyNoteBody returned SnippetEncrypted.b64='${it.take(60)}' decoded='${decoded?.take(40)}'")
        }
        logRecordSummary("modifyNoteBody", record, sentB64 = newTextDataEncryptedB64)

        // Verify-after-save: re-fetch and compare.
        val verified = runCatching { lookupNote(recordName) }.getOrElse {
            Log.w(TAG, "verify-after-save lookup failed", it)
            return record
        }
        val verifiedB64 = verified.stringField("TextDataEncrypted")
        if (verifiedB64 != null) {
            val matchesSent = verifiedB64 == newTextDataEncryptedB64
            Log.i(TAG, "verify-after-save: tag=${verified.recordChangeTag} text.b64.len=${verifiedB64.length} matchesSent=$matchesSent")
        }
        return verified
    }

    private fun logRecordSummary(label: String, record: NoteRecord, sentB64: String? = null) {
        val textB64 = record.stringField("TextDataEncrypted")
        if (textB64 != null) {
            val tag = if (sentB64 != null) " matchesSent=${textB64 == sentB64}" else ""
            Log.i(TAG, "$label TextDataEncrypted.b64.len=${textB64.length}$tag")
            // Log first 32 raw bytes so we can identify the encoding (gzip
            // magic 1f 8b, raw proto, encrypted, etc.) when summarize fails.
            runCatching {
                @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
                val raw = kotlin.io.encoding.Base64.decode(textB64)
                val prefix = raw.take(32).joinToString("") {
                    ((it.toInt() and 0xFF) + 0x100).toString(16).substring(1)
                }
                Log.i(TAG, "$label TextDataEncrypted raw[0..32] hex=$prefix (totalRaw=${raw.size})")
            }
            Log.i(TAG, "$label TextDataEncrypted proto: ${NoteBodyEditor.summarizeBase64(textB64)}")
            if (label == "lookupNote") {
                Log.i(TAG, "$label replicas dump:\n${NoteBodyEditor.dumpReplicasBase64(textB64)}")
                Log.i(TAG, "$label attribute_runs dump:\n${NoteBodyEditor.dumpAttributeRunsBase64(textB64)}")
                // Compare bag (insertion-order String.string) with visible-text walk.
                // Mismatch => tombstoned content exists, or our walk is wrong.
                val bag = NoteBodyEditor.readTextFromBase64(textB64)
                val visible = NoteBodyEditor.readVisibleTextFromBase64(textB64)
                Log.i(
                    TAG,
                    "$label bag.len=${bag?.length ?: -1} visible.len=${visible?.length ?: -1} " +
                        "match=${bag != null && bag == visible}",
                )
                // Escape \n so each value fits on one logcat line — makes shell
                // parsing in test harnesses ergonomic.
                val esc = { s: String? ->
                    s?.take(200)?.replace("\\", "\\\\")?.replace("\n", "\\n") ?: "<null>"
                }
                Log.i(TAG, "$label bag='${esc(bag)}'")
                Log.i(TAG, "$label visible='${esc(visible)}'")
                Log.i(TAG, "$label substring tree:\n${NoteBodyEditor.dumpSubstringTreeBase64(textB64)}")
            }
        } else {
            Log.i(TAG, "$label has no TextDataEncrypted in returned fields (keys=${record.rawFields.keys})")
        }
        val replicaRegistryB64 = record.stringField("ReplicaIDToNotesVersionDataEncrypted")
        if (replicaRegistryB64 != null) {
            Log.i(TAG, "$label ReplicaIDToNotesVersionDataEncrypted.b64.len=${replicaRegistryB64.length}")
            Log.i(TAG, "$label ReplicaIDToNotesVersion structure:\n${NoteBodyEditor.dumpRawBase64(replicaRegistryB64)}")
        }
    }

    /**
     * POST to CloudKit. On 401/421 (stale web session) re-run /validate —
     * which rotates the auth cookies into the jar — and retry once. If iCloud
     * rejects the session outright, throw [SessionExpiredException] so the UI
     * can send the user to sign in instead of showing a raw error.
     */
    private suspend fun postJson(relPath: String, payload: JsonObject): Pair<Int, String> {
        val first = postJsonOnce(relPath, payload)
        if (first.first !in AUTH_FAILURE_CODES) return first
        Log.w(TAG, "CloudKit $relPath HTTP ${first.first} — revalidating session")
        revalidate()
        val second = postJsonOnce(relPath, payload)
        if (second.first in AUTH_FAILURE_CODES) {
            throw SessionExpiredException("iCloud session expired (HTTP ${second.first}).")
        }
        return second
    }

    private suspend fun revalidate() {
        val fresh = AppleNotesSession(httpClient, cookies).bootstrap().getOrElse { e ->
            if (e is SessionExpiredException) throw e
            throw SessionExpiredException("Couldn't refresh the iCloud session: ${e.message}")
        }
        session = fresh
        Log.i(TAG, "session revalidated; ckdatabasews=${fresh.ckdatabasewsUrl}")
    }

    private suspend fun postJsonOnce(relPath: String, payload: JsonObject): Pair<Int, String> {
        val url = buildString {
            append(session.ckdatabasewsUrl)
            append("/database/1/com.apple.notes/production/private")
            append(relPath)
            append("?remapEnums=true")
            append("&getCurrentSyncToken=true")
            append("&clientBuildNumber=2612Build21")
            append("&clientMasteringNumber=2612Build21")
            append("&clientId=").append(session.clientId)
            append("&dsid=").append(session.dsid)
        }
        val response = httpClient.post(url) {
            headers {
                cookies.cookieHeader()?.let { append(HttpHeaders.Cookie, it) }
                append(HttpHeaders.Origin, "https://www.icloud.com")
                append(HttpHeaders.Referrer, "https://www.icloud.com/")
                append(HttpHeaders.UserAgent, USER_AGENT)
            }
            contentType(ContentType.Application.Json)
            setBody(LENIENT_JSON.encodeToString(JsonObject.serializer(), payload))
        }
        cookies.absorb(response)
        return response.status.value to response.body<String>()
    }

    private companion object {
        val AUTH_FAILURE_CODES = setOf(401, 421)
    }
}

internal fun extractStringValue(field: JsonElement): String? {
    val obj = field as? JsonObject ?: return null
    val value = obj["value"] ?: return null
    return runCatching { value.jsonPrimitive.content }.getOrNull()
}

/**
 * CKAsset fields look like
 *   { "type": "ASSETID", "value": { "downloadURL": "...", "size": N, "fileChecksum": "..." } }
 * Pull `value.downloadURL`. Some download URLs come back with `${f}` placeholders
 * that need substitution; we surface the raw URL and let the caller request it.
 */
internal fun extractAssetDownloadUrl(field: JsonElement): String? {
    val obj = field as? JsonObject ?: return null
    val value = obj["value"] as? JsonObject ?: return null
    return runCatching { value["downloadURL"]?.jsonPrimitive?.content }.getOrNull()
}

/**
 * CKReference fields look like
 *   { "type": "REFERENCE", "value": { "recordName": "...", "action": "NONE", "zoneID": {...} } }
 * Pull `value.recordName` out.
 */
internal fun extractReferenceRecordName(field: JsonElement): String? {
    val obj = field as? JsonObject ?: return null
    val value = obj["value"] as? JsonObject ?: return null
    return runCatching { value["recordName"]?.jsonPrimitive?.content }.getOrNull()
}

@OptIn(ExperimentalEncodingApi::class)
internal fun decodeEncryptedString(field: JsonElement): String? {
    val raw = extractStringValue(field) ?: return null
    return runCatching { Base64.decode(raw).decodeToString() }.getOrNull() ?: raw
}

@Serializable
private data class QueryResponse(
    val records: List<RecordSummary>? = null,
    @SerialName("continuationMarker") val continuationMarker: String? = null,
    val syncToken: String? = null,
)

@Serializable
private data class RecordSummary(
    val recordName: String? = null,
    val recordType: String? = null,
    val recordChangeTag: String? = null,
    val fields: Map<String, JsonElement>? = null,
    val created: JsonElement? = null,
    val modified: JsonElement? = null,
    val serverErrorCode: String? = null,
    val reason: String? = null,
    /** Set on records returned by changes/zone that were deleted. */
    val deleted: Boolean? = null,
)

@Serializable
private data class ZoneChangesResponse(
    val zones: List<ZoneChangesZone>? = null,
)

@Serializable
private data class ZoneChangesZone(
    val syncToken: String? = null,
    val moreComing: Boolean? = null,
    val records: List<RecordSummary>? = null,
    val serverErrorCode: String? = null,
    val reason: String? = null,
)

/** One record from a zone-changes pull. */
data class ChangedRecord(val record: NoteRecord, val deleted: Boolean)

/** Result of [AppleNotesClient.fetchZoneChanges]. */
data class ZoneChanges(val records: List<ChangedRecord>, val syncToken: String?, val moreComing: Boolean)

/** The zone sync token is no longer valid — do a full refresh to get a new one. */
class SyncTokenExpiredException(message: String) : Exception(message)

/** Build a NoteSummary from a Note record's fields (list-view data). */
fun noteSummaryOf(rec: NoteRecord): NoteSummary = NoteSummary(
    recordName = rec.recordName,
    title = rec.rawFields["TitleEncrypted"]?.let(::decodeEncryptedString),
    snippet = rec.rawFields["SnippetEncrypted"]?.let(::decodeEncryptedString),
    modificationTimestampMs = rec.rawFields["ModificationDate"]?.let(::extractStringValue)?.toLongOrNull(),
    deleted = rec.rawFields["Deleted"]?.let(::extractStringValue) == "1",
    folderRecordName = rec.rawFields["Folder"]?.let(::extractReferenceRecordName),
)
