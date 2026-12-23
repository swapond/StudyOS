# Scholar OS v2.0 — Native Liquid Glass Design System & UI Migration

## 1. Environment & Preservation Contract
- **Application**: Scholar OS (`com.scholaros.app`, namespace `com.example`)
- **SDK Targets**: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
- **Build Toolchain**: Gradle `9.9.4`, AGP `9.1.1`, Kotlin `2.4.21`, Jetpack Compose BOM `2026.06.01`, Hilt, Room, DataStore, WorkManager, Glance, Firebase Firestore + Credential Manager Google Sign-In
- **Preservation Contract**: All existing Room entities/DAOs/migrations, DataStore keys, domain calculators (Attendance, GPA, Exam Readiness, QuickAddParser), ViewModels, repositories, WorkManager reminders, Glance widgets, JSON export/import, `signingConfigs`, and Firebase Cloud Sync + Google Sign-In remain intact without regressions.

## 2. Two-Layer Material Architecture
Scholar OS v2.0 strictly separates content presentation from floating functional controls:
- **Layer A — Content Layer**: Clean, neutral, high-contrast Apple Reminders / Calendar / Settings surfaces (`#FFFFFF` / `#F2F2F7` in light mode; `#000000` / `#121214` / `#1C1C1E` in dark mode). No decorative full-screen gradients or glassmorphic content cards.
- **Layer B — Liquid Glass Functional Layer**: Floating capsule navigation bar (`GlassNavigationBar`), circular/capsule floating toolbar controls (`GlassToolbarGroup`, `GlassIconButton`, `GlassBackButton`), floating action button (`GlassFloatingActionButton`), glass action buttons (`GlassButton`), floating search bars (`GlassSearchBar`), and spring-animated segmented selection pills (`ScholarSegmentedControl`). Recorded from Layer A via `GlassBackdropHost` (`rememberGraphicsLayer`) without recursive sampling.

## 3. Native Three-Tier Rendering Strategy
| Tier | Android API / Conditions | Rendering Implementation |
| --- | --- | --- |
| **Tier A (AGSL Optical Glass)** | API 33+ (`TIRAMISU`+) with `AUTO` / `HIGH` | `RuntimeShader` (AGSL) SDF rounded-rect/capsule edge refraction + chromatic micro-dispersion + directional specular rim lighting + neutral/accent tint chained with `RenderEffect.createBlurEffect` via `RenderEffect.createChainEffect` over real `GraphicsLayer` backdrop |
| **Tier B (Blur Glass)** | API 31–32 (`S`–`S_V2`), or API 33+ with `BALANCED` | `RenderEffect.createBlurEffect` over real `GraphicsLayer` backdrop + translucent neutral overlay + vector specular edge highlight |
| **Tier C (Graceful Fallback)** | API 26–30, `REDUCED`/`OFF`, `reducedTransparency`, `enhancedContrast`, Robolectric, or runtime shader fallback | Crisp high-opacity neutral material (`95–97%` opacity; `88%` for `REDUCED`) with hairline specular border and restrained shadow; identical geometry, layout, and `>= 48.dp` touch targets |

## 4. Created & Modified Files

### New Design System Files
- `app/src/main/java/com/example/core/designsystem/tokens/ScholarTokens.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassCapabilities.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassMaterial.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassBackdrop.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassShader.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassMotion.kt`
- `app/src/main/java/com/example/core/designsystem/glass/GlassSurface.kt`
- `app/src/main/java/com/example/core/designsystem/components/GlassButtons.kt`
- `app/src/main/java/com/example/core/designsystem/components/GlassNavigationBar.kt`
- `app/src/main/java/com/example/core/designsystem/components/GlassToolbar.kt`
- `app/src/main/java/com/example/core/designsystem/components/GlassSegmentedControl.kt`
- `app/src/main/java/com/example/core/designsystem/components/GlassSearchAndInputs.kt`
- `app/src/main/java/com/example/core/designsystem/components/ScholarDataWidgets.kt`
- `app/src/main/java/com/example/core/designsystem/showcase/DesignSystemShowcaseScreen.kt` (`BuildConfig.DEBUG` only)
- `app/src/test/java/com/example/LiquidGlassDesignSystemTest.kt`

### Migrated App Files
- Theme & Preferences: `ui/theme/Color.kt`, `ui/theme/Type.kt`, `ui/theme/Theme.kt`, `data/preferences/UserPreferencesRepository.kt`, `ui/viewmodel/SettingsViewModel.kt`, `MainActivity.kt`
- Navigation & Shell: `ui/navigation/ScholarRoutes.kt`, `ui/ScholarAppShell.kt`
- Shared Components: `ui/components/ScholarComponents.kt`, `ui/components/TaskRowItem.kt`, `ui/components/QuickAddSheet.kt`, `ui/components/TaskDetailSheet.kt`
- Feature Screens: `ui/screens/today/TodayScreen.kt`, `ui/screens/focus/FocusScreen.kt`, `ui/screens/calendar/CalendarScreen.kt`, `ui/screens/courses/CoursesScreen.kt`, `ui/screens/courses/CourseDetailScreen.kt`, `ui/screens/exams/ExamsScreen.kt`, `ui/screens/analytics/AnalyticsScreen.kt`, `ui/screens/tasks/SmartListsAndBoards.kt`, `ui/screens/cloud/CloudSyncScreen.kt`, `ui/screens/settings/SettingsScreen.kt`

## 5. Verification Results & Environment Limitations
- **Compilation**: `compile_applet` **PASSED** (clean debug APK compilation with AGP 9.1.1 / Kotlin 2.4.21).
- **Unit & Robolectric Test Suite**: `./gradlew :app:testDebugUnitTest --rerun --console=plain` **PASSED** (**19 tests total**: all 13 pre-existing unit, Room, domain, Cloud, and end-to-end Compose UI tests + 6 `LiquidGlassDesignSystemTest` tests covering API tier resolution, virtual emulator `AUTO` protection, material opacity/accessibility contracts, `GlassBackdropHost` Layer A recursion isolation, and the Showcase UI in light & dark modes).
- **Stability & Performance Hardening**:
  - Strict Layer A / Layer B `LocalGlassBackdrop` isolation with `isRecording` and `isReleased` guards eliminates any recursive `RenderNode` cycles.
  - Non-recomposing bounds tracking, draw-phase press scaling, placement-phase `IntOffset` pill animations, and zero-backdrop-replay `TINTED` primary controls eliminate UI jank and redundant GPU overdraw.
  - All ViewModel `combine` flows execute off the main thread (`Dispatchers.Default` + `distinctUntilChanged()`), Focus timer state is scoped strictly to the Focus destination, Calendar month badge counts run in `O(N)`, and startup `DailyDigestWorker` scheduling runs asynchronously on `Dispatchers.IO`.
- **Environment Limitations**: This cloud build container does not include a physical Android device or GPU-accelerated emulator (`adb`/instrumented tests are unavailable). AGSL `RuntimeShader` and `RenderEffect` blur paths are verified architecturally with defensive `runCatching` fallbacks and tier/material unit tests, while hardware GPU visual rendering and real-device frame-time profiling should be validated on a physical Android 13+ (API 33+) device via the debug-only **Design System Lab** in **Settings -> Developer**.

## 6. Migration Progress Tracker
- [x] Stage 1: Baseline audit & migration plan documented
- [x] Stage 2: Design tokens, typography, preferences & 3-tier Liquid Glass engine
- [x] Stage 3: Reusable Liquid Glass & content component library
- [x] Stage 4: Debug-only Design System Showcase & live backdrop lab
- [x] Stage 5: App Shell, Today & Focus migration
- [x] Stage 6: Calendar, Courses, CourseDetail, Exams, Analytics, SmartLists, CloudSync & Settings migration
- [x] Stage 7: Unit & Robolectric verification tests, final build & documentation update
