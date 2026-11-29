package ru.dejaview.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.auth.data.SessionGateway
import ru.dejaview.auth.data.SessionRepository
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.domain.LoginService
import ru.dejaview.auth.domain.RegistrationService
import ru.dejaview.auth.presentation.AuthProvider
import ru.dejaview.auth.presentation.DEMO_AUTH
import ru.dejaview.auth.presentation.EmailLinkScreen
import ru.dejaview.auth.presentation.LoginScreen
import ru.dejaview.auth.presentation.ProviderScreen
import ru.dejaview.auth.presentation.RegistrationScreen
import ru.dejaview.auth.presentation.ResetRequest
import ru.dejaview.contracts.session.SessionController
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.core.ui.auth.LoginUi
import ru.dejaview.security.SessionRegistry
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object AuthModule {
    @Provides @Singleton
    fun repository(
        registry: SessionRegistry,
        gateway: SessionGateway,
    ): SessionRepository = SessionRepository(registry, gateway, backendOrigin)

    @Provides fun loginUi(
        service: LoginService,
        registration: RegistrationService,
        links: AccountLinks,
    ): LoginUi =
        object : LoginUi {
            @Composable
            override fun Content(
                onCancel: () -> Unit,
                onRegister: () -> Unit,
                onHome: () -> Unit,
            ) {
                var reset by remember { mutableStateOf(false) }
                var provider by remember { mutableStateOf<AuthProvider?>(null) }
                var showDemoMail by remember { mutableStateOf(false) }
                if (showDemoMail) {
                    EmailLinkScreen(links, DemoMail.Reset.token, reset = true, onClose = { showDemoMail = false }, onHome = onHome)
                    return
                }
                val selected = provider
                if (!reset && (selected == null || !DEMO_AUTH)) {
                    LoginScreen(service, onCancel, onRegister, { reset = true }, { provider = it })
                }
                if (reset) {
                    val openDemoMail: (() -> Unit)? = if (DEMO_AUTH) ({ showDemoMail = true }) else null
                    ResetRequest(links, openDemoMail) { reset = false }
                }
                if (!reset && selected != null) ProviderScreen(selected, service, { provider = null }, { reset = true })
            }

            @Composable
            override fun Registration(
                onReturnToLogin: () -> Unit,
                onHome: () -> Unit,
            ) {
                var showDemoMail by remember { mutableStateOf(false) }
                if (showDemoMail) {
                    EmailLinkScreen(links, DemoMail.Confirmation.token, reset = false, onClose = onReturnToLogin, onHome = onHome)
                } else {
                    val openDemoMail: (() -> Unit)? = if (DEMO_AUTH) ({ showDemoMail = true }) else null
                    RegistrationScreen(registration, openDemoMail, onReturnToLogin)
                }
            }

            @Composable
            override fun EmailLink(
                token: String,
                resetPassword: Boolean,
                requestId: String,
                onClose: () -> Unit,
                onHome: () -> Unit,
            ) {
                EmailLinkScreen(links, token, resetPassword, requestId, onClose, onHome)
            }
        }

    @Provides fun controller(repository: SessionRepository): SessionController = repository

    @Provides fun login(repository: SessionRepository): LoginService = repository

    @Provides fun reader(registry: SessionRegistry): SessionReader = registry

    @Provides fun cookies(registry: SessionRegistry): SessionCookieStore = registry
}
