package ru.dejaview.search.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.search.R
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode

@Composable
internal fun EmptySearchResults(
    completion: SearchCompletion,
    onEdit: () -> Unit,
    onChooseMode: () -> Unit,
    onSearchMode: (SearchMode) -> Unit,
) {
    if (completion.mode != SearchMode.TEXT) {
        EmptyMediaResult(onChooseMode, { onSearchMode(SearchMode.IMAGE) }, onSearchMode)
        return
    }
    SearchStatusPage(
        FeedbackKind.Empty,
        stringResource(R.string.search_text_header),
        onPrimary = onEdit,
        onSecondary = onChooseMode,
        onBack = onEdit,
        message = stringResource(R.string.search_empty_description),
        primary = stringResource(R.string.search_refine_description),
        secondary = stringResource(R.string.search_other_mode),
        contentAlignment = Alignment.TopCenter,
        intro = {
            QuerySummary(completion.inputSummary, onEdit)
            Spacer(Modifier.height(24.dp))
        },
        details = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.search_prompt_place, R.string.search_prompt_person, R.string.search_prompt_scene).forEach { prompt ->
                    Surface(onClick = onEdit, shape = DejaViewShapes.field, color = DejaViewColors.surface) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text("+", color = DejaViewColors.accent, modifier = Modifier.padding(end = 14.dp))
                            Text(stringResource(prompt), style = DejaViewType.bodySmall)
                        }
                    }
                }
            }
        },
    )
}
