package com.example.applenotes.theme

import androidx.compose.ui.graphics.Color

// iOS Notes palette. Values follow UIKit's semantic system colors so the app
// reads like Apple Notes: grouped gray canvas, white inset cards, hairline
// separators, and the Notes yellow tint on every interactive control.

// Tint (Notes yellow). Light mode uses a slightly deeper yellow so it stays
// legible as text on white; dark mode uses systemYellow.
val NotesTintLight = Color(0xFFE0A400)
val NotesTintDark = Color(0xFFFFD60A)

// Light — systemGroupedBackground / secondarySystemGroupedBackground etc.
val GroupedBackgroundLight = Color(0xFFF2F2F7)
val CardLight = Color(0xFFFFFFFF)
val FillLight = Color(0xFFE3E3E8)          // search field / tertiary fill
val LabelLight = Color(0xFF000000)
val SecondaryLabelLight = Color(0xFF8A8A8E)
val SeparatorLight = Color(0xFFC6C6C8)

// Dark
val GroupedBackgroundDark = Color(0xFF000000)
val CardDark = Color(0xFF1C1C1E)
val FillDark = Color(0xFF1C1C1E)
val ElevatedDark = Color(0xFF2C2C2E)
val LabelDark = Color(0xFFFFFFFF)
val SecondaryLabelDark = Color(0xFF8D8D93)
val SeparatorDark = Color(0xFF38383A)

val DestructiveRed = Color(0xFFFF3B30)
