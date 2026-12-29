package com.github.avbox.osc.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource as androidStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.R
import com.github.avbox.osc.ui.components.CouiSettingsScreen
import com.github.avbox.osc.ui.settings.SettingsLinks
import com.github.avbox.osc.util.DefaultConfig
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CouiAboutPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    CouiAboutScreen(
        versionName = remember(context) { DefaultConfig.appVersionName(context).orEmpty() },
        onOpenLink = rememberSettingsLinkOpener(),
        onNavigateBack = onNavigateBack,
    )
}

@Composable
internal fun CouiAboutScreen(
    versionName: String,
    onOpenLink: (String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    CouiSettingsScreen(title = stringResource(Res.string.settings_about), onNavigateBack = onNavigateBack) {
        Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 600.dp).fillMaxWidth()) {
            Group {
                AppIdentity(versionName)
                Divider()
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_github,
                    title = stringResource(Res.string.settings_github),
                    summary = SettingsLinks.GITHUB_NAME,
                    first = true,
                    last = true,
                    onClick = { onOpenLink(SettingsLinks.GITHUB_REPO) },
                )
            }
            Group {
                AboutNotice(
                    title = stringResource(Res.string.settings_about_project),
                    text = aboutForkNotice(CouiTheme.colorScheme.accentOnSurface) {
                        onOpenLink(SettingsLinks.UPSTREAM_REPO)
                    },
                )
                Divider()
                val disclaimer = stringResource(Res.string.settings_about_disclaimer)
                AboutNotice(
                    title = stringResource(Res.string.settings_about_credits),
                    text = AnnotatedString(disclaimer.substringBefore(ParagraphBreak)),
                )
                val credits = disclaimer.substringAfter(ParagraphBreak, "")
                if (credits.isNotBlank()) AboutCredits(credits)
            }
        }
    }
}

@Composable
private fun AppIdentity(versionName: String) {
    val colors = CouiTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(colors.accent.copy(alpha = 0.10f), colors.accent.copy(alpha = 0f))))
            .padding(horizontal = CouiPageDefaults.rowPadding, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AVBoxLogo(painterResource(R.drawable.ic_launcher_foreground), 72.dp)
        Column(Modifier.weight(1f)) {
            BasicText(
                modifier = Modifier.fillMaxWidth().semantics { heading() },
                text = androidStringResource(R.string.app_name),
                style = rememberCouiTextStyle(CouiTextKind.TopBar).copy(
                    fontSize = 23.sp, lineHeight = 29.sp, color = colors.onSurface,
                ),
            )
            CouiText(
                modifier = Modifier.padding(top = 2.dp),
                text = stringResource(Res.string.settings_app_tagline),
                kind = CouiTextKind.ItemSummary,
                color = colors.onSurfaceVariant,
            )
            if (versionName.isNotBlank()) {
                CouiText(
                    modifier = Modifier.padding(top = 8.dp)
                        .background(colors.accent.copy(alpha = 0.10f), CouiShape(7.dp, 3f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    text = stringResource(Res.string.settings_about_version, versionName),
                    kind = CouiTextKind.GroupTitle,
                    color = colors.accentOnSurface,
                )
            }
        }
    }
}

@Composable
private fun AboutNotice(title: String, text: AnnotatedString) {
    val colors = CouiPageDefaults.themeColors()
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = CouiPageDefaults.rowPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            text = title,
            style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                color = colors.title, fontWeight = FontWeight.SemiBold,
            ),
        )
        SelectionContainer {
            BasicText(
                modifier = Modifier.fillMaxWidth(),
                text = text,
                style = rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(
                    color = colors.title,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    textAlign = TextAlign.Start,
                    textIndent = TextIndent(firstLine = 2.em),
                ),
            )
        }
    }
}

@Composable
private fun AboutCredits(credits: String) {
    val colors = CouiPageDefaults.themeColors()
    SelectionContainer {
        Column(
            modifier = Modifier.fillMaxWidth().background(colors.title.copy(alpha = 0.035f))
                .padding(horizontal = CouiPageDefaults.rowPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            CouiText(
                text = credits.substringBefore('\n'),
                kind = CouiTextKind.GroupTitle,
                color = colors.title,
            )
            val sources = credits.substringAfter('\n', "")
            if (sources.isNotBlank()) {
                BasicText(
                    modifier = Modifier.fillMaxWidth(),
                    text = sources,
                    style = rememberCouiTextStyle(CouiTextKind.GroupFooter).copy(color = colors.summary, lineHeight = 19.sp),
                )
            }
        }
    }
}

private const val ParagraphBreak = "\n\n"
