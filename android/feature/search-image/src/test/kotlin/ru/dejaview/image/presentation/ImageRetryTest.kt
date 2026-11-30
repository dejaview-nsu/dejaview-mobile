package ru.dejaview.image.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.image.domain.ImageSearch

@OptIn(ExperimentalCoroutinesApi::class)
class ImageRetryTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun useMain() = Dispatchers.setMain(dispatcher)

    @After fun resetMain() = Dispatchers.resetMain()

    @Test
    fun reopensADraftAndWaitsForTheServerBeforeRetry() =
        runTest {
            var attempts = 0
            lateinit var lateProgress: (Long) -> Unit
            val vm =
                ImageViewModel(
                    FakeImageDrafts(),
                    ImageSearch { _, progress ->
                        lateProgress = progress
                        progress(1)
                        if (attempts++ == 0) AppResult.Failure(AppError.RateLimit(2)) else AppResult.Success(emptyList())
                    },
                    draftId = "restored",
                    io = dispatcher,
                )
            vm.submit()
            runCurrent()
            assertEquals(0, attempts)
            vm.pick("restored")
            runCurrent()
            vm.submit()
            vm.submit()
            runCurrent()
            assertEquals(2L, vm.state.value.retryAfter)
            assertEquals(1, attempts)
            lateProgress(3)
            assertEquals(ImagePhase.Ready, vm.state.value.phase)
            vm.submit()
            advanceTimeBy(2_000)
            runCurrent()
            assertEquals(1, attempts)
            vm.submit()
            runCurrent()
            assertEquals(emptyList<Any>(), vm.takeCompletion()?.results)
            assertNull(vm.state.value.draft)
        }
}
