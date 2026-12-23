package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.glass.GlassBackdropHost
import com.example.core.designsystem.glass.GlassBackdropState
import com.example.core.designsystem.glass.GlassCapabilities
import com.example.core.designsystem.glass.GlassMaterialResolver
import com.example.core.designsystem.glass.GlassRenderTier
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.glass.LocalGlassBackdrop
import com.example.core.designsystem.showcase.DesignSystemShowcaseScreen
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassQualityMode
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiquidGlassDesignSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `resolveTier maps Android API levels and quality modes to expected rendering tiers`() {
        val autoConfig = GlassAccessibilityConfig(qualityMode = GlassQualityMode.AUTO)
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 26, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 30, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_B_RENDER_EFFECT,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 31, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_B_RENDER_EFFECT,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 32, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_A_AGSL,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 33, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_A_AGSL,
            GlassCapabilities.resolveTier(autoConfig, apiLevel = 36, forceSoftwareFallback = false),
        )

        val balancedConfig = GlassAccessibilityConfig(qualityMode = GlassQualityMode.BALANCED)
        assertEquals(
            GlassRenderTier.TIER_B_RENDER_EFFECT,
            GlassCapabilities.resolveTier(balancedConfig, apiLevel = 35, forceSoftwareFallback = false),
        )
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(balancedConfig, apiLevel = 30, forceSoftwareFallback = false),
        )

        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(qualityMode = GlassQualityMode.REDUCED),
                apiLevel = 36,
                forceSoftwareFallback = false,
            ),
        )
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(qualityMode = GlassQualityMode.OFF),
                apiLevel = 36,
                forceSoftwareFallback = false,
            ),
        )
    }

    @Test
    fun `resolveTier enforces Tier C fallback for accessibility overrides and Robolectric`() {
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(
                    qualityMode = GlassQualityMode.HIGH,
                    reducedTransparency = true,
                ),
                apiLevel = 36,
                forceSoftwareFallback = false,
            ),
        )
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(
                    qualityMode = GlassQualityMode.HIGH,
                    enhancedContrast = true,
                ),
                apiLevel = 36,
                forceSoftwareFallback = false,
            ),
        )
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(qualityMode = GlassQualityMode.AUTO),
                apiLevel = 36,
                forceSoftwareFallback = false,
                isVirtualEmulator = true,
            ),
        )
        assertEquals(
            GlassRenderTier.TIER_A_AGSL,
            GlassCapabilities.resolveTier(
                GlassAccessibilityConfig(qualityMode = GlassQualityMode.HIGH),
                apiLevel = 36,
                forceSoftwareFallback = false,
                isVirtualEmulator = true,
            ),
        )
        assertTrue(GlassCapabilities.isRobolectricEnvironment())
        assertEquals(
            GlassRenderTier.TIER_C_FALLBACK,
            GlassCapabilities.resolveTier(GlassAccessibilityConfig(qualityMode = GlassQualityMode.HIGH)),
        )
    }

    @Test
    fun `GlassMaterialResolver configures live backdrop on Tier A and opaque high-contrast fallback on Tier C`() {
        val defaultConfig = GlassAccessibilityConfig()
        val accent = Color(0xFF007AFF)

        for (isDark in listOf(false, true)) {
            for (variant in listOf(GlassVariant.REGULAR, GlassVariant.CLEAR)) {
                val tierASpec = GlassMaterialResolver.resolve(
                    variant = variant,
                    isDark = isDark,
                    tier = GlassRenderTier.TIER_A_AGSL,
                    accentColor = accent,
                    onAccentColor = Color.White,
                    primaryText = if (isDark) Color.White else Color.Black,
                    config = defaultConfig,
                )
                assertTrue("Expected live backdrop on Tier A for $variant (dark=$isDark)", tierASpec.useLiveBackdrop)
                assertTrue("Expected positive blur on Tier A for $variant", tierASpec.blurRadius > 0.dp)
                assertTrue("Expected positive refraction on Tier A for $variant", tierASpec.refractionStrength > 0f)
            }

            // TINTED primary controls use high-opacity fill and intentionally skip full-screen backdrop replay
            val tintedSpec = GlassMaterialResolver.resolve(
                variant = GlassVariant.TINTED,
                isDark = isDark,
                tier = GlassRenderTier.TIER_A_AGSL,
                accentColor = accent,
                onAccentColor = Color.White,
                primaryText = if (isDark) Color.White else Color.Black,
                config = defaultConfig,
            )
            assertFalse(tintedSpec.useLiveBackdrop)
            assertTrue("Expected >= 0.94 alpha for TINTED", tintedSpec.fillColor.alpha >= 0.94f)

            val opaqueSpec = GlassMaterialResolver.resolve(
                variant = GlassVariant.OPAQUE_FALLBACK,
                isDark = isDark,
                tier = GlassRenderTier.TIER_A_AGSL,
                accentColor = accent,
                onAccentColor = Color.White,
                primaryText = if (isDark) Color.White else Color.Black,
                config = defaultConfig,
            )
            assertFalse(opaqueSpec.useLiveBackdrop)
            assertTrue("Expected >= 0.94 alpha for opaque fallback", opaqueSpec.fillColor.alpha >= 0.94f)

            val reducedTransparencySpec = GlassMaterialResolver.resolve(
                variant = GlassVariant.REGULAR,
                isDark = isDark,
                tier = GlassRenderTier.TIER_A_AGSL,
                accentColor = accent,
                onAccentColor = Color.White,
                primaryText = if (isDark) Color.White else Color.Black,
                config = GlassAccessibilityConfig(reducedTransparency = true),
            )
            assertFalse(reducedTransparencySpec.useLiveBackdrop)
            assertTrue(
                "Expected >= 0.94 alpha for reducedTransparency",
                reducedTransparencySpec.fillColor.alpha >= 0.94f,
            )

            val tierCTintedSpec = GlassMaterialResolver.resolve(
                variant = GlassVariant.TINTED,
                isDark = isDark,
                tier = GlassRenderTier.TIER_C_FALLBACK,
                accentColor = accent,
                onAccentColor = Color.White,
                primaryText = if (isDark) Color.White else Color.Black,
                config = defaultConfig,
            )
            assertFalse(tierCTintedSpec.useLiveBackdrop)
            assertTrue("Expected >= 0.94 alpha for Tier C tinted", tierCTintedSpec.fillColor.alpha >= 0.94f)
            assertEquals(Color.White, tierCTintedSpec.contentColor)
        }
    }

    @Test
    fun `DesignSystemShowcaseScreen renders glass variants and handles accessibility and navigation controls`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                DesignSystemShowcaseScreen(onBack = {})
            }
        }

        composeRule.onNodeWithTag("design_system_showcase").assertIsDisplayed()
        composeRule.onNodeWithText("Design System Lab").assertIsDisplayed()

        // Toggle accessibility switches
        composeRule.onNodeWithTag("showcase_reduced_transparency").performClick()
        composeRule.onNodeWithTag("showcase_reduced_motion").performClick()
        composeRule.waitForIdle()

        // Scroll to the live backdrop Proof-of-Concept and verify all 4 glass variants render cleanly
        composeRule.onNodeWithTag("showcase_list")
            .performScrollToNode(hasTestTag("showcase_glass_regular"))
        composeRule.onNodeWithTag("showcase_glass_regular").assertExists()
        composeRule.onNodeWithTag("showcase_glass_clear").assertExists()
        composeRule.onNodeWithTag("showcase_glass_tinted").assertExists()
        composeRule.onNodeWithTag("showcase_glass_opaque").assertExists()

        // Scroll to segmented control & glass navigation bar and interact
        composeRule.onNodeWithTag("showcase_list")
            .performScrollToNode(hasTestTag("showcase_segment_1"))
        composeRule.onNodeWithTag("showcase_segment_1").performClick()
        composeRule.onNodeWithTag("showcase_list")
            .performScrollToNode(hasTestTag("showcase_nav_courses"))
        composeRule.onNodeWithTag("showcase_nav_courses").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `DesignSystemShowcaseScreen renders in dark theme without errors`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                DesignSystemShowcaseScreen(onBack = {})
            }
        }

        composeRule.onNodeWithTag("design_system_showcase").assertIsDisplayed()
        composeRule.onNodeWithText("Design System Lab").assertIsDisplayed()
    }

    @Test
    fun `GlassBackdropHost isolates Layer A content from LocalGlassBackdrop to prevent recursive RenderNode cycles`() {
        var contentBackdrop: GlassBackdropState? = null
        var overlayBackdrop: GlassBackdropState? = null
        var contentComposed = false
        var overlayComposed = false

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                GlassBackdropHost(
                    overlay = {
                        overlayBackdrop = LocalGlassBackdrop.current
                        overlayComposed = true
                    },
                ) {
                    contentBackdrop = LocalGlassBackdrop.current
                    contentComposed = true
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue(contentComposed)
        assertTrue(overlayComposed)
        assertEquals("Layer A content MUST NOT receive LocalGlassBackdrop", null, contentBackdrop)
        assertTrue("Layer B overlay MUST receive LocalGlassBackdrop", overlayBackdrop != null)
    }
}
