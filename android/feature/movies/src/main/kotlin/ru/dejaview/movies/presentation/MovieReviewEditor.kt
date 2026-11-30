package ru.dejaview.movies.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalDensity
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

@Composable
private fun ReviewField(
    label: Int,
    value: String,
    onChange: (String) -> Unit,
    multiline: Boolean,
) {
    val description = stringResource(label)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        OutlinedTextField(
            value,
            onChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(
                        min = if (multiline) 280.dp else 52.dp,
                    ).semantics { contentDescription = description },
            singleLine = !multiline,
            textStyle = DejaViewType.body,
            shape = DejaViewShapes.field,
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DejaViewColors.surface,
                    unfocusedContainerColor = DejaViewColors.surface,
                    focusedBorderColor = DejaViewColors.accent,
                    unfocusedBorderColor = DejaViewColors.border,
                ),
        )
    }
}

@Composable
private fun FieldLabel(label: Int) {
    Text(stringResource(label), color = DejaViewColors.secondaryText, style = DejaViewType.bodySmall)
}

@Composable
private fun ReviewLength(length: Int) {
    val missing = MIN_REVIEW_LENGTH - length
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.movie_review_length),
            Modifier.weight(1f),
            style = DejaViewType.caption,
            color = DejaViewColors.mutedText,
        )
        val remaining =
            when {
                missing > 0 -> pluralStringResource(R.plurals.movie_review_remaining, missing, missing)
                else -> stringResource(R.string.movie_review_length_value, length, MAX_REVIEW_LENGTH)
            }
        Text(
            remaining,
            style = DejaViewType.caption,
            color =
                if (length >
                    MAX_REVIEW_LENGTH
                ) {
                    DejaViewColors.error
                } else {
                    DejaViewColors.accent
                },
        )
    }
}

@Composable
private fun VerdictOptions(
    selected: ReviewVerdict,
    onSelect: (ReviewVerdict) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val scale = LocalDensity.current.fontScale
        val columns = if (maxWidth < 300.dp || scale > 1.35f) 1 else 3
        val width = (maxWidth - 8.dp * (columns - 1)) / columns
        FlowRow(
            maxItemsInEachRow = columns,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReviewVerdict.entries.forEach { verdict ->
                val active = verdict == selected
                Surface(
                    modifier =
                        Modifier
                            .width(
                                width,
                            ).heightIn(min = 72.dp)
                            .selectable(active, role = Role.RadioButton) { onSelect(verdict) },
                    shape = RoundedCornerShape(16.dp),
                    color =
                        if (active) {
                            verdict.tint.copy(alpha = 0.14f).compositeOver(DejaViewColors.navigation)
                        } else {
                            DejaViewColors.navigation
                        },
                    border = BorderStroke(1.dp, if (active) verdict.tint else DejaViewColors.border),
                ) {
                    Column(
                        Modifier.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val tint = if (active) verdict.tint else DejaViewColors.secondaryText
                        if (verdict == ReviewVerdict.NEUTRAL) {
                            Icon(painterResource(R.drawable.movie_neutral), null, Modifier.size(22.dp), tint = tint)
                        } else {
                            Icon(
                                painterResource(R.drawable.movie_thumb),
                                null,
                                Modifier.size(22.dp).rotate(
                                    if (verdict ==
                                        ReviewVerdict.POSITIVE
                                    ) {
                                        0f
                                    } else {
                                        180f
                                    },
                                ),
                                tint = tint,
                            )
                        }
                        Text(stringResource(verdict.label), color = tint, style = DejaViewType.caption, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
