package ru.dejaview.video

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SearchLoadingScreen
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchvideo.R
import ru.dejaview.media.VisualDraftStore
import ru.dejaview.media.VisualMediaKind
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.search.api.SearchModalityUi
import ru.dejaview.search.api.SearchModeKey
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import ru.dejaview.core.ui.R as CoreR

internal fun interface VideoSearch {
    suspend fun search(
        media: PreparedMedia,
        progress: (Long) -> Unit,
    ): AppResult<List<MovieSummary>>
}

@Module
@InstallIn(SingletonComponent::class)
internal interface VideoModule {
    @Binds @IntoMap
    @SearchModeKey(SearchMode.VIDEO)
    fun video(mode: VideoMode): SearchModalityUi
}

internal data class VideoState(
    val media: PreparedMedia? = null,
    val loading: Boolean = false,
    val sent: Long = 0,
    val error: String? = null,
    val completion: SearchCompletion? = null,
)

internal class VideoViewModel(
    private val drafts: VisualDraftStore,
    private val search: VideoSearch,
) : ViewModel() {
    private val mutable = MutableStateFlow(VideoState())
    val state = mutable.asStateFlow()
    private var work: Job? = null

    @Volatile private var activeRequest: String? = null

    fun select(uri: Uri) {
        val old = mutable.value.media
        cancel()
        old?.let { drafts.discard(it.id) }
        mutable.value = VideoState(loading = true)
        work =
            viewModelScope.launch {
                mutable.value =
                    when (val result = drafts.importDocument(uri, VisualMediaKind.VIDEO)) {
                        is AppResult.Success -> VideoState(media = result.value)
                        is AppResult.Failure -> VideoState(error = result.error.code ?: "FILE_CORRUPTED")
                    }
            }
    }

    fun submit() {
        val current = mutable.value
        val media = current.media ?: return
        if (current.loading) return
        val id = UUID.randomUUID().toString()
        activeRequest = id
        mutable.value = current.copy(loading = true, sent = 0, error = null)
        work =
            viewModelScope.launch {
                val result =
                    search.search(media) { bytes ->
                        mutable.update { state -> if (activeRequest == id) state.copy(sent = bytes) else state }
                    }
                ensureActive()
                activeRequest = null
                when (result) {
                    is AppResult.Success -> {
                        drafts.discard(media.id)
                        val completion = SearchCompletion(id, SearchMode.VIDEO, result.value, media.displayName, Instant.now())
                        mutable.value = VideoState(completion = completion)
                    }
                    is AppResult.Failure -> {
                        val error = result.error.code ?: result.error.javaClass.simpleName
                        mutable.value = mutable.value.copy(loading = false, error = error)
                    }
                }
            }
    }

    fun cancel() {
        activeRequest = null
        work?.cancel()
        mutable.update { it.copy(loading = false, sent = 0) }
    }

    fun takeCompletion(): SearchCompletion? =
        mutable.value.completion.also {
            mutable.update { state -> state.copy(completion = null) }
        }

    fun close() {
        cancel()
        mutable.value.media?.let { drafts.discard(it.id) }
        mutable.value = VideoState()
    }

    override fun onCleared() {
        close()
    }
}

internal class VideoMode
    @Inject
    constructor(
        private val drafts: VisualDraftStore,
        private val search: VideoSearch,
        private val sessionReader: SessionReader,
    ) : SearchModalityUi {
        override val mode = SearchMode.VIDEO

        @Composable
        override fun Content(
            draftId: String?,
            onCompleted: (SearchCompletion) -> Unit,
            modifier: Modifier,
        ) {
            val session by sessionReader.state.collectAsStateWithLifecycle()
            val account = session as? SessionState.Authenticated ?: return
            val model = viewModel<VideoViewModel>(key = account.accountScope) { VideoViewModel(drafts, search) }
            val activity = LocalActivity.current
            DisposableEffect(model) {
                onDispose { if (activity?.isChangingConfigurations != true) model.close() }
            }
            val state by model.state.collectAsStateWithLifecycle()
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(model::select) }
            val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            var lifecycleStarted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            LifecycleStartEffect(model) {
                lifecycleStarted = true
                onStopOrDispose {
                    lifecycleStarted = false
                    model.cancel()
                }
            }
            LaunchedEffect(state.completion) { model.takeCompletion()?.let(onCompleted) }
            val media = state.media
            BackHandler(enabled = state.loading, onBack = model::cancel)
            if (state.loading) {
                val uploading = media != null && state.sent < media.byteCount
                SearchLoadingScreen(
                    onCancel = model::cancel,
                    modifier = modifier,
                    title =
                        stringResource(
                            when {
                                media == null -> R.string.video_importing
                                uploading -> R.string.video_sending
                                else -> CoreR.string.dv_loading
                            },
                        ),
                    uploadLabel = media?.let { stringResource(R.string.video_uploading) },
                    progress = media?.takeIf { uploading }?.let { (state.sent.toFloat() / it.byteCount).coerceIn(0f, 1f) },
                    detail =
                        media?.takeIf { uploading }?.let {
                            stringResource(R.string.video_upload_size, state.sent / BYTES_PER_MB, it.byteCount / BYTES_PER_MB)
                        },
                )
                return
            }
            val pickVideo = { picker.launch(arrayOf("video/mp4", "video/quicktime", "video/webm")) }
            ScreenLayout(
                modifier,
                header = { ScreenHeader(stringResource(R.string.video_title), { back?.onBackPressed() }) },
                contentAlignment = Alignment.TopCenter,
                actions = {
                    if (media != null) {
                        Text(
                            stringResource(R.string.video_formats),
                            Modifier.fillMaxWidth(),
                            color = DejaViewColors.mutedText,
                            style = DejaViewType.caption,
                            textAlign = TextAlign.Center,
                        )
                        PrimaryButton(
                            stringResource(R.string.video_submit),
                            model::submit,
                            Modifier.fillMaxWidth(),
                            icon = painterResource(CoreR.drawable.dv_find),
                        )
                    }
                    SecondaryButton(stringResource(R.string.video_choose), pickVideo, Modifier.fillMaxWidth())
                },
            ) {
                if (media != null && lifecycleStarted) {
                    drafts.previewUri(media.id)?.let { VideoPreview(it) }
                    val seconds = (media.durationMs ?: 0) / 1000
                    Text(
                        stringResource(R.string.video_metadata, media.displayName, seconds / 60, seconds % 60),
                        color = DejaViewColors.secondaryText,
                        style = DejaViewType.bodySmall,
                    )
                }
                state.error?.let { code ->
                    Text(stringResource(if (code == "DURATION_TOO_LONG") R.string.video_too_long else R.string.video_failed, code))
                }
            }
        }
    }

@Composable
private fun VideoPreview(uri: Uri) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player =
        androidx.compose.runtime.remember(uri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
            }
        }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(
        factory = { PlayerView(it) },
        modifier = Modifier.fillMaxWidth().aspectRatio(372f / 380f).clip(DejaViewShapes.card),
        update = { it.player = player },
    )
}

private const val BYTES_PER_MB = 1_000_000.0
