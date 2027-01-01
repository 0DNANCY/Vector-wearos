package org.matrix.vector.ui.watch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * The column a list panel lays its header and list out in.
 *
 * A plain [Column] on a phone. On a watch the header would take most of the screen, so it scrolls
 * away as the list is read and returns on the first turn back.
 */
@Composable
fun PanelColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    if (!isWatch()) {
        Column(modifier, content = content)
        return
    }
    val collapse = remember { HeaderCollapse() }
    CompositionLocalProvider(LocalHeaderCollapse provides collapse) {
        Column(modifier.nestedScroll(collapse), content = content)
    }
}

@Stable
internal class HeaderCollapse : NestedScrollConnection {
    private var height by mutableIntStateOf(0)
    private var offset by mutableFloatStateOf(0f)

    fun expand() {
        offset = 0f
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val before = offset
        offset = (before + available.y).coerceIn(-height.toFloat(), 0f)
        return Offset(0f, offset - before)
    }

    val modifier =
        Modifier.clipToBounds().layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            height = placeable.height
            val shift = offset.roundToInt()
            layout(placeable.width, (placeable.height + shift).coerceAtLeast(0)) {
                placeable.place(0, shift)
            }
        }
}

private val LocalHeaderCollapse = staticCompositionLocalOf<HeaderCollapse?> { null }

/**
 * Makes a header the one its [PanelColumn] scrolls away. [pinned] brings it back when it starts
 * showing something the reader has to see, such as the actions for a selection.
 */
@Composable
fun Modifier.collapsingHeader(pinned: Boolean): Modifier {
    val collapse = LocalHeaderCollapse.current ?: return this
    LaunchedEffect(pinned) { if (pinned) collapse.expand() }
    return this.then(collapse.modifier)
}

/** Lets a detail screen's app bar scroll away on a watch; null, and so a fixed bar, elsewhere. */
@Composable
fun watchTopBarBehavior(): TopAppBarScrollBehavior? =
    if (isWatch()) TopAppBarDefaults.enterAlwaysScrollBehavior() else null

fun Modifier.scrollsTopBar(behavior: TopAppBarScrollBehavior?): Modifier =
    if (behavior == null) this else nestedScroll(behavior.nestedScrollConnection)
