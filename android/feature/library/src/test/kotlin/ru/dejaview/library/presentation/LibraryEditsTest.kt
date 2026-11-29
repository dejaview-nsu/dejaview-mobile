package ru.dejaview.library.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.data.LibraryRepository
import ru.dejaview.library.data.LibraryTestSource
import ru.dejaview.library.data.TEST_SCOPE
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction
import ru.dejaview.testing.FakeSession
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryEditsTest {
    private val dispatcher = StandardTestDispatcher()
    private val sessions = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = LibraryTestSource()
    private val action = PendingAction.SetMembership(7, MovieList.WATCHLIST, true)

    @Before fun main() = Dispatchers.setMain(dispatcher)

    @After fun reset() = Dispatchers.resetMain()

    @Test
    fun doubleTapMakesOneRequestAndUndoRestoresThePreviousValue() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            source.change = {
                gate.await()
                AppResult.Success(Unit)
            }
            val edits = LibraryEdits(LibraryRepository(source, sessions), sessions)
            edits.apply(action)
            edits.apply(action)
            runCurrent()
            assertEquals(listOf(MovieList.WATCHLIST to true), source.mutations)
            assertTrue(edits.state.value.busy)
            gate.complete(Unit)
            runCurrent()
            assertEquals(action.copy(desiredValue = false), edits.state.value.undo)
            edits.undo()
            runCurrent()
            assertEquals(listOf(MovieList.WATCHLIST to true, MovieList.WATCHLIST to false), source.mutations)
            assertFalse(source.membership.inWatchlist)
            assertNull(edits.state.value.undo)
            sessions.logout()
            runCurrent()
            assertEquals(LibraryEditState(), edits.state.value)
        }

    @Test
    fun failedUndoIsRetriableAndDoesNotLookSaved() =
        runTest {
            val edits = LibraryEdits(LibraryRepository(source, sessions), sessions)
            edits.apply(action)
            runCurrent()
            source.change = { AppResult.Failure(AppError.Timeout()) }
            edits.undo()
            runCurrent()
            assertTrue(source.membership.inWatchlist)
            assertFalse(edits.state.value.saved)
            assertEquals(AppError.Timeout(), edits.state.value.error)
            assertEquals(action.copy(desiredValue = false), edits.state.value.undo)
            edits.dismiss()
            assertEquals(LibraryEditState(), edits.state.value)
        }
}
