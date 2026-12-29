package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.ui.components.CouiBackButton
import com.github.avbox.osc.ui.components.CouiBarIconButton
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.shared.ui.resources.ic_arrow_left
import com.github.avbox.shared.ui.resources.settings_config_manage
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.ConfigManageActivity
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.segmentbutton.SegmentedControl
import com.github.avbox.osc.ui.components.CouiThemeSwitch
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_live
import com.github.avbox.shared.ui.resources.common_tmdb
import com.github.avbox.shared.ui.resources.common_vod

@Composable
fun ConfigManageScreenHost(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val vm: ConfigManageViewModel = viewModel(factory = ConfigManageViewModel.defaultFactory())

    val vodItems by vm.vodItems.collectAsState()
    val liveItems by vm.liveItems.collectAsState()
    val activeUrl by vm.activeUrl.collectAsState()
    val liveActiveUrl by vm.liveActiveUrl.collectAsState()
    val liveFollow by vm.liveFollow.collectAsState()
    val disabledUrls by vm.disabledUrls.collectAsState()
    val selected by vm.selected.collectAsState()
    val manageMode by vm.manageMode.collectAsState()
    val editTarget by vm.editTarget.collectAsState()
    val pendingSwitch by vm.pendingSwitch.collectAsState()
    val toastEvent by vm.toastEvent.collectAsState()
    val tmdbState by vm.tmdbState().collectAsState()
    val tmdbTesting by vm.tmdbTesting().collectAsState()

    ConfigManageScreen(
        state = ConfigManageUiState(
            vodItems = vodItems,
            liveItems = liveItems,
            activeUrl = activeUrl,
            liveActiveUrl = liveActiveUrl,
            liveFollow = liveFollow,
            disabledUrls = disabledUrls,
            selected = selected,
            manageMode = manageMode,
            editTarget = editTarget,
            pendingSwitch = pendingSwitch,
            toastEvent = toastEvent,
            tmdb = tmdbState,
            tmdbTesting = tmdbTesting,
            liveApiLineMode = vm.isLiveApiLineMode,
        ),
        actions = ConfigManageUiActions(
            clearToast = { vm.clearToast() },
            cancelPendingSwitch = { vm.cancelPendingSwitch() },
            openEdit = { vm.openEdit(it) },
            closeEdit = { vm.closeEdit() },
            onModeChanged = { vm.onModeChanged() },
            exitManageMode = { vm.exitManageMode() },
            toggleSelected = { vm.toggleSelected(it) },
            longPressSelect = { vm.longPressSelect(it) },
            requestSwitch = { item, vod -> vm.requestSwitch(item, vod) },
            enableAndSwitch = { vm.enableAndSwitch() },
            followLiveNow = { vm.followLiveNow() },
            deleteSelected = { vm.deleteSelected(it) },
            commitAdd = { vod, name, url -> vm.commitAdd(vod, name, url) },
            commitEdit = { vod, target, name, url -> vm.commitEdit(vod, target, name, url) },
            tmdb = remember(vm) { vm.tmdbActions() },
            pickLocalFile = { onPicked ->
                (context as? ConfigManageActivity)?.launchLocalConfig { pickedName, pickedApi ->
                    onPicked(pickedName, pickedApi)
                }
            },
        ),
        onNavigateBack = onNavigateBack,
        topBarScaffold = { _, navigation, actions, content ->
            CouiCollapsingListScaffold(
                title = stringResource(Res.string.settings_config_manage),
                navigationIcon = navigation,
                actions = actions,
            ) { topPad -> content(topPad, 0.dp) }
        },
        topBarIconButton = { iconRes, description, onClick ->
            if (iconRes == Res.drawable.ic_arrow_left) {
                CouiBackButton(onClick, description = description)
            } else CouiBarIconButton(onClick = onClick) {
                CouiIcon(
                    painter = painterResource(iconRes),
                    contentDescription = description,
                    tint = CouiTheme.colorScheme.onSurface,
                )
            }
        },
        modeSelector = { modifier, selected, showLive, onSelected ->
            val modes = buildList {
                add(com.github.avbox.osc.ui.page.ConfigMode.Vod)
                add(com.github.avbox.osc.ui.page.ConfigMode.Tmdb)
                if (showLive) add(com.github.avbox.osc.ui.page.ConfigMode.Live)
            }
            val labels = buildList {
                add(stringResource(Res.string.common_vod))
                add(stringResource(Res.string.common_tmdb))
                if (showLive) add(stringResource(Res.string.common_live))
            }
            SegmentedControl(
                modifier = modifier,
                labels = labels,
                selectedIndex = modes.indexOf(selected).coerceAtLeast(0),
                onSelected = { index -> modes.getOrNull(index)?.let(onSelected) },
            )
        },
        tmdbContent = { tmdb, actions, testing -> CouiTmdbPage(tmdb, actions, testing) },
        sourceSwitch = { checked, onCheckedChange ->
            CouiThemeSwitch(checked = checked, onCheckedChange = onCheckedChange)
        },
    )
}
