package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Responsive container-width classifications supporting phones, foldables, tablets, and laptops.
 *
 * 1. Input Data: Available container `maxWidth` measured via `BoxWithConstraints` at the shell root.
 * 2. Processing & Transformation: Classifies widths into Material 3 canonical breakpoints:
 *    - [COMPACT] (< 600.dp): Single-column phone layout + Bottom NavigationBar
 *    - [MEDIUM] (600.dp .. 839.dp): Foldable / Small Tablet layout + NavigationRail
 *    - [EXPANDED] (>= 840.dp): Large Tablet / Laptop two-pane supporting & list-detail layouts + NavigationRail
 * 3. Output & Flow Destination: Provided down the tree via [LocalWindowWidthBucket].
 * 4. End-to-End Data Flow: BoxWithConstraints -> widthBucketFor() -> LocalWindowWidthBucket -> Screens.
 */
@Immutable
enum class WindowWidthBucket {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun widthBucketFor(maxWidth: Dp): WindowWidthBucket = when {
    maxWidth < 600.dp -> WindowWidthBucket.COMPACT
    maxWidth < 840.dp -> WindowWidthBucket.MEDIUM
    else -> WindowWidthBucket.EXPANDED
}

val LocalWindowWidthBucket = staticCompositionLocalOf { WindowWidthBucket.COMPACT }
