package ru.dejaview.movies.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieActor
import ru.dejaview.movies.domain.MovieCrew
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.MovieDetailsRepository
import ru.dejaview.movies.domain.RatingSummary
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface MovieDetailsBinding {
    @Binds fun bind(repository: DemoMovieDetails): MovieDetailsRepository
}

internal class DemoMovieDetails
    @Inject
    constructor() : MovieDetailsRepository {
        override suspend fun load(movieId: Long): AppResult<MovieDetails> =
            when (movieId) {
                1L -> AppResult.Success(orbitalSignal)
                2L -> AppResult.Success(nightTrain)
                in 3L..25L -> AppResult.Success(MovieDetails(movieId, "Демо-фильм $movieId", "Demo Film $movieId"))
                else -> AppResult.Failure(AppError.NotFound("MOVIE_NOT_FOUND"))
            }
    }

private val orbitalSignal =
    MovieDetails(
        id = 1,
        title = "Сигнал с далёкой орбиты",
        originalTitle = "Signal from a Distant Orbit",
        year = 2024,
        ageRating = "12+",
        runtimeMinutes = 112,
        overview = "Пилот отправляется в космос и ловит незнакомый сигнал.",
        genres = listOf("Фантастика", "Приключения"),
        countries = listOf("Россия"),
        actors =
            listOf(
                MovieActor("Мария Ветрова", "Пилот", null),
                MovieActor("Алексей Серов", "Инженер", null),
                MovieActor("Вера Горская", "Навигатор", null),
                MovieActor("Роман Северин", "Капитан", null),
            ),
        crew =
            listOf(
                MovieCrew("Анна Полевая", "director"),
                MovieCrew("Анна Полевая", "writer"),
                MovieCrew("Лев Белов", "composer"),
                MovieCrew("Ирина Озёрная", "producer"),
            ),
        rating = RatingSummary.Available(8.2, 14),
    )

private val nightTrain =
    MovieDetails(
        id = 2,
        title = "Последний ночной поезд",
        originalTitle = "The Last Night Train",
        year = 2023,
        overview = "Попутчики пытаются разгадать тайну исчезнувшего поезда.",
        rating = RatingSummary.Available(7.0, 1),
    )
