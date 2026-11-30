package ru.dejaview.movies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.model.MovieSummary
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.MovieDetailsRepository
import ru.dejaview.movies.domain.MovieReviewsRepository
import ru.dejaview.movies.presentation.MovieDestination
import ru.dejaview.movies.presentation.MoviePersonalUi
import ru.dejaview.movies.presentation.MovieResultFacts
import ru.dejaview.movies.presentation.MovieReviewsViewModel
import ru.dejaview.movies.presentation.MovieViewModel
import ru.dejaview.movies.presentation.movieAccountScope
import ru.dejaview.navigation.PendingAction
import javax.inject.Inject

class MovieFeature
    @Inject
    internal constructor(
        private val movies: MovieDetailsRepository,
        private val personal: PersonalMoviesRepository,
        private val sessions: SessionReader,
        private val reviews: MovieReviewsRepository,
    ) {
        @Composable
        fun Screen(
            movieId: Long,
            membershipBusy: Boolean,
            onMembership: (PendingAction.SetMembership) -> Unit,
            onLogin: (PendingAction) -> Unit,
            onSignIn: () -> Unit,
            onRegister: ((PendingAction) -> Unit)?,
            onBack: () -> Unit,
        ) {
            val model = viewModel<MovieViewModel>(factory = factory(movieId))
            val reviewModel = viewModel<MovieReviewsViewModel> { MovieReviewsViewModel(movieId, reviews) }
            val state by model.state.collectAsStateWithLifecycle()
            val session by model.session.collectAsStateWithLifecycle()
            val observed by model.personalState.collectAsStateWithLifecycle()
            val edit by model.ratingEdit.collectAsStateWithLifecycle()
            val scope = session.movieAccountScope
            val personalUi =
                MoviePersonalUi(
                    session,
                    observed.state.takeIf { scope == observed.scope } ?: PersonalMovieState.Unknown,
                    edit?.takeIf { scope == it.scope },
                    membershipBusy,
                )
            MovieDestination(movieId, state, personalUi, model, reviewModel, onMembership, onLogin, onSignIn, onRegister, onBack)
        }

        @Composable
        fun ResultFacts(summary: MovieSummary) {
            val details by produceState<MovieDetails?>(null, summary.movieId) {
                value = null
                value = (movies.load(summary.movieId) as? AppResult.Success)?.value
            }
            MovieResultFacts(summary, details)
        }

        fun resumeRating(
            owner: ViewModelStoreOwner,
            action: PendingAction.SetRating,
        ) {
            ViewModelProvider.create(owner, factory(action.movieId))[MovieViewModel::class].setRating(action.rating, action.markWatched)
        }

        private fun factory(movieId: Long) = viewModelFactory { initializer { MovieViewModel(movieId, movies, personal, sessions) } }
    }
