package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource as androidStringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.ui.ConfigManageActivity
import com.github.avbox.osc.ui.PageRoute
import com.github.avbox.osc.ui.platform.DohOptions
import com.github.avbox.osc.ui.platform.PlatformNavigator
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.settings.SettingsLinks
import com.github.avbox.osc.util.DefaultConfig
import com.github.avbox.osc.util.HistoryHelper
import com.github.avbox.osc.util.SpiderStorageNotice
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_off
import com.github.avbox.shared.ui.resources.settings_history_limit_unlimited
import com.github.avbox.shared.ui.resources.settings_history_limit_value
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsPageHost(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val vm: SettingsViewModel = viewModel()
    val state by vm.state
    val searchSettings by vm.searchSettings.collectAsStateWithLifecycle()
    val ui by vm.uiSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val versionName = remember { DefaultConfig.appVersionName(context) ?: "" }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshState()
        vm.refreshCacheSizeIfStale()
    }

    val offLabel = stringResource(Res.string.common_off)
    val dohOptions = remember(offLabel) {
        DohOptions.provider().mapIndexed { index, name -> if (index == 0) offLabel else name }
    }
    val openLink = rememberSettingsLinkOpener()
    val historyLimitOptions = listOf(0, 1, 2).map {
        val limit = HistoryHelper.getHisNum(it)
        if (limit == Int.MAX_VALUE) {
            stringResource(Res.string.settings_history_limit_unlimited)
        } else {
            stringResource(Res.string.settings_history_limit_value, limit)
        }
    }
    val historyIndex = searchSettings.historyNumIndex.coerceIn(0, historyLimitOptions.lastIndex)
    val historyLimitLabel = historyLimitOptions[historyIndex]

    CouiSettingsPage(
        ui = SettingsPageUi(
            versionName = versionName,
            appIcon = painterResource(R.drawable.ic_launcher_foreground),
            cacheSizeText = state.cacheSizeText,
            defaultLoadLive = ui.defaultLoadLive,
            historyLimitLabel = historyLimitLabel,
            historyLimitOptions = historyLimitOptions,
            historyNumIndex = historyIndex,
            dohOptions = dohOptions,
            dohIndex = ui.dohIndex,
        ),
        actions = SettingsPageActions(
            openConfigManage = { ConfigManageActivity.start(context) },
            openTheme = { PageRoute.THEME_SETTINGS.start(context) },
            openPlaySettings = { PageRoute.PLAY_SETTINGS.start(context) },
            openPreference = { PageRoute.PREFERENCE_SETTINGS.start(context) },
            openGithub = { openLink(SettingsLinks.GITHUB_REPO) },
            setDefaultLoadLive = vm.uiActions.setDefaultLoadLive,
            setHistoryLimit = vm::setHistoryNumIndex,
            setDohIndex = vm.uiActions.setDohIndex,
            clearCache = { onCleared -> vm.clearCache(onCleared) },
        ),
        onOpenAbout = { PageRoute.ABOUT.start(context) },
        contentPadding = contentPadding,
    )
}

@Composable
internal fun rememberSettingsLinkOpener(): (String) -> Unit {
    val noAppForLink = androidStringResource(R.string.toast_no_app_for_link)
    return remember(noAppForLink) {
        { url ->
            SpiderStorageNotice.suppress()
            if (!PlatformNavigator.openUrl(url)) PlatformToast.show(noAppForLink)
        }
    }
}
