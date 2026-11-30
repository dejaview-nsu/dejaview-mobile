package ru.dejaview.app

import android.content.Context
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.history.HistoryRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.core.ui.auth.LoginUi
import ru.dejaview.storage.LocalHistoryRepository
import java.util.Optional
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface OptionalSearchServices {
    @BindsOptionalOf
    fun sessionReader(): SessionReader

    @BindsOptionalOf
    fun history(): HistoryRepository

    companion object {
        @Provides @Singleton
        fun localHistory(
            @ApplicationContext context: Context,
        ): HistoryRepository = LocalHistoryRepository.create(context)
    }

    @BindsOptionalOf
    fun login(): LoginUi
}

class SearchServices
    @Inject
    internal constructor(
        sessionReader: Optional<SessionReader>,
        historyRepository: Optional<HistoryRepository>,
        internal val defaults: SearchDefaults,
        loginUi: Optional<LoginUi> = Optional.empty(),
    ) {
        val session: SessionReader = sessionReader.orElse(defaults)
        val history: HistoryRepository = historyRepository.orElse(defaults)
        val login: LoginUi? = loginUi.orElse(null)
        val demoLogin: (() -> Unit)? = if (sessionReader.isPresent) null else defaults.demoLogin
    }
