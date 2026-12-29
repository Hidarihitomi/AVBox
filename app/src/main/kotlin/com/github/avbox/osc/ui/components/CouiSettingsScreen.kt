package com.github.avbox.osc.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.layout.Scaffold
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar

@Composable
internal fun CouiSettingsScreen(
    title: String,
    onNavigateBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val background = CouiTheme.colorScheme.background
    val backdrop = rememberCouiBackdrop(drawSource = {
        drawRect(background)
        drawContent()
    })
    val listState = rememberScrollState()
    val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
    val density = LocalDensity.current
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                windowInsets = couiTopBarInsets(),
                scrollBehavior = behavior,
                backdrop = backdrop,
                expandedHeight = CouiCollapsingAppBarDefaults.titleHeight,
                useCouiBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                title = {
                    BasicText(
                        text = title,
                        style = LocalCouiTextStyle.current,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    CompositionLocalProvider(LocalCouiBarCapsuleBackdrop provides backdrop) {
                        CouiBackButton(onNavigateBack)
                    }
                },
            )
        },
    ) { insets ->
        val padding = remember(behavior.state, insets, density) { behavior.state.contentPadding(insets, density) }
        Column(
            modifier = Modifier.fillMaxSize().couiBackdrop(backdrop).couiVerticalScroll(listState)
                .padding(padding).consumeWindowInsets(insets),
        ) {
            content()
            Spacer(Modifier.height(36.dp))
        }
    }
}
