package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.components.ScholarInsetDivider
import com.example.domain.AlertSeverity
import com.example.domain.CriticalAlert
import com.example.ui.theme.LocalScholarColors

/**
 * Calm, compact, clickable "Needs attention" section.
 * Completely hidden when there are no genuinely critical issues.
 */
@Composable
fun NeedsAttentionSection(
    alerts: List<CriticalAlert>,
    onAlertClick: (CriticalAlert) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (alerts.isEmpty()) return

    val semantic = LocalScholarColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("needs_attention_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Needs attention",
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = semantic.secondaryText,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        ScholarGroupedCard {
            alerts.forEachIndexed { index, alert ->
                val accentColor = when (alert.severity) {
                    AlertSeverity.CRITICAL -> semantic.critical
                    AlertSeverity.IMMINENT -> semantic.warning
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onAlertClick(alert) }
                        .testTag("needs_attention_item_${alert.id}")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (alert.detail.isNotBlank()) {
                            Text(
                                text = alert.detail,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = semantic.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open details",
                        tint = semantic.tertiaryText,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (index < alerts.lastIndex) {
                    ScholarInsetDivider(startIndent = 36.dp)
                }
            }
        }
    }
}
