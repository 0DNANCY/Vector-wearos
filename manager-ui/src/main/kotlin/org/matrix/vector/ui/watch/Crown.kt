package org.matrix.vector.ui.watch

import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import org.matrix.vector.ui.R

// Clear of whatever floats over a list, which would take the wheel: centred or at the trailing edge.
private const val LEFT_OF_BUTTONS = 0.3f

/**
 * Turns the crown into a scroll wheel over the content, [aim] of the way down the window.
 *
 * Compose offers rotary input only to a focused node, and none of the lists here asks for focus.
 * The same turn as a wheel event goes to whatever is under it, so every list, sheet and page
 * scrolls without knowing about watches. A focused view that does handle the crown keeps it.
 */
internal class CrownCallback(
    private val inner: Window.Callback,
    private val window: Window,
    private val aim: Float,
) : Window.Callback by inner {

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val handled = inner.dispatchGenericMotionEvent(event)
        if (
            handled ||
                event.actionMasked != MotionEvent.ACTION_SCROLL ||
                !event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)
        ) {
            return handled
        }
        val scrolled = send(event.atAim(MotionEvent.ACTION_SCROLL))
        // A pointer that scrolls also hovers, and would leave the row under it lit. The exit
        // is only delivered to a view that saw an enter.
        send(event.atAim(MotionEvent.ACTION_HOVER_ENTER))
        send(event.atAim(MotionEvent.ACTION_HOVER_EXIT))
        return scrolled
    }

    private fun send(event: MotionEvent): Boolean =
        try {
            inner.dispatchGenericMotionEvent(event)
        } finally {
            event.recycle()
        }

    private fun MotionEvent.atAim(action: Int): MotionEvent {
        val turn = getAxisValue(MotionEvent.AXIS_SCROLL)
        val pointer =
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        val coords =
            MotionEvent.PointerCoords().apply {
                x = window.decorView.width * LEFT_OF_BUTTONS
                y = window.decorView.aimAbove(aim)
                setAxisValue(MotionEvent.AXIS_VSCROLL, turn)
            }
        return MotionEvent.obtain(
            eventTime,
            eventTime,
            action,
            1,
            arrayOf(pointer),
            arrayOf(coords),
            metaState,
            0,
            1f,
            1f,
            deviceId,
            0,
            InputDevice.SOURCE_MOUSE,
            0,
        )
    }
}

/** Where the crown scrolls: [aim] of the way down, or just above a docked bar that reaches higher. */
private fun View.aimAbove(aim: Float): Float {
    val bar = getTag(R.id.watch_docked_bar) as? DockedBar
    return minOf(height * aim, (bar?.top ?: Float.MAX_VALUE) - height * 0.04f)
}

private class DockedBar {
    var top = Float.MAX_VALUE
}

/** Marks a bar docked under a page's content, so that the crown goes on scrolling the content. */
@Composable
fun Modifier.dockedOnWatch(): Modifier {
    if (!isWatch()) return this
    val root = LocalView.current.rootView
    val bar = remember { DockedBar() }
    DisposableEffect(root) {
        root.setTag(R.id.watch_docked_bar, bar)
        onDispose {
            // The next page's bar may already have taken over.
            if (root.getTag(R.id.watch_docked_bar) === bar) {
                root.setTag(R.id.watch_docked_bar, null)
            }
        }
    }
    return onGloballyPositioned { bar.top = it.positionInRoot().y }
}
