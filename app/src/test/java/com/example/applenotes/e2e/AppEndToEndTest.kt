package com.example.applenotes.e2e

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.applenotes.auth.CookieReader
import com.example.applenotes.auth.WebViewCookieStore
import com.example.applenotes.proto.NoteBodyEditor
import com.example.applenotes.theme.MyApplicationTheme
import com.example.applenotes.ui.AppleNotesApp
import com.example.applenotes.ui.SyncConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.printToString

/**
 * Drives the real app UI (Robolectric + Compose test) against [FakeICloud].
 * Each test is one user-visible feature, checked both on screen and in the
 * "iCloud" data the app wrote.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppEndToEndTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var fake: FakeICloud

    @Before
    fun setUp() {
        fake = FakeICloud().seed()
        CookieReader.store = MemoryCookieStore()
        SyncConfig.periodicSync = false
        SyncConfig.zonePollMs = 3_600_000
        SyncConfig.autosaveDelayMs = 300
    }

    @After
    fun tearDown() {
        CookieReader.store = WebViewCookieStore
        SyncConfig.periodicSync = true
        SyncConfig.zonePollMs = 5_000
        SyncConfig.autosaveDelayMs = 1_200
    }

    // ------------------------------------------------------------ helpers

    private fun launch(waitFor: String? = "Shopping") {
        rule.setContent {
            MyApplicationTheme {
                AppleNotesApp(httpClientFactory = {
                    HttpClient(MockEngine { req -> fake.handle(this, req) }) { expectSuccess = false }
                })
            }
        }
        // First launch shows the one-time alpha warning (remembered after
        // that, also across tests); accept it like a user when it appears.
        eventually("app started") { shown("I understand") || (waitFor != null && shown(waitFor)) || waitFor == null }
        if (shown("I understand")) {
            rule.onAllNodesWithText("I understand", substring = true, useUnmergedTree = true)[0].performClick()
        }
        if (waitFor != null) waitForText(waitFor)
    }

    /** Advance virtual time (autosave delays, frames) and let network threads run. */
    private fun eventually(what: String, timeoutMs: Long = 20_000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            rule.mainClock.advanceTimeBy(100)
            rule.waitForIdle()
            if (runCatching(cond).getOrDefault(false)) return
            Thread.sleep(25)
        }
        val tree = runCatching { rule.onAllNodes(isRoot(), useUnmergedTree = true).printToString(maxDepth = 30) }.getOrElse { "<no tree: $it>" }
        throw AssertionError(
            "Timed out waiting for: $what\n--- requests ---\n${fake.requestLog.joinToString("\n")}" +
                "\n--- screen ---\n${tree.take(4000)}\n--- log ---\n${ShadowLog.getLogs().takeLast(40).joinToString("\n") { it.tag + ": " + it.msg + (it.throwable?.let { t -> " !! " + t } ?: "") }}",
        )
    }

    private fun shown(text: String, substring: Boolean = true) =
        rule.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(text: String) = eventually("text '$text'") { shown(text) }

    private fun click(text: String) {
        waitForText(text)
        rule.onAllNodesWithText(text, useUnmergedTree = true)[0].performClick()
    }

    private fun clickLast(text: String) {
        waitForText(text)
        rule.onAllNodesWithText(text, useUnmergedTree = true).onLast().performClick()
    }

    private fun clickDescription(desc: String) {
        eventually("'$desc' button") {
            rule.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithContentDescription(desc)[0].performClick()
    }

    private fun editable(index: Int): SemanticsNodeInteraction {
        eventually("editable field #$index") {
            rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size > index
        }
        return rule.onAllNodes(hasSetTextAction())[index]
    }

    private fun openNote(title: String) {
        click(title)
        eventually("note '$title' opened") {
            rule.onAllNodesWithContentDescription("More").fetchSemanticsNodes().isNotEmpty() &&
                rule.onAllNodesWithContentDescription("Share").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun resumeApp() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    // -------------------------------------------------------------- tests

    @Test
    fun signsInAndListsNotesByFolder() {
        launch()
        assertTrue(shown("Trip")); assertTrue(shown("Todo")); assertTrue(shown("Handwritten"))
        assertFalse("Work-folder note shown in Notes", shown("Plan", substring = false))
        assertFalse("trashed note shown in Notes", shown("Old idea"))
        // No attachment placeholder character leaks into the list.
        assertFalse(shown("￼"))
        click("Folders")
        waitForText("Work"); waitForText("Recently Deleted"); waitForText("All iCloud")
        click("Work")
        waitForText("Plan")
    }

    @Test
    fun searchFiltersNotes() {
        launch()
        // "eggs" is on line 3 — only found by full-text search.
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("eggs")
        eventually("only Shopping matches") { shown("Shopping") && !shown("Trip") }
        // Search covers all folders, like Apple Notes: "beta" is in Work/Plan.
        rule.onAllNodes(hasSetTextAction())[0].performTextReplacement("beta")
        eventually("note from another folder found") { shown("Plan") && !shown("Shopping") }
    }

    @Test
    fun editingAutosavesToICloud() {
        launch()
        openNote("Shopping")
        editable(1).performTextReplacement("milk\neggs\nbread")
        eventually("body saved") { fake.bodyOf("N-SHOP") == "Shopping\nmilk\neggs\nbread" }
        assertEquals("Shopping", fake.titleOf("N-SHOP"))
        assertTrue("typed text still on screen", shown("bread"))
    }

    @Test
    fun typingDuringASaveIsNotLost() {
        launch()
        openNote("Shopping")
        val gate = CompletableDeferred<Unit>()
        fake.modifyGate = gate
        editable(1).performTextReplacement("milk\neggs\nbread")
        eventually("first save in flight") { fake.modifyWaiting }
        editable(1).performTextReplacement("milk\neggs\nbread\nbutter")
        fake.modifyGate = null
        gate.complete(Unit)
        eventually("second edit saved") { fake.bodyOf("N-SHOP") == "Shopping\nmilk\neggs\nbread\nbutter" }
        assertTrue("text typed during the save is still on screen", shown("butter"))
    }

    @Test
    fun editFromAnotherDeviceAppearsInOpenNote() {
        launch()
        openNote("Shopping")
        fake.editOnMac("N-SHOP", "Shopping\nmilk\neggs\nfrom mac")
        resumeApp()
        eventually("remote edit visible") { shown("from mac") }
    }

    @Test
    fun macEditAppearsWithoutAnyRefresh() {
        // Real timing: the app polls iCloud on its own; no resume, no pull-to-refresh.
        SyncConfig.periodicSync = true
        SyncConfig.zonePollMs = 500
        launch()
        openNote("Shopping")
        fake.editOnMac("N-SHOP", "Shopping\nmilk\neggs\ntyped on mac", keepDate = true)
        eventually("Mac edit visible in the open note") { shown("typed on mac") }
    }

    @Test
    fun macEditMovesNoteToTopEvenWithStaleDate() {
        SyncConfig.periodicSync = true
        SyncConfig.zonePollMs = 500
        launch()
        // Todo is the oldest note in Notes; edit it on the Mac without a new date.
        fake.editOnMac("N-TODO", "Todo\nbuy milk and bread", keepDate = true)
        eventually("Todo moved above Shopping with its new preview") {
            shown("buy milk and bread") && run {
                val todo = rule.onAllNodesWithText("Todo", useUnmergedTree = true).fetchSemanticsNodes().first()
                val shop = rule.onAllNodesWithText("Shopping", useUnmergedTree = true).fetchSemanticsNodes().first()
                todo.boundsInRoot.top < shop.boundsInRoot.top
            }
        }
    }

    @Test
    fun noteCreatedOnMacAppearsInList() {
        SyncConfig.periodicSync = true
        SyncConfig.zonePollMs = 500
        launch()
        fake.createOnMac("N-NEWMAC", "Fresh idea\nfrom the mac")
        eventually("new Mac note listed") { shown("Fresh idea") }
    }

    @Test
    fun remoteAndLocalEditsAreMerged() {
        SyncConfig.autosaveDelayMs = 600_000 // keep the local edit unsaved
        launch()
        openNote("Shopping")
        editable(1).performTextReplacement("milk\neggs\nlocal line")
        fake.editOnMac("N-SHOP", "Shopping list\nmilk\neggs")
        resumeApp()
        eventually("remote title merged in") { shown("Shopping list") }
        assertTrue("local edit kept", shown("local line"))
        click("Done")
        eventually("merged text saved") { fake.bodyOf("N-SHOP") == "Shopping list\nmilk\neggs\nlocal line" }
    }

    @Test
    fun createsANewNoteInTheCurrentFolder() {
        launch()
        clickDescription("New note")
        editable(0).performTextReplacement("Groceries")
        editable(1).performTextReplacement("apples")
        eventually("note created") {
            fake.noteNamesWithBody("Groceries\napples").isNotEmpty()
        }
        val rn = fake.noteNamesWithBody("Groceries\napples").single()
        assertEquals(FakeICloud.DEFAULT, fake.folderOf(rn))
        assertEquals("Groceries", fake.titleOf(rn))
    }

    @Test
    fun deleteMovesNoteToRecentlyDeleted() {
        launch()
        openNote("Shopping")
        clickDescription("More")
        click("Delete")
        eventually("moved to trash") { fake.folderOf("N-SHOP") == FakeICloud.TRASH }
        assertNotNull("note must not be erased", fake.records["N-SHOP"])
        eventually("back on the list without it") { shown("Trip") && !shown("Shopping") }
    }

    @Test
    fun recoverFromRecentlyDeleted() {
        launch()
        click("Folders")
        click("Recently Deleted")
        openNote("Old idea")
        clickDescription("More")
        click("Recover")
        eventually("recovered to Notes") { fake.folderOf("N-OLD") == FakeICloud.DEFAULT }
    }

    @Test
    fun deletePermanentlyFromRecentlyDeleted() {
        launch()
        click("Folders")
        click("Recently Deleted")
        openNote("Old idea")
        clickDescription("More")
        click("Delete Permanently")
        waitForText("Delete permanently?")
        clickLast("Delete")
        eventually("erased") { !fake.records.containsKey("N-OLD") }
    }

    @Test
    fun moveNoteToAnotherFolder() {
        launch()
        openNote("Shopping")
        clickDescription("More")
        click("Move to Folder…")
        click("Work")
        eventually("moved to Work") { fake.folderOf("N-SHOP") == "F-WORK" }
    }

    @Test
    fun photoAttachmentRendersAndCanBeDeleted() {
        launch()
        openNote("Trip")
        eventually("photo rendered") {
            rule.onAllNodesWithContentDescription("Image attachment").fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse(shown("￼"))
        clickDescription("Image attachment")
        waitForText("Save to Photos"); waitForText("Copy")
        click("Delete")
        waitForText("Delete image?")
        clickLast("Delete")
        eventually("anchor removed from text") { fake.bodyOf("N-TRIP")?.contains('￼') == false }
        eventually("attachment records deleted") {
            !fake.records.containsKey("ATT-PNG") && !fake.records.containsKey("MEDIA-1")
        }
        assertEquals("Trip\n\nafter", fake.bodyOf("N-TRIP"))
    }

    @Test
    fun pencilDrawingRendersFromFallbackImage() {
        launch()
        openNote("Handwritten")
        eventually("drawing rendered") {
            rule.onAllNodesWithContentDescription("Drawing").fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse("no OBJ placeholder", shown("￼"))
        assertTrue("fallback image downloaded", fake.downloaded.any { it.contains("/B/fallback/") })
    }

    @Test
    fun imagesStayVisibleWhileEditing() {
        launch()
        openNote("Trip")
        eventually("photo rendered") {
            rule.onAllNodesWithContentDescription("Image attachment").fetchSemanticsNodes().isNotEmpty()
        }
        click("after") // enter edit mode by tapping the text
        eventually("editing with image visible") {
            rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2 &&
                rule.onAllNodesWithContentDescription("Image attachment").fetchSemanticsNodes().isNotEmpty()
        }
        val last = rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size - 1
        editable(last).performTextReplacement("after edit")
        eventually("saved around the image") { fake.bodyOf("N-TRIP") == "Trip\n￼\nafter edit" }
        assertTrue("image anchor kept", fake.spansOf("N-TRIP").any { it.isAttachment && it.attachmentRecordName == "ATT-PNG" })
    }

    @Test
    fun checklistItemCanBeTicked() {
        launch()
        openNote("Todo")
        clickDescription("Unchecked")
        eventually("checked state saved") {
            fake.spansOf("N-TODO").any { it.style == NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST && it.checked }
        }
    }

    @Test
    fun staleSessionIsRefreshedTransparently() {
        fake.failNextCloudKitWith = 421
        launch()
        assertEquals(2, fake.requestLog.count { it.contains("/setup/ws/1/validate") })
    }

    @Test
    fun expiredSessionReturnsToSignIn() {
        fake.validateStatus = 421
        launch(waitFor = null)
        eventually("cookies cleared for a fresh sign-in") { CookieReader.store.getCookie("https://www.icloud.com") == null }
        assertFalse(shown("Shopping"))
    }

    @Test
    fun failedSaveKeepsTextAndRetriesOnNextEdit() {
        launch()
        openNote("Shopping")
        fake.failNextCloudKitWith = 503
        editable(1).performTextReplacement("milk\neggs\nbread")
        eventually("error shown") { shown("Couldn't save") }
        assertTrue("draft kept", shown("bread"))
        editable(1).performTextReplacement("milk\neggs\nbread\njam")
        eventually("saved after retry") { fake.bodyOf("N-SHOP") == "Shopping\nmilk\neggs\nbread\njam" }
    }
}
