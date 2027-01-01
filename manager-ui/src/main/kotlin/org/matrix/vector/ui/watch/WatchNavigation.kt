package org.matrix.vector.ui.watch

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import org.matrix.vector.ui.R
import org.matrix.vector.ui.navigation.NavPanels

/**
 * The navigation container on a watch: one button at the bottom edge, opening a full-screen list.
 *
 * A bar's items do not fit side by side at the narrow end of a round screen, and the bar would
 * cost a third of what is left for the panel above it.
 */
@Composable
fun BoxScope.WatchPanelNav(
    panels: NavPanels,
    current: NavKey,
    onSelect: (NavKey) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val here = panels.visible.firstOrNull { it.route == current } ?: panels.start
    val openLabel = stringResource(R.string.panels_ball_open)

    Surface(
        onClick = { open = true },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier =
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
                .size(width = 60.dp, height = 28.dp)
                .semantics { contentDescription = openLabel },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(here.selectedIcon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }

    AnimatedVisibility(visible = open, enter = fadeIn(), exit = fadeOut()) {
        BackHandler { open = false }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize().swipeBack(enabled = true),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(horizontal = 16.dp + watchSideInset(), vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                items(panels.visible, key = { it.key }) { panel ->
                    val selected = panel === here
                    Surface(
                        selected = selected,
                        onClick = {
                            open = false
                            onSelect(panel.route)
                        },
                        shape = CircleShape,
                        color =
                            if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (selected) panel.selectedIcon else panel.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(panel.labelRes),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The watch's own back gesture: a swipe to the right, from anywhere.
 *
 * Goes through the back dispatcher, so a screen that guards its exit still gets to ask. Anything
 * below that scrolls sideways claims the drag first and keeps it.
 */
@Composable
fun Modifier.swipeBack(enabled: Boolean): Modifier {
    if (!enabled) return this
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val goBack by rememberUpdatedState { dispatcher?.onBackPressed() }
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start =
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    if (over > 0) change.consume()
                } ?: return@awaitEachGesture
            var travelled = start.position.x - down.position.x
            val finished =
                horizontalDrag(start.id) {
                    travelled = it.position.x - down.position.x
                    it.consume()
                }
            if (finished && travelled > size.width * SWIPE_BACK_FRACTION) goBack()
        }
    }
}

private const val SWIPE_BACK_FRACTION = 0.3f
