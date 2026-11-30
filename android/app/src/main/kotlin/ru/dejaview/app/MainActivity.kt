package ru.dejaview.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveable
import dagger.hilt.android.AndroidEntryPoint
import ru.dejaview.auth.PasswordChangeFeature
import ru.dejaview.core.ui.theme.DejaViewTheme
import ru.dejaview.library.LibraryFeature
import ru.dejaview.model.SearchMode
import ru.dejaview.movies.MovieFeature
import ru.dejaview.profile.ProfileFeature
import ru.dejaview.search.api.SearchModalityUi
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var searchModes: Map<SearchMode, @JvmSuppressWildcards SearchModalityUi>

    @Inject
    lateinit var searchServices: SearchServices

    @Inject lateinit var sessions: SessionServices

    @Inject lateinit var library: LibraryFeature

    @Inject lateinit var movies: MovieFeature

    @Inject lateinit var profile: ProfileFeature

    @Inject lateinit var passwordChange: PasswordChangeFeature

    private val pendingAccountLink by viewModels<PendingAccountLink>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readAccountLink(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val preferences = getSharedPreferences(STARTUP_PREFERENCES, MODE_PRIVATE)
        val firstLaunch = !preferences.getBoolean(INTRODUCTION_STARTED, false)
        if (firstLaunch) preferences.edit().putBoolean(INTRODUCTION_STARTED, true).apply()
        setContent {
            DejaViewTheme {
                val showIntroduction = rememberSaveable { firstLaunch }
                AppNavHost(
                    searchModes = searchModes,
                    searchServices = searchServices,
                    controller = sessions.controller,
                    showIntroduction = showIntroduction,
                    accountLink = pendingAccountLink.link.value,
                    onLinkClosed = { if (pendingAccountLink.link.value === it) pendingAccountLink.link.value = null },
                    library = library,
                    movies = movies,
                    profile = profile,
                    passwordChange = passwordChange,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readAccountLink(intent)
    }

    private fun readAccountLink(intent: Intent) {
        val address = intent.dataString
        setIntent(Intent(intent).setData(null))
        if (intent.action == Intent.ACTION_VIEW && BuildConfig.MAIL_LINKS_ENABLED) {
            parseAccountLink(address, BuildConfig.MAIL_LINK_HOST)?.let { pendingAccountLink.link.value = it }
        }
    }
}

internal const val STARTUP_PREFERENCES = "app-startup"
internal const val INTRODUCTION_STARTED = "introduction-started"
