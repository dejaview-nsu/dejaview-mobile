package ru.dejaview.image.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
import ru.dejaview.image.domain.ImageSearch
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchMode

@OptIn(ExperimentalCoroutinesApi::class)
class ImageViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val drafts = FakeImageDrafts()
    private val film = MovieSummary(12, "Synthetic film")

    @Before fun mainDispatcher() = Dispatchers.setMain(dispatcher)

    @After fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun keepsDraftForRetryAndDeliversCompletionOnce() =
        runTest {
            var submissions = 0
            val search =
                ImageSearch { draft, progress ->
                    progress(draft.byteCount)
                    if (submissions++ == 0) AppResult.Failure(AppError.ServiceUnavailable()) else AppResult.Success(listOf(film))
                }
            val vm = ImageViewModel(drafts, search, io = dispatcher)
            vm.pick("first")
            runCurrent()
            vm.submit()
            runCurrent()
            assertEquals(
                "first",
                vm.state.value.draft
                    ?.id,
            )
            assertTrue(vm.state.value.error is AppError.ServiceUnavailable)
            assertTrue(drafts.discarded.isEmpty())
            vm.submit()
            runCurrent()
            assertEquals(listOf("first"), drafts.discarded)
            val complete = requireNotNull(vm.takeCompletion())
            assertEquals(SearchMode.IMAGE, complete.mode)
            assertEquals(listOf(film), complete.results)
            assertNull(vm.takeCompletion())
        }

    @Test
    fun replacementAndCancelClearOldDraftsAndProgress() =
        runTest {
            lateinit var lateProgress: (Long) -> Unit
            val vm =
                ImageViewModel(
                    drafts,
                    ImageSearch { image, progress ->
                        lateProgress = progress
                        progress(image.byteCount)
                        awaitCancellation()
                    },
                    io = dispatcher,
                )
            vm.pick("first")
            runCurrent()
            vm.submit()
            runCurrent()
            assertEquals(ImagePhase.Processing, vm.state.value.phase)
            vm.pick("next")
            runCurrent()
            lateProgress(3)
            assertEquals(ImagePhase.Ready, vm.state.value.phase)
            assertEquals(
                "next",
                vm.state.value.draft
                    ?.id,
            )
            assertNull(vm.takeCompletion())
            vm.cancel()
            assertEquals(ImageState(), vm.state.value)
            assertEquals(listOf("first", "next"), drafts.discarded)
        }
}
