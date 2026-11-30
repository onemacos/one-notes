package com.example.applenotes.proto

/**
 * Minimal three-way merge for the save-conflict path.
 *
 * When CloudKit rejects a save with CONFLICT, the note changed on another
 * device after we loaded it. We know three texts:
 *   - [base]   what we loaded,
 *   - [mine]   what the user has now,
 *   - [theirs] what iCloud has now.
 *
 * The UI only ever produces one contiguous edit per save cycle in the common
 * case, so each side is reduced to a single replaced region (common-prefix /
 * common-suffix diff against [base]). If the two regions don't overlap, both
 * are applied. If they overlap and aren't identical, we refuse (null) — the
 * caller must not silently overwrite the other device's text.
 */
object TextMerge {

    data class Edit(val start: Int, val end: Int, val insert: String) {
        val isNoop: Boolean get() = start == end && insert.isEmpty()
    }

    /** Single-region diff turning [from] into [to]. */
    fun diff(from: String, to: String): Edit {
        val max = minOf(from.length, to.length)
        var p = 0
        while (p < max && from[p] == to[p]) p++
        var s = 0
        while (s < from.length - p && s < to.length - p &&
            from[from.length - 1 - s] == to[to.length - 1 - s]
        ) s++
        return Edit(p, from.length - s, to.substring(p, to.length - s))
    }

    fun merge3(base: String, mine: String, theirs: String): String? {
        if (mine == theirs) return mine
        if (theirs == base) return mine
        if (mine == base) return theirs
        val a = diff(base, mine)
        val b = diff(base, theirs)
        if (a == b) return mine
        // Disjoint regions. Touching boundaries are fine unless both sides
        // insert at the very same point (ordering would be a guess).
        val aBeforeB = a.end <= b.start && !(a.start == b.start && a.start == a.end && b.start == b.end)
        val bBeforeA = b.end <= a.start && !(a.start == b.start && a.start == a.end && b.start == b.end)
        return when {
            aBeforeB -> base.substring(0, a.start) + a.insert +
                base.substring(a.end, b.start) + b.insert + base.substring(b.end)
            bBeforeA -> base.substring(0, b.start) + b.insert +
                base.substring(b.end, a.start) + a.insert + base.substring(a.end)
            else -> null
        }
    }
}

/** Thrown when a save can't be reconciled with a newer version on iCloud. */
class NoteConflictException(message: String) : Exception(message)
