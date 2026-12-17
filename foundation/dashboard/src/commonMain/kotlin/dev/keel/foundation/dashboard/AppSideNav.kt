package dev.keel.foundation.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keel.foundation.designsystem.component.KeelSideNav
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * The app's side bar on large screens, with the same destinations as the top bar: they come
 * from home's `nav`. [selected] is the position of the chosen destination (Inicio is 0); null if
 * none (your profile, [profileSelected]).
 */
@Composable
fun AppSideNav(
    selected: Int?,
    onSelect: (index: Int, item: HubNavItemModel) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    extended: Boolean = false,
    profileSelected: Boolean = false,
    viewModel: AppNavViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeelSideNav(
        items = state.nav,
        selectedId = selected?.let { state.nav.getOrNull(it)?.id },
        userName = state.userName,
        onSelect = { item -> onSelect(state.nav.indexOf(item), item) },
        onProfileClick = onProfileClick,
        modifier = modifier,
        extended = extended,
        profileSelected = profileSelected,
        profileNews = state.profileNews,
    )
}
