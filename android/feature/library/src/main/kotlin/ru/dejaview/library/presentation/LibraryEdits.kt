package ru.dejaview.library.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibraryWriter
import ru.dejaview.library.domain.accountScope
import ru.dejaview.navigation.PendingAction

internal data class LibraryEditState(
    val busy: Boolean = false,
    val undo: PendingAction.SetMembership? = null,
    val saved: Boolean = false,
    val error: AppError? = null,
    val kind: LibraryEditKind = LibraryEditKind.Membership,
)

internal enum class LibraryEditKind { Membership, Rating, RatingRemoval }

class LibraryEdits internal constructor(
    private val writer: LibraryWriter,
    private val sessions: SessionReader,
) : ViewModel() {
    private val mutable = MutableStateFlow(LibraryEditState())
    internal val state = mutable.asStateFlow()
    val busy = state.map { it.busy }.distinctUntilChanged()
    private var job: Job? = null
    private var ownerScope: String? = null

    init {
        viewModelScope.launch {
            sessions.state.collect { session ->
                if (ownerScope != null && ownerScope != session.accountScope) {
                    job?.cancel()
                    val edit = mutable.value
                    mutable.value =
                        if (session == SessionState.Expired && edit.busy && edit.kind != LibraryEditKind.Membership) {
                            LibraryEditState(error = AppError.Unauthenticated(), kind = edit.kind)
                        } else {
                            LibraryEditState()
                        }
                    ownerScope = null
                } else if (session is SessionState.Authenticated && mutable.value.error is AppError.Unauthenticated) {
                    mutable.value = LibraryEditState()
                }
            }
        }
    }

    fun apply(action: PendingAction.SetMembership) = update(action, offerUndo = true)

    fun apply(action: PendingAction.SetRating) {
        val kind = if (action.rating == null) LibraryEditKind.RatingRemoval else LibraryEditKind.Rating
        edit(kind) { scope ->
            when (val result = writer.rate(scope, action.movieId, action.rating)) {
                is AppResult.Success -> LibraryEditState(saved = true, kind = kind)
                is AppResult.Failure -> LibraryEditState(error = result.error, kind = kind)
            }
        }
    }

    internal fun undo() {
        val action = mutable.value.undo ?: return
        update(action, offerUndo = false)
    }

    internal fun dismiss() {
        if (!mutable.value.busy) mutable.value = LibraryEditState()
    }

    private fun update(
        action: PendingAction.SetMembership,
        offerUndo: Boolean,
    ) = edit(LibraryEditKind.Membership) { scope ->
        when (val result = writer.change(scope, action.movieId, action.list, action.desiredValue)) {
            is AppResult.Success -> {
                val undo = result.value.takeIf { offerUndo && it != action.desiredValue }?.let { action.copy(desiredValue = it) }
                LibraryEditState(undo = undo, saved = true)
            }
            is AppResult.Failure -> LibraryEditState(undo = action.takeUnless { offerUndo }, error = result.error)
        }
    }

    private fun edit(
        kind: LibraryEditKind,
        write: suspend (String) -> LibraryEditState,
    ) {
        if (mutable.value.busy) return
        val scope = sessions.state.value.accountScope ?: return
        ownerScope = scope
        mutable.value = LibraryEditState(busy = true, kind = kind)
        job =
            viewModelScope.launch {
                val result = write(scope)
                if (sessions.state.value.accountScope == scope) mutable.value = result
            }
    }
}
