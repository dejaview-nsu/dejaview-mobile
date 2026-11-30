package ru.dejaview.auth

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.presentation.ChangePasswordForm
import ru.dejaview.auth.presentation.DEMO_AUTH
import ru.dejaview.auth.presentation.EmailLinkScreen
import ru.dejaview.auth.presentation.ResetRequest
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import javax.inject.Inject

class PasswordChangeFeature
    @Inject
    internal constructor(
        private val service: AccountLinks,
    ) {
        @Composable
        fun Screen(
            session: SessionState.Authenticated,
            onBack: () -> Unit,
        ) {
            val model = viewModel<PasswordChangeModel>(key = session.accountScope) { PasswordChangeModel(session.accountScope, service) }
            val state by model.state.collectAsStateWithLifecycle()
            var reset by rememberSaveable { mutableStateOf(false) }
            var openMail by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(state.saved) { if (state.saved) onBack() }
            BackHandler(reset) {
                if (openMail) openMail = false else reset = false
            }
            val openDemoMail: (() -> Unit)? = if (DEMO_AUTH) ({ openMail = true }) else null
            when {
                openMail -> EmailLinkScreen(service, DemoMail.Reset.token, reset = true, onClose = { openMail = false }, onHome = onBack)
                reset -> ResetRequest(service, openDemoMail) { reset = false }
                else -> ChangePasswordForm(session.hasPassword, state.busy, state.error, model::save, { reset = true }, onBack)
            }
        }
    }

private data class PasswordChangeState(
    val busy: Boolean = false,
    val saved: Boolean = false,
    val error: AppError? = null,
)

private class PasswordChangeModel(
    private val scope: String,
    private val service: AccountLinks,
) : ViewModel() {
    private val mutable = MutableStateFlow(PasswordChangeState())
    val state = mutable.asStateFlow()

    fun save(
        current: String,
        replacement: String,
    ) {
        if (mutable.value.busy || mutable.value.saved) return
        mutable.value = PasswordChangeState(busy = true)
        viewModelScope.launch {
            mutable.value =
                when (val result = service.changePassword(scope, current, replacement)) {
                    is AppResult.Failure -> PasswordChangeState(error = result.error)
                    is AppResult.Success -> PasswordChangeState(saved = true)
                }
        }
    }
}
