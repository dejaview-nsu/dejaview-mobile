package ru.dejaview.app

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.core.ui.components.label
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode

@Composable
internal fun SearchRecent(
    entries: List<SearchCompletion>,
    onHistory: () -> Unit,
    onResult: (SearchCompletion) -> Unit,
) {
    if (entries.isEmpty()) return
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.search_recent), Modifier.weight(1f), style = DejaViewType.subheading)
            TextButton(onClick = onHistory) { Text(stringResource(R.string.search_recent_all)) }
        }
        for (entry in entries.take(2)) {
            Surface(
                onClick = { onResult(entry) },
                modifier = Modifier.fillMaxWidth(),
                shape = DejaViewShapes.card,
                color = DejaViewColors.background,
            ) {
                Column(Modifier.padding(vertical = DejaViewSpacing.medium)) {
                    val title =
                        if (entry.mode == SearchMode.TEXT) {
                            entry.inputSummary
                        } else {
                            entry.results.firstOrNull()?.title ?: stringResource(R.string.search_recent_empty)
                        }
                    Text(title, style = DejaViewType.label)
                    val date =
                        DateUtils.getRelativeTimeSpanString(
                            entry.completedAt.toEpochMilli(),
                            System.currentTimeMillis(),
                            DateUtils.DAY_IN_MILLIS,
                        )
                    Text(
                        stringResource(R.string.search_recent_metadata, stringResource(entry.mode.label), date),
                        style = DejaViewType.bodySmall,
                        color = DejaViewColors.secondaryText,
                    )
                }
            }
        }
    }
}
