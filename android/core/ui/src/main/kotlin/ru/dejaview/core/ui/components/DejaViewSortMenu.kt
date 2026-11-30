package ru.dejaview.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.R
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType

@Composable
fun <T> DejaViewSortMenu(
    sort: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSort: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label(sort),
            Modifier.weight(1f),
            color = DejaViewColors.mutedText,
            style = DejaViewType.bodySmall,
        )
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.dv_sort), textAlign = TextAlign.End, style = DejaViewType.bodySmallMedium)
        }
    }
    if (expanded) {
        DejaViewSheet(onClose = { expanded = false }) {
            Text(stringResource(R.string.dv_sort_title), style = DejaViewType.subheading)
            for (option in options) {
                if (option != options.first()) HorizontalDivider(color = DejaViewColors.elevated)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(sort == option, role = Role.RadioButton, onClick = {
                            expanded = false
                            onSort(option)
                        })
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = sort == option,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(unselectedColor = DejaViewColors.strongBorder),
                    )
                    Text(label(option), style = DejaViewType.body)
                }
            }
        }
    }
}
