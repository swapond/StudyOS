package com.example.core.designsystem.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect

/**
 * Native AGSL (Android Graphics Shading Language) Liquid Glass optical shader (API 33+).
 * Implements:
 * - Signed-distance rounded-rect/capsule geometry
 * - Single-tap edge-band curved lens refraction (keeping center clear & GPU bandwidth low)
 * - Subtle directional top-left specular rim reflection
 * - Adaptive neutral or accent glass tinting
 */
internal object GlassShaderEngine {

    internal const val LIQUID_GLASS_AGSL: String = """
        uniform shader content;
        uniform float2 resolution;
        uniform float cornerRadius;
        uniform float refractionStrength;
        uniform float specularStrength;
        uniform float4 tintColor;
        uniform float4 highlightColor;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 fragCoord) {
            float2 size = max(resolution, float2(1.0, 1.0));
            float2 halfSize = size * 0.5;
            float r = clamp(cornerRadius, 1.0, min(halfSize.x, halfSize.y));
            float2 p = fragCoord - halfSize;

            float dist = sdRoundedBox(p, halfSize, r);
            float edgeBand = clamp(min(size.x, size.y) * 0.22, 6.0, 28.0);
            float edgeFactor = smoothstep(-edgeBand, 0.0, dist);

            // Fast outward normal approximation along rounded box edge
            float eps = 1.5;
            float gx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r)
                     - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
            float gy = sdRoundedBox(p + float2(0.0, eps), halfSize, r)
                     - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
            float2 normal = normalize(float2(gx, gy) + float2(0.0001));

            // Single-pass optical lens shift strongest at curved perimeter, zero in center
            float lensCurve = edgeFactor * edgeFactor;
            float maxShift = min(size.x, size.y) * refractionStrength;
            float2 sampleCoord = clamp(
                fragCoord - normal * (lensCurve * maxShift),
                float2(0.5),
                size - float2(0.5)
            );

            half4 sampled = content.eval(sampleCoord);
            half3 tinted = mix(sampled.rgb, half3(tintColor.rgb), half(clamp(tintColor.a, 0.0, 0.92)));

            // Virtual directional light from top-left for restrained specular rim
            float2 lightDir = normalize(float2(-0.68, -0.73));
            float rimMask = smoothstep(-4.5, -0.5, dist) * (1.0 - smoothstep(-0.5, 1.0, dist));
            float directional = clamp(dot(normal, lightDir) * 0.5 + 0.5, 0.0, 1.0);
            float spec = rimMask * (0.28 + 0.72 * directional) * specularStrength;

            float topSheen = (1.0 - clamp(fragCoord.y / size.y, 0.0, 1.0)) * 0.05;
            half3 finalRgb = tinted + half3(highlightColor.rgb) * half(spec + topSheen);

            return half4(clamp(finalRgb, half3(0.0), half3(1.0)), half(1.0));
        }
    """

    fun buildBackdropRenderEffect(
        tier: GlassRenderTier,
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        blurRadiusPx: Float,
        refractionStrength: Float,
        specularStrength: Float,
        tintColor: Color,
        highlightColor: Color,
    ): ComposeRenderEffect? {
        if (
            tier == GlassRenderTier.TIER_C_FALLBACK ||
            !widthPx.isFinite() ||
            !heightPx.isFinite() ||
            widthPx <= 2f ||
            heightPx <= 2f
        ) {
            return null
        }

        val safeBlur = blurRadiusPx.takeIf { it.isFinite() }?.coerceIn(0f, 36f) ?: 0f
        val safeCorner = cornerRadiusPx.takeIf { it.isFinite() }?.coerceAtLeast(1f) ?: 1f

        if (tier == GlassRenderTier.TIER_A_AGSL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val agslEffect = runCatching {
                createTierAEffect(
                    widthPx = widthPx,
                    heightPx = heightPx,
                    cornerRadiusPx = safeCorner,
                    blurRadiusPx = safeBlur,
                    refractionStrength = refractionStrength.coerceIn(0f, 0.35f),
                    specularStrength = specularStrength.coerceIn(0f, 1f),
                    tintColor = tintColor,
                    highlightColor = highlightColor,
                )
            }.getOrNull()
            if (agslEffect != null) return agslEffect
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && safeBlur > 0.5f) {
            return runCatching {
                createTierBBlurEffect(safeBlur)
            }.getOrNull()
        }

        return null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createTierAEffect(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        blurRadiusPx: Float,
        refractionStrength: Float,
        specularStrength: Float,
        tintColor: Color,
        highlightColor: Color,
    ): ComposeRenderEffect {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
            setFloatUniform("resolution", widthPx, heightPx)
            setFloatUniform("cornerRadius", cornerRadiusPx)
            setFloatUniform("refractionStrength", refractionStrength)
            setFloatUniform("specularStrength", specularStrength)
            setFloatUniform(
                "tintColor",
                tintColor.red,
                tintColor.green,
                tintColor.blue,
                tintColor.alpha,
            )
            setFloatUniform(
                "highlightColor",
                highlightColor.red,
                highlightColor.green,
                highlightColor.blue,
                highlightColor.alpha,
            )
        }
        val refractionEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
        val combined = if (blurRadiusPx > 0.5f) {
            val blurEffect = RenderEffect.createBlurEffect(
                blurRadiusPx,
                blurRadiusPx,
                Shader.TileMode.CLAMP,
            )
            RenderEffect.createChainEffect(refractionEffect, blurEffect)
        } else {
            refractionEffect
        }
        return combined.asComposeRenderEffect()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun createTierBBlurEffect(blurRadiusPx: Float): ComposeRenderEffect =
        RenderEffect.createBlurEffect(
            blurRadiusPx,
            blurRadiusPx,
            Shader.TileMode.CLAMP,
        ).asComposeRenderEffect()
}
