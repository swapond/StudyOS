package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.tokens.ScholarShapeTokens
import kotlin.math.roundToInt

/**
 * Reusable direct percentage selector sheet with ±5 steppers and a fine-grained slider.
 * Used across course attendance policy and default attendance settings with no preset lists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendancePercentCustomSheet(
    title: String,
    subtitle: String,
    initialPercent: Int,
    minAllowed: Int,
    maxAllowed: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
    stepSize: Int = 5,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    var percent by remember(initialPercent, minAllowed, maxAllowed) {
        mutableIntStateOf(initialPercent.coerceIn(minAllowed, maxAllowed))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.primaryText,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryValueText,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close $title",
                        tint = palette.secondaryValueText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TaskEditorCard(palette = palette) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                percent = (percent - stepSize).coerceAtLeast(minAllowed)
                            },
                            enabled = percent > minAllowed,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE9E9EE))
                                .testTag("percent_stepper_minus"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease $stepSize percent",
                                tint = palette.primaryText,
                            )
                        }
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.primaryText,
                            modifier = Modifier.testTag("percent_value_label"),
                        )
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                percent = (percent + stepSize).coerceAtMost(maxAllowed)
                            },
                            enabled = percent < maxAllowed,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE9E9EE))
                                .testTag("percent_stepper_plus"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase $stepSize percent",
                                tint = palette.primaryText,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = percent.toFloat(),
                        onValueChange = { percent = it.roundToInt().coerceIn(minAllowed, maxAllowed) },
                        valueRange = minAllowed.toFloat()..maxAllowed.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = palette.divider,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            GlassButton(
                text = "Set $percent%",
                onClick = {
                    onConfirm(percent)
                    onDismiss()
                },
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("percent_confirm_button"),
            )
        }
    }
}
