package com.example.applenotes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Small kit of iOS-flavoured building blocks shared by the folders, list and
 * editor screens: a 44dp navigation bar with a "‹ Back" tint button, the
 * 34sp large title, a filled search field, inset-grouped rows, and the
 * bottom toolbar Apple Notes uses for the note count and compose button.
 */

/** iOS navigation bar: back button on the left, optional centered title, actions right. */
@Composable
fun AppleNavBar(
    backLabel: String?,
    onBack: (() -> Unit)?,
    title: String? = null,
    titleVisible: Boolean = true,
    showHairline: Boolean = false,
    background: Color = MaterialTheme.colorScheme.background,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().background(background).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            if (onBack != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBack)
                        .padding(start = 6.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBackIos,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp).padding(start = 4.dp),
                    )
                    if (backLabel != null) {
                        Text(
                            backLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 160.dp),
                        )
                    }
                }
            }
            if (title != null) {
                val a by animateFloatAsState(
                    targetValue = if (titleVisible) 1f else 0f,
                    label = "navTitleAlpha",
                )
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 96.dp)
                        .alpha(a),
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        AnimatedVisibility(visible = showHairline, enter = fadeIn(), exit = fadeOut()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Tint-colored icon or text button for nav bars and toolbars. */
@Composable
fun AppleBarButton(
    icon: ImageVector? = null,
    text: String? = null,
    contentDescription: String? = text,
    enabled: Boolean = true,
    bold: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(24.dp))
        } else if (text != null) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.SemiBold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                ),
                color = tint,
            )
        }
    }
}

@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp),
    )
}

/** iOS UISearchBar look: filled rounded rect, magnifier, clear button. */
@Composable
fun AppleSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.labelLarge, color = secondary, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Default.Cancel,
                contentDescription = "Clear search",
                tint = secondary,
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onQueryChange("") },
            )
        }
    }
}

/** Bold section header above an inset-grouped block ("Today", "iCloud", …). */
@Composable
fun GroupedSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
    )
}

/** Shape for row [index] of [count] inside an inset-grouped card. */
fun groupedRowShape(index: Int, count: Int, radius: Dp = 12.dp): Shape = when {
    count == 1 -> RoundedCornerShape(radius)
    index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
    index == count - 1 -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
    else -> RoundedCornerShape(0.dp)
}

/**
 * One row of an inset-grouped list. Handles the rounded card corners and the
 * inset hairline separator between rows, so callers only provide content.
 */
@Composable
fun GroupedRow(
    index: Int,
    count: Int,
    onClick: () -> Unit,
    separatorStart: Dp = 16.dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = remember(index, count) { groupedRowShape(index, count) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        if (index < count - 1) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(start = separatorStart),
            )
        }
    }
}

/** Bottom toolbar: optional leading button, centered caption, trailing button. */
@Composable
fun AppleBottomToolbar(
    caption: String?,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp)) {
            Box(Modifier.align(Alignment.CenterStart)) { leading() }
            if (caption != null) {
                Text(
                    caption,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = MaterialTheme.typography.bodySmall.fontSize,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
    }
}

/** Swallows clicks without ripple — used for the editor canvas. */
@Composable
fun Modifier.plainClickable(onClick: () -> Unit): Modifier = this.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = onClick,
)

/** Highlight every case-insensitive occurrence of [query] like iOS search. */
fun highlightMatches(text: String, query: String, highlight: Color): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var from = 0
        val q = query.trim()
        while (true) {
            val i = text.indexOf(q, from, ignoreCase = true)
            if (i < 0) break
            addStyle(SpanStyle(background = highlight), i, i + q.length)
            from = i + q.length
        }
    }
}

// ---------------------------------------------------------------------------
// Dates — mirror Apple Notes' list grouping and per-row timestamps.
// ---------------------------------------------------------------------------

private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ms
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private const val DAY_MS = 86_400_000L

/** Section label Apple Notes would file a note modified at [epochMs] under. */
fun dateSectionLabel(epochMs: Long?, now: Long = System.currentTimeMillis()): String {
    if (epochMs == null) return "Older"
    val today = startOfDay(now)
    val nowCal = Calendar.getInstance().apply { timeInMillis = now }
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return when {
        epochMs >= today -> "Today"
        epochMs >= today - DAY_MS -> "Yesterday"
        epochMs >= today - 7 * DAY_MS -> "Previous 7 Days"
        epochMs >= today - 30 * DAY_MS -> "Previous 30 Days"
        cal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) ->
            cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault()) ?: "Earlier"
        else -> cal.get(Calendar.YEAR).toString()
    }
}

/** Row timestamp: time today, "Yesterday", weekday this week, else short date. */
fun rowTimestamp(epochMs: Long?, now: Long = System.currentTimeMillis()): String {
    if (epochMs == null) return ""
    val today = startOfDay(now)
    return when {
        epochMs >= today -> DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMs))
        epochMs >= today - DAY_MS -> "Yesterday"
        epochMs >= today - 6 * DAY_MS -> Calendar.getInstance().apply { timeInMillis = epochMs }
            .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault()) ?: ""
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(epochMs))
    }
}

/** Header shown at the top of an open note: "30 November 2026 at 09:57". */
fun noteHeaderTimestamp(epochMs: Long): String {
    val d = Date(epochMs)
    return DateFormat.getDateInstance(DateFormat.LONG).format(d) + " at " +
        DateFormat.getTimeInstance(DateFormat.SHORT).format(d)
}
