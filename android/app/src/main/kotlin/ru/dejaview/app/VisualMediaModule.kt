package ru.dejaview.app

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.dejaview.media.VisualDraftStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object VisualMediaModule {
    @Provides
    @Singleton
    fun drafts(
        @ApplicationContext context: Context,
    ) = VisualDraftStore(context)
}
