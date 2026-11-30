package ru.dejaview.app

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.core.ui.R as CoreR

internal enum class HomeTab { SEARCH, LIBRARY, PROFILE }

@Composable
internal fun SearchHomeBar(
    selectedTab: HomeTab,
    onSearch: () -> Unit,
    onLibrary: () -> Unit,
    onProfile: () -> Unit,
) {
    NavigationBar(containerColor = DejaViewColors.navigation) {
        val colors =
            NavigationBarItemDefaults.colors(
                selectedIconColor = DejaViewColors.accent,
                selectedTextColor = DejaViewColors.text,
                indicatorColor = DejaViewColors.accentTint,
                unselectedIconColor = DejaViewColors.secondaryText,
                unselectedTextColor = DejaViewColors.secondaryText,
            )
        NavigationBarItem(
            selected = selectedTab == HomeTab.SEARCH,
            onClick = onSearch,
            icon = { Icon(painterResource(CoreR.drawable.dv_find), null) },
            label = { SearchBarLabel(R.string.search_tab) },
            colors = colors,
        )
        NavigationBarItem(
            selected = selectedTab == HomeTab.LIBRARY,
            onClick = onLibrary,
            icon = { Icon(painterResource(R.drawable.search_bookmark), null) },
            label = { SearchBarLabel(R.string.search_library_tab) },
            colors = colors,
        )
        NavigationBarItem(
            selected = selectedTab == HomeTab.PROFILE,
            onClick = onProfile,
            icon = { Icon(painterResource(R.drawable.search_profile), null) },
            label = { SearchBarLabel(R.string.profile_placeholder) },
            colors = colors,
        )
    }
}

@Composable
private fun SearchBarLabel(label: Int) {
    Text(stringResource(label), style = DejaViewType.caption, textAlign = TextAlign.Center)
}
