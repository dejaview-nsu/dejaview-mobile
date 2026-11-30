package ru.dejaview.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.history.R
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface HistoryState {
    data object Loading : HistoryState

    data object Failed : HistoryState

    data class Loaded(
        val entries: List<SearchCompletion>,
    ) : HistoryState
}

@Composable
fun HistoryScreen(
    repository: HistoryRepository,
    accountScope: String?,
    onBack: () -> Unit,
    onMovie: (Long) -> Unit,
    onResults: (SearchCompletion) -> Unit,
    onRepeat: (SearchCompletion) -> Unit,
) {
    val flow =
        remember(repository, accountScope) {
            repository
                .observe(accountScope)
                .map<List<SearchCompletion>, HistoryState> { HistoryState.Loaded(it) }
                .catch { emit(HistoryState.Failed) }
        }
    val state by flow.collectAsStateWithLifecycle(HistoryState.Loading)
    val scope = rememberCoroutineScope()
    var clearFailed by remember(accountScope) { mutableStateOf(false) }
    var clearing by remember(accountScope) { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf<SearchMode?>(null) }
    val entries = (state as? HistoryState.Loaded)?.entries.orEmpty()
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    Column {
        ScreenHeader(stringResource(R.string.history_title), onBack) {
            if (entries.isNotEmpty()) {
                TextButton(
                    enabled = !clearing,
                    onClick = {
                        clearing = true
                        clearFailed = false
                        scope.launch {
                            try {
                                clearFailed = repository.clear(accountScope) is AppResult.Failure
                            } finally {
                                clearing = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.history_clear), style = DejaViewType.bodySmallMedium) }
            }
        }
        HistoryFilters(filter) { filter = it }
        if (clearFailed) Text(stringResource(R.string.history_clear_failed), color = DejaViewColors.error)
        val filtered = entries.filter { filter == null || it.mode == filter }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (filtered.isEmpty()) {
                item {
                    val message =
                        when (state) {
                            HistoryState.Loading -> R.string.history_loading
                            HistoryState.Failed -> R.string.history_failed
                            is HistoryState.Loaded -> R.string.history_empty
                        }
                    Text(stringResource(message), Modifier.padding(vertical = 16.dp), color = DejaViewColors.secondaryText)
                }
            }
            for ((day, group) in filtered.groupBy { it.completedAt.atZone(zone).toLocalDate() }) {
                item {
                    val label =
                        when (day) {
                            today -> stringResource(R.string.history_today)
                            today.minusDays(1) -> stringResource(R.string.history_yesterday)
                            else -> day.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
                        }
                    Text(label.uppercase(), Modifier.padding(top = 14.dp), color = DejaViewColors.mutedText, style = DejaViewType.overline)
                }
                items(group) { entry -> HistoryEntry(entry, onMovie, { onResults(entry) }) { onRepeat(entry) } }
            }
        }
        Text(
            stringResource(R.string.history_local),
            Modifier.align(Alignment.CenterHorizontally).padding(vertical = 16.dp),
            color = DejaViewColors.mutedText,
            style = DejaViewType.caption,
        )
    }
}
