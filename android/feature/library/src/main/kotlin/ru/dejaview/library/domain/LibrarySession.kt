package ru.dejaview.library.domain

import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState

internal val SessionState.accountScope: String?
    get() = (this as? SessionState.Authenticated)?.accountScope

internal fun PersonalMovieState?.lastReady(): PersonalMovieState.Ready? =
    when (this) {
        is PersonalMovieState.Ready -> this
        is PersonalMovieState.Error -> previous
        else -> null
    }
