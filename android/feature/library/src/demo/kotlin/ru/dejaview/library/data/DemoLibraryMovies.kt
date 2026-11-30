package ru.dejaview.library.data

import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieSummary
import java.text.Collator
import java.util.Locale

internal fun demoMovie(
    id: Long,
    userRating: Int?,
): ListedMovie {
    val title =
        when (id) {
            1L -> "Сигнал с далёкой орбиты"
            2L -> "Последний ночной поезд"
            else -> "Демо-фильм $id"
        }
    val average = if (id % 5 == 0L) null else 5.0 + id % 5
    return ListedMovie(MovieSummary(id, title), average, userRating)
}

internal fun sortDemoMovies(
    movies: List<ListedMovie>,
    sort: LibrarySort,
): List<ListedMovie> {
    val byTitle = compareBy<ListedMovie, String>(Collator.getInstance(Locale.forLanguageTag("ru-RU"))) { it.movie.title }
    val ratedFirst = compareBy<ListedMovie> { it.averageRating == null }
    return when (sort) {
        LibrarySort.NEWEST -> movies
        LibrarySort.OLDEST -> movies.reversed()
        LibrarySort.TITLE_ASC -> movies.sortedWith(byTitle)
        LibrarySort.TITLE_DESC -> movies.sortedWith(byTitle.reversed())
        LibrarySort.BEST -> movies.sortedWith(ratedFirst.thenByDescending { it.averageRating })
        LibrarySort.WORST -> movies.sortedWith(ratedFirst.thenBy { it.averageRating })
    }
}
