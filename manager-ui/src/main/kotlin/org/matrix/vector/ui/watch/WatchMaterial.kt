package org.matrix.vector.ui.watch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Typography
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The state every sheet here opens with: hidden, with the half-height stop left in.
 *
 * Except on a watch, where half the screen is a heading and a half, and the crown scrolls the
 * content without ever raising the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberPanelSheetState(): SheetState =
    if (isWatch()) {
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    } else {
        rememberBottomSheetState(initialValue = SheetValue.Hidden)
    }

/** The type scale to theme with: one step down for titles on a watch, null for the default. */
@Composable
fun watchTypography(): Typography? {
    if (!isWatch()) return null
    val type = MaterialTheme.typography
    return type.copy(titleLarge = type.titleMedium, headlineSmall = type.titleLarge)
}

/**
 * Insets for what a panel says when it has nothing to list.
 *
 * A watch can leave it less height than it needs, so there it scrolls instead of being cut off.
 */
@Composable
fun Modifier.emptyPanel(): Modifier =
    if (isWatch()) {
        verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
    } else {
        padding(32.dp)
    }

/** A status line with its [action] at the end of it, or beneath it where there is no width for both. */
@Composable
fun StatusWithAction(
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
    status: @Composable RowScope.() -> Unit,
) {
    if (isWatch()) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, content = status)
            action()
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            status()
            action()
        }
    }
}
