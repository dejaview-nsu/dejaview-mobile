package ru.dejaview.search.text.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SearchLoadingScreen
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchtext.R
import ru.dejaview.search.text.domain.MAX_QUERY_LENGTH
import ru.dejaview.search.text.domain.MIN_QUERY_LENGTH
import ru.dejaview.core.ui.R as CoreR

private const val DESCRIPTION_LINES = 6

@Composable
internal fun TextSearchScreen(
    state: TextSearchState,
    onAction: (TextSearchAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.status == SearchStatus.Loading) {
        SearchLoadingScreen(onCancel = { onAction(TextSearchAction.Cancel) }, modifier = modifier.imePadding())
        return
    }
    if (state.status == SearchStatus.Offline || state.status == SearchStatus.Failed || state.status is SearchStatus.RateLimited) {
        TextSearchFailure(state, retry = { onAction(TextSearchAction.Submit) }, onBack, modifier)
        return
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        keyboard?.hide()
        onAction(TextSearchAction.Submit)
    }
    Column(modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = DejaViewSpacing.large),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
        ) {
            SearchHeading(onBack)
            DescriptionField(state, onValueChange = { onAction(TextSearchAction.Edit(it)) })
            DescriptionHints { hint ->
                val prefix =
                    state.query
                        .trimEnd()
                        .takeIf(String::isNotEmpty)
                        ?.plus(" ") ?: ""
                onAction(TextSearchAction.Edit(prefix + hint + " "))
            }
        }
        Text(
            stringResource(R.string.text_search_guest_hint),
            Modifier.fillMaxWidth(),
            color = DejaViewColors.mutedText,
            style = DejaViewType.caption,
            textAlign = TextAlign.Center,
        )
        PrimaryButton(
            text = stringResource(R.string.text_search_submit),
            onClick = submit,
            modifier = Modifier.fillMaxWidth().padding(vertical = DejaViewSpacing.small),
            enabled = state.canSubmit,
            icon = painterResource(CoreR.drawable.dv_find),
        )
    }
}

@Composable
private fun SearchHeading(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.text_search_back), stringResource(R.string.text_search_back))
        }
        Text(stringResource(R.string.text_search_title), style = DejaViewType.title)
    }
    Text(
        text = stringResource(R.string.text_search_heading),
        modifier = Modifier.semantics { heading() },
        style = DejaViewType.heading,
    )
    Text(
        text = stringResource(R.string.text_search_explanation),
        style = DejaViewType.body,
        color = DejaViewColors.secondaryText,
    )
}

@Composable
private fun DescriptionField(
    state: TextSearchState,
    onValueChange: (String) -> Unit,
) {
    val description = stringResource(R.string.text_search_description)
    OutlinedTextField(
        value = state.query,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 196.dp).semantics { contentDescription = description },
        textStyle = DejaViewType.body,
        placeholder = { Text(stringResource(R.string.text_search_example), style = DejaViewType.body) },
        isError = state.characterCount > MAX_QUERY_LENGTH,
        minLines = DESCRIPTION_LINES,
        maxLines = DESCRIPTION_LINES,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = DejaViewShapes.field,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DejaViewColors.surface,
                unfocusedContainerColor = DejaViewColors.surface,
                focusedBorderColor = DejaViewColors.accent,
                unfocusedBorderColor = DejaViewColors.accent,
            ),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
        Text(
            stringResource(R.string.text_search_range, MIN_QUERY_LENGTH, MAX_QUERY_LENGTH),
            Modifier.weight(1f),
            color = DejaViewColors.mutedText,
            style = DejaViewType.caption,
        )
        Text(
            stringResource(R.string.text_search_count, state.characterCount, MAX_QUERY_LENGTH),
            color = DejaViewColors.mutedText,
            style = DejaViewType.caption,
        )
    }
}

@Composable
private fun TextSearchFailure(
    state: TextSearchState,
    retry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val header = stringResource(R.string.text_search_title)
    when (state.status) {
        SearchStatus.Editing, SearchStatus.Loading -> Unit
        SearchStatus.Offline -> SearchStatusPage(FeedbackKind.Offline, header, retry, onBack, modifier)
        SearchStatus.Failed -> SearchStatusPage(FeedbackKind.Error, header, retry, onBack, modifier)
        is SearchStatus.RateLimited ->
            SearchStatusPage(
                FeedbackKind.Error,
                header,
                retry,
                onBack,
                modifier,
                primaryEnabled = state.canSubmit,
                title = stringResource(R.string.text_search_rate_limit),
                message =
                    state.retryInSeconds.takeIf { it > 0 }?.let { stringResource(R.string.text_search_retry_after, it) }
                        ?: stringResource(R.string.text_search_retry_later),
            )
    }
}
