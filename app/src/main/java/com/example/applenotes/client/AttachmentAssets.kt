package com.example.applenotes.client

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Finds the downloadable pictures behind an Apple Notes attachment.
 *
 * CloudKit field shapes we have to handle:
 *   single asset   {"type":"ASSETID", "value":{"downloadURL":…, "size":N}}
 *   asset list     {"type":"ASSETID_LIST", "value":[{"downloadURL":…}, …]}
 *   reference      {"type":"REFERENCE", "value":{"recordName":…}}
 *   reference list {"type":"REFERENCE_LIST", "value":[{"recordName":…}, …]}
 *
 * What holds a viewable picture depends on the attachment kind:
 *   photos (public.jpeg/png/heic…) → Media reference → Media record's asset
 *   Apple Pencil drawings (com.apple.drawing*, com.apple.paper) → a rendered
 *     fallback image / preview images (the drawing data itself isn't a bitmap)
 *   scans / galleries / PDFs → preview images
 * So we gather every candidate, rank it, and let the caller try them in
 * order until one decodes as a bitmap.
 */
object AttachmentAssets {

    data class Asset(val field: String, val url: String, val size: Long?)
    data class Ref(val field: String, val recordName: String)

    fun assets(fields: Map<String, JsonElement>): List<Asset> =
        fields.flatMap { (name, el) -> valuesOf(el).mapNotNull { asAsset(name, it) } }

    fun references(fields: Map<String, JsonElement>): List<Ref> =
        fields.flatMap { (name, el) -> valuesOf(el).mapNotNull { asRef(name, it) } }

    /** CloudKit web download URLs carry a `${f}` filename placeholder. */
    fun resolveUrl(url: String, filename: String = "file"): String = url.replace("\${f}", filename)

    fun isDrawing(uti: String?): Boolean = uti != null && (
        uti.contains("drawing", ignoreCase = true) ||
            uti.contains("paper", ignoreCase = true) ||
            uti.contains("sketch", ignoreCase = true) ||
            uti.contains("pencil", ignoreCase = true)
        )

    fun isPhoto(uti: String?): Boolean = uti != null && (
        uti.startsWith("public.png", true) || uti.startsWith("public.jpeg", true) ||
            uti.startsWith("public.heic", true) || uti.startsWith("public.heif", true) ||
            uti.startsWith("public.image", true) || uti.startsWith("public.tiff", true) ||
            uti.startsWith("com.compuserve.gif", true) || uti.startsWith("org.webmproject.webp", true) ||
            uti.contains("live-photo", true)
        )

    /** Attachment kinds we try to show as a picture (anything with a preview). */
    fun wantsPicture(uti: String?): Boolean = when {
        uti == null -> true
        uti.contains("table", true) -> false
        uti.startsWith("public.url", true) -> false
        uti.contains("hashtag", true) || uti.contains("mention", true) -> false
        else -> true
    }

    /** Reference fields worth following for pictures (not parent note/folder links). */
    fun isPictureRef(field: String): Boolean {
        val f = field.lowercase()
        if (f == "note" || f.contains("folder") || f.contains("parent") || f.contains("account")) return false
        return f.contains("media") || f.contains("preview") || f.contains("image") ||
            f.contains("fallback") || f.contains("thumbnail")
    }

    /** Higher = try first. */
    fun score(field: String, uti: String?, viaRefField: String? = null): Int {
        val f = (viaRefField ?: field).lowercase()
        return when {
            f.contains("fallback") -> 95
            f.contains("media") && isPhoto(uti) -> 100
            f.contains("preview") || f.contains("thumbnail") -> 70
            f.contains("media") -> 40   // drawing/PDF raw data: rarely a bitmap
            else -> 30
        }
    }

    /**
     * Content-free summary of a record's fields for the "copy info" button:
     * field name, CloudKit type, and the shape of each value (keys, sizes,
     * list lengths). Never includes URLs, keys, or field contents.
     */
    fun describeFields(fields: Map<String, JsonElement>): String = fields.entries.joinToString(
        prefix = "{", postfix = "}", separator = ", ",
    ) { (name, el) ->
        val obj = el as? JsonObject
        val type = (obj?.get("type") as? JsonPrimitive)?.content ?: "?"
        val shape = when (val v = obj?.get("value")) {
            is JsonArray -> "list[${v.size}]" + (v.firstOrNull() as? JsonObject)?.let { first ->
                first.keys.sorted().joinToString(",", "{", "}")
            }.orEmpty()
            is JsonObject -> v.keys.sorted().joinToString(",", "{", "}") +
                ((v["size"] as? JsonPrimitive)?.longOrNull?.let { " size=$it" } ?: "")
            is JsonPrimitive -> "len=${v.content.length}"
            else -> "-"
        }
        "$name:$type $shape"
    }

    private fun valuesOf(el: JsonElement): List<JsonElement> {
        val obj = el as? JsonObject ?: return emptyList()
        return when (val v = obj["value"]) {
            is JsonArray -> v.toList()
            null -> emptyList()
            else -> listOf(v)
        }
    }

    private fun asAsset(field: String, v: JsonElement): Asset? {
        val o = v as? JsonObject ?: return null
        val url = (o["downloadURL"] as? JsonPrimitive)?.content ?: return null
        return Asset(field, url, (o["size"] as? JsonPrimitive)?.longOrNull)
    }

    private fun asRef(field: String, v: JsonElement): Ref? {
        val o = v as? JsonObject ?: return null
        val rn = (o["recordName"] as? JsonPrimitive)?.content ?: return null
        return Ref(field, rn)
    }
}
