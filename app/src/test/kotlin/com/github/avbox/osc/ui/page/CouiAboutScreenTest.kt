package com.github.avbox.osc.ui.page

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.R
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.osc.ui.platform.PlatformNavigator
import com.github.avbox.osc.ui.settings.SettingsLinks
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class CouiAboutScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    @Config(sdk = [31], qualifiers = "zh-rCN-w320dp-h480dp-port-mdpi")
    fun smallScreenShowsFullNoticesAndOpensEachRepositoryInLightMode() = checkAbout(dark = false)

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h480dp-port-mdpi")
    fun englishNoticesAndRepositoryActionsWorkInDarkMode() = checkAbout(dark = true)

    @Test
    @Config(sdk = [33], qualifiers = "zh-rTW-w640dp-h320dp-land-mdpi")
    fun landscapeNoticesAndRepositoryActionsWorkInTraditionalChinese() = checkAbout(dark = true)

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h480dp-port-mdpi")
    fun largeTextFitsTheIdentityAndAllSourceLines() {
        lateinit var version: String
        lateinit var tagline: String
        lateinit var sources: String
        lateinit var title: String
        val release = "1.4.0-preview"
        rule.setContent {
            version = stringResource(Res.string.settings_about_version, release)
            tagline = stringResource(Res.string.settings_app_tagline)
            sources = stringResource(Res.string.settings_about_disclaimer).substringAfter("\n\n").substringAfter('\n')
            title = stringResource(Res.string.settings_about_credits)
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.6f)) {
                CouiTheme(darkTheme = false) {
                    CouiAboutScreen(release, {}, {})
                }
            }
        }
        listOf(tagline, version, title, sources).forEach { label ->
            val layout = rule.onNodeWithText(label).performScrollTo().assertIsDisplayed().layout()
            assertFalse(
                "Overflow for '$label': size=${layout.size}, lines=${layout.lineCount}, " +
                    "width=${layout.didOverflowWidth}, height=${layout.didOverflowHeight}",
                layout.hasVisualOverflow,
            )
            assertEquals(label.length, layout.getLineEnd(layout.lineCount - 1))
        }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
        return results.single()
    }

    private fun checkAbout(dark: Boolean) {
        val links = mutableListOf<String>()
        var backs = 0
        val version = "2.8.1-beta"
        lateinit var versionText: String
        lateinit var github: String
        lateinit var upstream: String
        lateinit var notice: String
        lateinit var disclaimer: String
        lateinit var back: String
        rule.setContent {
            versionText = stringResource(Res.string.settings_about_version, version)
            github = stringResource(Res.string.settings_github)
            upstream = stringResource(Res.string.settings_upstream_repo)
            notice = stringResource(Res.string.settings_about_fork, SettingsLinks.UPSTREAM_NAME)
            disclaimer = stringResource(Res.string.settings_about_disclaimer)
            back = stringResource(Res.string.common_back)
            CouiTheme(darkTheme = dark) {
                CouiWindowBackdropHost(overlay = {}) {
                    CouiAboutScreen(
                        versionName = version,
                        onOpenLink = { links.add(it) },
                        onNavigateBack = { backs++ },
                    )
                }
            }
        }
        rule.onNodeWithText(versionText).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(github).performScrollTo().assertHasClickAction().performTouchInput { click() }
        rule.onNodeWithText(upstream).assertDoesNotExist()
        val project = rule.onNodeWithText(notice).performScrollTo().assertIsDisplayed()
        val text = project.fetchSemanticsNode().config[SemanticsProperties.Text].single()
        val style = project.layout().layoutInput.style
        assertEquals(2.em, style.textIndent?.firstLine)
        assertEquals(14.sp, style.fontSize)
        assertEquals(23.sp, style.lineHeight)
        val link = text.getLinkAnnotations(0, text.length).single()
        assertEquals(SettingsLinks.UPSTREAM_NAME, text.text.substring(link.start, link.end))
        assertEquals(SettingsLinks.UPSTREAM_REPO, (link.item as LinkAnnotation.Url).url)
        project.performFirstLinkClick()
        val (statement, credits) = disclaimer.split("\n\n", limit = 2)
        val (label, sources) = credits.split("\n", limit = 2)
        val body = rule.onNodeWithText(statement).performScrollTo().assertIsDisplayed()
        assertEquals(style.textIndent, body.layout().layoutInput.style.textIndent)
        rule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        val linksLayout = rule.onNodeWithText(sources).performScrollTo().assertIsDisplayed().layout()
        assertFalse(linksLayout.hasVisualOverflow)
        assertFalse(linksLayout.layoutInput.style.textIndent?.firstLine == 2.em)
        rule.onNodeWithContentDescription(back).assertIsDisplayed().performTouchInput { click() }
        rule.runOnIdle {
            assertEquals(listOf(SettingsLinks.GITHUB_REPO, SettingsLinks.UPSTREAM_REPO), links)
            assertEquals(1, backs)
        }
    }

    @Test
    fun inlineLinkOpensTheUpstreamUrlThroughAndroid() {
        val app = rule.activity.application
        PlatformNavigator.install(app)
        lateinit var notice: String
        rule.setContent {
            notice = stringResource(Res.string.settings_about_fork, SettingsLinks.UPSTREAM_NAME)
            CouiTheme(darkTheme = false) {
                CouiAboutScreen("", rememberSettingsLinkOpener(), {})
            }
        }
        rule.onNodeWithText(notice).performScrollTo().performFirstLinkClick()
        rule.runOnIdle {
            val intent = requireNotNull(shadowOf(app).nextStartedActivity)
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals(SettingsLinks.UPSTREAM_REPO, intent.dataString)
        }
    }

    @Test
    fun missingVersionHidesTheVersionLabel() {
        lateinit var versionPrefix: String
        rule.setContent {
            versionPrefix = stringResource(Res.string.settings_about_version, "")
            CouiTheme(darkTheme = false) {
                CouiAboutScreen(versionName = "", onOpenLink = {}, onNavigateBack = {})
            }
        }
        rule.onNodeWithText(versionPrefix, substring = true).assertDoesNotExist()
    }

    @Test
    fun settingsHeaderAndAboutRowOpenAboutWithoutAGitHubShortcut() {
        var visits = 0
        lateinit var about: String
        lateinit var github: String
        val actions = SettingsPageActions(
            openConfigManage = {},
            openTheme = {},
            openPlaySettings = {},
            openPreference = {},
            openGithub = { error("GitHub is available only on the About screen") },
            setDefaultLoadLive = {},
            setHistoryLimit = {},
            setDohIndex = {},
            clearCache = {},
        )
        rule.setContent {
            about = stringResource(Res.string.settings_about)
            github = stringResource(Res.string.settings_github)
            CouiTheme(darkTheme = false) {
                CouiWindowBackdropHost(overlay = {}) {
                    CouiSettingsPage(
                        ui = SettingsPageUi(versionName = "1.2.3", historyLimitOptions = listOf("10"), dohOptions = listOf("Off")),
                        actions = actions,
                        onOpenAbout = { visits++ },
                    )
                }
            }
        }
        rule.onNodeWithText(rule.activity.getString(R.string.app_name)).assertIsDisplayed().performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, visits) }
        rule.onNodeWithText(about).performScrollTo().assertHasClickAction().performTouchInput { click() }
        rule.runOnIdle { assertEquals(2, visits) }
        rule.onNodeWithText(github).assertDoesNotExist()
    }
}
