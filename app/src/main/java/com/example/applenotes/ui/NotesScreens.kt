package com.example.applenotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.applenotes.client.FolderSummary
import com.example.applenotes.client.NoteSummary

internal const val TRASH_RECORD_NAME = "TrashFolder-CloudKit"
internal const val DEFAULT_FOLDER_RECORD_NAME = "DefaultFolder-CloudKit"

/** Display name for a folder selection (null = All iCloud). */
internal fun folderDisplayName(selected: String?, folders: List<FolderSummary>): String = when (selected) {
    null -> "All iCloud"
    TRASH_RECORD_NAME -> "Recently Deleted"
    DEFAULT_FOLDER_RECORD_NAME ->
        folders.firstOrNull { it.recordName == DEFAULT_FOLDER_RECORD_NAME }?.displayName ?: "Notes"
    else -> folders.firstOrNull { it.recordName == selected }?.displayName ?: "Folder"
}

private fun notesIn(allNotes: List<NoteSummary>, selected: String?): List<NoteSummary> = when (selected) {
    null -> allNotes.filter { it.folderRecordName != TRASH_RECORD_NAME }
    else -> allNotes.filter { it.folderRecordName == selected }
}

@Composable
private fun OverflowMenu(onRefresh: () -> Unit, onSignOut: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        AppleBarButton(icon = Icons.Outlined.MoreHoriz, contentDescription = "More") { open = true }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = { Text("Refresh") },
                trailingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                onClick = { open = false; onRefresh() },
            )
            DropdownMenuItem(
                text = { Text("Sign Out", color = MaterialTheme.colorScheme.error) },
                trailingIcon = {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = { open = false; onSignOut() },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Folders
// ---------------------------------------------------------------------------

private data class FolderEntry(
    val key: String?,          // null → All iCloud
    val name: String,
    val count: Int,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FoldersScreen(
    folders: List<FolderSummary>,
    allNotes: List<NoteSummary>,
    refreshing: Boolean,
    onSelectFolder: (String?) -> Unit,
    onCreateNote: () -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val entries = remember(folders, allNotes) {
        val counts = allNotes.groupingBy { it.folderRecordName }.eachCount()
        val userFolders = folders
            .filter { !it.isTrash }
            // "Notes" (default) first, then user folders alphabetically — like iOS.
            .sortedWith(compareBy<FolderSummary>({ !it.isDefault }, { (it.displayName ?: "").lowercase() }))
            .map { f ->
                FolderEntry(
                    key = f.recordName,
                    name = f.displayName ?: if (f.isDefault) "Notes" else "Folder",
                    count = counts[f.recordName] ?: 0,
                    icon = Icons.Outlined.Folder,
                )
            }
        buildList {
            add(
                FolderEntry(
                    null, "All iCloud",
                    allNotes.count { it.folderRecordName != TRASH_RECORD_NAME },
                    Icons.Outlined.Folder,
                ),
            )
            addAll(userFolders)
            add(
                FolderEntry(
                    TRASH_RECORD_NAME, "Recently Deleted",
                    counts[TRASH_RECORD_NAME] ?: 0, Icons.Outlined.Delete,
                ),
            )
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppleNavBar(
                backLabel = null,
                onBack = null,
                title = "Folders",
                titleVisible = scrolled,
                showHairline = scrolled,
                actions = { OverflowMenu(onRefresh, onSignOut) },
            )
        },
        bottomBar = {
            AppleBottomToolbar(
                caption = null,
                trailing = {
                    AppleBarButton(icon = Icons.Outlined.EditNote, contentDescription = "New note", onClick = onCreateNote)
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item { LargeTitle("Folders") }
                item { GroupedSectionHeader("iCloud") }
                itemsIndexed(entries, key = { _, e -> e.key ?: "__all__" }) { i, e ->
                    GroupedRow(
                        index = i,
                        count = entries.size,
                        onClick = { onSelectFolder(e.key) },
                        separatorStart = 52.dp,
                    ) {
                        Icon(
                            e.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            e.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            e.count.toString(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Notes list
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotesListScreen(
    allNotes: List<NoteSummary>,
    folders: List<FolderSummary>,
    selectedFolder: String?,
    refreshing: Boolean,
    onShowFolders: () -> Unit,
    onSelect: (NoteSummary) -> Unit,
    onRefresh: () -> Unit,
    onCreateNote: () -> Unit,
    onSignOut: () -> Unit,
    /** recordName → plain text of the note, for full-text search (may be partial). */
    noteTexts: Map<String, String> = emptyMap(),
    /** Called when the user starts searching, so note texts can be loaded. */
    onSearchStarted: () -> Unit = {},
    searchIndexing: Boolean = false,
    /** Non-null when syncing with iCloud is currently failing. */
    syncStatus: String? = null,
) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(query.isNotBlank()) { if (query.isNotBlank()) onSearchStarted() }
    val folderName = remember(selectedFolder, folders) { folderDisplayName(selectedFolder, folders) }
    val notesInFolder = remember(allNotes, selectedFolder) { notesIn(allNotes, selectedFolder) }
    // Like Apple Notes, a search covers every note (not just this folder)
    // and the full text, not only the title/preview line. Recently Deleted is
    // only searched when you're in it.
    val filtered = remember(notesInFolder, allNotes, query, noteTexts) {
        val q = query.trim()
        if (q.isEmpty()) notesInFolder
        else {
            val pool = if (selectedFolder == TRASH_RECORD_NAME) notesInFolder
                else allNotes.filter { it.folderRecordName != TRASH_RECORD_NAME }
            pool.filter {
                (it.title?.contains(q, ignoreCase = true) == true) ||
                    (it.snippet?.contains(q, ignoreCase = true) == true) ||
                    (noteTexts[it.recordName]?.contains(q, ignoreCase = true) == true)
            }
        }
    }
    // Group into Apple's date buckets. `filtered` is already newest-first, so
    // buckets come out in display order.
    val sections = remember(filtered) {
        val now = System.currentTimeMillis()
        filtered.groupBy { dateSectionLabel(it.modificationTimestampMs, now) }.toList()
    }
    val folderNames = remember(folders) {
        folders.associate { it.recordName to (it.displayName ?: if (it.isDefault) "Notes" else "Folder") }
    }
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    BackHandler(onBack = onShowFolders)
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppleNavBar(
                backLabel = "Folders",
                onBack = onShowFolders,
                title = folderName,
                titleVisible = scrolled,
                showHairline = scrolled,
                actions = { OverflowMenu(onRefresh, onSignOut) },
            )
        },
        bottomBar = {
            val n = notesInFolder.size
            AppleBottomToolbar(
                caption = (if (n == 1) "1 Note" else "$n Notes") + (syncStatus?.let { " · $it" } ?: ""),
                trailing = {
                    if (selectedFolder != TRASH_RECORD_NAME) {
                        AppleBarButton(icon = Icons.Outlined.EditNote, contentDescription = "New note", onClick = onCreateNote)
                    }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "__title") { LargeTitle(folderName) }
                item(key = "__search") { AppleSearchField(query, { query = it }) }
                if (query.isNotBlank() && searchIndexing) {
                    item(key = "__indexing") {
                        Text(
                            "Searching note contents…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
                if (filtered.isEmpty() && !(query.isNotBlank() && searchIndexing)) {
                    item(key = "__empty") { EmptyNotesState(filtering = query.isNotBlank()) }
                }
                for ((label, notes) in sections) {
                    item(key = "h:$label") { GroupedSectionHeader(label) }
                    itemsIndexed(notes, key = { _, n -> n.recordName }) { i, note ->
                        NoteRow(
                            note = note,
                            index = i,
                            count = notes.size,
                            query = query,
                            highlight = highlight,
                            folderName = if (selectedFolder == null || query.isNotBlank()) folderNames[note.folderRecordName] else null,
                            onClick = { onSelect(note) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteRow(
    note: NoteSummary,
    index: Int,
    count: Int,
    query: String,
    highlight: androidx.compose.ui.graphics.Color,
    folderName: String?,
    onClick: () -> Unit,
) {
    // U+FFFC marks an attachment position; it renders as an "OBJ" box.
    val title = note.title?.replace("\uFFFC", "")?.trim()?.takeIf { it.isNotBlank() } ?: "New Note"
    val snippet = note.snippet?.replace("\uFFFC", "")?.trim()?.takeIf { it.isNotBlank() } ?: "No additional text"
    GroupedRow(index = index, count = count, onClick = onClick) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                highlightMatches(title, query, highlight),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    rowTimestamp(note.modificationTimestampMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    highlightMatches(snippet, query, highlight),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (folderName != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        folderName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyNotesState(filtering: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 96.dp, start = 32.dp, end = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (filtering) "No Results" else "No Notes",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!filtering) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap the compose button to write a note.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Plain loading view on the grouped background. */
@Composable
internal fun CenteredSpinner(msg: String) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
