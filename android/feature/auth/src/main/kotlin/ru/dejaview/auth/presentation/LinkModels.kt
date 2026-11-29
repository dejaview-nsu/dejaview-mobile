package ru.dejaview.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult

internal enum class LinkStage { Form, Password, Sent, Expired, Complete }

internal data class LinkState(
    val stage: LinkStage = LinkStage.Form,
    val busy: Boolean = false,
    val error: AppError? = null,
    val retrySeconds: Long = 0,
)

internal class ResetRequestModel(
    private val service: AccountLinks,
) : ViewModel() {
    private val mutable = MutableStateFlow(LinkState())
    val state = mutable.asStateFlow()
    private var request: Job? = null

    fun send(login: String) {
        if (mutable.value.busy || mutable.value.retrySeconds > 0) return
        mutable.value = LinkState(busy = true)
        request =
            viewModelScope.launch {
                mutable.value =
                    when (val reply = service.requestReset(login)) {
                        is AppResult.Success -> LinkState(stage = LinkStage.Sent)
                        is AppResult.Failure -> LinkState(error = reply.error, retrySeconds = reply.error.retrySeconds())
                    }
                mutable.countdown()
            }
    }

    fun cancel() {
        request?.cancel()
        mutable.value = LinkState()
    }
}

internal class EmailLinkModel(
    private val service: AccountLinks,
) : ViewModel() {
    private val mutable = MutableStateFlow(LinkState())
    val state = mutable.asStateFlow()
    private var request: Job? = null

    fun verify(
        token: String,
        reset: Boolean,
    ) = submit {
        val response = if (reset) service.checkReset(token) else service.confirm(token)
        finish(response, if (reset) LinkStage.Password else LinkStage.Complete)
    }

    fun reset(
        token: String,
        password: String,
    ) = submit { finish(service.reset(token, password), LinkStage.Complete, LinkStage.Password) }

    fun resend(token: String) =
        submit {
            when (val response = service.resendExpired(token)) {
                is AppResult.Success -> LinkState(LinkStage.Sent, retrySeconds = response.value.toLong())
                is AppResult.Failure -> LinkState(LinkStage.Expired, error = response.error, retrySeconds = response.error.retrySeconds())
            }
        }

    fun cancel() {
        request?.cancel()
        mutable.value = LinkState()
    }

    private fun submit(operation: suspend () -> LinkState) {
        if (mutable.value.busy || mutable.value.retrySeconds > 0) return
        mutable.update { it.copy(busy = true, error = null) }
        request =
            viewModelScope.launch {
                mutable.value = operation()
                mutable.countdown()
            }
    }

    private fun finish(
        result: AppResult<Unit>,
        next: LinkStage,
        fallback: LinkStage = LinkStage.Form,
    ): LinkState =
        when (result) {
            is AppResult.Success -> LinkState(next)
            is AppResult.Failure -> {
                val stage = if (result.error.code == "AUTH_LINK_EXPIRED") LinkStage.Expired else fallback
                LinkState(stage, error = result.error, retrySeconds = result.error.retrySeconds())
            }
        }
}

private fun AppError.retrySeconds(): Long = (this as? AppError.RateLimit)?.retryAfterSeconds ?: 0

private suspend fun MutableStateFlow<LinkState>.countdown() {
    while (value.retrySeconds > 0) {
        delay(1000)
        update { it.copy(retrySeconds = it.retrySeconds - 1) }
    }
}
