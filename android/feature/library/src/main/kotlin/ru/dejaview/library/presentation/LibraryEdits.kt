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
import ru.dejaview.library.domain.MembershipWriter
import ru.dejaview.library.domain.accountScope
import ru.dejaview.navigation.PendingAction

internal data class LibraryEditState(
    val busy: Boolean = false,
    val undo: PendingAction.SetMembership? = null,
    val saved: Boolean = false,
    val error: AppError? = null,
)

class LibraryEdits internal constructor(
    private val writer: MembershipWriter,
    private val sessions: SessionReader,
) : ViewModel() {
    private val mutable = MutableStateFlow(LibraryEditState())
    internal val state = mutable.asStateFlow()
    private var job: Job? = null
    private var ownerScope: String? = null

    init {
        viewModelScope.launch {
            sessions.state.map { it.accountScope }.distinctUntilChanged().collect { scope ->
                if (ownerScope != null && ownerScope != scope) {
                    job?.cancel()
                    mutable.value = LibraryEditState()
                    ownerScope = null
                }
            }
        }
    }

    fun apply(action: PendingAction.SetMembership) = update(action, offerUndo = true)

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
    ) {
        if (mutable.value.busy) return
        val scope = sessions.state.value.accountScope ?: return
        ownerScope = scope
        mutable.value = LibraryEditState(busy = true)
        job =
            viewModelScope.launch {
                when (val result = writer.change(scope, action.movieId, action.list, action.desiredValue)) {
                    is AppResult.Success -> {
                        if (sessions.state.value.accountScope != scope) return@launch
                        val undo = result.value.takeIf { offerUndo && it != action.desiredValue }?.let { action.copy(desiredValue = it) }
                        mutable.value = LibraryEditState(undo = undo, saved = true)
                    }
                    is AppResult.Failure ->
                        if (sessions.state.value.accountScope == scope) {
                            mutable.value = LibraryEditState(undo = action.takeUnless { offerUndo }, error = result.error)
                        }
                }
            }
    }
}
