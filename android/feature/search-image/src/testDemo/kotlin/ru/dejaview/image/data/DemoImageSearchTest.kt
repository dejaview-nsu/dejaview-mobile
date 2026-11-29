package ru.dejaview.image.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.model.MovieSummary

class DemoImageSearchTest {
    @Test
    fun producesASyntheticResultOrAnEmptyList() =
        runTest {
            val draft = PreparedMedia("frame", "image/png", 16, null, "frame.png")
            val search = demoImageSearch()
            val progress = mutableListOf<Long>()
            assertEquals(AppResult.Success(listOf(MovieSummary(2, "Последний ночной поезд"))), search.search(draft, progress::add))
            assertEquals(listOf(8L, 16L), progress)
            assertEquals(AppResult.Success(emptyList<MovieSummary>()), search.search(draft.copy(mimeType = "image/webp")) {})
        }
}
