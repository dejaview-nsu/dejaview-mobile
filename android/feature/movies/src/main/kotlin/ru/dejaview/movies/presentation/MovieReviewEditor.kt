package ru.dejaview.movies.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.ReviewVerdict

@Composable
internal fun MovieReviewEditor(
    title: String,
    initial: MovieReview?,
    canPublish: Boolean,
    onSignIn: (() -> Unit)?,
    onBack: () -> Unit,
    onPublish: (ReviewDraft) -> Unit,
) {
    var verdict by rememberSaveable(initial?.id) { mutableStateOf(initial?.verdict ?: ReviewVerdict.NEUTRAL) }
    var headline by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var body by rememberSaveable(initial?.id) { mutableStateOf(initial?.body.orEmpty()) }
    val draft = ReviewDraft(verdict, headline, body)
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        MovieTopBar(onBack, title = stringResource(R.string.movie_review_editor_title, title), close = true)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(R.string.movie_review_verdict)
                VerdictOptions(verdict) { verdict = it }
            }
            ReviewField(R.string.movie_review_headline, headline, { headline = it }, multiline = false)
            Column {
                ReviewField(R.string.movie_review_body, body, { body = it }, multiline = true)
                ReviewLength(draft.length)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val caption = if (canPublish || onSignIn != null) R.string.movie_review_public_note else R.string.movie_review_unavailable
            Text(stringResource(caption), style = DejaViewType.caption, color = DejaViewColors.mutedText, textAlign = TextAlign.Center)
            PrimaryButton(
                stringResource(if (onSignIn == null) R.string.movie_review_publish else R.string.movie_detail_login),
                onSignIn ?: { onPublish(draft) },
                Modifier.fillMaxWidth(),
                enabled = onSignIn != null || (canPublish && draft.valid),
            )
        }
    }
}
