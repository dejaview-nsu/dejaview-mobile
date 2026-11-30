package ru.dejaview.image.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.image.domain.ImageDrafts
import ru.dejaview.image.domain.ImageSearch
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.Instant
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

internal class ImageViewModel(
    private val drafts: ImageDrafts,
    private val search: ImageSearch,
    draftId: String? = null,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow(ImageState())
    val state = mutable.asStateFlow()
    private var operation: Job? = null

    @Volatile private var revision = 0L

    init {
        if (draftId != null) load { drafts.metadata(draftId) }
    }

    fun pick(reference: String) = load { drafts.import(reference) }

    private fun load(source: suspend () -> AppResult<PreparedMedia>): Job {
        val attempt = replaceOperation()
        mutable.update { ImageState(draft = it.draft, phase = ImagePhase.Importing) }
        val job =
            viewModelScope.launch {
                var staged: PreparedMedia? = null
                try {
                    val reply = withContext(io) { source().also { staged = (it as? AppResult.Success)?.value } }
                    if (revision != attempt) return@launch
                    when (reply) {
                        is AppResult.Success -> {
                            mutable.value.draft
                                ?.takeUnless { it.id == reply.value.id }
                                ?.let { drafts.discard(it.id) }
                            mutable.value = ImageState(draft = reply.value)
                            staged = null
                        }
                        is AppResult.Failure -> mutable.update { it.copy(phase = ImagePhase.Ready, error = reply.error) }
                    }
                } finally {
                    staged?.let { drafts.discard(it.id) }
                }
            }
        operation = job
        return job
    }

    fun submit() {
        val initial = mutable.value
        val draft = initial.draft ?: return
        if (initial.phase != ImagePhase.Ready || initial.retryAfter > 0) return
        val attempt = replaceOperation()
        mutable.value = ImageState(draft = draft, phase = ImagePhase.Uploading)
        operation =
            viewModelScope.launch {
                val result = withContext(io) { search.search(draft) { reportProgress(attempt, draft, it) } }
                if (revision != attempt) return@launch
                when (result) {
                    is AppResult.Success -> {
                        drafts.discard(draft.id)
                        mutable.value =
                            ImageState(
                                completion =
                                    SearchCompletion(
                                        UUID.randomUUID().toString(),
                                        SearchMode.IMAGE,
                                        result.value,
                                        draft.displayName,
                                        Instant.now(),
                                    ),
                            )
                    }
                    is AppResult.Failure -> showError(draft, result.error)
                }
            }
    }

    private fun reportProgress(
        attempt: Long,
        draft: PreparedMedia,
        bytes: Long,
    ) {
        mutable.update { current ->
            if (revision == attempt && current.searching) {
                current.copy(sent = bytes, phase = if (bytes >= draft.byteCount) ImagePhase.Processing else ImagePhase.Uploading)
            } else {
                current
            }
        }
    }

    private suspend fun showError(
        draft: PreparedMedia,
        error: AppError,
    ) {
        val wait = (error as? AppError.RateLimit)?.retryAfterSeconds ?: 0L
        mutable.value = ImageState(draft = draft, error = error, retryAfter = wait)
        if (wait > 0) {
            delay(wait.seconds)
            mutable.update { it.copy(retryAfter = 0) }
        }
    }

    fun takeCompletion(): SearchCompletion? = mutable.value.completion?.also { mutable.value = ImageState() }

    fun cancel() {
        replaceOperation()
        mutable.value.draft?.let { drafts.discard(it.id) }
        mutable.value = ImageState()
    }

    private fun replaceOperation(): Long {
        revision++
        operation?.cancel()
        return revision
    }

    override fun onCleared() = cancel()
}
