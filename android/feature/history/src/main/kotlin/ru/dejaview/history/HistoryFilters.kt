package ru.dejaview.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.label
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.history.R
import ru.dejaview.model.SearchMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoryFilters(
    selected: SearchMode?,
    onSelect: (SearchMode?) -> Unit,
) {
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (mode in listOf(null) + SearchMode.entries) {
            val active = mode == selected
            Text(
                stringResource(
                    if (mode ==
                        null
                    ) {
                        R.string.history_all
                    } else if (mode == SearchMode.IMAGE) {
                        R.string.history_frame
                    } else {
                        mode.label
                    },
                ),
                Modifier
                    .clip(DejaViewShapes.pill)
                    .background(if (active) DejaViewColors.accent else DejaViewColors.surface)
                    .border(1.dp, if (active) DejaViewColors.accent else DejaViewColors.border, DejaViewShapes.pill)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(mode) })
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                color = if (active) DejaViewColors.onAccent else DejaViewColors.secondaryText,
                style = DejaViewType.bodySmallMedium,
            )
        }
    }
}
