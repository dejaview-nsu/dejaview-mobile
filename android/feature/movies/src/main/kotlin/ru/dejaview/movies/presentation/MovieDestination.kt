package ru.dejaview.movies.presentation

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction

private enum class MoviePage { DETAILS, CAST, REVIEWS, EDITOR }

@Composable
internal fun MovieDestination(
    movieId: Long,
    state: MovieState,
    personal: MoviePersonalUi,
    model: MovieViewModel,
    reviewModel: MovieReviewsViewModel,
    onMembership: (PendingAction.SetMembership) -> Unit,
    onLogin: (PendingAction) -> Unit,
    onSignIn: () -> Unit,
    onRegister: ((PendingAction) -> Unit)?,
    onBack: () -> Unit,
) {
    val account = personal.session as? SessionState.Authenticated
    val scope = account?.accountScope
    var pending by remember(movieId, scope) { mutableStateOf<PendingAction?>(null) }
    var ratingOpen by rememberSaveable(movieId, scope) { mutableStateOf(false) }
    var page by rememberSaveable(movieId) { mutableStateOf(MoviePage.DETAILS) }
    var editOwn by rememberSaveable(movieId) { mutableStateOf(false) }
    var editorFromList by rememberSaveable(movieId) { mutableStateOf(false) }
    var guestDraft by rememberSaveable(movieId) { mutableStateOf(false) }
    var editorOwner by rememberSaveable(movieId) { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val reviews by reviewModel.state.collectAsStateWithLifecycle()
    val observedDemo by reviewModel.demoState.collectAsStateWithLifecycle()
    val demo = observedDemo.takeIf { it.scope == scope } ?: DemoReviewState()
    val movie = (state as? MovieState.Loaded)?.movie

    LaunchedEffect(movie?.id) { if (movie != null) reviewModel.ensureLoaded() }
    LaunchedEffect(scope) { reviewModel.bindDemoAccount(scope) }
    val initializing = personal.session == SessionState.Initializing
    LaunchedEffect(page, scope, initializing) {
        if (!initializing && page == MoviePage.EDITOR) {
            if (editorOwner == null) {
                editorOwner = scope
            } else if (editorOwner != scope) {
                page = MoviePage.DETAILS
            }
        }
    }

    val write = {
        editOwn = demo.own != null
        editorFromList = false
        guestDraft = account == null
        editorOwner = scope
        page = MoviePage.EDITOR
    }
    val onReact: ((Long, Boolean) -> Unit)? =
        if (scope != null && reviewModel.allowsDemoEditing) ({ id, vote -> reviewModel.react(scope, id, vote) }) else null
    val membership: (MovieList, Boolean) -> Unit = { list, present ->
        val action = PendingAction.SetMembership(movieId, list, present)
        if (scope == null) pending = action else onMembership(action)
    }
    val listed = personal.current?.inWatchlist == true
    val watchlist =
        MovieWatchlist(listed, personal.canEdit && !personal.membershipBusy) {
            membership(MovieList.WATCHLIST, !listed)
        }

    when {
        movie != null && page == MoviePage.CAST -> MovieCastScreen(movie) { page = MoviePage.DETAILS }
        movie != null && page == MoviePage.REVIEWS ->
            MovieReviewsScreen(
                movie.title,
                reviews,
                demo,
                ownActions =
                    OwnReviewActions(
                        onEdit = {
                            editOwn = true
                            editorFromList = true
                            guestDraft = false
                            editorOwner = scope
                            page = MoviePage.EDITOR
                        },
                        onDelete = { if (scope != null) reviewModel.removeOwn(scope) },
                    ),
                model = reviewModel,
                onBack = { page = MoviePage.DETAILS },
                onReact = onReact,
            )
        movie != null && page == MoviePage.EDITOR && (editorOwner == null || editorOwner == scope) ->
            key(if (guestDraft) null else scope) {
                val closeEditor = { page = if (editorFromList) MoviePage.REVIEWS else MoviePage.DETAILS }
                MovieReviewEditor(
                    movie.title,
                    demo.own.takeIf { editOwn },
                    canPublish = account != null && reviewModel.allowsDemoEditing,
                    onSignIn = onSignIn.takeIf { account == null && reviewModel.allowsDemoEditing },
                    onBack = closeEditor,
                    onPublish = { draft ->
                        if (account != null) {
                            reviewModel.publish(account, draft)
                            page = MoviePage.REVIEWS
                        }
                    },
                )
            }
        else ->
            MovieScreen(
                state,
                scroll,
                onBack,
                model::retry,
                watchlist,
                onShowCast = { page = MoviePage.CAST },
                actions = { MoviePersonalActions(personal, watchlist, membership, { ratingOpen = true }, model::retryPersonal) },
                rating = { MovieMyRating(personal.current, { ratingOpen = true }, personal.rating?.busy != true) },
                reviews = {
                    MovieReviewPreview(
                        reviews,
                        demo.own,
                        write,
                        { page = MoviePage.REVIEWS },
                        reviewModel::loadNext,
                        reaction = { demo.reactions[it] },
                        onReact = onReact,
                    )
                },
            )
    }
    if (ratingOpen && movie != null) {
        MovieRatingSheet(
            movie,
            personal.current?.myRating,
            personal.current?.isWatched == true,
            onClose = { ratingOpen = false },
            onWriteReview = {
                ratingOpen = false
                write()
            },
        ) { score, markWatched ->
            ratingOpen = false
            if (scope == null) pending = PendingAction.SetRating(movieId, score, markWatched) else model.setRating(score, markWatched)
        }
    }
    pending?.let { action ->
        MovieLoginSheet(
            onClose = { pending = null },
            onLogin = {
                pending = null
                onLogin(action)
            },
            onRegister =
                onRegister?.let { register ->
                    {
                        pending = null
                        register(action)
                    }
                },
        )
    }
}
