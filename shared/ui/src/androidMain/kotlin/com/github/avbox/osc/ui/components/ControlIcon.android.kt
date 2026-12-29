package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.ic_check
import com.github.avbox.shared.ui.resources.ic_show_value
import com.github.avbox.shared.ui.resources.ic_hide_value
import com.itos.coui.icons.CouiIcons
import org.jetbrains.compose.resources.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter

@Composable
internal actual fun controlPainter(icon: ControlIcon): Painter = when (icon) {
    ControlIcon.Search -> rememberVectorPainter(CouiIcons.Outlined.Search)
    ControlIcon.Close -> rememberVectorPainter(CouiIcons.Outlined.Close)
    ControlIcon.Check -> painterResource(Res.drawable.ic_check)
    ControlIcon.Next -> rememberVectorPainter(
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) CouiIcons.Filled.Back else CouiIcons.Filled.Next,
    )
    ControlIcon.ShowValue -> painterResource(Res.drawable.ic_show_value)
    ControlIcon.HideValue -> painterResource(Res.drawable.ic_hide_value)
}
