package com.example.core.designsystem.glass

import android.os.Build
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassQualityMode

enum class GlassRenderTier(val label: String) {
    /** API 33+: AGSL RuntimeShader optical refraction + chained RenderEffect blur. */
    TIER_A_AGSL("Tier A · AGSL Optical Glass (API 33+)"),

    /** API 31–32: RenderEffect backdrop blur + neutral tint + vector specular edge. */
    TIER_B_RENDER_EFFECT("Tier B · RenderEffect Blur (API 31–32)"),

    /** API 26–30 or accessibility/quality fallback: crisp near-opaque neutral material. */
    TIER_C_FALLBACK("Tier C · Neutral Material Fallback"),
}

object GlassCapabilities {

    fun isRobolectricEnvironment(): Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    /**
     * Detects virtualized Android emulators (Cuttlefish/Ranchu/Goldfish/SwiftShader) where
     * multi-pass RenderEffect Gaussian blur + AGSL shaders run on CPU-emulated graphics and
     * cause severe frame drops. In AUTO mode emulators use the crisp Tier C material while
     * still letting developers force HIGH or BALANCED manually in Settings / Design System Lab.
     */
    fun isVirtualEmulatorEnvironment(): Boolean {
        val hw = Build.HARDWARE.orEmpty()
        val fp = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        return hw.contains("ranchu", ignoreCase = true) ||
            hw.contains("goldfish", ignoreCase = true) ||
            hw.contains("cutf", ignoreCase = true) ||
            fp.startsWith("generic", ignoreCase = true) ||
            fp.contains("emulator", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            product.contains("sdk_gphone", ignoreCase = true) ||
            product.contains("emulator", ignoreCase = true)
    }

    fun resolveTier(
        config: GlassAccessibilityConfig,
        apiLevel: Int = Build.VERSION.SDK_INT,
        forceSoftwareFallback: Boolean = isRobolectricEnvironment(),
        isVirtualEmulator: Boolean = isVirtualEmulatorEnvironment(),
    ): GlassRenderTier {
        if (forceSoftwareFallback) return GlassRenderTier.TIER_C_FALLBACK
        if (config.reducedTransparency || config.enhancedContrast) {
            return GlassRenderTier.TIER_C_FALLBACK
        }
        return when (config.qualityMode) {
            GlassQualityMode.OFF,
            GlassQualityMode.REDUCED,
            -> GlassRenderTier.TIER_C_FALLBACK

            GlassQualityMode.BALANCED -> {
                if (apiLevel >= Build.VERSION_CODES.S) {
                    GlassRenderTier.TIER_B_RENDER_EFFECT
                } else {
                    GlassRenderTier.TIER_C_FALLBACK
                }
            }

            GlassQualityMode.HIGH -> {
                when {
                    apiLevel >= Build.VERSION_CODES.TIRAMISU -> GlassRenderTier.TIER_A_AGSL
                    apiLevel >= Build.VERSION_CODES.S -> GlassRenderTier.TIER_B_RENDER_EFFECT
                    else -> GlassRenderTier.TIER_C_FALLBACK
                }
            }

            GlassQualityMode.AUTO -> {
                if (isVirtualEmulator) {
                    GlassRenderTier.TIER_C_FALLBACK
                } else {
                    when {
                        apiLevel >= Build.VERSION_CODES.TIRAMISU -> GlassRenderTier.TIER_A_AGSL
                        apiLevel >= Build.VERSION_CODES.S -> GlassRenderTier.TIER_B_RENDER_EFFECT
                        else -> GlassRenderTier.TIER_C_FALLBACK
                    }
                }
            }
        }
    }
}
