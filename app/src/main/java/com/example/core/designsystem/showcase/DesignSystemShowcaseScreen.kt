package com.example.core.designsystem.showcase

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.components.GlassBackButton
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.GlassFloatingActionButton
import com.example.core.designsystem.components.GlassIconButton
import com.example.core.designsystem.components.GlassNavItem
import com.example.core.designsystem.components.GlassNavigationBar
import com.example.core.designsystem.components.GlassSearchBar
import com.example.core.designsystem.components.GlassToolbarAction
import com.example.core.designsystem.components.GlassToolbarGroup
import com.example.core.designsystem.components.ScholarAlertBanner
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.components.ScholarFloatingTopBar
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.components.ScholarInsetDivider
import com.example.core.designsystem.components.ScholarProgressBar
import com.example.core.designsystem.components.ScholarProgressRing
import com.example.core.designsystem.components.ScholarSegmentedControl
import com.example.core.designsystem.components.ScholarSettingsRow
import com.example.core.designsystem.components.ScholarTextField
import com.example.core.designsystem.components.ScholarToggle
import com.example.core.designsystem.glass.GlassBackdropHost
import com.example.core.designsystem.glass.GlassCapabilities
import com.example.core.designsystem.glass.GlassSurface
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassQualityMode
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.ui.components.ScholarSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalScholarColors

/**
 * Debug-only Design System Showcase & Live Liquid Glass Backdrop Proof-of-Concept.
 * Accessible exclusively in BuildConfig.DEBUG builds from Settings -> Developer.
 */
@Composable
fun DesignSystemShowcaseScreen(
    onBack: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val baseConfig = LocalGlassConfig.current

    var previewQuality by remember(baseConfig) { mutableStateOf(baseConfig.qualityMode) }
    var previewReducedTransparency by remember(baseConfig) { mutableStateOf(baseConfig.reducedTransparency) }
    var previewReducedMotion by remember(baseConfig) { mutableStateOf(baseConfig.reducedMotion) }
    var previewHighContrast by remember(baseConfig) { mutableStateOf(baseConfig.enhancedContrast) }

    val previewConfig = GlassAccessibilityConfig(
        qualityMode = previewQuality,
        reducedMotion = previewReducedMotion,
        reducedTransparency = previewReducedTransparency,
        enhancedContrast = previewHighContrast,
    )
    val resolvedTier = remember(previewConfig) {
        GlassCapabilities.resolveTier(previewConfig)
    }

    var selectedSegment by remember { mutableStateOf("Day") }
    var selectedNavIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var taskDraft by remember { mutableStateOf("") }
    var toggleEnabled by remember { mutableStateOf(true) }
    var selectedChip by remember { mutableStateOf("All") }

    val navPreviewItems = remember {
        listOf(
            GlassNavItem("today", "Today", Icons.Outlined.Today, testTag = "showcase_nav_today"),
            GlassNavItem("cal", "Calendar", Icons.Outlined.CalendarMonth, testTag = "showcase_nav_calendar"),
            GlassNavItem("courses", "Courses", Icons.Outlined.School, testTag = "showcase_nav_courses"),
            GlassNavItem("focus", "Focus", Icons.Outlined.Timer, testTag = "showcase_nav_focus"),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("design_system_showcase"),
    ) {
        ScholarFloatingTopBar(
            title = "Design System Lab",
            subtitle = "API ${Build.VERSION.SDK_INT} · ${resolvedTier.label}",
            leading = { GlassBackButton(onClick = onBack) },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("showcase_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Live Rendering Tier & Accessibility Lab Controls
            item {
                ScholarSectionHeader(title = "Rendering & Accessibility")
                Spacer(Modifier.height(6.dp))
                ScholarGroupedCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Quality Tier Override",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.secondaryText,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassQualityMode.entries.forEach { mode ->
                                ScholarFilterPill(
                                    label = mode.label,
                                    selected = previewQuality == mode,
                                    onClick = { previewQuality = mode },
                                    modifier = Modifier.testTag("showcase_quality_${mode.name.lowercase()}"),
                                )
                            }
                        }
                    }
                    ScholarInsetDivider()
                    ScholarSettingsRow(
                        title = "Reduced Transparency",
                        subtitle = "Switches glass chrome to high-opacity fallback",
                        trailingContent = {
                            ScholarToggle(
                                checked = previewReducedTransparency,
                                onCheckedChange = { previewReducedTransparency = it },
                                modifier = Modifier.testTag("showcase_reduced_transparency"),
                            )
                        },
                    )
                    ScholarInsetDivider()
                    ScholarSettingsRow(
                        title = "Reduced Motion",
                        subtitle = "Disables spring bounce on presses and tabs",
                        trailingContent = {
                            ScholarToggle(
                                checked = previewReducedMotion,
                                onCheckedChange = { previewReducedMotion = it },
                                modifier = Modifier.testTag("showcase_reduced_motion"),
                            )
                        },
                    )
                    ScholarInsetDivider()
                    ScholarSettingsRow(
                        title = "Enhanced Contrast",
                        subtitle = "Increases edge separation and contrast ratios",
                        trailingContent = {
                            ScholarToggle(
                                checked = previewHighContrast,
                                onCheckedChange = { previewHighContrast = it },
                                modifier = Modifier.testTag("showcase_enhanced_contrast"),
                            )
                        },
                    )
                }
            }

            // 2. Live Scrolling Backdrop Proof-of-Concept
            item {
                ScholarSectionHeader(
                    title = "Live Backdrop Proof-of-Concept",
                    trailing = "Scroll horizontally behind glass",
                )
                Spacer(Modifier.height(6.dp))
                GlassBackdropHost(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(ScholarShapeTokens.GroupedCard),
                    overlay = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GlassSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("showcase_glass_regular"),
                                    shape = RoundedCornerShape(18.dp),
                                    cornerRadiusHint = 18.dp,
                                    variant = GlassVariant.REGULAR,
                                    configOverride = previewConfig,
                                ) {
                                    Text("Regular Glass", style = MaterialTheme.typography.labelLarge)
                                }
                                GlassSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("showcase_glass_clear"),
                                    shape = RoundedCornerShape(18.dp),
                                    cornerRadiusHint = 18.dp,
                                    variant = GlassVariant.CLEAR,
                                    configOverride = previewConfig,
                                ) {
                                    Text("Clear Glass", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GlassSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("showcase_glass_tinted"),
                                    shape = CircleShape,
                                    cornerRadiusHint = 27.dp,
                                    variant = GlassVariant.TINTED,
                                    configOverride = previewConfig,
                                ) {
                                    Text("Tinted Glass", style = MaterialTheme.typography.labelLarge)
                                }
                                GlassSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("showcase_glass_opaque"),
                                    shape = CircleShape,
                                    cornerRadiusHint = 27.dp,
                                    variant = GlassVariant.OPAQUE_FALLBACK,
                                    configOverride = previewConfig,
                                ) {
                                    Text("Opaque Fallback", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    },
                ) {
                    // Scrollable colorful academic schedule blocks in Layer A behind Layer B glass
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val blocks = listOf(
                            Triple("CS 301", "Algorithms · 09:00", Color(0xFF007AFF)),
                            Triple("MATH 214", "Linear Algebra · 11:00", Color(0xFF34C759)),
                            Triple("EE 204", "Computer Networks · 14:00", Color(0xFFFF9500)),
                            Triple("PHYS 112", "Optics Lab · 16:00", Color(0xFFFF3B30)),
                            Triple("STAT 208", "Probability · 17:30", Color(0xFFAF52DE)),
                        )
                        blocks.forEach { (code, title, color) ->
                            Column(
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(color.copy(alpha = 0.22f))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                                Column {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.secondaryText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Buttons & Floating Actions
            item {
                ScholarSectionHeader(title = "Buttons & Floating Controls")
                Spacer(Modifier.height(6.dp))
                ScholarGroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassButton(
                            text = "Primary Action",
                            onClick = {},
                            style = GlassButtonStyle.PRIMARY,
                            leadingIcon = Icons.Rounded.PlayArrow,
                            modifier = Modifier.fillMaxWidth(),
                            configOverride = previewConfig,
                        )
                        GlassButton(
                            text = "Secondary Button",
                            onClick = {},
                            style = GlassButtonStyle.SECONDARY,
                            modifier = Modifier.fillMaxWidth(),
                            configOverride = previewConfig,
                        )
                        GlassButton(
                            text = "Destructive Action",
                            onClick = {},
                            style = GlassButtonStyle.DESTRUCTIVE,
                            leadingIcon = Icons.Outlined.Delete,
                            modifier = Modifier.fillMaxWidth(),
                            configOverride = previewConfig,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassButton(
                                text = "Syncing",
                                onClick = {},
                                style = GlassButtonStyle.PRIMARY,
                                loading = true,
                                modifier = Modifier.weight(1f),
                                configOverride = previewConfig,
                            )
                            GlassButton(
                                text = "Disabled",
                                onClick = {},
                                style = GlassButtonStyle.SECONDARY,
                                enabled = false,
                                modifier = Modifier.weight(1f),
                                configOverride = previewConfig,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassFloatingActionButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Showcase add",
                                onClick = {},
                                configOverride = previewConfig,
                            )
                            GlassIconButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = "Showcase edit",
                                onClick = {},
                                configOverride = previewConfig,
                            )
                            GlassToolbarGroup(configOverride = previewConfig) {
                                GlassToolbarAction(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh",
                                    onClick = {},
                                )
                                GlassToolbarAction(
                                    icon = Icons.Outlined.MoreHoriz,
                                    contentDescription = "More",
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }

            // 4. Segmented Control, Filter Pills & Navigation Bar
            item {
                ScholarSectionHeader(title = "Navigation & Selection")
                Spacer(Modifier.height(6.dp))
                ScholarSegmentedControl(
                    options = listOf("Day", "Week", "Month", "Agenda"),
                    selectedOption = selectedSegment,
                    onOptionSelected = { selectedSegment = it },
                    labelFor = { it },
                    testTagPrefix = "showcase_segment",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("All", "CS 301", "MATH 214", "EE 204").forEach { chip ->
                        ScholarFilterPill(
                            label = chip,
                            selected = selectedChip == chip,
                            onClick = { selectedChip = chip },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                GlassNavigationBar(
                    items = navPreviewItems,
                    selectedIndex = selectedNavIndex,
                    onSelect = { selectedNavIndex = it },
                    modifier = Modifier.fillMaxWidth(),
                    configOverride = previewConfig,
                )
            }

            // 5. Inputs, Progress Rings & Semantic Alerts
            item {
                ScholarSectionHeader(title = "Inputs, Metrics & Alerts")
                Spacer(Modifier.height(6.dp))
                GlassSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search tasks, courses...",
                )
                Spacer(Modifier.height(10.dp))
                ScholarTextField(
                    value = taskDraft,
                    onValueChange = { taskDraft = it },
                    placeholder = "Task title...",
                )
                Spacer(Modifier.height(12.dp))
                ScholarGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ScholarProgressRing(
                            progress = 0.778f,
                            size = 66.dp,
                            strokeWidth = 6.dp,
                            progressColor = semantic.success,
                        ) {
                            Text(
                                text = "78%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Attendance", style = MaterialTheme.typography.titleMedium)
                            Text("14 / 18 classes attended", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                            Spacer(Modifier.height(6.dp))
                            StatusPill(text = "Safe", color = semantic.success)
                        }
                        ScholarToggle(
                            checked = toggleEnabled,
                            onCheckedChange = { toggleEnabled = it },
                        )
                    }
                    ScholarInsetDivider()
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Syllabus Completion · 72%", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                        Spacer(Modifier.height(8.dp))
                        ScholarProgressBar(progress = 0.72f)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ScholarAlertBanner(
                    title = "Attendance at Risk",
                    message = "Computer Networks is below the 60% minimum requirement.",
                    onClick = {},
                )
            }
        }
    }
}
