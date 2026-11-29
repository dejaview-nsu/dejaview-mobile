package ru.dejaview.testing

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FakeHistoryRepositoryTest {
    private fun completion(
        id: String,
        second: Long = 1,
    ) = SearchCompletion(id, SearchMode.TEXT, emptyList(), "synthetic query", Instant.ofEpochSecond(second))

    @Test
    fun recordsSuccessAndEmptyNewestFirstWithoutDuplicatingRequest() =
        runTest {
            val history = FakeHistoryRepository()
            val old = completion("old").copy(results = listOf(MovieSummary(1, "Synthetic")))
            val recent = completion("recent", 2)
            history.record(recent, null)
            history.record(old, null)
            history.record(old.copy(inputSummary = "duplicate"), null)
            assertEquals(listOf(recent, old), history.observe(null).first())
        }

    @Test
    fun scopesAreIsolatedAndClearUpdatesExistingObserver() =
        runTest {
            val history = FakeHistoryRepository()
            val observer = history.observe("session-a")
            val sizes = mutableListOf<Int>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                observer.collect { sizes.add(it.size) }
            }
            for (scope in listOf(null, "session-a", "session-b")) history.record(completion("same"), scope)
            assertEquals(1, observer.first().size)
            assertEquals(AppResult.Success(Unit), history.clear("session-a"))
            assertTrue(observer.first().isEmpty())
            assertEquals(1, history.observe(null).first().size)
            assertEquals(1, history.observe("session-b").first().size)
            history.clear("session-a")
            assertTrue(observer.first().isEmpty())
            assertEquals(listOf(0, 1, 0), sizes)
        }

    @Test
    fun concurrentDuplicatesProduceOneEntry() =
        runTest {
            val history = FakeHistoryRepository()
            (1..20).map { async { history.record(completion("same"), null) } }.awaitAll()
            assertEquals(1, history.observe(null).first().size)
        }

    @Test
    fun errorsAndCancellationDoNotCreateEntries() =
        runTest {
            val error = AppError.Offline()
            val failed = FakeHistoryRepository(writeError = error)
            assertEquals(AppResult.Failure(error), failed.record(completion("failed"), null))
            assertEquals(AppResult.Failure(error), failed.clear(null))
            assertTrue(failed.observe(null).first().isEmpty())
            val delayed = FakeHistoryRepository(delayMs = 100)
            val pending = async { delayed.record(completion("cancelled"), null) }
            runCurrent()
            pending.cancel()
            assertTrue(pending.isCancelled)
            assertTrue(delayed.observe(null).first().isEmpty())
        }

    @Test
    fun callerCannotMutateStoredResults() =
        runTest {
            val history = FakeHistoryRepository()
            val movies = mutableListOf(MovieSummary(1, "Synthetic"), MovieSummary(2, "Example"))
            history.record(completion("snapshot").copy(results = movies), null)
            movies.clear()
            val returned =
                history
                    .observe(null)
                    .first()
                    .single()
                    .results
            (returned as MutableList<MovieSummary>).clear()
            assertEquals(
                2,
                history
                    .observe(null)
                    .first()
                    .single()
                    .results.size,
            )
        }
}
