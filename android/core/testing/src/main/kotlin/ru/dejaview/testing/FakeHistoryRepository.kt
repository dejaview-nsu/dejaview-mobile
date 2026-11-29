package ru.dejaview.testing

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.model.SearchCompletion

/** In-memory test double; never a persistent history adapter for prod. */
class FakeHistoryRepository(
    private val delayMs: Long = 0,
    private val writeError: AppError? = null,
) : HistoryRepository {
    private val entries = MutableStateFlow<Map<String?, List<SearchCompletion>>>(emptyMap())

    override suspend fun record(
        completion: SearchCompletion,
        accountScope: String?,
    ): AppResult<Unit> {
        awaitWrite()?.let { return AppResult.Failure(it) }
        val snapshot = completion.copy(results = completion.results.toList())
        entries.update { scopes ->
            val current = scopes[accountScope].orEmpty()
            if (current.any { it.requestId == snapshot.requestId }) {
                scopes
            } else {
                scopes + (accountScope to (current + snapshot).sortedByDescending { it.completedAt })
            }
        }
        return AppResult.Success(Unit)
    }

    override fun observe(accountScope: String?) =
        entries
            .map { scopes ->
                scopes[accountScope].orEmpty().map { it.copy(results = it.results.toList()) }
            }.distinctUntilChanged()

    override suspend fun clear(accountScope: String?): AppResult<Unit> {
        awaitWrite()?.let { return AppResult.Failure(it) }
        entries.update { it - accountScope }
        return AppResult.Success(Unit)
    }

    private suspend fun awaitWrite(): AppError? {
        delay(delayMs)
        currentCoroutineContext().ensureActive()
        return writeError
    }
}
