package com.zghonnyk.plateau.feature.main.ui.nesting_experiments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zghonnyk.ui.theme.BASE_DP

@DslMarker
annotation class NestDsl


sealed interface Level
data object Zero : Level
class S<P : Level>(val prev: P) : Level

typealias L0 = Zero
typealias L1 = S<L0>
typealias L2 = S<L1>
typealias L3 = S<L2>
typealias L4 = S<L3>
typealias L5 = S<L4>

val Level1: L1 = S(Zero)
val Level2: L2 = S(Level1)
val Level3: L3 = S(Level2)
val Level4: L4 = S(Level3)
val Level5: L5 = S(Level4)

private val ROOT_L5: NestScope<L5> = NestScope(Level5)

@Composable
fun NestRoot(content: @Composable NestScope<L5>.() -> Unit) = ROOT_L5.content()

fun Modifier.nestPaddingHorizontal(s: NestScope<*>): Modifier =
    padding(horizontal = s.padding)

private val LEAF_L1: NestScope<L1> = NestScope(Level1)

@Composable
fun NestLeaf(content: @Composable NestScope<L1>.() -> Unit) = LEAF_L1.content()
@Composable
fun <P : Level> NestScope<S<P>>.NestGroupRow(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.(NestScope<P>) -> Unit,
) = Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(padding, horizontalAlignment),
    verticalAlignment = verticalAlignment,
) { content(inner()) }

private tailrec fun fibFrom(n: Int, a: Int, b: Int): Int =
    if (n == 0) a else fibFrom(n - 1, b, a + b)

private tailrec fun indexOf(level: Level, acc: Int): Int = when (level) {
    Zero -> acc
    is S<*> -> indexOf(level.prev, acc + 1)
}

private fun radiusOf(level: Level): Dp = when (level) {
    Zero -> 0.dp
    is S<*> -> (BASE_DP * fibFrom(indexOf(level, 0) + 1, 0, 1)).dp
}

@Immutable
@NestDsl
class NestScope<L : Level> internal constructor(val level: L) {
    val radius: Dp = radiusOf(level)
    val padding: Dp = when (level) {
        Zero -> 0.dp
        is S<*> -> radius - radiusOf(level.prev)
    }
    val shape: Shape = RoundedCornerShape(radius)
}

fun <P : Level> NestScope<S<P>>.inner(): NestScope<P> = NestScope(level.prev)
fun Modifier.nestPadding(s: NestScope<*>): Modifier = padding(s.padding)

@Composable
fun <P : Level> NestScope<S<P>>.containerColor(): Color {
    val c = MaterialTheme.colorScheme
    val tones = remember(c) {
        listOf(
            c.tertiaryContainer,
            c.secondaryContainer,
            c.primaryContainer,
            c.surfaceContainerHighest,
            c.surfaceContainerLow,
        )
    }
    return tones[(indexOf(level, 0) - 1) % tones.size]
}

@Composable
fun <L : Level> NestScreen(
    level: L,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(NestScope<L>) -> Unit,
) {
    val scope = remember(level) { NestScope(level) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(scope.padding),
        verticalArrangement = Arrangement.spacedBy(scope.padding),
    ) {
        content(scope)
    }
}

@Composable
fun <P : Level> NestScope<S<P>>.NestContainer(
    modifier: Modifier = Modifier,
    content: @Composable NestScope<P>.() -> Unit,
) = Column(
    modifier = modifier
        .background(containerColor(), shape)
        .nestPadding(this),
    verticalArrangement = Arrangement.spacedBy(padding),
) { inner().content() }

@Composable
fun <P : Level> NestScope<S<P>>.NestCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable NestScope<P>.() -> Unit,
) = Card(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier,
    shape = shape,
    colors = colors,
) {
    Column(
        modifier = Modifier.nestPadding(this@NestCard),
        verticalArrangement = Arrangement.spacedBy(padding),
    ) {
        inner().content()
    }
}

@Composable
fun <P : Level> NestScope<S<P>>.NestRow(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable NestScope<P>.() -> Unit,
) = Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(padding, horizontalAlignment),
    verticalAlignment = verticalAlignment,
) { inner().content() }

@Composable
fun <P : Level> NestScope<S<P>>.NestButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable NestScope<P>.() -> Unit,
) = Button(
    onClick = onClick,
    modifier = modifier,
    shape = shape,
    contentPadding = PaddingValues(padding),
) { inner().content() }