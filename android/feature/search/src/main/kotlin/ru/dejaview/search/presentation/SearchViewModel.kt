package ru.dejaview.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.RequestId
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.PendingAction
import ru.dejaview.navigation.PendingActionStore
import ru.dejaview.navigation.SearchRoute

class SearchViewModel(
    sessionReader: SessionReader,
    private val history: HistoryRepository,
) : ViewModel() {
    val session = sessionReader.state
    private val pendingActions = PendingActionStore()
    private val results = SearchResultStore()
    private var resultScope = session.value.accountScope

    fun canOpen(mode: SearchMode): Boolean = mode == SearchMode.TEXT || session.value is SessionState.Authenticated

    fun recent(accountScope: String) = history.observe(accountScope).map { it.take(2) }.catch { emit(emptyList()) }

    fun requestLogin(route: SearchRoute): String? =
        if (canOpen(route.mode)) null else pendingActions.expect(PendingAction.OpenMode(route.mode, route.draftId))

    fun requestLogin(action: PendingAction): String = pendingActions.expect(action)

    fun finishLogin(actionId: String?): PendingAction? =
        pendingActions.consume(actionId).takeIf { session.value is SessionState.Authenticated }

    fun cancelLogin(actionId: String?) {
        pendingActions.consume(actionId)
    }

    fun complete(
        completion: SearchCompletion,
        sourceMode: SearchMode,
        sourceSession: SessionState,
    ): Boolean {
        val currentSession = session.value
        val scope = currentSession.accountScope
        if (completion.mode != sourceMode || !canOpen(sourceMode)) return false
        if (sourceSession.accountScope != scope) return false
        updateResultScope(scope)
        if (!results.add(completion)) return false

        viewModelScope.launch {
            if (session.value.accountScope == scope) history.record(completion, scope)
        }
        return true
    }

    suspend fun result(requestId: RequestId): SearchCompletion? {
        val initialized = session.first { it != SessionState.Initializing }
        val scope = initialized.accountScope
        updateResultScope(scope)
        val completion =
            results[requestId]
                ?: history
                    .observe(scope)
                    .catch { emit(emptyList()) }
                    .first()
                    .firstOrNull { it.requestId == requestId }
        return completion.takeIf { session.value.accountScope == scope }
    }

    private fun updateResultScope(scope: String?) {
        if (scope != resultScope) {
            if (resultScope != null) results.clear()
            resultScope = scope
        }
    }
}

private val SessionState.accountScope: String?
    get() = (this as? SessionState.Authenticated)?.accountScope
