package ru.dejaview.profile

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R
import ru.dejaview.model.MovieList
import javax.inject.Inject

enum class ProfilePage { SETTINGS, RATINGS, REVIEWS, PASSWORD }

class ProfileFeature @Inject internal constructor(private val data: ProfileData) {
    @Composable
    fun Screen(
        session: SessionState,
        onLogin: () -> Unit,
        onLibrary: (MovieList) -> Unit,
        onHistory: () -> Unit,
        onPage: (ProfilePage) -> Unit,
    ) {
        ScreenLayout(contentAlignment = Alignment.TopCenter) {
            when (session) {
                is SessionState.Authenticated -> {
                    val model = viewModel<ProfileViewModel>(key = session.accountScope) { ProfileViewModel(data) }
                    val details by model.details.collectAsStateWithLifecycle()
                    ProfileIdentity(session) { onPage(ProfilePage.SETTINGS) }
                    when (val result = details) {
                        is AppResult.Success ->
                            ProfileStats(
                                result.value,
                                onWatched = { onLibrary(MovieList.WATCHED) },
                                onWatchlist = { onLibrary(MovieList.WATCHLIST) },
                                onRatings = { onPage(ProfilePage.RATINGS) },
                                onReviews = { onPage(ProfilePage.REVIEWS) },
                            )
                        is AppResult.Failure -> SecondaryButton(stringResource(R.string.profile_retry), model::load, Modifier.fillMaxWidth())
                        null -> Text(stringResource(R.string.profile_loading_details), color = DejaViewColors.mutedText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.profile_activity), Modifier.weight(1f), style = DejaViewType.subheading)
                        TextButton(onClick = onHistory) {
                            Text(stringResource(R.string.profile_history), style = DejaViewType.bodySmallMedium)
                        }
                    }
                }
                SessionState.Initializing -> Text(stringResource(R.string.profile_loading))
                else -> {
                    Text(stringResource(R.string.profile_title), style = DejaViewType.headline)
                    SecondaryButton(stringResource(R.string.profile_login), onLogin, Modifier.fillMaxWidth())
                    SecondaryButton(stringResource(R.string.profile_history), onHistory, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
