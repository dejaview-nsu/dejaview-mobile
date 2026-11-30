package ru.dejaview.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.components.label
import ru.dejaview.feature.history.R
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode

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
    ScreenLayout(header = { ScreenHeader(stringResource(R.string.history_title), onBack) }) {
        if (clearFailed) Text(stringResource(R.string.history_clear_failed))
        when (val current = state) {
            HistoryState.Loading -> Text(stringResource(R.string.history_loading))
            HistoryState.Failed -> Text(stringResource(R.string.history_failed))
            is HistoryState.Loaded -> {
                if (current.entries.isEmpty()) {
                    Text(stringResource(R.string.history_empty))
                } else {
                    SecondaryButton(stringResource(R.string.history_clear), {
                        scope.launch { clearFailed = repository.clear(accountScope) is AppResult.Failure }
                    }, Modifier.fillMaxWidth())
                    for (entry in current.entries) {
                        Text(stringResource(entry.mode.label))
                        Text(
                            java.text.DateFormat
                                .getDateTimeInstance()
                                .format(java.util.Date.from(entry.completedAt)),
                        )
                        if (entry.mode == SearchMode.TEXT) Text(entry.inputSummary)
                        if (entry.results.isEmpty()) Text(stringResource(R.string.history_no_matches))
                        for (movie in entry.results) {
                            SecondaryButton(movie.title, { onMovie(movie.movieId) }, Modifier.fillMaxWidth())
                        }
                        val label = if (entry.mode == SearchMode.TEXT) R.string.history_repeat_text else R.string.history_repeat_media
                        SecondaryButton(stringResource(label), { onRepeat(entry) }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
