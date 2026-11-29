package ru.dejaview.storage

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.Instant

@Entity(tableName = "search_history", primaryKeys = ["scope", "requestId"])
internal data class HistoryRow(
    val scope: String,
    val requestId: String,
    val completedSeconds: Long,
    val completedNanos: Int,
    val mode: String,
    val inputSummary: String,
    val movies: String,
)

@Dao
internal interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: HistoryRow)

    @Query("SELECT * FROM search_history WHERE scope = :scope ORDER BY completedSeconds DESC, completedNanos DESC, requestId")
    fun observe(scope: String): Flow<List<HistoryRow>>

    @Query("DELETE FROM search_history WHERE scope = :scope")
    suspend fun clear(scope: String)
}

@Database(entities = [HistoryRow::class], version = 1, exportSchema = true)
internal abstract class HistoryDatabase : RoomDatabase() {
    abstract fun history(): HistoryDao
}

@Serializable
private data class HistoryMovie(
    val id: Long,
    val title: String,
    val year: Int?,
    val posterUrl: String?,
    val overview: String?,
) {
    fun toSummary() = MovieSummary(id, title, year, posterUrl, overview)
}

class LocalHistoryRepository internal constructor(
    private val dao: HistoryDao,
) : HistoryRepository {
    private val guest = MutableStateFlow<List<SearchCompletion>>(emptyList())

    override suspend fun record(
        completion: SearchCompletion,
        accountScope: String?,
    ): AppResult<Unit> =
        write {
            val safe = if (completion.mode == SearchMode.TEXT) completion else completion.copy(inputSummary = "")
            val entry = safe.copy(results = safe.results.toList())
            if (accountScope == null) {
                guest.update { old ->
                    if (old.any { it.requestId == entry.requestId }) old else (old + entry).sortedByDescending { it.completedAt }
                }
            } else {
                val movies = entry.results.map { HistoryMovie(it.movieId, it.title, it.year, it.posterUrl, it.overview) }
                dao.insert(
                    HistoryRow(
                        accountScope,
                        entry.requestId,
                        entry.completedAt.epochSecond,
                        entry.completedAt.nano,
                        entry.mode.name,
                        entry.inputSummary,
                        Json.encodeToString(movies),
                    ),
                )
            }
        }

    override fun observe(accountScope: String?): Flow<List<SearchCompletion>> =
        if (accountScope == null) {
            guest.map { entries -> entries.map { it.copy(results = it.results.toList()) } }
        } else {
            dao.observe(accountScope).map { rows ->
                rows.map {
                    SearchCompletion(
                        it.requestId,
                        SearchMode.valueOf(it.mode),
                        Json.decodeFromString<List<HistoryMovie>>(it.movies).map(HistoryMovie::toSummary),
                        it.inputSummary,
                        Instant.ofEpochSecond(it.completedSeconds, it.completedNanos.toLong()),
                    )
                }
            }
        }

    override suspend fun clear(accountScope: String?): AppResult<Unit> =
        write {
            if (accountScope == null) guest.value = emptyList() else dao.clear(accountScope)
        }

    private suspend fun write(block: suspend () -> Unit): AppResult<Unit> =
        try {
            block()
            AppResult.Success(Unit)
        } catch (_: SQLiteException) {
            AppResult.Failure(AppError.Unknown("HISTORY_STORAGE"))
        }

    companion object {
        fun create(context: Context): HistoryRepository =
            LocalHistoryRepository(
                Room.databaseBuilder(context, HistoryDatabase::class.java, "search-history.db").build().history(),
            )
    }
}
