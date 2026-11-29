package ru.dejaview.search.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieList
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.PendingAction
import ru.dejaview.navigation.SearchRoute

class SearchAccessTest {
    private val session = TestSession()
    private val history = TestHistory()
    private val vm = SearchViewModel(session, history)

    @Test
    fun guestOpensTextWhileAllMediaModesRequireLogin() {
        assertTrue(vm.canOpen(SearchMode.TEXT))
        assertNull(vm.requestLogin(SearchRoute(SearchMode.TEXT)))
        SearchMode.entries.filter { it != SearchMode.TEXT }.forEach { mode ->
            assertFalse(vm.canOpen(mode))
            assertNotNull(vm.requestLogin(SearchRoute(mode)))
        }
        assertTrue(history.writes.isEmpty())
    }

    @Test
    fun loginReturnsToTheSelectedModeAndDraftOnce() {
        val route = SearchRoute(SearchMode.IMAGE, "draft-1")
        val id = vm.requestLogin(route)
        session.state.value = signedIn()

        assertEquals(PendingAction.OpenMode(route.mode, route.draftId), vm.finishLogin(id))
        assertNull(vm.finishLogin(id))
        assertNull(vm.requestLogin(route))
    }

    @Test
    fun pendingFilmMutationsRetainTheRequestedValueAndRunOnce() {
        val actions =
            listOf(PendingAction.SetMembership(7, MovieList.WATCHED, true), PendingAction.SetRating(7, 9), PendingAction.SetRating(7, null))
        for (action in actions) {
            session.state.value = SessionState.Guest
            val id = vm.requestLogin(action)
            session.state.value = signedIn()
            assertEquals(action, vm.finishLogin(id))
            assertNull(vm.finishLogin(id))
        }
    }

    @Test
    fun pendingRatingIsAppliedOnceAfterLoginAndClearedOnCancel() {
        val cancelled = vm.requestLogin(PendingAction.SetRating(7, 5))
        vm.cancelLogin(cancelled)
        val action = PendingAction.SetRating(7, 10)
        val id = vm.requestLogin(action)
        session.state.value = signedIn()
        assertNull(vm.finishLogin(cancelled))
        assertEquals(action, vm.finishLogin(id))
        assertNull(vm.finishLogin(id))
    }

    @Test
    fun cancellingOrFailingLoginDoesNotOpenThePendingMediaMode() {
        val route = SearchRoute(SearchMode.AUDIO, "draft-2")
        val cancelled = vm.requestLogin(route)
        vm.cancelLogin(cancelled)
        val expired = vm.requestLogin(route)
        session.state.value = SessionState.Expired

        assertFalse(vm.canOpen(route.mode))
        assertNull(vm.finishLogin(expired))
        session.state.value = signedIn()
        assertNull(vm.finishLogin(cancelled))
        assertNull(vm.finishLogin(expired))
    }
}
