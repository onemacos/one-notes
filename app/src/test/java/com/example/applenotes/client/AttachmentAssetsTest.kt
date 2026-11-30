package com.example.applenotes.client

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentAssetsTest {
    private fun fields(json: String): Map<String, JsonElement> =
        (Json.parseToJsonElement(json) as JsonObject)

    private val f = "\${f}"

    @Test
    fun findsSingleAndListAssetsAndReferences() {
        val rec = fields(
            """
            {
              "UTIEncrypted": {"type":"ENCRYPTED_STRING","value":"Y29tLmFwcGxlLmRyYXdpbmcuMg=="},
              "FallbackImageEncrypted": {"type":"ASSETID","value":{"downloadURL":"https://c.icloud-content.com/B/a/$f?o=1","size":1200}},
              "PreviewImages": {"type":"ASSETID_LIST","value":[
                {"downloadURL":"https://c/p1/$f","size":100},
                {"downloadURL":"https://c/p2/$f","size":900}
              ]},
              "Media": {"type":"REFERENCE","value":{"recordName":"MEDIA-1","action":"NONE"}},
              "Note": {"type":"REFERENCE","value":{"recordName":"NOTE-1"}}
            }
            """,
        )
        val assets = AttachmentAssets.assets(rec)
        assertEquals(listOf("FallbackImageEncrypted", "PreviewImages", "PreviewImages"), assets.map { it.field })
        assertEquals(900L, assets[2].size)
        val refs = AttachmentAssets.references(rec).filter { AttachmentAssets.isPictureRef(it.field) }
        assertEquals(listOf("MEDIA-1"), refs.map { it.recordName })
    }

    @Test
    fun fillsFilenamePlaceholder() {
        assertEquals("https://c/x/file?o=1", AttachmentAssets.resolveUrl("https://c/x/$f?o=1"))
    }

    @Test
    fun ranksFallbackFirstForDrawingsAndMediaFirstForPhotos() {
        val drawing = "com.apple.drawing.2"
        assertTrue(AttachmentAssets.isDrawing(drawing))
        assertTrue(AttachmentAssets.isDrawing("com.apple.paper"))
        assertTrue(
            AttachmentAssets.score("FallbackImageEncrypted", drawing) >
                AttachmentAssets.score("Asset", drawing, viaRefField = "Media"),
        )
        val photo = "public.jpeg"
        assertTrue(
            AttachmentAssets.score("Asset", photo, viaRefField = "Media") >
                AttachmentAssets.score("PreviewImages", photo),
        )
        assertFalse(AttachmentAssets.wantsPicture("com.apple.notes.table"))
        assertFalse(AttachmentAssets.wantsPicture("public.url"))
    }

    @Test
    fun describeFieldsLeaksNoUrlsOrContent() {
        val rec = fields(
            """
            {
              "TitleEncrypted": {"type":"ENCRYPTED_STRING","value":"U2VjcmV0IHRpdGxl"},
              "PreviewImages": {"type":"ASSETID_LIST","value":[{"downloadURL":"https://secret.example/x","size":5}]},
              "Media": {"type":"REFERENCE","value":{"recordName":"MEDIA-1"}}
            }
            """,
        )
        val d = AttachmentAssets.describeFields(rec)
        assertFalse(d.contains("secret.example"))
        assertFalse(d.contains("U2VjcmV0"))
        assertTrue(d.contains("PreviewImages:ASSETID_LIST list[1]{downloadURL,size}"))
        assertTrue(d.contains("Media:REFERENCE {recordName}"))
    }
}
