package ru.dejaview.testing

import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FakeMediaStoreTest {
    @Test
    fun preparedDraftSurvivesRetryUntilExplicitRelease() =
        runTest {
            val store = FakeMediaStore()
            for (media in listOf(MediaFixtures.image, MediaFixtures.video, MediaFixtures.audio)) {
                store.register(media.id, AppResult.Success(media))
                repeat(2) { assertEquals(AppResult.Success(media), store.metadata(media.id)) }
                store.release(media.id)
                store.release(media.id)
                assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_REQUIRED")), store.metadata(media.id))
            }
        }

    @Test
    fun failuresAndMissingIdsAreNotSuccessfulMetadata() =
        runTest {
            val store = FakeMediaStore()
            store.register("corrupt", MediaFixtures.corrupted)
            store.register("revoked", MediaFixtures.inaccessible)
            assertEquals(MediaFixtures.corrupted, store.metadata("corrupt"))
            assertEquals(MediaFixtures.inaccessible, store.metadata("revoked"))
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_REQUIRED")), store.metadata("missing"))
        }

    @Test
    fun cancellationDoesNotReleaseDraftAndReleaseWinsOverPendingRead() =
        runTest {
            val store = FakeMediaStore(delayMs = 100)
            val media = MediaFixtures.video
            store.register(media.id, AppResult.Success(media))
            val cancelled = async { store.metadata(media.id) }
            runCurrent()
            cancelled.cancel()
            assertTrue(cancelled.isCancelled)
            assertEquals(AppResult.Success(media), store.metadata(media.id))
            val pending = async { store.metadata(media.id) }
            runCurrent()
            store.release(media.id)
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_REQUIRED")), pending.await())
        }

    @Test(expected = IllegalArgumentException::class)
    fun mismatchedIdCannotRegisterAnotherDraft() =
        runTest {
            FakeMediaStore().register("wrong", AppResult.Success(MediaFixtures.video))
        }
}
