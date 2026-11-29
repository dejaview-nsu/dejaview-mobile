package ru.dejaview.image.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.image.domain.ImageDrafts
import ru.dejaview.image.domain.ImageSearch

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

    private fun load(source: suspend () -> AppResult<PreparedMedia>) {
        val attempt = replaceOperation()
        mutable.update { ImageState(draft = it.draft, phase = ImagePhase.Importing) }
        operation =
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
    }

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
