package org.matrix.vector.ui.watch

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.view.View
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Whether this is a Wear OS device.
 *
 * Everything in this package is a no-op when it is not, so a phone never takes any of these paths.
 */
fun Context.isWatch(): Boolean =
    resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_WATCH ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

@Composable
fun isWatch(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.isWatch() }
}

/**
 * How far content that draws to the edge has to stay off the sides of a round watch, and zero
 * everywhere else. Only for content that ignores the horizontal window insets on purpose.
 */
@Composable
fun watchSideInset(): Dp =
    if (isWatch() && LocalConfiguration.current.isScreenRound) {
        with(LocalDensity.current) {
            (LocalContext.current.resources.displayMetrics.widthPixels * ROUND_SIDE).toDp()
        }
    } else 0.dp

/** Fits this activity's window to a watch: room at the round edges, and a crown that scrolls. */
fun ComponentActivity.adaptToWatch() {
    if (isWatch()) window.adaptToWatch(reserveBottom = true, crownAim = BELOW_HEADER)
}

/**
 * Lays [content] out at a density that gives a watch a workable logical width.
 *
 * The screens are designed for a phone's width, and a small watch is 192dp across. Inside a dialog
 * or a sheet this also fits that window, which is a separate one that [adaptToWatch] on the
 * activity never reached. Safe to nest: the density is derived from the display's, not from the
 * one in scope.
 */
@Composable
fun WatchContent(content: @Composable () -> Unit) {
    if (!isWatch()) {
        content()
        return
    }
    val dialog = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { dialog?.adaptToWatch(reserveBottom = false, crownAim = 0.5f) }

    val metrics = LocalContext.current.resources.displayMetrics
    val widthDp = metrics.widthPixels / metrics.density
    val scale = (widthDp / DESIGN_WIDTH_DP).coerceIn(MIN_SCALE, 1f)
    val fontScale = LocalDensity.current.fontScale
    CompositionLocalProvider(
        LocalDensity provides Density(metrics.density * scale, fontScale),
        content = content,
    )
}

private fun Window.adaptToWatch(reserveBottom: Boolean, crownAim: Float) {
    val inner = callback ?: return
    // Every slot of a dialog asks for the same window.
    if (inner is CrownCallback) return
    callback = CrownCallback(inner, this, crownAim)
    reserveEdges(reserveBottom)
}

/**
 * Reports the parts of the screen a round display cuts off as system bars.
 *
 * Done to the insets rather than to each screen, so every scaffold, app bar and sheet that already
 * avoids the system bars avoids the bezel too. [reserveBottom] keeps the bottom strip on a square
 * watch as well, where the navigation button sits.
 */
private fun Window.reserveEdges(reserveBottom: Boolean) {
    val content = decorView.findViewById<View>(android.R.id.content) ?: return
    ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
        val metrics = view.resources.displayMetrics
        val round = view.resources.configuration.isScreenRound
        val side = if (round) (metrics.widthPixels * ROUND_SIDE).toInt() else 0
        val top = if (round) (metrics.heightPixels * ROUND_TOP).toInt() else 0
        val bottom = if (round || reserveBottom) (metrics.heightPixels * BOTTOM).toInt() else 0
        val status = WindowInsetsCompat.Type.statusBars()
        val navigation = WindowInsetsCompat.Type.navigationBars()
        WindowInsetsCompat.Builder(insets)
            .setInsets(status, Insets.max(insets.getInsets(status), Insets.of(0, top, 0, 0)))
            .setInsets(
                navigation,
                Insets.max(insets.getInsets(navigation), Insets.of(side, 0, side, bottom)),
            )
            .build()
    }
    ViewCompat.requestApplyInsets(content)
}

private const val DESIGN_WIDTH_DP = 240f
private const val MIN_SCALE = 0.8f

// The middle of a panel is its search field, which has nothing to scroll, and a little lower than
// this is a bottom bar.
private const val BELOW_HEADER = 0.66f

private const val ROUND_SIDE = 0.06f
private const val ROUND_TOP = 0.10f
private const val BOTTOM = 0.14f
