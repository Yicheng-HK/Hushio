# HushioNext — AI Architecture & UI Rules (Latest Miuix / HyperOS 4 Glass)

## Hard Constraints
1. Strictly use `top.yukonga.miuix.kmp.*` (pinned to `0.9.5-rc06` in `gradle/libs.versions.toml`).
   - FORBIDDEN imports: `androidx.compose.material.*`, `androidx.compose.material3.*`, `androidx.compose.material.icons.*`, `dev.chrisbanes.haze.*`, `com.google.accompanist.*`.
   - All sound and UI icons use unified `24dp / 1.8px` round-cap **Tabler Icons v3.31.0** outline VectorDrawables (`res/drawable/ic_tabler_*.xml`) plus matching line-art animal icons (`ic_line_*.xml`). Do NOT re-add `miuix-icons-symbol-android` or mix filled silhouettes with outlines.
2. Before implementing or changing any Glass / Blur / Nav / Preference component, inspect the live reference in `_ref/miuix/docs/zh_CN/` or `_ref/miuix/example/shared/src/commonMain/kotlin/`. Never guess APIs from memory.
3. Pure Android Compose target: always use `-android` suffixed Maven coordinates (`top.yukonga.miuix.kmp:miuix-<module>-android:<version>`).
4. Toolchain: AGP `9.5.3` (built-in Kotlin — do NOT apply `org.jetbrains.kotlin.android`), Kotlin Compose Compiler `2.5.0`, JDK `21`, `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`.
5. Edge-to-edge rules in `MainActivity`:
   - Transparent `enableEdgeToEdge` bars.
   - `window.isNavigationBarContrastEnforced = false` (mandatory for Xiaomi HyperOS).
   - Sync `WindowInsetsControllerCompat` light/dark status & nav bar icons on create/resume/focus/config/theme changes.

## Backdrop & Glass Rules
1. Use `rememberLayerBackdrop(backgroundColor = ...)` or `onDrawUnderlay` (never removed `onDraw`).
2. `layerBackdrop(backdrop)` MUST draw an opaque background and MUST EXCLUDE every glass component that samples it (no self-sampling).
3. Overlays (`GlassDialog`, `GlassBottomSheet`, `GlassDropdownPreference`, `Overlay*`) require a Miuix `Scaffold`. Use an outer host `Scaffold` + `pageBackdrop` so dialogs and sheets blur page bars too.
4. NEVER wrap `GlassDialog(...)` or `GlassBottomSheet(...)` in `if (show)`; keep mounted and toggle `show = ...` so exit animations finish.
5. `GlassCard` only draws translucent fills inside glass surfaces (`GlassDialog` / `GlassBottomSheet`); use `Card` on opaque pages.
6. Pass `backdrop` as a `remember` key for objects derived from it (Xiaomi MTK foreground recreation safety).

## Layout, Scroll & Styling
1. For scrollable pages under `GlassTopAppBar`:
   - Modifier order: `.scrollEndHaptic()` -> `.overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })` -> `.nestedScroll(scrollBehavior.nestedScrollConnection)`.
   - Pass `isContentScrolled = listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f`.
   - Do NOT clip `GlassTopAppBar`'s parent container.
2. Prefer Miuix defaults (`CardDefaults.CornerRadius`, `GlassTopAppBarDefaults.HorizontalPadding`, `MiuixTheme.textStyles.*`, `MiuixTheme.colorScheme.*`). Avoid arbitrary Material spacing or `RoundedCornerShape`.
3. Keep `defaultWindowInsetsPadding = true` on `GlassTopAppBar` and `GlassNavigationBar` unless managing insets manually.
4. Verify rendered screenshots on Android 13+ (API 33+).
