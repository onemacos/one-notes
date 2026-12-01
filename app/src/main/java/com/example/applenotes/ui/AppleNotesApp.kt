package com.example.applenotes.ui

import android.annotation.SuppressLint
import android.util.Log
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.Intent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import com.example.applenotes.auth.AppleNotesSession
import com.example.applenotes.auth.SessionExpiredException
import com.example.applenotes.auth.CookieReader
import com.example.applenotes.auth.DeviceIdentity
import com.example.applenotes.auth.ICloudSession
import com.example.applenotes.auth.USER_AGENT
import com.example.applenotes.client.AppleNotesClient
import com.example.applenotes.client.extractReferenceRecordName
import com.example.applenotes.client.noteSummaryOf
import com.example.applenotes.client.SyncTokenExpiredException
import com.example.applenotes.client.ChangedRecord
import com.example.applenotes.client.AttachmentAssets
import com.example.applenotes.client.FolderSummary
import com.example.applenotes.client.NoteRecord
import com.example.applenotes.client.NoteSummary
import com.example.applenotes.proto.NoteAppender
import com.example.applenotes.proto.NoteBodyEditor
import com.example.applenotes.proto.NoteConflictException
import com.example.applenotes.proto.TextMerge
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

private const val TAG = "AppleNotesUi"
private const val ICLOUD_NOTES_URL = "https://www.icloud.com/notes"

private sealed interface ScreenState {
    data object Splash : ScreenState
    data object Login : ScreenState
    data class Loading(val msg: String) : ScreenState
    data class Error(val msg: String) : ScreenState
    data class NotesList(
        val session: ICloudSession,
        val notes: List<NoteSummary>,
        val folders: List<FolderSummary>,
        /**
         * Currently-selected folder recordName. Null = "All notes" pseudo-folder
         * (every note across user-visible folders). Use [TRASH_RECORD_NAME] to
         * show Recently Deleted explicitly.
         */
        val selectedFolder: String? = "DefaultFolder-CloudKit",
        /** True while the iOS-style Folders screen is shown instead of the list. */
        val showingFolders: Boolean = false,
    ) : ScreenState
    /**
     * Detail keeps the cached [notesCache] from the list view so back-nav
     * restores the list instantly without a `fetchRecents` round trip.
     * `notesCache` is updated in place when we save (replacing the just-saved
     * note's summary) so the user sees the new snippet on return.
     */
    data class Detail(
        val session: ICloudSession,
        val record: NoteRecord,
        val notesCache: List<NoteSummary>,
        val folders: List<FolderSummary>,
        val selectedFolder: String?,
        /**
         * Set when this Detail represents a brand-new note that has NOT yet
         * been written to iCloud. The first save calls `createNote` with the
         * user's typed content (title + body in one shot); subsequent saves
         * use `modifyNoteBody`. We match iCloud.com's pattern: it never does
         * empty-create-then-modify — it only creates the record once there's
         * content to write. Empty-create + modify races Mac's notesync
         * housekeeping and produces records Mac later trashes.
         *
         * When non-null, [record] is a stub (recordChangeTag = null,
         * recordName = "", empty fields).
         */
        val pendingFolderRef: kotlinx.serialization.json.JsonElement? = null,
        /**
         * Stable identity of the open editor. Survives saves (new
         * recordChangeTag) and draft → created (new recordName), so the
         * editor's in-progress text is never re-initialised under the user.
         */
        val editorKey: String = record.recordName,
    ) : ScreenState
}


/** Sync timing knobs (tests shorten or disable them). */
internal object SyncConfig {
    /** How often to ask iCloud for zone changes while the app is in front. */
    @Volatile var zonePollMs: Long = 2_500L // iCloud.com polls changes/zone every ~2.5 s
    /** Idle time after the last keystroke before autosaving. */
    @Volatile var autosaveDelayMs: Long = 1_200L
    /** Periodic polling on/off (resume-triggered syncs always run). */
    @Volatile var periodicSync: Boolean = true
}

@Composable
fun AppleNotesApp(
    httpClientFactory: () -> HttpClient = { HttpClient(OkHttp) { expectSuccess = false } },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cookieReader = remember { CookieReader() }
    val httpClient = remember { httpClientFactory() }
    // Current CloudKit zone sync token; zone-changes pulls start from here.
    var zoneToken by remember { mutableStateOf<String?>(null) }
    // Full-text search index: recordName → note text. Filled on first search
    // (batched lookups), on opening a note, and from zone changes.
    var noteTexts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var searchIndexing by remember { mutableStateOf(false) }

    var state by remember { mutableStateOf<ScreenState>(ScreenState.Splash) }
    var saving by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var quietRefreshing by remember { mutableStateOf(false) }
    var ourReplicaUuid by remember { mutableStateOf<ByteArray?>(null) }
    var lastSavedHint by remember { mutableStateOf<String?>(null) }
    var lastSavedAtMs by remember { mutableStateOf<Long?>(null) }
    // Attachment records to delete from iCloud once the note text without
    // their anchors has saved successfully.
    val pendingAttachmentDeletes = remember { mutableListOf<String>() }
    // One save at a time: autosave, Done, back and pause can all fire; running
    // them concurrently caused false CONFLICTs and duplicate creates.
    val saveMutex = remember { kotlinx.coroutines.sync.Mutex() }
    // Bumped when a save starts; remote polls started earlier are discarded.
    var saveGeneration by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    // First-launch alpha disclaimer. Block all app behaviour behind this — we
    // don't even start the auth bootstrap until the user has acknowledged.
    var alphaAck by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        alphaAck = com.example.applenotes.AlphaWarning.isAcknowledged(context)
    }
    if (alphaAck == false) {
        AlphaWarningDialog(onAcknowledge = {
            scope.launch {
                com.example.applenotes.AlphaWarning.acknowledge(context)
                alphaAck = true
            }
        })
        return
    }
    if (alphaAck == null) {
        // Still loading the ack flag — render nothing; the splash theme is
        // still showing underneath.
        return
    }

    LaunchedEffect(Unit) {
        // Load (or generate on first run) our stable per-device replica UUID.
        // Same UUID for every note we ever edit on this install; getting a
        // fresh one every session would burn through Apple's per-note replica cap.
        val uuid = runCatching { DeviceIdentity.getOrCreate(context) }.getOrElse { e ->
            // Storage unavailable: use a session-only id rather than failing
            // to start. (Normally the id is persisted so this device is one
            // stable replica in the note CRDT.)
            Log.w(TAG, "device identity store failed; using temporary id", e)
            ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
                .also { it[6] = ((it[6].toInt() and 0x0F) or 0x40).toByte(); it[8] = ((it[8].toInt() and 0x3F) or 0x80).toByte() }
        }
        ourReplicaUuid = uuid
        Log.i(TAG, "device replica uuid=${DeviceIdentity.hexEncode(uuid)}")
    }

    // Run /validate, retrying briefly: right after sign-in iCloud can still be
    // finishing its cookie handshake, and a single early failure used to
    // dump the user on an error screen ("kicked out after login").
    suspend fun validateWithRetry(attempts: Int): ICloudSession {
        var last: Throwable? = null
        repeat(attempts) { i ->
            val r = AppleNotesSession(httpClient, cookieReader).bootstrap()
            r.onSuccess { return it }
            last = r.exceptionOrNull()
            Log.w(TAG, "validate attempt ${i + 1}/$attempts failed: ${last?.message}")
            if (i < attempts - 1) delay(1500L * (i + 1))
        }
        throw last ?: IllegalStateException("validate failed")
    }

    suspend fun bootstrap(attempts: Int = 2): ScreenState = try {
        val session = validateWithRetry(attempts)
        val client = AppleNotesClient(httpClient, session)
        val notes = client.fetchRecents(limit = 1000)
            .filter { !it.deleted }
            .sortedByDescending { it.modificationTimestampMs ?: 0L }
        zoneToken = client.lastSyncToken
        val folderIds = notes.mapNotNull { it.folderRecordName }.toSet()
        val folders = runCatching { client.lookupFolders(folderIds) }.getOrElse {
            Log.w(TAG, "lookupFolders failed; falling back to ID-only list", it)
            folderIds.map { rn ->
                FolderSummary(
                    recordName = rn,
                    displayName = null,
                    isTrash = rn == TRASH_RECORD_NAME,
                    isDefault = rn == DEFAULT_FOLDER_RECORD_NAME,
                )
            }
        }
        ScreenState.NotesList(session, notes, folders)
    } catch (e: SessionExpiredException) {
        Log.w(TAG, "session expired at bootstrap — back to sign-in", e)
        // Drop the dead cookies, or the login WebView would instantly
        // "detect" the stale token and loop.
        cookieReader.clearAuthCookies()
        ScreenState.Login
    } catch (e: Throwable) {
        Log.e(TAG, "bootstrap failed", e)
        ScreenState.Error(e.message ?: e.toString())
    }

    suspend fun refreshList(session: ICloudSession): List<NoteSummary> =
        AppleNotesClient(httpClient, session).fetchRecents(limit = 1000)
            .filter { !it.deleted }
            .sortedByDescending { it.modificationTimestampMs ?: 0L }

    LaunchedEffect(Unit) {
        // On launch, check for existing session cookies and try to restore.
        Log.i(TAG, "launch: signed-in cookie present=${cookieReader.hasAuthToken()}")
        state = if (cookieReader.hasAuthToken()) {
            ScreenState.Loading("Restoring session…").also {
                scope.launch { state = bootstrap() }
            }
        } else {
            ScreenState.Login
        }
    }

    // ---- Live sync (iCloud.com's mechanism): pull zone changes since our
    // sync token every few seconds while in front, and on every resume.
    // Updates the list and, unless a save is in flight, the open note
    // (the editor merges remote edits into local typing).
    val syncMutex = remember { kotlinx.coroutines.sync.Mutex() }
    // When we saw each note change. Apple's clients often don't bump a note's
    // ModificationDate when you edit an existing note (observed Dec 2026: an
    // edit synced within seconds but its date stayed ~20 h old), so ordering
    // by the server date alone left freshly edited notes buried with old times.
    val seenChangeAt = remember { HashMap<String, Long>() }
    // Shown under the note count when syncing is failing, so it's never silent.
    var syncProblem by remember { mutableStateOf<String?>(null) }
    fun withSeenTimes(list: List<NoteSummary>): List<NoteSummary> = list.map { n ->
        val seen = seenChangeAt[n.recordName] ?: return@map n
        if ((n.modificationTimestampMs ?: 0L) >= seen) n else n.copy(modificationTimestampMs = seen)
    }.sortedByDescending { it.modificationTimestampMs ?: 0L }
    suspend fun syncOnce() {
        val token = zoneToken ?: return
        val session = when (val st = state) {
            is ScreenState.NotesList -> st.session
            is ScreenState.Detail -> st.session
            else -> return
        }
        if (saving || !syncMutex.tryLock()) return
        try {
            val gen = saveGeneration
            val client = AppleNotesClient(httpClient, session)
            var tok = token
            val changed = mutableListOf<ChangedRecord>()
            var pages = 0
            do {
                val z = client.fetchZoneChanges(tok)
                changed += z.records
                tok = z.syncToken ?: tok
                pages++
            } while (z.moreComing && pages < 5)
            // A save started meanwhile: drop this pull and keep the old token,
            // so the next tick re-reads these changes after the save lands.
            if (saving || gen != saveGeneration) return
            zoneToken = tok
            syncProblem = null
            val noteChanges = changed.filter { it.record.recordType == "Note" || it.deleted }
            if (noteChanges.isEmpty()) return
            val observedAt = System.currentTimeMillis()
            noteChanges.forEach { if (!it.deleted) seenChangeAt[it.record.recordName] = observedAt }
            // Keep the search index current.
            if (noteTexts.isNotEmpty()) {
                val updated = noteTexts.toMutableMap()
                for (c in noteChanges) {
                    if (c.deleted) updated.remove(c.record.recordName)
                    else c.record.stringField("TextDataEncrypted")
                        ?.let { NoteBodyEditor.readVisibleTextFromBase64(it) }
                        ?.let { updated[c.record.recordName] = it }
                }
                noteTexts = updated
            }
            fun patch(list: List<NoteSummary>): List<NoteSummary> {
                val byName = LinkedHashMap<String, NoteSummary>()
                list.forEach { byName[it.recordName] = it }
                for (c in noteChanges) {
                    val rn = c.record.recordName
                    if (c.deleted) { byName.remove(rn); continue }
                    val sum = noteSummaryOf(c.record)
                    if (sum.deleted) byName.remove(rn) else byName[rn] = sum
                }
                return withSeenTimes(byName.values.toList())
            }
            // Folders referenced for the first time (e.g. created on a Mac) are looked up below.
            when (val st = state) {
                is ScreenState.NotesList -> {
                    val notes = patch(st.notes)
                    val missing = notes.mapNotNull { it.folderRecordName }.toSet() - st.folders.map { it.recordName }.toSet()
                    val folders = if (missing.isEmpty()) st.folders
                        else st.folders + runCatching { client.lookupFolders(missing) }.getOrDefault(emptyList())
                    state = st.copy(notes = notes, folders = folders)
                }
                is ScreenState.Detail -> {
                    val mine = noteChanges.firstOrNull { it.record.recordName == st.record.recordName }
                    var fresh = mine?.record?.takeIf {
                        !mine.deleted && it.recordChangeTag != st.record.recordChangeTag
                    }
                    // Changes normally carry the full text; if one ever doesn't,
                    // fetch the note rather than miss the edit.
                    if (fresh != null && !fresh.rawFields.containsKey("TextDataEncrypted")) {
                        fresh = runCatching { client.lookupNote(fresh!!.recordName) }.getOrNull()
                    }
                    if (saving || gen != saveGeneration) return
                    if (mine != null && (mine.deleted || noteSummaryOf(mine.record).deleted)) {
                        lastSavedHint = "This note was deleted on another device."
                    }
                    state = st.copy(
                        record = fresh ?: st.record,
                        notesCache = patch(st.notesCache),
                    )
                }
                else -> {}
            }
        } catch (e: SyncTokenExpiredException) {
            Log.w(TAG, "sync token expired — full refresh", e)
            zoneToken = null
            val session = (state as? ScreenState.NotesList)?.session ?: (state as? ScreenState.Detail)?.session
            if (session != null) runCatching {
                val client = AppleNotesClient(httpClient, session)
                val notes = withSeenTimes(client.fetchRecents(limit = 1000).filter { !it.deleted })
                zoneToken = client.lastSyncToken
                when (val now = state) {
                    is ScreenState.NotesList -> state = now.copy(notes = notes)
                    is ScreenState.Detail -> state = now.copy(notesCache = notes)
                    else -> {}
                }
            }
        } catch (e: SessionExpiredException) {
            cookieReader.clearAuthCookies()
            state = ScreenState.Login
        } catch (e: Throwable) {
            Log.w(TAG, "zone sync failed (will retry)", e)
            syncProblem = if (e is java.io.IOException) "Offline — will sync when connected" else "Can't sync right now — retrying"
        } finally {
            syncMutex.unlock()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(SyncConfig.zonePollMs)
            if (SyncConfig.periodicSync &&
                lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            ) syncOnce()
        }
    }
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) scope.launch { syncOnce() }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    when (val s = state) {
        ScreenState.Splash -> CenteredSpinner("Starting up…")
        ScreenState.Login -> LoginScreen(
            onCookiesArrived = {
                scope.launch {
                    state = ScreenState.Loading("Signing in…")
                    // Let icloud.com finish setting the rest of its session
                    // cookies before we leave the WebView.
                    delay(1200)
                    cookieReader.flush()
                    state = bootstrap(attempts = 4)
                }
            },
        )
        is ScreenState.Loading -> CenteredSpinner(s.msg)
        is ScreenState.Error -> ErrorScreen(
            message = s.msg,
            onRetry = {
                scope.launch {
                    state = ScreenState.Loading("Retrying…")
                    state = bootstrap()
                }
            },
            onSignOut = {
                cookieReader.clearAuthCookies()
                state = ScreenState.Login
            },
        )
        is ScreenState.NotesList -> {
        val createNote: () -> Unit = {
                scope.launch {
                    val uuid = ourReplicaUuid
                    if (uuid == null) {
                        state = ScreenState.Error("Device replica UUID not loaded yet — try again in a moment.")
                        return@launch
                    }
                    state = ScreenState.Loading("Creating note…")
                    state = try {
                        val client = AppleNotesClient(httpClient, s.session)
                        // Grab a Folder CKReference from any existing note in
                        // the user-visible set. We need this BEFORE the user
                        // types anything because createNote requires a folder
                        // ref. Prefer the currently-selected folder so the
                        // new note lands where the user is browsing.
                        val sample = s.notes
                            .firstOrNull { it.folderRecordName == s.selectedFolder && s.selectedFolder != TRASH_RECORD_NAME }
                            ?: s.notes.firstOrNull { it.folderRecordName != TRASH_RECORD_NAME }
                            ?: error("No existing note to copy folder reference from")
                        val sampleRecord = client.lookupNote(sample.recordName)
                        val folderRef = sampleRecord.rawFields["Folder"]
                            ?: error("Sample note has no Folder field")
                        // DEFERRED CREATE: do NOT call createNote yet. iCloud.com
                        // doesn't either — clicking "new note" just opens an
                        // empty editor; the server-side record only gets
                        // created on the first save with the user's actual
                        // content. Empty-create-then-modify races Mac's
                        // notesync housekeeping and produces records that
                        // Mac later trashes (we observed this: notes appearing
                        // briefly then vanishing on Mac restart).
                        //
                        // The draft gets a unique local recordName ("draft-<uuid>")
                        // so the post-save state-update can disambiguate
                        // multiple drafts in flight (back, FAB-again, type,
                        // save races back into the original Detail).
                        val draftId = "draft-" + java.util.UUID.randomUUID().toString()
                        val draftRecord = NoteRecord(
                            recordName = draftId,
                            recordType = "Note",
                            recordChangeTag = null,
                            rawFields = emptyMap(),
                        )
                        ScreenState.Detail(
                            session = s.session,
                            record = draftRecord,
                            notesCache = s.notes,
                            folders = s.folders,
                            selectedFolder = s.selectedFolder,
                            pendingFolderRef = folderRef,
                        )
                    } catch (e: Throwable) {
                        Log.e(TAG, "createNote (folder lookup) failed", e)
                        ScreenState.Error(e.message ?: e.toString())
                    }
                }
        }
        // Pull-to-refresh / menu refresh: reload in place (no full-screen
        // spinner), then patch whichever list state is current when it lands.
        val runRefresh: (Boolean) -> Unit = { showSpinner ->
            if (!refreshing && !quietRefreshing) scope.launch {
                if (showSpinner) refreshing = true else quietRefreshing = true
                try {
                    val client = AppleNotesClient(httpClient, s.session)
                    val notes = withSeenTimes(client.fetchRecents(limit = 1000).filter { !it.deleted })
                    client.lastSyncToken?.let { zoneToken = it }
                    val folderIds = notes.mapNotNull { it.folderRecordName }.toSet()
                    val folders = runCatching { client.lookupFolders(folderIds) }.getOrElse { s.folders }
                    val current = state
                    if (current is ScreenState.NotesList) {
                        state = current.copy(notes = notes, folders = folders)
                    }
                } catch (e: SessionExpiredException) {
                    cookieReader.clearAuthCookies()
                    state = ScreenState.Login
                } catch (e: Throwable) {
                    Log.e(TAG, "refresh failed", e)
                    // Background refreshes fail silently (e.g. offline); only a
                    // refresh the user asked for shows an error.
                    if (showSpinner) state = ScreenState.Error(e.message ?: e.toString())
                } finally {
                    refreshing = false
                    quietRefreshing = false
                }
            }
        }
        val refresh: () -> Unit = { runRefresh(true) }
        // Fallback when there's no sync token yet: one quiet full refresh on arrival.
        LaunchedEffect(Unit) { if (zoneToken == null) runRefresh(false) }
        val signOut: () -> Unit = {
            cookieReader.clearAuthCookies()
            state = ScreenState.Login
        }
        if (s.showingFolders) {
            FoldersScreen(
                folders = s.folders,
                allNotes = s.notes,
                refreshing = refreshing,
                onSelectFolder = { rn -> state = s.copy(selectedFolder = rn, showingFolders = false) },
                onCreateNote = createNote,
                onRefresh = refresh,
                onSignOut = signOut,
            )
        } else {
            NotesListScreen(
                allNotes = s.notes,
                folders = s.folders,
                selectedFolder = s.selectedFolder,
                refreshing = refreshing,
                onShowFolders = { state = s.copy(showingFolders = true) },
                onSelect = { note ->
                    scope.launch {
                        state = ScreenState.Loading("Loading note…")
                        state = try {
                            val rec = AppleNotesClient(httpClient, s.session).lookupNote(note.recordName)
                            ScreenState.Detail(s.session, rec, s.notes, s.folders, s.selectedFolder)
                        } catch (e: SessionExpiredException) {
                            cookieReader.clearAuthCookies()
                            ScreenState.Login
                        } catch (e: Throwable) {
                            ScreenState.Error(e.message ?: e.toString())
                        }
                    }
                },
                onRefresh = refresh,
                onCreateNote = createNote,
                onSignOut = signOut,
                noteTexts = noteTexts,
                searchIndexing = searchIndexing,
                syncStatus = syncProblem,
                onSearchStarted = {
                    val missing = s.notes.map { it.recordName }.filter { it !in noteTexts }
                    if (missing.isNotEmpty() && !searchIndexing) scope.launch {
                        searchIndexing = true
                        try {
                            val client = AppleNotesClient(httpClient, s.session)
                            // Newest first, so likely hits arrive early.
                            for (chunk in missing.chunked(100)) {
                                val got = client.fetchNoteTexts(chunk)
                                noteTexts = noteTexts + got
                            }
                        } catch (e: Throwable) {
                            Log.w(TAG, "search indexing failed", e)
                        } finally {
                            searchIndexing = false
                        }
                    }
                },
            )
        }
        }
        is ScreenState.Detail -> NoteDetailScreen(
            record = s.record,
            editorKey = s.editorKey,
            onCheckRemote = { syncOnce() },
            folders = s.folders,
            inTrash = s.record.rawFields["Folder"]?.let(::extractReferenceRecordName) == TRASH_RECORD_NAME,
            onMoveTo = { target ->
                scope.launch {
                    if (s.record.recordChangeTag == null) {
                        // Unsaved draft: nothing in iCloud to move/delete.
                        state = ScreenState.NotesList(s.session, s.notesCache, s.folders, s.selectedFolder)
                        return@launch
                    }
                    saveMutex.withLock {
                        saving = true
                        saveGeneration++
                        val cur = (state as? ScreenState.Detail)?.takeIf { it.editorKey == s.editorKey } ?: s
                        try {
                            val moved = AppleNotesClient(httpClient, cur.session).moveNote(cur.record, target)
                            val patched = cur.notesCache.map {
                                if (it.recordName == moved.recordName) it.copy(folderRecordName = target) else it
                            }
                            state = if (target == TRASH_RECORD_NAME) {
                                // Deleted → back to the list, like Apple Notes.
                                ScreenState.NotesList(cur.session, patched, cur.folders, cur.selectedFolder)
                            } else {
                                lastSavedHint = "Moved to ${folderDisplayName(target, cur.folders)}"
                                cur.copy(record = moved, notesCache = patched)
                            }
                        } catch (e: SessionExpiredException) {
                            cookieReader.clearAuthCookies()
                            state = ScreenState.Login
                        } catch (e: Throwable) {
                            Log.e(TAG, "move failed", e)
                            lastSavedHint = "Couldn't move the note: ${e.message}".take(160)
                        } finally {
                            saving = false
                        }
                    }
                }
            },
            backLabel = folderDisplayName(s.selectedFolder, s.folders),
            saving = saving,
            savedHint = lastSavedHint,
            lastSavedAtMs = lastSavedAtMs,
            onHintShown = { lastSavedHint = null },
            onFetchAttachment = { rn ->
                runCatching {
                    AppleNotesClient(httpClient, s.session).lookupNote(rn)
                }.getOrNull()
            },
            onFetchAsset = { url ->
                AppleNotesClient(httpClient, s.session).fetchAssetBytes(url)
            },
            onQueueAttachmentDelete = { rn -> pendingAttachmentDeletes += rn },
            onBack = {
                // A deletion whose note save never landed must not remove the
                // attachment from iCloud.
                pendingAttachmentDeletes.clear()
                // Restore the cached list instantly. No network round trip —
                // `notesCache` was patched in place when we saved, so the snippet
                // for the just-edited note already reflects our changes.
                state = ScreenState.NotesList(s.session, s.notesCache, s.folders, s.selectedFolder)
            },
            onSave = { newBody, _, alsoExit, newSpans ->
                scope.launch {
                  saveMutex.withLock {
                    saving = true
                    saveGeneration++
                    // Base on the LATEST state for this editor, not the
                    // snapshot captured when this lambda was built — an
                    // earlier queued save may have changed the record.
                    val s = (state as? ScreenState.Detail)?.takeIf { it.editorKey == s.editorKey } ?: s
                    try {
                        val uuid = ourReplicaUuid
                            ?: error("Device replica UUID not loaded yet — try again in a moment.")
                        val client = AppleNotesClient(httpClient, s.session)
                        val (newTitle, newSnippet) = computeTitleAndSnippet(newBody)

                        val updated: NoteRecord
                        val patchedCache: List<NoteSummary>

                        if (s.record.recordChangeTag == null) {
                            // DRAFT: this is the first save for a FAB-created
                            // note. Call createNote with the typed content in
                            // one shot — matching iCloud.com's pattern. The
                            // proto produced by NoteCreator already has the
                            // full content as a single substring + matching
                            // attribute_run, so Mac's notesync sees a
                            // self-consistent record on first sight.
                            val folderRef = s.pendingFolderRef
                                ?: error("Draft has no folderRef — refresh first.")
                            // Split fullBodyForSave back into title + body the
                            // same way it was assembled upstream (line 945-950
                            // in NoteDetailScreen): the first '\n' is the
                            // title/body separator. computeTitleAndSnippet's
                            // `newTitle` is derived heuristically (first
                            // non-blank line, possibly trimmed) and would
                            // misbehave under leading whitespace / leading
                            // blank lines, duplicating content into the proto.
                            val firstNlIdx = newBody.indexOf('\n')
                            val createTitle = if (firstNlIdx < 0) newBody else newBody.substring(0, firstNlIdx)
                            val createBody = if (firstNlIdx < 0) "" else newBody.substring(firstNlIdx + 1)
                            Log.i(
                                TAG,
                                "save (draft→createNote): title='${createTitle.take(30)}' " +
                                    "body.len=${createBody.length} snippet='${newSnippet.take(30)}'",
                            )
                            updated = client.createNote(
                                title = createTitle,
                                body = createBody,
                                folderRef = folderRef,
                                ourReplicaUuid = uuid,
                            )
                            // Pre-pend a fresh summary into the cache so back-nav
                            // shows the new note immediately without a refetch.
                            val folderRecordName = com.example.applenotes.client.extractReferenceRecordName(folderRef)
                            val newSummary = NoteSummary(
                                recordName = updated.recordName,
                                title = newTitle,
                                snippet = newSnippet,
                                modificationTimestampMs = System.currentTimeMillis(),
                                deleted = false,
                                folderRecordName = folderRecordName,
                            )
                            patchedCache = listOf(newSummary) + s.notesCache
                        } else if (run {
                                val b64 = s.record.stringField("TextDataEncrypted")
                                val cur = b64?.let { NoteBodyEditor.readVisibleTextFromBase64(it) }
                                val curSpans = b64?.let {
                                    runCatching { NoteBodyEditor.parseAttributeRunsFromBase64(it) }.getOrNull()
                                }
                                cur == newBody && (newSpans == null || newSpans == curSpans)
                            }) {
                            // Already up to date (e.g. a queued save whose text
                            // an earlier save already sent) — no network call.
                            Log.i(TAG, "save: no changes vs iCloud, skipping")
                            updated = s.record
                            patchedCache = s.notesCache
                        } else {
                            // EXISTING NOTE: incremental modify path.
                            val tag = s.record.recordChangeTag!!
                            val textB64 = s.record.stringField("TextDataEncrypted")
                                ?: error("No body field on this note.")
                            val originalBody = NoteBodyEditor.readVisibleTextFromBase64(textB64)
                                ?: NoteBodyEditor.readTextFromBase64(textB64).orEmpty()
                            val now = System.currentTimeMillis() / 1000L
                            // Pure-append edits go through the cheap APPEND path
                            // (one new substring at the sentinel slot). Anything
                            // else (replace/insert/delete in the middle) goes
                            // through the splice path which mirrors iCloud.com's
                            // pattern: slot promotion + split-and-tombstone +
                            // fresh ts on tombstones + new chunks for inserts.
                            val isPureAppend = newBody.startsWith(originalBody) && newBody.length > originalBody.length
                            val newB64 = if (isPureAppend && newSpans == null) {
                                val appended = newBody.removePrefix(originalBody)
                                require(appended.isNotEmpty()) { "Pure-append marked but no new chars" }
                                NoteAppender.appendBase64(textB64, uuid, appended, now)
                            } else {
                                NoteAppender.setBodyBase64(textB64, uuid, newBody, now, newSpans)
                            }
                            val (oldTitle, oldSnippet) = computeTitleAndSnippet(originalBody)
                            Log.i(
                                TAG,
                                "save: title '${oldTitle.take(30)}'->'${newTitle.take(30)}' " +
                                    "snippet '${oldSnippet.take(30)}'->'${newSnippet.take(30)}'",
                            )
                            updated = client.modifyNoteBody(
                                s.record.recordName,
                                tag,
                                newB64,
                                newTitle = newTitle.takeIf { it != oldTitle },
                                newSnippet = newSnippet.takeIf { it != oldSnippet },
                                replicaVersionPassThroughB64 = s.record.stringField("ReplicaIDToNotesVersionDataEncrypted"),
                                rebase = { fresh ->
                                    // CONFLICT: the note changed elsewhere since we
                                    // loaded it. Three-way merge our edit onto the
                                    // fresh text instead of overwriting it.
                                    val freshB64 = fresh.stringField("TextDataEncrypted")
                                        ?: throw NoteConflictException("Note has no body on iCloud.")
                                    val freshBody = NoteBodyEditor.readVisibleTextFromBase64(freshB64)
                                        ?: throw NoteConflictException("Couldn't read the newer version from iCloud.")
                                    val merged = TextMerge.merge3(originalBody, newBody, freshBody)
                                        ?: throw NoteConflictException(
                                            "This note was edited on another device at the same spot. " +
                                                "Your text is still here — copy it, go back, and reopen the note.",
                                        )
                                    Log.i(TAG, "save conflict: merged (base=${originalBody.length} mine=${newBody.length} theirs=${freshBody.length} -> ${merged.length})")
                                    // Spans were computed against the old base; only
                                    // keep them when the text is exactly ours.
                                    val spans = if (merged == newBody && freshBody == originalBody) newSpans else null
                                    NoteAppender.setBodyBase64(freshB64, uuid, merged, now, spans)
                                },
                            )
                            // Patch the cached list summary for this note so when
                            // the user navigates back they see the updated
                            // snippet/title without a refetch.
                            patchedCache = s.notesCache.map { note ->
                                if (note.recordName == s.record.recordName) {
                                    note.copy(
                                        title = newTitle,
                                        snippet = newSnippet,
                                        modificationTimestampMs = System.currentTimeMillis(),
                                    )
                                } else note
                            }
                        }
                        // Defensive state update: the save coroutine may complete
                        // AFTER the user has navigated away (e.g. they tapped back,
                        // we triggered a save+exit, save took 500ms, user is now
                        // looking at the list). If the user is still on this same
                        // Detail, refresh with the updated record. If they've
                        // moved to NotesList, just patch its cache silently. Else
                        // (Error, Splash, Login, different Detail), leave alone.
                        //
                        // Match by recordName for both real notes (CloudKit ID)
                        // and drafts (the local "draft-<uuid>" we minted on FAB
                        // tap). This disambiguates if the user has multiple
                        // drafts in flight: each has its own draft ID, the
                        // save callback closure captured the originating
                        // draft's ID via `s`, and only the matching Detail
                        // gets replaced.
                        val current = state
                        val sameDetail = current is ScreenState.Detail &&
                            current.editorKey == s.editorKey
                        state = when {
                            sameDetail && current is ScreenState.Detail ->
                                if (alsoExit) ScreenState.NotesList(current.session, patchedCache, current.folders, current.selectedFolder)
                                else current.copy(record = updated, notesCache = patchedCache, pendingFolderRef = null)
                            current is ScreenState.NotesList ->
                                current.copy(notes = patchedCache)
                            else -> current
                        }
                        lastSavedAtMs = System.currentTimeMillis()
                        // The note no longer references these attachments —
                        // remove their files from iCloud too (best effort).
                        val toDelete = pendingAttachmentDeletes.toList()
                        pendingAttachmentDeletes.clear()
                        for (rn in toDelete) {
                            runCatching { client.deleteAttachment(rn) }
                                .onSuccess { Log.i(TAG, "deleted attachment $rn ($it records)") }
                                .onFailure { Log.w(TAG, "attachment $rn: iCloud cleanup failed", it) }
                        }
                    } catch (e: Throwable) {
                        Log.e(TAG, "save failed", e)
                        // Never throw away what the user typed: stay in (or
                        // return to) the editor with the draft intact and say
                        // why. Done / back retries the save.
                        val msg = when (e) {
                            is NoteConflictException -> e.message ?: "Edited on another device."
                            is SessionExpiredException ->
                                "Your iCloud sign-in expired, so this wasn't saved. Copy your text, then sign out and back in."
                            is java.io.IOException -> "No connection — not saved yet. Tap Done to try again."
                            else -> "Couldn't save: ${e.message ?: e.toString()}".take(200)
                        }
                        lastSavedHint = msg
                        val current = state
                        if (current is ScreenState.NotesList && alsoExit) {
                            // Exit raced ahead of the failure — reopen the note.
                            state = s
                        }
                    } finally {
                        saving = false
                    }
                  }
                }
            },
            onDelete = {
                scope.launch {
                    // Draft (never saved to iCloud): just discard locally,
                    // no network call needed.
                    if (s.record.recordChangeTag == null) {
                        state = ScreenState.NotesList(s.session, s.notesCache, s.folders, s.selectedFolder)
                        return@launch
                    }
                    // Permanent delete (only offered inside Recently Deleted;
                    // a normal Delete moves the note there via onMoveTo).
                    state = ScreenState.Loading("Deleting…")
                    state = try {
                        val tag = s.record.recordChangeTag!!
                        AppleNotesClient(httpClient, s.session).deleteNote(s.record.recordName, tag)
                        // Drop the deleted note from the cache and return to list.
                        ScreenState.NotesList(
                            s.session,
                            s.notesCache.filter { it.recordName != s.record.recordName },
                            s.folders,
                            s.selectedFolder,
                        )
                    } catch (e: Throwable) {
                        Log.e(TAG, "delete failed", e)
                        ScreenState.Error(e.message ?: e.toString())
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Notes One") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Something went wrong", style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onRetry) { Text("Retry") }
                Button(onClick = onSignOut) { Text("Sign in again") }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LoginScreen(onCookiesArrived: () -> Unit) {
    var detected by remember { mutableStateOf(false) }
    AndroidView(
        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        factory = { ctx ->
            // Configure cookies for the embedded idmsa.apple.com auth iframe.
            CookieManager.getInstance().setAcceptCookie(true)
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = USER_AGENT
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // Watch for X-APPLE-WEBAUTH-TOKEN landing in the cookie jar.
                        val cookies = CookieManager.getInstance().getCookie("https://www.icloud.com").orEmpty()
                        if (!detected && "X-APPLE-WEBAUTH-TOKEN" in cookies) {
                            detected = true
                            Log.i(TAG, "Login cookies detected (post URL=$url)")
                            onCookiesArrived()
                        }
                    }
                }
                loadUrl(ICLOUD_NOTES_URL)
            }
        },
    )
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier = clickable(onClick = onClick)

/**
 * Apple Notes derives Title and Snippet from the body's first non-empty line
 * (= title) and what follows (= snippet preview). The CloudKit `TitleEncrypted`
 * and `SnippetEncrypted` fields are server-cached copies of these — Apple's
 * clients (Mac, iCloud.com list view) treat them as the canonical visible
 * preview. Updating them along with TextDataEncrypted on every edit keeps
 * lists fresh and gives Mac a clean signal that the note actually changed.
 */
internal fun computeTitleAndSnippet(body: String): Pair<String, String> {
    // Attachment markers (U+FFFC) aren't text — a drawing-only line mustn't
    // become an "OBJ" title.
    val lines = body.split("\n").map { it.replace("\uFFFC", "") }
    val title = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val titleIdx = lines.indexOfFirst { it.isNotBlank() }
    val rest = if (titleIdx >= 0) lines.drop(titleIdx + 1) else emptyList()
    val snippet = rest.firstOrNull { it.isNotBlank() }?.trim()?.take(120).orEmpty()
    return title to snippet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDetailScreen(
    record: NoteRecord,
    editorKey: String = record.recordName,
    onCheckRemote: suspend () -> Unit = {},
    folders: List<FolderSummary> = emptyList(),
    inTrash: Boolean = false,
    onMoveTo: (String) -> Unit = {},
    backLabel: String,
    onBack: () -> Unit,
    onSave: (newBody: String, isPureAppend: Boolean, alsoExit: Boolean, newSpans: List<NoteBodyEditor.AttrSpan>?) -> Unit,
    onDelete: () -> Unit,
    saving: Boolean,
    savedHint: String? = null,
    lastSavedAtMs: Long? = null,
    onHintShown: () -> Unit = {},
    onFetchAttachment: (suspend (String) -> NoteRecord?)? = null,
    onQueueAttachmentDelete: (String) -> Unit = {},
    onFetchAsset: (suspend (String) -> ByteArray?)? = null,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val shareContext = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Set when the last save attempt failed; cleared by a successful save.
    var saveFailed by remember(editorKey) { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    LaunchedEffect(lastSavedAtMs) { saveFailed = false }
    LaunchedEffect(savedHint) {
        if (savedHint != null) {
            saveFailed = true
            snackbarHostState.showSnackbar(savedHint)
            onHintShown()
        }
    }
    val originalBody = remember(record.recordName, record.recordChangeTag) {
        record.stringField("TextDataEncrypted")?.let { b64 ->
            runCatching { NoteBodyEditor.readVisibleTextFromBase64(b64) }.getOrNull()
                ?: runCatching { NoteBodyEditor.readTextFromBase64(b64) }.getOrNull()
        }.orEmpty()
    }
    // Apple Notes stores the title as the first line of the body. We split the
    // raw originalBody into two editable pieces:
    //   - `titleDraft`  → rendered as a TextField inside the top app bar
    //   - `bodyDraft`   → rendered as the main BasicTextField below
    // On save we re-assemble `titleDraft + "\n" + bodyDraft` (omitting the
    // separator if either piece is empty) so the underlying CloudKit body
    // shape stays identical to what Mac expects (first line == title).
    // When the first line is (or contains) an attachment — e.g. a note that
    // is just an Apple Pencil drawing — there is no text title. Show the
    // whole note as content so the drawing renders, and keep the bytes we
    // save identical (title "" + body == originalBody).
    val titleIsAttachment = remember(originalBody) {
        originalBody.substringBefore('\n').contains('\uFFFC')
    }
    val initialTitle = remember(originalBody) {
        val firstNl = originalBody.indexOf('\n')
        when {
            titleIsAttachment -> ""
            firstNl < 0 -> originalBody
            else -> originalBody.substring(0, firstNl)
        }
    }
    val initialBody = remember(originalBody) {
        val firstNl = originalBody.indexOf('\n')
        when {
            titleIsAttachment -> originalBody
            firstNl < 0 -> ""
            else -> originalBody.substring(firstNl + 1)
        }
    }
    var titleDraft by remember(editorKey) {
        mutableStateOf(initialTitle)
    }
    var bodyDraft by remember(editorKey) {
        mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(initialBody))
    }
    val fullBodyForSave = when {
        titleDraft.isEmpty() && bodyDraft.text.isEmpty() -> ""
        titleDraft.isEmpty() -> bodyDraft.text
        bodyDraft.text.isEmpty() -> titleDraft
        else -> "$titleDraft\n${bodyDraft.text}"
    }
    // isModified is computed after spansDraft is declared below — see further down.
    val isPureAppend = remember(fullBodyForSave, originalBody) {
        fullBodyForSave.startsWith(originalBody) && fullBodyForSave.length > originalBody.length
    }
    var isModified = fullBodyForSave != originalBody

    // Parse the note's attribute_runs once per record load — kept around so
    // the splice path in NoteAppender can preserve paragraph styles through
    // edits (Phase D1). Display-time formatting via VisualTransformation is
    // a future enhancement; for now the editor shows plain text.
    val attrSpans = remember(record.recordName, record.recordChangeTag) {
        record.stringField("TextDataEncrypted")?.let { b64 ->
            runCatching { NoteBodyEditor.parseAttributeRunsFromBase64(b64) }.getOrNull()
        }.orEmpty()
    }
    // attrSpans cover the FULL visible text including the title line (which
    // we render separately in the app bar). Trim the title's worth of spans
    // off the front so styleAt indexes align with `initialBody`. Computed
    // from spansDraft so toolbar/tap mutations are reflected live.
    // (spansDraft is declared below; we wrap in remember after that.)
    // Default to the formatted view when the note has any non-body paragraph
    // style (heading, bullets, checkboxes, etc.). Plain notes go straight to
    // the editor — no extra tap needed. Tapping the formatted view drops
    // into the editor; we don't auto-toggle back, to avoid losing edits.
    val bodyAttrSpansInit = remember(originalBody, attrSpans) {
        val skip = if (titleIsAttachment) 0
                   else if (originalBody.contains('\n')) initialTitle.length + 1
                   else initialTitle.length
        attrSpansAfter(attrSpans, skip)
    }
    val hasRichFormatting = remember(bodyAttrSpansInit) {
        bodyAttrSpansInit.any {
            // Attachments (photos, drawings, tables…) only render in the
            // formatted view, so notes containing them must open there.
            it.isAttachment ||
                (it.style != NoteBodyEditor.ParagraphStyle.BODY &&
                    it.style != NoteBodyEditor.ParagraphStyle.TITLE)
        } || originalBody.contains('\uFFFC')
    }
    var viewMode by remember(editorKey) {
        mutableStateOf(hasRichFormatting && initialBody.isNotEmpty())
    }

    // Mutable AttrSpan list driving the editor's formatting state. Covers the
    // FULL visible body (title + "\n" + body) — same coordinate space as the
    // proto. Toolbar mutations operate on body-relative ranges and we add the
    // title prefix length when applying.
    var spansDraft by remember(editorKey) {
        mutableStateOf(attrSpans)
    }
    // Track the previous full-body text so we can keep [spansDraft] in sync
    // with character insertions/deletions.
    var prevFullBody by remember(editorKey) {
        mutableStateOf(originalBody)
    }
    LaunchedEffect(fullBodyForSave) {
        if (fullBodyForSave == prevFullBody) return@LaunchedEffect
        spansDraft = syncSpansToText(prevFullBody, spansDraft, fullBodyForSave)
        prevFullBody = fullBodyForSave
    }
    // Format-only changes need to mark the note as modified so save fires.
    if (spansDraft != attrSpans) isModified = true

    // ---- Keeping the editor and iCloud in step -------------------------------
    // `syncedBody` = the server text our drafts are currently based on.
    // `submittedBody/Spans` = what our most recent save sent.
    var syncedBody by remember(editorKey) { mutableStateOf(originalBody) }
    var submittedBody by remember(editorKey) { mutableStateOf<String?>(null) }
    var submittedSpans by remember(editorKey) { mutableStateOf<List<NoteBodyEditor.AttrSpan>?>(null) }
    var remoteNotice by remember { mutableStateOf<String?>(null) }

    fun setDrafts(full: String, spans: List<NoteBodyEditor.AttrSpan>) {
        val attachFirst = full.substringBefore('\n').contains('\uFFFC')
        val nl = full.indexOf('\n')
        val t = when { attachFirst -> ""; nl < 0 -> full; else -> full.substring(0, nl) }
        val b = when { attachFirst -> full; nl < 0 -> ""; else -> full.substring(nl + 1) }
        titleDraft = t
        // Keep the caret where it was (clamped) so a remote merge doesn't jump it.
        val sel = bodyDraft.selection
        bodyDraft = androidx.compose.ui.text.input.TextFieldValue(
            b,
            androidx.compose.ui.text.TextRange(sel.start.coerceAtMost(b.length), sel.end.coerceAtMost(b.length)),
        )
        spansDraft = spans
        prevFullBody = full
    }

    // Wrapper every save in this screen goes through, so we know what we sent.
    val save: (String, Boolean, Boolean, List<NoteBodyEditor.AttrSpan>?) -> Unit = { body, pure, exit, sp ->
        submittedBody = body
        submittedSpans = sp
        onSave(body, pure, exit, sp)
    }

    // The record behind this editor changed: our own save landed, or another
    // device edited the note. Never blindly reset the drafts — that used to
    // wipe whatever was typed while a save was in flight.
    LaunchedEffect(record.recordChangeTag) {
        val newBase = originalBody
        when {
            newBase == syncedBody -> {
                // Text unchanged (format-only or housekeeping update).
                if (fullBodyForSave == newBase && submittedSpans != null && spansDraft == submittedSpans) {
                    spansDraft = attrSpans
                }
            }
            newBase == submittedBody -> {
                // Our save landed. Keep anything typed since; if nothing was,
                // adopt the server's spans so we don't think we're modified.
                syncedBody = newBase
                if (fullBodyForSave == newBase) {
                    spansDraft = attrSpans
                    prevFullBody = newBase
                }
            }
            fullBodyForSave == syncedBody || fullBodyForSave == newBase -> {
                // Remote edit, no local changes pending: show theirs.
                syncedBody = newBase
                setDrafts(newBase, attrSpans)
            }
            else -> {
                // Remote edit while we have unsaved local edits: merge.
                val merged = TextMerge.merge3(syncedBody, fullBodyForSave, newBase)
                syncedBody = newBase
                if (merged != null) {
                    setDrafts(merged, syncSpansToText(newBase, attrSpans, merged))
                    remoteNotice = "Updated with changes from another device"
                } else {
                    remoteNotice = "This note also changed on another device at the same spot. " +
                        "Your version is kept and will be saved."
                }
            }
        }
    }
    LaunchedEffect(remoteNotice) {
        remoteNotice?.let {
            snackbarHostState.showSnackbar(it)
            remoteNotice = null
        }
    }

    // Live body-only spans for formatted view (mirrors any draft mutation).
    val bodyAttrSpans = remember(titleDraft, fullBodyForSave, spansDraft) {
        val skip = if (titleIsAttachment) 0
                   else if (fullBodyForSave.contains('\n')) titleDraft.length + 1
                   else titleDraft.length
        attrSpansAfter(spansDraft, skip)
    }

    // The Note record also lists its attachments in order. Used when a U+FFFC
    // in the text has no attachment id in its attribute run (otherwise the
    // reader showed a bare "OBJ" box and never loaded the drawing).
    val noteAttachmentNames = remember(record.recordName, record.recordChangeTag) {
        AttachmentAssets.references(record.rawFields)
            .filter { it.field.contains("attachment", ignoreCase = true) }
            .map { it.recordName }
            .distinct()
    }

    // Resolve attachment cards. For each AttrSpan with isAttachment + recordName
    // we kick off an async lookup, decode the result by attachment type
    // ("com.apple.notes.table" → table grid; "public.png/jpeg/heic" → image
    // bytes), and feed the cache into FormattedNoteBody.
    val attachmentCache = remember(editorKey) {
        mutableStateOf<Map<String, AttachmentContent>>(emptyMap())
    }
    LaunchedEffect(record.recordName, record.recordChangeTag, onFetchAttachment) {
        val fetcher = onFetchAttachment ?: return@LaunchedEffect
        val assetFetcher = onFetchAsset ?: { _ -> null }
        val recordNames = (bodyAttrSpans.mapNotNull { it.attachmentRecordName } + noteAttachmentNames).toSet()
        for (rn in recordNames) {
            if (attachmentCache.value.containsKey(rn)) continue
            val rec = runCatching { fetcher(rn) }.getOrNull()
            if (rec == null) {
                attachmentCache.value = attachmentCache.value +
                    (rn to AttachmentContent.Generic(null, null, "lookup failed for attachment record"))
                continue
            }
            val content = decodeAttachment(rec, assetFetcher, fetcher)
            if (content != null) {
                attachmentCache.value = attachmentCache.value + (rn to content)
            }
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    // Auto-save on lifecycle ON_PAUSE (app backgrounded, screen turns off,
    // another activity covers us, etc.). Best-effort fire-and-forget — the
    // parent's onSave coroutine handles the actual network call. We pass
    // `alsoExit=false` because we're not navigating, just persisting.
    // Use `rememberUpdatedState` semantics by referencing the latest values
    // through the captured composable scope.
    DisposableEffect(lifecycleOwner, isModified, fullBodyForSave, isPureAppend) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && isModified && !saving) {
                save(fullBodyForSave, isPureAppend, false, spansDraft)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Autosave ~1s after typing stops, like Apple Notes. Waits for any save
    // in flight (re-runs when `saving` flips back), doesn't create empty new
    // notes, and after a failed save only retries once the text changes.
    LaunchedEffect(fullBodyForSave, spansDraft, saving) {
        if (!isModified || saving) return@LaunchedEffect
        if (record.recordChangeTag == null && fullBodyForSave.isBlank()) return@LaunchedEffect
        if (fullBodyForSave == submittedBody && spansDraft == submittedSpans) return@LaunchedEffect
        delay(SyncConfig.autosaveDelayMs)
        save(fullBodyForSave, isPureAppend, false, spansDraft)
    }

    val onBackOrSave: () -> Unit = {
        val alreadySubmitted = fullBodyForSave == submittedBody && spansDraft == submittedSpans
        if (isModified && saveFailed && !saving) {
            // Saving already failed (offline / conflict). Don't trap the user
            // in a retry loop — ask before leaving.
            showDiscardDialog = true
        } else if (isModified && !alreadySubmitted) {
            // Save and navigate. Queued behind any save in flight; the parent
            // navigates when it lands (alsoExit=true).
            save(fullBodyForSave, isPureAppend, true, spansDraft)
        } else {
            // Nothing new to save (an in-flight save finishes in the
            // background and patches the list).
            onBack()
        }
    }

    // Intercept the system back button / gesture so it navigates to the list
    // instead of closing the activity. Mirrors the back-arrow's behaviour
    // (save-if-modified, then exit). Disabled while saving so a tap on
    // "Save" → back doesn't fire twice.
    androidx.activity.compose.BackHandler {
        onBackOrSave()
    }

    val focusManager = LocalFocusManager.current
    val bodyFocus = remember { FocusRequester() }
    var titleFocused by remember { mutableStateOf(false) }
    var bodyFocused by remember { mutableStateOf(false) }
    var focusBodyWhenReady by remember { mutableStateOf(false) }
    // Sticky "editing" flag: stays on while menus/dialogs from the format
    // toolbar briefly take focus, and is cleared by Done.
    var editSession by remember(editorKey) { mutableStateOf(false) }
    val titleFocus = remember { FocusRequester() }
    // Draft notes open straight into the keyboard on the title line, like
    // tapping compose on iOS.
    LaunchedEffect(record.recordName) {
        if (record.recordChangeTag == null) {
            runCatching { titleFocus.requestFocus() }
        }
    }
    LaunchedEffect(viewMode, focusBodyWhenReady) {
        if (!viewMode && focusBodyWhenReady) {
            runCatching { bodyFocus.requestFocus() }
            focusBodyWhenReady = false
        }
    }
    val editing = titleFocused || bodyFocused || editSession
    val paper = MaterialTheme.colorScheme.surfaceContainerLowest
    val headerDate = record.stringField("ModificationDate")?.toLongOrNull()
        ?: lastSavedAtMs.takeIf { record.recordChangeTag != null }
    val statusText = when {
        saving -> "Saving…"
        isModified && !editing -> "Not saved yet"
        else -> null
    }

    // Remove the U+FFFC that anchors an attachment and save — the same text
    // edit iCloud.com makes; the attachment's iCloud records are deleted once
    // that save lands. Used from both the reader and the editor.
    val deleteAttachmentAt: (Int, String?) -> Unit = { bodyIdx, attName ->
        val skip = if (titleIsAttachment) 0
            else if (fullBodyForSave.contains('\n')) titleDraft.length + 1
            else titleDraft.length
        val fullPos = bodyIdx + skip
        if (fullPos in fullBodyForSave.indices && fullBodyForSave[fullPos] == '\uFFFC') {
            val newFull = fullBodyForSave.removeRange(fullPos, fullPos + 1)
            val newSpans = removeCharFromSpans(spansDraft, fullPos)
            attName?.let(onQueueAttachmentDelete)
            // Show the result immediately; the save catches up in the background.
            setDrafts(newFull, newSpans)
            save(newFull, false, false, newSpans)
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = paper,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppleNavBar(
                backLabel = backLabel,
                onBack = onBackOrSave,
                background = paper,
                actions = {
                    AppleBarButton(
                        icon = Icons.Outlined.IosShare,
                        contentDescription = "Share",
                        onClick = {
                            // Share the visible body (title + content) as
                            // plaintext via Android's standard chooser.
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, fullBodyForSave)
                                titleDraft.takeIf { it.isNotBlank() }?.let {
                                    putExtra(Intent.EXTRA_SUBJECT, it)
                                }
                            }
                            val chooser = Intent.createChooser(sendIntent, null).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            shareContext.startActivity(chooser)
                        },
                    )
                    Box {
                        AppleBarButton(icon = Icons.Outlined.MoreHoriz, contentDescription = "More") { menuOpen = true }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            if (inTrash) {
                                DropdownMenuItem(
                                    text = { Text("Recover") },
                                    trailingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                                    onClick = { menuOpen = false; onMoveTo(DEFAULT_FOLDER_RECORD_NAME) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Permanently", color = MaterialTheme.colorScheme.error) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = { menuOpen = false; showDeleteDialog = true },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Move to Folder…") },
                                    trailingIcon = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                                    onClick = { menuOpen = false; showMoveDialog = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = {
                                        // Recoverable (Recently Deleted), so no confirmation — like Apple Notes.
                                        menuOpen = false
                                        onMoveTo(TRASH_RECORD_NAME)
                                    },
                                )
                            }
                        }
                    }
                    if (editing || isModified) {
                        // iOS "Done": commit the edit and drop the keyboard.
                        AppleBarButton(text = "Done", bold = true, enabled = !saving) {
                            focusManager.clearFocus()
                            editSession = false
                            // Back to the reading view when the note has
                            // formatting/attachments (checklists are tappable there).
                            viewMode = bodyDraft.text.contains('\uFFFC') || bodyAttrSpans.any {
                                it.isAttachment || (it.style != NoteBodyEditor.ParagraphStyle.BODY &&
                                    it.style != NoteBodyEditor.ParagraphStyle.TITLE)
                            }
                            if (isModified) save(fullBodyForSave, isPureAppend, false, spansDraft)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .plainClickable {
                        // Tapping empty paper below the text puts the caret in the body.
                        if (viewMode) viewMode = false
                        focusBodyWhenReady = true
                    }
                    .padding(horizontal = 20.dp),
            ) {
                // Centered date line, as at the top of every Apple note.
                val dateLine = listOfNotNull(headerDate?.let { noteHeaderTimestamp(it) }, statusText)
                    .joinToString("  ·  ")
                if (dateLine.isNotEmpty()) {
                    Text(
                        dateLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                    )
                } else {
                    Spacer(Modifier.height(12.dp))
                }
                // Title = first line of the note, rendered in Apple's Title style.
                // Skipped when the first line is an attachment (drawing-only notes).
                if (!titleIsAttachment) {
                BasicTextField(
                    value = titleDraft,
                    onValueChange = { v ->
                        // Return in the title moves into the body, like iOS.
                        if (v.contains('\n')) {
                            titleDraft = v.substringBefore('\n')
                            val rest = v.substringAfter('\n')
                            if (rest.isNotEmpty()) {
                                // Keep everything after the break (paste or
                                // Return mid-title) as the start of the body.
                                val old = bodyDraft.text
                                val merged = if (old.isEmpty()) rest else "$rest\n$old"
                                bodyDraft = androidx.compose.ui.text.input.TextFieldValue(
                                    merged,
                                    selection = androidx.compose.ui.text.TextRange(0),
                                )
                            }
                            if (viewMode) viewMode = false
                            focusBodyWhenReady = true
                        } else {
                            titleDraft = v
                        }
                    },
                    textStyle = MaterialTheme.typography.headlineLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        Box {
                            if (titleDraft.isEmpty()) {
                                Text(
                                    "Title",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                        .onFocusChanged { titleFocused = it.isFocused },
                )
                }
                Spacer(Modifier.height(6.dp))
                // Body display: formatted view by default for notes that carry
                // paragraph styling (headings, lists, checkboxes), plain editor
                // otherwise. Tapping the formatted view drops into the editor.
                if (viewMode) {
                    FormattedNoteBody(
                        fullBody = bodyDraft.text,
                        titlePrefixLength = 0,
                        attrSpans = bodyAttrSpans,
                        attachmentContent = attachmentCache.value,
                        fallbackAttachmentNames = noteAttachmentNames,
                        onDeleteAttachment = deleteAttachmentAt,
                        onTap = {
                            viewMode = false
                            focusBodyWhenReady = true
                        },
                        onToggleCheckbox = { bodyParaStart ->
                            val skip = if (titleIsAttachment) 0
                                else if (fullBodyForSave.contains('\n')) titleDraft.length + 1
                                else titleDraft.length
                            val fullPos = bodyParaStart + skip
                            spansDraft = NoteBodyEditor.toggleCheckbox(
                                fullBodyForSave, spansDraft, fullPos,
                            )
                            // Auto-save the toggle so check state persists.
                            save(fullBodyForSave, false, false, spansDraft)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (bodyDraft.text.contains('\uFFFC')) {
                    // Editing a note that has attachments: text runs are
                    // editable fields and images/drawings stay visible (and
                    // selectable) between them instead of turning into ⧉.
                    AttachmentAwareEditor(
                        value = bodyDraft,
                        onValueChange = { bodyDraft = it },
                        spans = bodyAttrSpans,
                        attachmentContent = attachmentCache.value,
                        fallbackAttachmentNames = noteAttachmentNames,
                        firstFieldFocus = bodyFocus,
                        onFocusChange = { focused ->
                            bodyFocused = focused
                            if (focused) editSession = true
                        },
                        onDeleteAttachment = deleteAttachmentAt,
                    )
                } else {
                    BasicTextField(
                        value = bodyDraft,
                        onValueChange = { bodyDraft = it },
                        visualTransformation = remember(bodyAttrSpans) {
                            FormattingVisualTransformation(bodyAttrSpans)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                            .focusRequester(bodyFocus)
                            .onFocusChanged {
                                bodyFocused = it.isFocused
                                if (it.isFocused) editSession = true
                            },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        decorationBox = { inner ->
                            Box {
                                if (bodyDraft.text.isEmpty()) {
                                    Text(
                                        "Note",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(48.dp))
            }
            // Format toolbar — only while the body is being edited (keyboard up).
            if (!viewMode && editing) {
                FormattingToolbar(
                    titlePrefixLength = if (titleDraft.isEmpty()) 0 else titleDraft.length + 1,
                    bodyValue = bodyDraft,
                    fullBody = fullBodyForSave,
                    spans = spansDraft,
                    onSpansChange = { newSpans ->
                        spansDraft = newSpans
                    },
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Changes not saved") },
            text = { Text("This note couldn't be saved to iCloud. Leave anyway and lose your changes?") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    save(fullBodyForSave, isPureAppend, true, spansDraft)
                }) { Text("Try Again") }
            },
        )
    }

    if (showMoveDialog) {
        val currentFolder = record.rawFields["Folder"]?.let(::extractReferenceRecordName)
        val targets = folders.filter { !it.isTrash && it.recordName != currentFolder }
            .sortedWith(compareBy<FolderSummary>({ !it.isDefault }, { (it.displayName ?: "").lowercase() }))
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("Move to Folder") },
            text = {
                Column {
                    if (targets.isEmpty()) Text("No other folders.")
                    for (f in targets) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showMoveDialog = false
                                    // Persist pending edits first; saves and moves are queued in order.
                                    if (isModified) save(fullBodyForSave, isPureAppend, false, spansDraft)
                                    onMoveTo(f.recordName)
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(f.displayName ?: if (f.isDefault) "Notes" else "Folder")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMoveDialog = false }) { Text("Cancel") } },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete permanently?") },
            text = { Text("This note will be erased from iCloud on all your devices. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

/**
 * Formatted preview of a note's body. Walks the visible text paragraph by
 * paragraph, applies the matching attribute_run style (body / bullet /
 * checkbox / numbered / heading / title), and renders each paragraph as
 * a styled Text or Row composable. Title (the first line) is rendered as
 * a large heading; subsequent lines get their own attribute-run style.
 *
 * Tap anywhere to switch the screen into the plain-text editor.
 */
/** Holds decoded payload for an attachment record (table grid, image bytes, etc). */
sealed class AttachmentContent {
    data class Table(val grid: com.example.applenotes.proto.MergeableDataDecoder.TableGrid) : AttachmentContent()
    data class Image(val bytes: ByteArray, val mimeHint: String?, val isDrawing: Boolean = false) : AttachmentContent()
    data class Generic(val title: String?, val mime: String?, val diag: String? = null) : AttachmentContent()
}

private suspend fun decodeAttachment(
    rec: NoteRecord,
    fetchAssetBytes: suspend (String) -> ByteArray?,
    fetchRecord: suspend (String) -> NoteRecord? = { null },
): AttachmentContent? {
    val uti = rec.stringField("UTI")?.let {
        runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
    } ?: rec.stringField("UTIEncrypted")?.let {
        runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
    }
    val title = rec.stringField("TitleEncrypted")?.let {
        runCatching { kotlin.io.encoding.Base64.decode(it).decodeToString() }.getOrNull()
    }
    val diag = StringBuilder()
    val mergB64 = rec.stringField("MergeableDataEncrypted")
    if (mergB64 != null && (uti?.contains("table", ignoreCase = true) == true || title?.equals("Table", ignoreCase = true) == true)) {
        val grid = com.example.applenotes.proto.MergeableDataDecoder.decodeTableBase64(mergB64)
        if (grid != null) return AttachmentContent.Table(grid)
    }
    // Pictures: photos, Apple Pencil drawings, scans, PDFs… Gather every
    // downloadable asset on the attachment record and on the records it
    // points at (Media, preview images, fallback image), rank them, and keep
    // the first one that actually decodes as a bitmap.
    if (AttachmentAssets.wantsPicture(uti)) {
        android.util.Log.i(
            "AppleNotesUI",
            "attachment ${rec.recordName} uti=$uti fields=${rec.rawFields.keys}",
        )
        data class Cand(val url: String, val score: Int, val size: Long)
        val cands = mutableListOf<Cand>()
        diag.append("uti=").append(uti).append('\n')
        diag.append("attachment ").append(AttachmentAssets.describeFields(rec.rawFields)).append('\n')
        for (asset in AttachmentAssets.assets(rec.rawFields)) {
            cands += Cand(asset.url, AttachmentAssets.score(asset.field, uti), asset.size ?: 0L)
        }
        val refs = AttachmentAssets.references(rec.rawFields)
            .filter { AttachmentAssets.isPictureRef(it.field) }
            .distinctBy { it.recordName }
            .take(6)
        for (ref in refs) {
            val linked = runCatching { fetchRecord(ref.recordName) }.getOrNull() ?: continue
            android.util.Log.i(
                "AppleNotesUI",
                "  ${ref.field} → ${linked.recordType}:${ref.recordName} fields=${linked.rawFields.keys}",
            )
            diag.append(ref.field).append(" → ").append(linked.recordType).append(' ')
                .append(AttachmentAssets.describeFields(linked.rawFields)).append('\n')
            for (asset in AttachmentAssets.assets(linked.rawFields)) {
                cands += Cand(
                    asset.url,
                    AttachmentAssets.score(asset.field, uti, viaRefField = ref.field),
                    asset.size ?: 0L,
                )
            }
        }
        val ordered = cands
            .distinctBy { it.url }
            .sortedWith(compareByDescending<Cand> { it.score }.thenByDescending { it.size })
            .take(5)
        diag.append("candidates=").append(ordered.size).append('\n')
        for (c in ordered) {
            val bytes = fetchAssetBytes(c.url)
            if (bytes == null) {
                diag.append("  score ").append(c.score).append(": download failed\n")
                continue
            }
            diag.append("  score ").append(c.score).append(": ").append(bytes.size).append("B head=")
                .append(bytes.take(8).joinToString("") { "%02x".format(it) }).append('\n')
            if (isDecodableImage(bytes)) {
                return AttachmentContent.Image(bytes, uti, isDrawing = AttachmentAssets.isDrawing(uti))
            }
            android.util.Log.i("AppleNotesUI", "  candidate (score ${c.score}, ${bytes.size}B) isn't a bitmap; trying next")
        }
    }
    return AttachmentContent.Generic(title, uti, diag.toString().takeIf { it.isNotBlank() })
}

@Composable
private fun AlphaWarningDialog(onAcknowledge: () -> Unit) {
    AlertDialog(
        onDismissRequest = { /* mandatory: must tap continue */ },
        icon = {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(40.dp),
            )
        },
        title = {
            Text(
                "Alpha — read this first",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Notes One is an unofficial, reverse-engineered, alpha-quality " +
                        "Android client for iCloud Notes. It is not affiliated with Apple.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "It might:",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text("• corrupt, duplicate, or delete notes in your iCloud account",
                    style = MaterialTheme.typography.bodyMedium)
                Text("• drop formatting in subtle ways when round-tripping through Mac",
                    style = MaterialTheme.typography.bodyMedium)
                Text("• stop working at any time if Apple changes their API",
                    style = MaterialTheme.typography.bodyMedium)
                Text("• fail to handle modern collaborative notes (read-only at best)",
                    style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Use at your own risk. If you have notes you can't afford to lose, " +
                        "back them up first or just don't use this app.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onAcknowledge) {
                Text("I understand — continue")
            }
        },
    )
}

@Composable
private fun FormattedNoteBody(
    fullBody: String,
    titlePrefixLength: Int,
    attrSpans: List<NoteBodyEditor.AttrSpan>,
    attachmentContent: Map<String, AttachmentContent> = emptyMap(),
    fallbackAttachmentNames: List<String> = emptyList(),
    onDeleteAttachment: ((bodyIndex: Int, attachmentRecordName: String?) -> Unit)? = null,
    onTap: () -> Unit,
    onToggleCheckbox: ((paragraphCharStart: Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    // Map each char index -> (style, checked). Walk attrSpans in order and
    // assign each char its span's style. Total span lengths usually match
    // fullBody.length; if they don't (which can happen if Apple emits trailing
    // ARs covering chars we don't render), we tolerate the mismatch by
    // clamping.
    val styleAt = remember(fullBody, attrSpans) {
        val arr = arrayOfNulls<NoteBodyEditor.AttrSpan>(fullBody.length)
        var pos = 0
        for (span in attrSpans) {
            val end = (pos + span.length).coerceAtMost(fullBody.length)
            for (i in pos until end) arr[i] = span
            pos = end
            if (pos >= fullBody.length) break
        }
        arr
    }

    // Split into paragraphs. Each paragraph is the chars between consecutive
    // newlines (the newline goes WITH its preceding paragraph).
    // Index of each U+FFFC among all markers in the body → position in the
    // note-level attachment list.
    val objOrdinal = remember(fullBody) {
        val m = HashMap<Int, Int>()
        var n = 0
        for ((i, c) in fullBody.withIndex()) if (c == '\uFFFC') m[i] = n++
        m
    }

    val paragraphs = remember(fullBody) {
        val out = mutableListOf<IntRange>()
        var start = 0
        for ((i, c) in fullBody.withIndex()) {
            if (c == '\n') {
                out.add(start..i)
                start = i + 1
            }
        }
        if (start < fullBody.length) out.add(start until fullBody.length)
        else if (start == fullBody.length && fullBody.endsWith('\n')) {
            out.add(start until start) // trailing empty paragraph
        }
        out
    }

    Column(
        modifier = modifier
            .plainClickable(onClick = onTap),
    ) {
        var listCounter = 0
        for (range in paragraphs) {
            // Paragraphs containing U+FFFC (object replacement = attachment
            // position). Render text runs as text and every marker as an
            // attachment block, resolving which attachment it is from its
            // attribute run, or by order from the note's attachment list.
            val paraEnd = (range.last + 1).coerceAtMost(fullBody.length)
            val objIdx = (range.first until paraEnd).filter { fullBody[it] == '\uFFFC' }
            if (objIdx.isNotEmpty()) {
                var segStart = range.first
                for (oi in objIdx) {
                    if (oi > segStart) {
                        val seg = segStart until oi
                        val segText = buildParagraphAnnotated(fullBody, seg, styleAt)
                        if (segText.text.isNotBlank()) {
                            Text(
                                segText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    val sp = if (oi < styleAt.size) styleAt[oi] else null
                    val name = sp?.attachmentRecordName?.takeIf { sp.isAttachment }
                        ?: fallbackAttachmentNames.getOrNull(objOrdinal[oi] ?: -1)
                    val content = name?.let { attachmentContent[it] }
                    val shownSpan = if (sp?.isAttachment == true && sp.attachmentRecordName != null) sp
                        else NoteBodyEditor.AttrSpan(
                            length = 1,
                            style = NoteBodyEditor.ParagraphStyle.BODY,
                            isAttachment = true,
                            attachmentRecordName = name,
                            attachmentType = sp?.attachmentType ?: (content as? AttachmentContent.Generic)?.mime,
                        )
                    val objPos = oi
                    AttachmentBlock(
                        shownSpan, content,
                        loading = name != null && content == null,
                        onDelete = onDeleteAttachment?.let { cb -> { cb(objPos, name) } },
                    )
                    segStart = oi + 1
                }
                if (segStart < paraEnd) {
                    val tail = buildParagraphAnnotated(fullBody, segStart until paraEnd, styleAt)
                    if (tail.text.isNotBlank()) {
                        Text(
                            tail,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                continue
            }

            // The dominant style of a paragraph = the style of its first char.
            val firstSpan = if (range.first < styleAt.size) styleAt[range.first] else null
            val effectiveStyle = when {
                range.first < titlePrefixLength -> NoteBodyEditor.ParagraphStyle.TITLE
                firstSpan != null -> firstSpan.style
                else -> NoteBodyEditor.ParagraphStyle.BODY
            }
            // Reset numbered-list counter when the previous para wasn't part of
            // the same list.
            if (effectiveStyle != NoteBodyEditor.ParagraphStyle.NUMBERED_LIST) {
                listCounter = 0
            }

            // Build an AnnotatedString for the paragraph's text, applying
            // per-character bold/italic/underline/strike/link/monospace styling
            // from each AttrSpan that intersects the paragraph. The newline at
            // the end of the range is dropped — paragraph spacing is the
            // wrapper's job.
            val annotated = buildParagraphAnnotated(fullBody, range, styleAt)

            when (effectiveStyle) {
                NoteBodyEditor.ParagraphStyle.TITLE -> {
                    if (annotated.isNotEmpty()) {
                        Text(
                            annotated,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                NoteBodyEditor.ParagraphStyle.HEADING -> {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    )
                }
                NoteBodyEditor.ParagraphStyle.SUBHEADING -> {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                NoteBodyEditor.ParagraphStyle.MONOSPACED -> {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                NoteBodyEditor.ParagraphStyle.BULLETED_LIST -> {
                    BulletRow("•", annotated)
                }
                NoteBodyEditor.ParagraphStyle.DASHED_LIST -> {
                    BulletRow("–", annotated)
                }
                NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST -> {
                    val checked = firstSpan?.checked ?: false
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            if (checked) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                            contentDescription = if (checked) "Checked" else "Unchecked",
                            tint = if (checked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .padding(end = 10.dp, top = 1.dp)
                                .size(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(enabled = onToggleCheckbox != null) {
                                    onToggleCheckbox?.invoke(range.first)
                                },
                        )
                        Text(
                            annotated,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }
                NoteBodyEditor.ParagraphStyle.NUMBERED_LIST -> {
                    listCounter++
                    BulletRow("$listCounter.", annotated)
                }
                NoteBodyEditor.ParagraphStyle.BODY -> {
                    if (annotated.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        Text(
                            annotated,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        if (paragraphs.isEmpty()) {
            Text(
                "Start typing…",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AttachmentBlock(
    span: NoteBodyEditor.AttrSpan,
    content: AttachmentContent?,
    loading: Boolean = false,
    onDelete: (() -> Unit)? = null,
) {
    when (content) {
        is AttachmentContent.Table -> TableGridView(content.grid)
        is AttachmentContent.Image -> ImageView(content, onDelete)
        is AttachmentContent.Generic -> AttachmentPlaceholder(
            span.copy(attachmentType = span.attachmentType ?: content.mime),
            diag = content.diag,
        )
        else -> AttachmentPlaceholder(span, loading = loading)
    }
}

@Composable
private fun TableGridView(grid: com.example.applenotes.proto.MergeableDataDecoder.TableGrid) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            )
            .androidxBorder(
                borderColor = borderColor,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            for ((rIdx, row) in grid.cells.withIndex()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for ((cIdx, cell) in row.withIndex()) {
                        val cellModifier = Modifier
                            .weight(1f)
                            .background(if (rIdx == 0) headerBg else MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                        Text(
                            text = cell,
                            style = if (rIdx == 0)
                                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            else
                                MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = cellModifier,
                        )
                        if (cIdx < row.size - 1) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(borderColor),
                            )
                        }
                    }
                }
                if (rIdx < grid.cells.size - 1) {
                    HorizontalDivider(color = borderColor)
                }
            }
        }
    }
}

private fun Modifier.androidxBorder(
    borderColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier = this.border(
    width = 1.dp,
    color = borderColor,
    shape = shape,
)

@Composable
private fun ImageView(content: AttachmentContent.Image, onDelete: (() -> Unit)? = null) {
    val bitmap = remember(content.bytes) { decodeScaledBitmap(content.bytes, maxSide = 2048) }
    if (bitmap != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
        // Tapping an image selects it (instead of dropping into the text
        // editor, where images can't be shown) and opens the actions menu.
        var selected by remember { mutableStateOf(false) }
        var confirmDelete by remember { mutableStateOf(false) }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (content.isDrawing) "Drawing" else "Image attachment",
                contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    // Pencil drawings are dark ink on transparency — give them a
                    // paper-white canvas so they stay visible in dark mode.
                    .background(
                        color = if (content.isDrawing) androidx.compose.ui.graphics.Color.White
                            else MaterialTheme.colorScheme.surfaceVariant,
                        shape = shape,
                    )
                    .then(
                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                        else Modifier,
                    )
                    .clickable { selected = true },
            )
            DropdownMenu(
                expanded = selected,
                onDismissRequest = { selected = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    text = { Text("Copy") },
                    trailingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    onClick = { selected = false; ImageActions.copy(context, content.bytes) },
                )
                DropdownMenuItem(
                    text = { Text("Save to Photos") },
                    trailingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                    onClick = { selected = false; ImageActions.save(context, content.bytes) },
                )
                DropdownMenuItem(
                    text = { Text("Share…") },
                    trailingIcon = { Icon(Icons.Outlined.IosShare, contentDescription = null) },
                    onClick = { selected = false; ImageActions.share(context, content.bytes) },
                )
                if (onDelete != null) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        trailingIcon = {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { selected = false; confirmDelete = true },
                    )
                }
            }
        }
        if (confirmDelete && onDelete != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(if (content.isDrawing) "Delete drawing?" else "Delete image?") },
                text = { Text("It will be removed from this note on all your devices.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete() }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    } else {
        AttachmentPlaceholder(NoteBodyEditor.AttrSpan(
            length = 1,
            style = NoteBodyEditor.ParagraphStyle.BODY,
            isAttachment = true,
            attachmentType = content.mimeHint,
        ))
    }
}

@Composable
private fun AttachmentPlaceholder(span: NoteBodyEditor.AttrSpan, loading: Boolean = false, diag: String? = null) {
    val (icon, label) = labelForAttachmentType(span.attachmentType)
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            )
            .clickable(enabled = diag != null) {
                // Copy a content-free description of what iCloud returned
                // (field names/types, sizes, file signatures — no URLs or
                // note text) so it can be shared for debugging.
                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Notes One attachment info", diag))
                android.widget.Toast.makeText(context, "Attachment info copied", android.widget.Toast.LENGTH_SHORT).show()
            }
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                icon,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(end = 10.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val subtitle = when {
                    loading -> "Loading…"
                    diag != null -> "Couldn't load preview — tap to copy info"
                    else -> span.attachmentType ?: "attachment"
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun labelForAttachmentType(uti: String?): Pair<String, String> = when {
    uti == null -> "📎" to "Attachment"
    uti.contains("table", ignoreCase = true) -> "📋" to "Table"
    uti.contains("gallery", ignoreCase = true) ||
        uti.contains("image", ignoreCase = true) ||
        uti.startsWith("public.png", ignoreCase = true) ||
        uti.startsWith("public.jpeg", ignoreCase = true) ||
        uti.startsWith("public.heic", ignoreCase = true) -> "🖼" to "Image"
    uti.contains("sketch", ignoreCase = true) ||
        uti.contains("drawing", ignoreCase = true) ||
        uti.contains("paper", ignoreCase = true) -> "✏️" to "Drawing"
    uti.contains("map", ignoreCase = true) -> "🗺" to "Map"
    uti.startsWith("public.url", ignoreCase = true) ||
        uti.contains("link", ignoreCase = true) -> "🔗" to "Link preview"
    uti.contains("audio", ignoreCase = true) -> "🎵" to "Audio"
    uti.contains("video", ignoreCase = true) -> "🎞" to "Video"
    uti.contains("pdf", ignoreCase = true) -> "📄" to "PDF"
    else -> "📎" to "Attachment"
}

@Composable
private fun BulletRow(marker: String, content: AnnotatedString) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            "$marker  ",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Build an AnnotatedString for the chars at [range] in [fullBody], applying
 * inline styles (bold/italic/underline/strike/link/monospace) from the
 * AttrSpan covering each char. Coalesces consecutive chars that share an
 * AttrSpan so we only emit one styled span per run. Drops the trailing
 * newline if present (paragraphs include their newline; we don't want it
 * inside the visible text).
 */
private fun buildParagraphAnnotated(
    fullBody: String,
    range: IntRange,
    styleAt: Array<NoteBodyEditor.AttrSpan?>,
): AnnotatedString = buildAnnotatedString {
    var i = range.first
    val end = (range.last + 1).coerceAtMost(fullBody.length)
    while (i < end) {
        // Skip the trailing newline — only the very last char of the
        // paragraph range can be '\n', and we don't want it in the rendered
        // text.
        if (i == end - 1 && fullBody[i] == '\n') break
        val span = if (i < styleAt.size) styleAt[i] else null
        var j = i + 1
        while (j < end &&
            !(j == end - 1 && fullBody[j] == '\n') &&
            (if (j < styleAt.size) styleAt[j] else null) === span
        ) j++
        val sub = fullBody.substring(i, j)
        // U+FFFC stays inline only when the surrounding paragraph isn't
        // already being rendered as an attachment card (the caller checks
        // that and skips this codepath); show a small marker so the position
        // isn't invisible.
        val display = sub.replace('\uFFFC', '⧉')
        val style = inlineSpanStyle(span)
        if (span?.linkUrl != null) {
            val link = LinkAnnotation.Url(
                url = span.linkUrl,
                styles = TextLinkStyles(style = style ?: SpanStyle()),
            )
            withLink(link) { append(display) }
        } else if (style != null) {
            withStyle(style) { append(display) }
        } else {
            append(display)
        }
        i = j
    }
}

private fun inlineSpanStyle(s: NoteBodyEditor.AttrSpan?): SpanStyle? {
    if (s == null) return null
    val decorations = mutableListOf<TextDecoration>()
    if (s.underline) decorations.add(TextDecoration.Underline)
    if (s.strikethrough) decorations.add(TextDecoration.LineThrough)
    val hasInline = s.bold || s.italic || s.underline || s.strikethrough ||
        s.linkUrl != null || s.style == NoteBodyEditor.ParagraphStyle.MONOSPACED
    if (!hasInline) return null
    return SpanStyle(
        fontWeight = if (s.bold) FontWeight.Bold else null,
        fontStyle = if (s.italic) FontStyle.Italic else null,
        textDecoration = when (decorations.size) {
            0 -> if (s.linkUrl != null) TextDecoration.Underline else null
            1 -> decorations[0]
            else -> TextDecoration.combine(decorations)
        },
        color = if (s.linkUrl != null) Color(0xFF1A73E8) else Color.Unspecified,
        fontFamily = if (s.style == NoteBodyEditor.ParagraphStyle.MONOSPACED) FontFamily.Monospace else null,
    )
}

@Composable
private fun FormattingToolbar(
    titlePrefixLength: Int,
    bodyValue: androidx.compose.ui.text.input.TextFieldValue,
    fullBody: String,
    spans: List<NoteBodyEditor.AttrSpan>,
    onSpansChange: (List<NoteBodyEditor.AttrSpan>) -> Unit,
) {
    // Map body-relative selection → full-body coordinates.
    val sel = bodyValue.selection
    val rangeStart = (sel.min + titlePrefixLength).coerceIn(0, fullBody.length)
    val rangeEnd = (sel.max + titlePrefixLength).coerceIn(rangeStart, fullBody.length)
    val effectiveEnd = if (rangeEnd == rangeStart) {
        // No selection — apply to the paragraph of the cursor for paragraph
        // styles, and to a one-char neighborhood for inline (handled via
        // selectionExtended below).
        rangeEnd
    } else rangeEnd

    val perChar = remember(fullBody, spans) { NoteBodyEditor.expandSpansToChars(fullBody, spans) }
    val curSpan = if (rangeStart < perChar.size) perChar[rangeStart]
        else if (perChar.isNotEmpty()) perChar.last() else null
    // For "is this format on right now?" indicators: collapsed cursor uses the
    // span at the cursor; selection uses "is every char in selection on?".
    fun allHave(predicate: (NoteBodyEditor.AttrSpan) -> Boolean): Boolean {
        if (rangeStart >= rangeEnd) return curSpan?.let(predicate) == true
        for (i in rangeStart until rangeEnd) if (i in perChar.indices && !predicate(perChar[i])) return false
        return true
    }
    val isBold = allHave { it.bold }
    val isItalic = allHave { it.italic }
    val isUnderline = allHave { it.underline }
    val isStrike = allHave { it.strikethrough }
    val curStyle = curSpan?.style ?: NoteBodyEditor.ParagraphStyle.BODY

    val context = LocalContext.current

    // Style picker dropdown state.
    var styleMenuOpen by remember { mutableStateOf(false) }
    var linkDialogOpen by remember { mutableStateOf(false) }

    Surface(
        tonalElevation = 3.dp,
        shadowElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Paragraph-style picker.
                ToolbarPill(
                    label = paragraphStyleLabel(curStyle),
                    icon = "Aa",
                    selected = curStyle != NoteBodyEditor.ParagraphStyle.BODY,
                    onClick = { styleMenuOpen = true },
                )
                DropdownMenu(
                    expanded = styleMenuOpen,
                    onDismissRequest = { styleMenuOpen = false },
                ) {
                    listOf(
                        NoteBodyEditor.ParagraphStyle.TITLE,
                        NoteBodyEditor.ParagraphStyle.HEADING,
                        NoteBodyEditor.ParagraphStyle.SUBHEADING,
                        NoteBodyEditor.ParagraphStyle.BODY,
                        NoteBodyEditor.ParagraphStyle.MONOSPACED,
                    ).forEach { style ->
                        DropdownMenuItem(
                            text = { Text(paragraphStyleLabel(style)) },
                            trailingIcon = {
                                if (curStyle == style) Icon(Icons.Default.Check, null)
                            },
                            onClick = {
                                styleMenuOpen = false
                                onSpansChange(NoteBodyEditor.setParagraphStyle(
                                    fullBody, spans, rangeStart, rangeEnd.coerceAtLeast(rangeStart + 1), style,
                                ))
                            },
                        )
                    }
                }

                ToolbarDivider()

                // List paragraph styles.
                ToolbarIconButton(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "Bulleted list",
                    selected = curStyle == NoteBodyEditor.ParagraphStyle.BULLETED_LIST,
                    onClick = {
                        val target = if (curStyle == NoteBodyEditor.ParagraphStyle.BULLETED_LIST)
                            NoteBodyEditor.ParagraphStyle.BODY
                        else NoteBodyEditor.ParagraphStyle.BULLETED_LIST
                        onSpansChange(NoteBodyEditor.setParagraphStyle(
                            fullBody, spans, rangeStart, rangeEnd.coerceAtLeast(rangeStart + 1), target,
                        ))
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.HorizontalRule,
                    contentDescription = "Dashed list",
                    selected = curStyle == NoteBodyEditor.ParagraphStyle.DASHED_LIST,
                    onClick = {
                        val target = if (curStyle == NoteBodyEditor.ParagraphStyle.DASHED_LIST)
                            NoteBodyEditor.ParagraphStyle.BODY
                        else NoteBodyEditor.ParagraphStyle.DASHED_LIST
                        onSpansChange(NoteBodyEditor.setParagraphStyle(
                            fullBody, spans, rangeStart, rangeEnd.coerceAtLeast(rangeStart + 1), target,
                        ))
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.FormatListNumbered,
                    contentDescription = "Numbered list",
                    selected = curStyle == NoteBodyEditor.ParagraphStyle.NUMBERED_LIST,
                    onClick = {
                        val target = if (curStyle == NoteBodyEditor.ParagraphStyle.NUMBERED_LIST)
                            NoteBodyEditor.ParagraphStyle.BODY
                        else NoteBodyEditor.ParagraphStyle.NUMBERED_LIST
                        onSpansChange(NoteBodyEditor.setParagraphStyle(
                            fullBody, spans, rangeStart, rangeEnd.coerceAtLeast(rangeStart + 1), target,
                        ))
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = "Checkbox",
                    selected = curStyle == NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST,
                    onClick = {
                        val target = if (curStyle == NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST)
                            NoteBodyEditor.ParagraphStyle.BODY
                        else NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST
                        onSpansChange(NoteBodyEditor.setParagraphStyle(
                            fullBody, spans, rangeStart, rangeEnd.coerceAtLeast(rangeStart + 1), target,
                        ))
                    },
                )

                ToolbarDivider()

                // Inline format toggles.
                ToolbarIconButton(
                    icon = Icons.Filled.FormatBold,
                    contentDescription = "Bold",
                    selected = isBold,
                    onClick = {
                        if (rangeStart < rangeEnd) {
                            onSpansChange(NoteBodyEditor.toggleInline(
                                fullBody, spans, rangeStart, rangeEnd, NoteBodyEditor.InlineKind.BOLD,
                            ))
                        }
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.FormatItalic,
                    contentDescription = "Italic",
                    selected = isItalic,
                    onClick = {
                        if (rangeStart < rangeEnd) {
                            onSpansChange(NoteBodyEditor.toggleInline(
                                fullBody, spans, rangeStart, rangeEnd, NoteBodyEditor.InlineKind.ITALIC,
                            ))
                        }
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.FormatUnderlined,
                    contentDescription = "Underline",
                    selected = isUnderline,
                    onClick = {
                        if (rangeStart < rangeEnd) {
                            onSpansChange(NoteBodyEditor.toggleInline(
                                fullBody, spans, rangeStart, rangeEnd, NoteBodyEditor.InlineKind.UNDERLINE,
                            ))
                        }
                    },
                )
                ToolbarIconButton(
                    icon = Icons.Filled.FormatStrikethrough,
                    contentDescription = "Strikethrough",
                    selected = isStrike,
                    onClick = {
                        if (rangeStart < rangeEnd) {
                            onSpansChange(NoteBodyEditor.toggleInline(
                                fullBody, spans, rangeStart, rangeEnd, NoteBodyEditor.InlineKind.STRIKETHROUGH,
                            ))
                        }
                    },
                )

                ToolbarDivider()

                // Link.
                ToolbarIconButton(
                    icon = Icons.Filled.Link,
                    contentDescription = "Link",
                    selected = curSpan?.linkUrl != null,
                    onClick = { linkDialogOpen = true },
                )
            }
        }
    }

    if (linkDialogOpen) {
        var urlText by remember { mutableStateOf(curSpan?.linkUrl ?: "https://") }
        AlertDialog(
            onDismissRequest = { linkDialogOpen = false },
            title = { Text("Add link") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("URL") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    linkDialogOpen = false
                    if (rangeStart < rangeEnd) {
                        onSpansChange(NoteBodyEditor.setLink(
                            fullBody, spans, rangeStart, rangeEnd, urlText.takeIf { it.isNotBlank() },
                        ))
                    }
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = {
                    linkDialogOpen = false
                    if (rangeStart < rangeEnd && curSpan?.linkUrl != null) {
                        onSpansChange(NoteBodyEditor.setLink(fullBody, spans, rangeStart, rangeEnd, null))
                    }
                }) { Text(if (curSpan?.linkUrl != null) "Remove" else "Cancel") }
            },
        )
    }
}

private fun paragraphStyleLabel(style: NoteBodyEditor.ParagraphStyle): String = when (style) {
    NoteBodyEditor.ParagraphStyle.TITLE -> "Title"
    NoteBodyEditor.ParagraphStyle.HEADING -> "Heading"
    NoteBodyEditor.ParagraphStyle.SUBHEADING -> "Subheading"
    NoteBodyEditor.ParagraphStyle.BODY -> "Body"
    NoteBodyEditor.ParagraphStyle.MONOSPACED -> "Monospaced"
    NoteBodyEditor.ParagraphStyle.BULLETED_LIST -> "Bulleted"
    NoteBodyEditor.ParagraphStyle.DASHED_LIST -> "Dashed"
    NoteBodyEditor.ParagraphStyle.NUMBERED_LIST -> "Numbered"
    NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST -> "Checkbox"
}

@Composable
private fun ToolbarPill(
    label: String,
    icon: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "pillBg",
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurface,
        label = "pillFg",
    )
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                icon,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                modifier = Modifier.padding(end = 8.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "iconBg",
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurface,
        label = "iconFg",
    )
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ToolbarDivider() {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * VisualTransformation that styles a plaintext body in real-time as the user
 * types. Inline runs (bold/italic/underline/strike/link/monospace) get
 * SpanStyles; heading paragraphs get a bigger fontSize. List paragraphs
 * (bulleted/dashed/numbered/checkbox) get a visible marker prefix that's not
 * part of the underlying text — the OffsetMapping skips it so the cursor and
 * selection stay aligned with the raw chars.
 *
 * Limits we accept (vs. true block-by-block layout):
 *  - Markers are inline characters, not Compose Icons. Looks reasonable
 *    using "•", "–", "1.", "☐", "☑".
 *  - Heading sizes via SpanStyle.fontSize, no per-paragraph block padding.
 *  - Tables/images render as their U+FFFC placeholder still — block-level
 *    embeds aren't possible inside a single BasicTextField.
 */
private class FormattingVisualTransformation(
    private val spans: List<NoteBodyEditor.AttrSpan>,
) : androidx.compose.ui.text.input.VisualTransformation {

    override fun filter(text: AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val raw = text.text
        val perChar = NoteBodyEditor.expandSpansToChars(raw, spans)
        val builder = AnnotatedString.Builder()
        // Per-raw-index running insertion offset: rawToTransformed[i] = position
        // in the displayed string corresponding to raw char i.
        val rawToTransformed = IntArray(raw.length + 1)
        var added = 0
        var listCounter = 0

        var i = 0
        while (i <= raw.length) {
            rawToTransformed[i] = i + added
            if (i == raw.length) break

            // At a paragraph start (idx 0 or just after a \n), maybe inject a
            // marker that visually represents the paragraph style.
            val isParaStart = i == 0 || raw[i - 1] == '\n'
            if (isParaStart) {
                val span = perChar.getOrNull(i)
                val style = span?.style ?: NoteBodyEditor.ParagraphStyle.BODY
                if (style == NoteBodyEditor.ParagraphStyle.NUMBERED_LIST) {
                    listCounter++
                } else {
                    listCounter = 0
                }
                val prefix = when (style) {
                    NoteBodyEditor.ParagraphStyle.BULLETED_LIST -> "•  "
                    NoteBodyEditor.ParagraphStyle.DASHED_LIST -> "–  "
                    NoteBodyEditor.ParagraphStyle.NUMBERED_LIST -> "$listCounter.  "
                    NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST ->
                        if (span?.checked == true) "☑  " else "☐  "
                    else -> ""
                }
                if (prefix.isNotEmpty()) {
                    builder.withStyle(SpanStyle(color = MARKER_COLOR)) {
                        append(prefix)
                    }
                    added += prefix.length
                    rawToTransformed[i] = i + added
                }
            }

            // Group consecutive chars sharing a span (and not crossing
            // paragraph boundaries) and emit them with a single style block.
            var j = i + 1
            while (j < raw.length && raw[j - 1] != '\n' &&
                perChar.getOrNull(j) === perChar.getOrNull(i)
            ) j++
            val span = perChar.getOrNull(i)
            // Same-length swap keeps the offset mapping intact.
            val sub = raw.substring(i, j).replace('\uFFFC', '⧉')
            val style = paragraphSpanStyle(span) merge inlineSpanStyle(span)
            if (style != null) {
                builder.withStyle(style) { append(sub) }
            } else {
                builder.append(sub)
            }
            // Fill rawToTransformed for chars in (i..j].
            for (k in i + 1..j) rawToTransformed[k] = k + added
            i = j
        }

        return androidx.compose.ui.text.input.TransformedText(
            builder.toAnnotatedString(),
            object : androidx.compose.ui.text.input.OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    rawToTransformed[offset.coerceIn(0, raw.length)]

                override fun transformedToOriginal(offset: Int): Int {
                    // First raw index whose transformed offset >= offset.
                    var lo = 0
                    var hi = raw.length
                    while (lo < hi) {
                        val mid = (lo + hi) ushr 1
                        if (rawToTransformed[mid] < offset) lo = mid + 1 else hi = mid
                    }
                    return lo
                }
            },
        )
    }

    private fun paragraphSpanStyle(s: NoteBodyEditor.AttrSpan?): SpanStyle? {
        if (s == null) return null
        return when (s.style) {
            NoteBodyEditor.ParagraphStyle.TITLE ->
                SpanStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold)
            NoteBodyEditor.ParagraphStyle.HEADING ->
                SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            NoteBodyEditor.ParagraphStyle.SUBHEADING ->
                SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            NoteBodyEditor.ParagraphStyle.MONOSPACED ->
                SpanStyle(fontFamily = FontFamily.Monospace)
            NoteBodyEditor.ParagraphStyle.CHECKBOX_LIST ->
                if (s.checked) SpanStyle(textDecoration = TextDecoration.LineThrough)
                else null
            else -> null
        }
    }

    /** SpanStyle merge — non-null fields of [other] win. */
    private infix fun SpanStyle?.merge(other: SpanStyle?): SpanStyle? = when {
        this == null -> other
        other == null -> this
        else -> this.merge(other)
    }

    companion object {
        private val MARKER_COLOR = Color(0xFF8A8A8A)
    }
}

/**
 * Re-align an AttrSpan list with edited text. Approach: longest-common-prefix
 * + longest-common-suffix diff; chars in the deleted middle are removed from
 * the per-char span array; chars in the inserted middle inherit the format of
 * the char immediately before the cut (or default body if at the start).
 *
 * Imperfect but good enough — handles typing/backspace/IME composition
 * without losing existing formatting on either side.
 */
internal fun syncSpansToText(
    oldText: String,
    oldSpans: List<NoteBodyEditor.AttrSpan>,
    newText: String,
): List<NoteBodyEditor.AttrSpan> {
    if (oldText == newText) return oldSpans
    val perChar = NoteBodyEditor.expandSpansToChars(oldText, oldSpans)
    var lcp = 0
    val maxPrefix = minOf(oldText.length, newText.length)
    while (lcp < maxPrefix && oldText[lcp] == newText[lcp]) lcp++
    var lcs = 0
    val maxSuffix = minOf(oldText.length - lcp, newText.length - lcp)
    while (lcs < maxSuffix &&
        oldText[oldText.length - 1 - lcs] == newText[newText.length - 1 - lcs]) lcs++
    val deletedRange = lcp until (oldText.length - lcs)
    val insertedLen = newText.length - lcp - lcs

    val template = (perChar.getOrNull(lcp - 1) ?: perChar.firstOrNull())
        ?.copy(length = 1)
        ?: NoteBodyEditor.AttrSpan(length = 1, style = NoteBodyEditor.ParagraphStyle.BODY)

    val newPerChar = ArrayList<NoteBodyEditor.AttrSpan>(newText.length)
    for (i in 0 until lcp) newPerChar.add(perChar[i])
    repeat(insertedLen) {
        // Newly inserted chars carry inline formatting from the previous char,
        // but reset to BODY paragraph style if the insert begins on or after a
        // paragraph break (avoids accidentally extending a Heading run when
        // hitting Enter at end of line).
        val carry = if (template.style == NoteBodyEditor.ParagraphStyle.TITLE ||
            template.style == NoteBodyEditor.ParagraphStyle.HEADING ||
            template.style == NoteBodyEditor.ParagraphStyle.SUBHEADING) {
            template.copy(style = NoteBodyEditor.ParagraphStyle.BODY)
        } else template
        newPerChar.add(carry)
    }
    for (i in (oldText.length - lcs) until oldText.length) newPerChar.add(perChar[i])
    if (newPerChar.size != newText.length) {
        // Defensive — return a single body span covering the whole new text.
        return listOf(NoteBodyEditor.AttrSpan(
            length = newText.length, style = NoteBodyEditor.ParagraphStyle.BODY,
        ))
    }
    return NoteBodyEditor.compactCharsToSpans(newPerChar.toTypedArray())
}

/**
 * Drop the first [skipChars] characters' worth of attribute spans, splitting
 * the boundary span if the cut falls inside one. Used to align spans parsed
 * from the full visible body (which includes the title line) with the body
 * text we render below the app bar.
 */
private fun attrSpansAfter(
    spans: List<NoteBodyEditor.AttrSpan>,
    skipChars: Int,
): List<NoteBodyEditor.AttrSpan> {
    if (skipChars <= 0) return spans
    val out = mutableListOf<NoteBodyEditor.AttrSpan>()
    var consumed = 0
    for (s in spans) {
        if (out.isNotEmpty()) {
            out.add(s)
            continue
        }
        val end = consumed + s.length
        when {
            end <= skipChars -> consumed = end
            consumed >= skipChars -> out.add(s)
            else -> {
                out.add(s.copy(length = end - skipChars))
                consumed = end
            }
        }
    }
    return out
}

/** True if [bytes] is something BitmapFactory can decode (PNG/JPEG/HEIC/WebP…). */
private fun isDecodableImage(bytes: ByteArray): Boolean {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o) }
    return o.outWidth > 0 && o.outHeight > 0
}

/** Decode with power-of-two downsampling so big photos don't blow the heap. */
private fun decodeScaledBitmap(bytes: ByteArray, maxSide: Int): android.graphics.Bitmap? = runCatching {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}.getOrNull()

/** Drop the character at [pos] from an AttrSpan list (removing emptied spans). */
internal fun removeCharFromSpans(spans: List<NoteBodyEditor.AttrSpan>, pos: Int): List<NoteBodyEditor.AttrSpan> {
    val out = ArrayList<NoteBodyEditor.AttrSpan>(spans.size)
    var start = 0
    for (sp in spans) {
        val end = start + sp.length
        if (pos in start until end) {
            if (sp.length > 1) out += sp.copy(length = sp.length - 1)
        } else {
            out += sp
        }
        start = end
    }
    return out
}

/** One piece of a body being edited: an editable text run or an attachment. */
internal sealed class EditBlock {
    /** Editable text [start, end). [glue] is inserted before typed text (e.g. "\n" after a trailing image). */
    data class TextRun(val start: Int, val end: Int, val glue: String = "") : EditBlock()
    /** Attachment anchored at [pos] (U+FFFC); the block swallows adjacent newlines [start, end). */
    data class Obj(val pos: Int, val start: Int, val end: Int, val ordinal: Int) : EditBlock()
}

internal fun splitAroundAttachments(text: String): List<EditBlock> {
    val out = mutableListOf<EditBlock>()
    var prevEnd = 0
    var ordinal = 0
    for (p in text.indices) {
        if (text[p] != '\uFFFC') continue
        val start = if (p > prevEnd && text[p - 1] == '\n') p - 1 else p
        val end = if (p + 1 < text.length && text[p + 1] == '\n') p + 2 else p + 1
        if (start > prevEnd) out += EditBlock.TextRun(prevEnd, start)
        out += EditBlock.Obj(p, start, end, ordinal++)
        prevEnd = end
    }
    // Always leave a field after the last attachment so the user can type below it.
    val glue = if (prevEnd == text.length && text.isNotEmpty() && text.last() != '\n') "\n" else ""
    out += EditBlock.TextRun(prevEnd, text.length, glue)
    return out
}

/** Slice an AttrSpan list (covering the whole body) to the range [start, end). */
private fun sliceSpans(spans: List<NoteBodyEditor.AttrSpan>, start: Int, end: Int): List<NoteBodyEditor.AttrSpan> {
    val out = mutableListOf<NoteBodyEditor.AttrSpan>()
    var pos = 0
    for (sp in spans) {
        val s0 = maxOf(pos, start)
        val e0 = minOf(pos + sp.length, end)
        if (e0 > s0) out += sp.copy(length = e0 - s0)
        pos += sp.length
        if (pos >= end) break
    }
    return out
}

@Composable
private fun AttachmentAwareEditor(
    value: androidx.compose.ui.text.input.TextFieldValue,
    onValueChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    spans: List<NoteBodyEditor.AttrSpan>,
    attachmentContent: Map<String, AttachmentContent>,
    fallbackAttachmentNames: List<String>,
    firstFieldFocus: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onDeleteAttachment: (Int, String?) -> Unit,
) {
    val text = value.text
    val blocks = remember(text) { splitAroundAttachments(text) }
    val perChar = remember(text, spans) { NoteBodyEditor.expandSpansToChars(text, spans) }
    var focusedBlock by remember { mutableStateOf(-1) }
    val firstTextIdx = blocks.indexOfFirst { it is EditBlock.TextRun }
    val lastIdx = blocks.lastIndex
    Column(Modifier.fillMaxWidth()) {
        blocks.forEachIndexed { bi, block ->
            when (block) {
                is EditBlock.Obj -> {
                    val sp = perChar.getOrNull(block.pos)
                    val name = sp?.attachmentRecordName?.takeIf { sp.isAttachment }
                        ?: fallbackAttachmentNames.getOrNull(block.ordinal)
                    val content = name?.let { attachmentContent[it] }
                    val shown = if (sp?.isAttachment == true && sp.attachmentRecordName != null) sp
                        else NoteBodyEditor.AttrSpan(
                            length = 1,
                            style = NoteBodyEditor.ParagraphStyle.BODY,
                            isAttachment = true,
                            attachmentRecordName = name,
                            attachmentType = sp?.attachmentType ?: (content as? AttachmentContent.Generic)?.mime,
                        )
                    val pos = block.pos
                    AttachmentBlock(
                        shown, content,
                        loading = name != null && content == null,
                        onDelete = { onDeleteAttachment(pos, name) },
                    )
                }
                is EditBlock.TextRun -> {
                    val segText = text.substring(block.start, block.end)
                    fun toLocal(i: Int) = (i - block.start).coerceIn(0, segText.length)
                    val localSel = androidx.compose.ui.text.TextRange(
                        toLocal(value.selection.start), toLocal(value.selection.end),
                    )
                    val localComp = value.composition?.takeIf {
                        focusedBlock == bi && it.start >= block.start && it.end <= block.end
                    }?.let { androidx.compose.ui.text.TextRange(it.start - block.start, it.end - block.start) }
                    val local = androidx.compose.ui.text.input.TextFieldValue(segText, localSel, localComp)
                    val transformation = remember(spans, block.start, block.end) {
                        FormattingVisualTransformation(sliceSpans(spans, block.start, block.end))
                    }
                    BasicTextField(
                        value = local,
                        onValueChange = { v ->
                            val glue = if (v.text.isNotEmpty()) block.glue else ""
                            val newText = text.substring(0, block.start) + glue + v.text + text.substring(block.end)
                            val off = block.start + glue.length
                            onValueChange(
                                androidx.compose.ui.text.input.TextFieldValue(
                                    newText,
                                    androidx.compose.ui.text.TextRange(v.selection.start + off, v.selection.end + off),
                                    v.composition?.let { androidx.compose.ui.text.TextRange(it.start + off, it.end + off) },
                                ),
                            )
                        },
                        visualTransformation = transformation,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (bi == lastIdx) Modifier.heightIn(min = 120.dp) else Modifier)
                            .then(if (bi == firstTextIdx) Modifier.focusRequester(firstFieldFocus) else Modifier)
                            .onFocusChanged {
                                if (it.isFocused) {
                                    focusedBlock = bi
                                    onFocusChange(true)
                                } else if (focusedBlock == bi) {
                                    focusedBlock = -1
                                    onFocusChange(false)
                                }
                            },
                    )
                }
            }
        }
    }
}
