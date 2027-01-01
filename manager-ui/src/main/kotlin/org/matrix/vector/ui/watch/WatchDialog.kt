package org.matrix.vector.ui.watch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * An alert that fills a watch and scrolls as one page.
 *
 * Material's keeps its title and buttons in place and scrolls only the text between them, and here
 * those two leave the text no height at all: the reader is asked to agree to something unseen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WatchAlertDialog(
    onDismissRequest: () -> Unit,
    localize: @Composable (@Composable () -> Unit) -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)?,
    icon: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.fillMaxSize(),
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        localize {
            Surface(Modifier.fillMaxSize(), color = AlertDialogDefaults.containerColor) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 28.dp, vertical = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    icon?.let {
                        CompositionLocalProvider(
                            LocalContentColor provides AlertDialogDefaults.iconContentColor,
                            content = it,
                        )
                    }
                    title?.let {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                            it,
                        )
                    }
                    text?.let {
                        CompositionLocalProvider(
                            LocalContentColor provides AlertDialogDefaults.textContentColor
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium, it)
                        }
                    }
                    confirmButton()
                    dismissButton?.invoke()
                }
            }
        }
    }
}
