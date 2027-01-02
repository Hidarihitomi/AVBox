package com.github.avbox.osc.ui.theme

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source contracts complement AccentContrastTest's real color-function regression. */
class AccentWiringContractTest {
    @Test
    fun sharedSwitchAndProgressUseTheResolvedAccentPair() {
        val settings = shared("jvmSharedMain", "components/SettingsGroup.kt")
        assertTrue(settings.contains("val accent = controlAccent()"))
        assertTrue(settings.contains("checkedTrackColor = accent.color"))
        assertTrue(settings.contains("checkedThumbColor = accent.contentColor"))
        assertFalse(settings.contains("LocalThemeAccent"))
        assertFalse(settings.contains("uncheckedTrackColor ="))
        assertFalse(settings.contains("uncheckedThumbColor ="))
        val follow = shared("jvmSharedMain", "page/FollowRow.kt")
        assertTrue(follow.contains("val barColor = controlAccent().color"))
        assertTrue(follow.substringAfter("text = progressText").contains("color = barColor"))
        assertFalse(follow.contains("LocalGlobalColorScheme"))
    }

    @Test
    fun nativeCapsuleBridgesTheSameAnimatedColorAndStyleToBothTextFamilies() {
        val capsule = shared("androidMain", "components/CouiCapsuleButton.android.kt")
        assertTrue(capsule.contains("val enabledProgress = selectionProgress(enabled)"))
        assertTrue(capsule.contains("val contentColor = lerp(colors.disabledContent, colors.content, enabledProgress)"))
        assertTrue(capsule.contains("LocalCouiContentColor provides contentColor"))
        assertTrue(capsule.contains("LocalContentColor provides contentColor"))
        assertTrue(capsule.contains("LocalCouiTextStyle provides textStyle"))
        assertTrue(capsule.contains("LocalTextStyle provides textStyle"))
        assertTrue(capsule.contains("CouiButtonStyle.Primary -> CouiButtonDefaults.primaryColors(dark)"))
        assertFalse(capsule.contains("CouiTheme.colorScheme.onAccent"))
    }

    @Test
    fun navigationAndOrdinaryLabelsDoNotFallBackToHardCodedOrPosterColors() {
        val nav = shared("jvmSharedMain", "navbar/FloatingNavBar.kt")
        assertTrue(nav.contains("val accentColor = controlAccent().color"))
        assertFalse(nav.contains("LocalThemeAccent"))
        assertTrue(nav.substringAfter("val iconColor = if (selected)").contains("controlAccent().color"))
        val tabs = shared("androidMain", "page/HomeCategoryTabs.android.kt")
        assertTrue(tabs.contains("val labelColor = CouiTheme.colorScheme.onSurface"))
        assertFalse(tabs.contains("Color.White"))
        assertFalse(tabs.contains("Color.Black"))
        val hero = shared("jvmSharedMain", "DetailHero.kt")
        assertTrue(hero.contains("val playForeground = MaterialTheme.colorScheme.onSurface"))
        val filter = shared("jvmSharedMain", "components/FilterSheet.kt")
        assertTrue(filter.contains("Text(stringResource(Res.string.filter_clear))"))
        assertTrue(filter.contains("Text(stringResource(Res.string.common_confirm))"))
    }

    @Test
    fun desktopPosterBoundaryRecomputesAccentForItsTargetModeAndUsesSharedControlsTheme() {
        val detail = source("desktop/src/main/kotlin/com/github/avbox/desktop/DesktopDetailPage.kt")
        assertTrue(detail.contains("resolveThemeAccent(themeConfig, darkTheme)"))
        assertTrue(detail.contains("defaultControlAccent(darkTheme)"))
        assertTrue(detail.contains("LocalThemeAccent provides themeAccent"))
        assertTrue(detail.contains("LocalDefaultControlAccent provides presetAccent"))
        assertTrue(detail.contains("LocalContentColor provides colorScheme.onSurface"))
        assertTrue(detail.contains("SharedControlsTheme(colorScheme)"))
        assertTrue(detail.contains("customScheme(argb, darkTheme, DefaultPaletteStyle)"))
        assertFalse(detail.contains("MaterialTheme(colorScheme = colorScheme)"))
    }

    private fun shared(sourceSet: String, relative: String): String =
        source("shared/ui/src/$sourceSet/kotlin/com/github/avbox/osc/ui/$relative")

    private fun source(relative: String): String {
        val root = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
            .firstOrNull { File(it, "shared/ui/src/jvmSharedMain").isDirectory }
            ?: error("Cannot find AVBox source root from ${System.getProperty("user.dir")}")
        return File(root, relative).readText()
    }
}
