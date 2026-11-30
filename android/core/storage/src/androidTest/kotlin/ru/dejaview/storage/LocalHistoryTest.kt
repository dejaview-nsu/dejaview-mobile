package ru.dejaview.storage

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.Instant
import java.util.UUID

class LocalHistoryTest {
    @Test
    fun reopensAccountHistoryAndKeepsGuestInMemory() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val name = "history-test-${UUID.randomUUID()}.db"

            fun open() = Room.databaseBuilder(context, HistoryDatabase::class.java, name).build()

            suspend fun withRepository(block: suspend (LocalHistoryRepository) -> Unit) {
                val db = open()
                try {
                    block(LocalHistoryRepository(db.history()))
                } finally {
                    db.close()
                }
            }
            val entry = SearchCompletion("id", SearchMode.TEXT, emptyList(), "synthetic", Instant.EPOCH)
            try {
                withRepository { repo ->
                    repo.record(entry, "first")
                    repo.record(entry.copy(inputSummary = "duplicate"), "first")
                    repo.record(entry, "second")
                    repo.record(entry, null)
                    assertEquals(listOf(entry), repo.observe(null).first())
                }
                withRepository { repo ->
                    assertTrue(repo.observe(null).first().isEmpty())
                    assertEquals(listOf(entry), repo.observe("first").first())
                    repo.clear("first")
                    assertTrue(repo.observe("first").first().isEmpty())
                    assertEquals(listOf(entry), repo.observe("second").first())
                }
            } finally {
                context.deleteDatabase(name)
            }
            Unit
        }
}
