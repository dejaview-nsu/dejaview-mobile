package ru.dejaview.library.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
class LibraryIdempotenceTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun main() = Dispatchers.setMain(dispatcher)

    @After fun reset() = Dispatchers.resetMain()

    @Test
    fun noChangeOffersNoUndoAndGuestActionsNeverReachTheSource() =
        runTest {
            val account = SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE)
            val sessions = FakeSession()
            val source = LibraryTestSource()
            source.membership = source.membership.copy(isWatched = true)
            val edits = LibraryEdits(LibraryRepository(source, sessions), sessions)
            val action = PendingAction.SetMembership(7, MovieList.WATCHED, true)
            edits.apply(action)
            runCurrent()
            assertTrue(source.mutations.isEmpty())
            sessions.setState(account)
            edits.apply(action)
            runCurrent()
            assertTrue(edits.state.value.saved)
            assertNull(edits.state.value.undo)
            source.change = { AppResult.Failure(AppError.Timeout()) }
            edits.apply(action.copy(desiredValue = false))
            runCurrent()
            assertEquals(AppError.Timeout(), edits.state.value.error)
            assertNull(edits.state.value.undo)
            assertTrue(source.membership.isWatched)
        }
}
