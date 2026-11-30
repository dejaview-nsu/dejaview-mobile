package ru.dejaview.search.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SearchCompletionTest {
    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun deduplicatesAndKeepsAllResultsWhenHistoryWriteFails() =
        runTest {
            val history = TestHistory(fails = true)
            val session = TestSession()
            val vm = SearchViewModel(session, history)
            for (count in listOf(10, 1, 0)) {
                val result = syntheticCompletion(requestId = "search-$count", count = count)
                assertTrue(vm.complete(result, SearchMode.TEXT, session.state.value))
                assertFalse(vm.complete(result, SearchMode.TEXT, session.state.value))
                assertEquals(result, vm.result(result.requestId))
            }
            runCurrent()
            assertEquals(listOf(10, 1, 0), history.writes.map { it.second.results.size })
            assertTrue(history.writes.all { it.first == null })
        }

    @Test
    fun retainsGuestResultsAfterSignInAndClearsThemOnTheNextAccount() =
        runTest {
            val session = TestSession()
            val history = TestHistory()
            val vm = SearchViewModel(session, history)
            val result = syntheticCompletion()
            assertTrue(vm.complete(result, SearchMode.TEXT, SessionState.Guest))
            runCurrent()
            session.state.value = signedIn()
            assertEquals(result, vm.result(result.requestId))
            session.state.value = signedIn("another-scope")
            assertNull(vm.result(result.requestId))
            assertEquals(listOf(null to result), history.writes)
        }

    @Test
    fun restoresFromCurrentAccountHistoryOrOffersRetry() =
        runTest {
            val owner = signedIn()
            val history = TestHistory()
            val result = syntheticCompletion()
            history.record(result, owner.accountScope)
            val session = TestSession(SessionState.Initializing)
            val newGraph = SearchViewModel(session, history)

            val restored = async { newGraph.result(result.requestId) }
            runCurrent()
            assertFalse(restored.isCompleted)
            session.state.value = owner
            assertEquals(result, restored.await())
            assertNull(newGraph.result("missing"))
            session.state.value = signedIn("another-scope")
            assertNull(newGraph.result(result.requestId))
        }

    @Test
    fun recentSearchesUseTheAccountHistoryAndLimitThePreviewToTwo() =
        runTest {
            val owner = signedIn()
            val history = TestHistory()
            val newest = syntheticCompletion("newest")
            val previous = syntheticCompletion("previous")
            history.observe(owner.accountScope).value = listOf(newest, previous, syntheticCompletion("older"))
            history.observe(null).value = listOf(syntheticCompletion("guest"))
            history.observe("another-scope").value = listOf(syntheticCompletion("other"))

            val vm = SearchViewModel(TestSession(owner), history)

            assertEquals(listOf(newest, previous), vm.recent(owner.accountScope).first())
        }

    @Test
    fun historyReadFailureLeavesTheRecentListEmptyAndTheResultUnavailable() =
        runTest {
            val owner = signedIn()
            val history =
                object : HistoryRepository by TestHistory() {
                    override fun observe(accountScope: String?) = flow<List<SearchCompletion>> { throw IOException("History read failed") }
                }
            val vm = SearchViewModel(TestSession(owner), history)

            assertEquals(listOf(emptyList<SearchCompletion>()), vm.recent(owner.accountScope).toList())
            assertNull(vm.result("unavailable"))
        }

    @Test
    fun discardsARestoredResultWhenTheAccountChangesDuringTheHistoryRead() =
        runTest {
            val owner = signedIn()
            val session = TestSession(owner)
            val reading = CompletableDeferred<String?>()
            val completion = syntheticCompletion()
            val release = CompletableDeferred<Unit>()
            val history =
                object : HistoryRepository by TestHistory() {
                    override fun observe(accountScope: String?) =
                        flow {
                            reading.complete(accountScope)
                            release.await()
                            emit(listOf(completion))
                        }
                }
            val vm = SearchViewModel(session, history)

            val restored = async { vm.result(completion.requestId) }
            assertEquals(owner.accountScope, reading.await())
            session.state.value = signedIn("other-account")
            release.complete(Unit)

            assertNull(restored.await())
        }

    @Test
    fun skipsAQueuedHistoryWriteAfterSessionExpires() =
        runTest {
            val owner = signedIn()
            val session = TestSession(owner)
            val history = TestHistory()
            val vm = SearchViewModel(session, history)
            val result = syntheticCompletion(mode = SearchMode.IMAGE)

            assertTrue(vm.complete(result, SearchMode.IMAGE, owner))
            session.state.value = SessionState.Expired
            runCurrent()

            assertTrue(history.writes.isEmpty())
            assertNull(vm.result(result.requestId))
        }

    @Test
    fun rejectsMismatchedModeAndLateCompletionFromOldSession() =
        runTest {
            val previous = signedIn()
            val session = TestSession(previous)
            val history = TestHistory()
            val vm = SearchViewModel(session, history)
            val result = syntheticCompletion(mode = SearchMode.VIDEO)
            assertFalse(vm.complete(result, SearchMode.IMAGE, previous))
            assertTrue(vm.complete(result, SearchMode.VIDEO, previous))
            runCurrent()
            session.state.value = SessionState.Expired
            assertFalse(vm.complete(result, SearchMode.VIDEO, previous))
            session.state.value = signedIn("another-scope")
            assertFalse(vm.complete(result, SearchMode.VIDEO, previous))
            assertNull(vm.result(result.requestId))
            assertEquals(listOf(previous.accountScope to result), history.writes)
        }
}
