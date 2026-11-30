package ru.dejaview.image.data

import android.net.Uri
import ru.dejaview.image.domain.ImageDrafts
import ru.dejaview.media.VisualDraftStore
import ru.dejaview.media.VisualMediaKind
import javax.inject.Inject

internal class ImageDraftStore
    @Inject
    constructor(
        private val store: VisualDraftStore,
    ) : ImageDrafts {
        override suspend fun import(reference: String) = store.importDocument(Uri.parse(reference), VisualMediaKind.IMAGE)

        fun previewUri(id: String) = store.previewUri(id)

        fun open(id: String) = store.open(id)

        override suspend fun metadata(id: String) = store.metadata(id)

        override suspend fun release(id: String) = store.release(id)

        override fun discard(id: String) = store.discard(id)
    }
