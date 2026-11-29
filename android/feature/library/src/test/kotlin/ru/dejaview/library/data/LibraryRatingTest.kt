package ru.dejaview.library.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import ru.dejaview.testing.FakeSession
import java.time.Instant

class LibraryRatingTest {
    private val sessions = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = LibraryTestSource()
    private val repo = LibraryRepository(source, sessions)

    @Test
    fun savingAndDeletingARatingPublishesBothListsWithoutChangingMembership() =
        runTest {
            source.membership = PersonalMovieState.Ready(true, true, null)
            assertEquals(AppResult.Success(Unit), repo.setRating(7, 10))
            assertEquals(PersonalMovieState.Ready(true, true, 10), repo.observe(7).first())
            assertEquals(MovieList.entries.associateWith { 1L }, repo.revisions.first().versions)
            for (list in MovieList.entries) {
                val page = (repo.page(list, LibrarySort.NEWEST, 1) as AppResult.Success).value
                assertEquals(10, page.movies.single().userRating)
            }
            assertEquals(AppResult.Success(Unit), repo.setRating(7, null))
            assertEquals(PersonalMovieState.Ready(true, true, null), repo.observe(7).first())
            assertEquals(MovieList.entries.associateWith { 2L }, repo.revisions.first().versions)
        }

    @Test
    fun keepsKnownStateAfterFailureAndIgnoresAReplyFromThePreviousSession() =
        runTest {
            repo.refresh(7)
            val previous = source.membership
            val offline = AppResult.Failure(AppError.Offline())
            source.ratingChange = { offline }
            assertEquals(offline, repo.setRating(7, 3))
            assertEquals(previous, repo.observe(7).first())
            assertEquals(AppResult.Failure(AppError.Validation("rating")), repo.setRating(7, 0))
            source.ratingChange = {
                sessions.logout()
                AppResult.Success(Unit)
            }
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), repo.setRating(7, 3))
            assertEquals(PersonalMovieState.Unknown, repo.observe(7).first())
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), repo.setRating(7, 3))
        }
}
