package com.zghonnyk.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal const val BASE_DP = 8

private object FibDefaults {
    private val steps = generateSequence(1 to 2) { (a, b) -> b to a + b }
        .map { (a, _) -> (a * BASE_DP).dp }
        .iterator()

    val small: Dp = steps.next()      // 8.dp
    val medium: Dp = steps.next()     // 16.dp
    val large: Dp = steps.next()      // 24.dp
    val extraLarge: Dp = steps.next() // 40.dp
    val huge: Dp = steps.next()       // 64.dp
    val massive: Dp = steps.next()    // 104.dp
    val gigantic: Dp = steps.next()   // 168.dp
}

@Immutable
data class Spacing(
    val none: Dp = 0.dp,
    val extraSmall: Dp = (BASE_DP / 2).dp,
    val small: Dp = FibDefaults.small,
    val medium: Dp = FibDefaults.medium,
    val large: Dp = FibDefaults.large,
    val extraLarge: Dp = FibDefaults.extraLarge,
    val huge: Dp = FibDefaults.huge,
    val massive: Dp = FibDefaults.massive,
    val gigantic: Dp = FibDefaults.gigantic,
)

val LocalSpacing = staticCompositionLocalOf { Spacing() }

val spacing: Spacing
    @Composable
    @ReadOnlyComposable
    get() = LocalSpacing.current