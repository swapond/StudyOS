package com.example.core.designsystem.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.ui.theme.LocalGlassConfig

/**
 * Holds a live GraphicsLayer snapshot of Layer A (the Content Layer) so Layer B
 * floating Liquid Glass surfaces can blur and refract the real pixels behind them
 * without recursive sampling, Compose state invalidation loops, or CPU bitmap readbacks.
 *
 * All mutable tracking fields are plain non-Snapshot properties read strictly during
 * the draw phase so recording Layer A never triggers recomposition loops.
 */
@Stable
class GlassBackdropState(
    val graphicsLayer: GraphicsLayer,
) {
    @Volatile
    var rootOffset: Offset = Offset.Zero
        internal set

    @Volatile
    var hasRecorded: Boolean = false
        internal set

    @Volatile
    var isRecording: Boolean = false
        internal set
}

val LocalGlassBackdrop = compositionLocalOf<GlassBackdropState?> { null }

@Composable
fun rememberGlassBackdropState(): GlassBackdropState {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer) { GlassBackdropState(graphicsLayer) }
}

/**
 * Separates Layer A (content) from Layer B (floating glass overlays).
 *
 * CRITICAL SAFETY INVARIANT:
 * - Layer A (`content`) ALWAYS receives `LocalGlassBackdrop provides null` so glass controls
 *   inside Layer A (e.g., buttons or search bars inside scrollable screens) can NEVER draw
 *   `backdropState.graphicsLayer` into itself while it is recording (which would form a cyclic
 *   RenderNode graph and hang/crash HWUI RenderThread).
 * - Only Layer B (`overlay`), drawn as a sibling AFTER Layer A finishes recording, receives
 *   `LocalGlassBackdrop provides backdropState`.
 */
@Composable
fun GlassBackdropHost(
    modifier: Modifier = Modifier,
    backdropState: GlassBackdropState = rememberGlassBackdropState(),
    overlay: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val glassConfig = LocalGlassConfig.current
    val tier = remember(glassConfig) { GlassCapabilities.resolveTier(glassConfig) }
    val shouldRecord = tier != GlassRenderTier.TIER_C_FALLBACK

    if (!shouldRecord) {
        backdropState.hasRecorded = false
    }

    Box(modifier = modifier) {
        // Layer A: Content layer — explicitly isolated from LocalGlassBackdrop to prevent recursion
        Box(
            modifier = Modifier
                .matchParentSize()
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        backdropState.rootOffset = coords.positionInRoot()
                    }
                }
                .then(
                    if (shouldRecord) {
                        Modifier.drawWithContent {
                            val canRecord = !backdropState.isRecording &&
                                !backdropState.graphicsLayer.isReleased &&
                                size.width >= 1f &&
                                size.height >= 1f
                            if (!canRecord) {
                                drawContent()
                                return@drawWithContent
                            }
                            backdropState.isRecording = true
                            val recorded = try {
                                backdropState.graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                true
                            } catch (_: Throwable) {
                                false
                            } finally {
                                backdropState.isRecording = false
                            }
                            if (recorded && !backdropState.graphicsLayer.isReleased) {
                                backdropState.hasRecorded = true
                                try {
                                    drawLayer(backdropState.graphicsLayer)
                                } catch (_: Throwable) {
                                    backdropState.hasRecorded = false
                                    drawContent()
                                }
                            } else {
                                backdropState.hasRecorded = false
                                drawContent()
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            CompositionLocalProvider(LocalGlassBackdrop provides null) {
                content()
            }
        }

        // Layer B: Floating functional glass chrome sampling Layer A after Layer A has recorded
        CompositionLocalProvider(LocalGlassBackdrop provides backdropState) {
            overlay()
        }
    }
}
