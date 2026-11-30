package ru.dejaview.image

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import kotlinx.coroutines.flow.mapNotNull
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.image.data.ImageDraftStore
import ru.dejaview.image.domain.ImageSearch
import ru.dejaview.image.presentation.ImagePhase
import ru.dejaview.image.presentation.ImageScreen
import ru.dejaview.image.presentation.ImageViewModel
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.search.api.SearchModalityUi
import ru.dejaview.search.api.SearchModeKey
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface ImageModeModule {
    @Binds @IntoMap
    @SearchModeKey(SearchMode.IMAGE)
    fun image(mode: ImageMode): SearchModalityUi
}

internal class ImageMode
    @Inject
    constructor(
        private val drafts: ImageDraftStore,
        private val search: ImageSearch,
        private val sessions: SessionReader,
    ) : SearchModalityUi {
        override val mode = SearchMode.IMAGE

        @Composable
        override fun Content(
            draftId: String?,
            onCompleted: (SearchCompletion) -> Unit,
            modifier: Modifier,
        ) {
            val session by sessions.state.collectAsStateWithLifecycle()
            val account = session as? SessionState.Authenticated ?: return
            val model = viewModel<ImageViewModel>(key = "image:${account.accountScope}") { ImageViewModel(drafts, search, draftId) }
            val state by model.state.collectAsStateWithLifecycle()
            val activity = LocalActivity.current
            DisposableEffect(model) { onDispose { if (activity?.isChangingConfigurations != true) model.cancel() } }
            val owner = LocalLifecycleOwner.current
            val deliver by rememberUpdatedState(onCompleted)
            LaunchedEffect(model, owner) {
                owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    model.state.mapNotNull { it.completion }.collect { model.takeCompletion()?.let(deliver) }
                }
            }

            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) model.pick(uri.toString())
                }
            val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            BackHandler(enabled = state.searching || state.phase == ImagePhase.Importing, onBack = model::cancel)
            ImageScreen(
                state = state,
                preview = state.draft?.id?.let(drafts::previewUri),
                onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onSearch = model::submit,
                onCancel = model::cancel,
                onClose = { dispatcher?.onBackPressed() },
                modifier = modifier,
            )
        }
    }
