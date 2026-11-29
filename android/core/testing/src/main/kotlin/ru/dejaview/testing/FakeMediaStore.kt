package ru.dejaview.testing

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.MediaStore
import ru.dejaview.contracts.media.PreparedMedia

/** Test-only metadata store. Fixtures represent importer outcomes, not real file decoding. */
class FakeMediaStore(
    private val delayMs: Long = 0,
) : MediaStore {
    private val mutex = Mutex()
    private val entries = mutableMapOf<String, AppResult<PreparedMedia>>()

    /** Registers an already prepared draft or a deterministic importer failure. */
    suspend fun register(
        id: String,
        result: AppResult<PreparedMedia>,
    ) {
        require(result !is AppResult.Success || result.value.id == id)
        mutex.withLock { entries[id] = result }
    }

    override suspend fun metadata(id: String): AppResult<PreparedMedia> {
        delay(delayMs)
        currentCoroutineContext().ensureActive()
        return mutex.withLock { entries[id] ?: AppResult.Failure(AppError.InvalidFile("FILE_REQUIRED")) }
    }

    override suspend fun release(id: String) {
        mutex.withLock { entries.remove(id) }
    }
}
