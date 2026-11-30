package ru.dejaview.library.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.library.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RatingControls(
    rating: Int?,
    enabled: Boolean,
    onRating: (Int?) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }

    Button(
        enabled = enabled,
        onClick = {
            selected = rating
            open = true
        },
    ) {
        Text(if (rating == null) stringResource(R.string.rating_add) else stringResource(R.string.rating_current, rating))
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.rating_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small),
                        maxItemsInEachRow = 5,
                    ) {
                        for (score in 1..10) {
                            FilterChip(
                                selected = selected == score,
                                onClick = { selected = score },
                                label = { Text(score.toString()) },
                            )
                        }
                    }
                    if (rating != null) {
                        TextButton(
                            enabled = enabled,
                            onClick = {
                                open = false
                                onRating(null)
                            },
                        ) { Text(stringResource(R.string.rating_delete)) }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = enabled && selected != null,
                    onClick = {
                        val score = selected
                        if (score != null) {
                            open = false
                            onRating(score)
                        }
                    },
                ) { Text(stringResource(R.string.rating_save)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.rating_cancel)) } },
        )
    }
}
