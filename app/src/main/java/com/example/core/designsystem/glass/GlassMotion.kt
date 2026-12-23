package com.example.core.designsystem.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import com.example.core.designsystem.tokens.ScholarMotionTokens

@Composable
fun rememberGlassPressScale(
    isPressed: Boolean,
    reducedMotion: Boolean,
    pressedScale: Float = ScholarMotionTokens.PressScaleDefault,
): State<Float> = animateFloatAsState(
    targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
    animationSpec = if (reducedMotion) {
        snap()
    } else {
        spring(
            dampingRatio = ScholarMotionTokens.SpringDampingSnappy,
            stiffness = ScholarMotionTokens.SpringStiffnessSnappy,
        )
    },
    label = "glass_press_scale",
)

@Composable
fun rememberGlassPressHighlight(
    isPressed: Boolean,
    reducedMotion: Boolean,
): State<Float> = animateFloatAsState(
    targetValue = if (isPressed) 1f else 0f,
    animationSpec = if (reducedMotion) {
        snap()
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = ScholarMotionTokens.SpringStiffnessSnappy,
        )
    },
    label = "glass_press_highlight",
)
