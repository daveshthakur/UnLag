# UnLag — Stage 4: Quality and Speed Audit Report

## 1. Responsive Layout Verification
- **Breakpoints (`ResponsiveLayout.kt`):**
  - `< 350dp` (Narrow Phone e.g., `320dp`): 1 catalog column, `12dp` horizontal padding, compact stacking in `FpsArcGaugeHero` (`< 330dp`), wrapping `FlowRow` action pills in `SettingsList` & `ProfileBadgesSheet`.
  - `350dp..599dp` (Standard Phone e.g., `360dp`, `390dp`): 2 catalog columns, `16dp` horizontal padding.
  - `600dp..1023dp` (Tablet e.g., `768dp`): 3 catalog columns, `24dp` horizontal padding, centered content containers (`MaxCatalogWidth = 1200.dp`, `MaxDetailWidth = 920.dp`, `MaxReadingWidth = 760.dp`, `MaxDialogWidth = 540.dp`).
  - `>= 1024dp` (Desktop / Chromebook e.g., `1440dp`): 4 catalog columns, `32dp` horizontal padding, max-width containers keep cards, presets, and legal screens ergonomic and crisp.
- **Safe-Area Insets:** `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` and `navigationBarsPadding()` on bottom sheets/toasts prevent overlap with system gesture bars and cutouts.

## 2. Smooth Scrolling & Performance Engineering
- **Fixed Aspect-Ratio Media (`460f / 215f`):** All grid covers, spotlight cards, and game detail banners lock their aspect ratio before image decode, eliminating layout shift (CLS = 0 equivalent).
- **Shared Coil Image Cache (`ImageLoaderProvider.kt`):** Single shared `ImageLoader` with 15% memory cache + 40MB disk cache (`unlag_cover_cache`) across `GameCard`, `SpotlightFeatureCard`, `GameDetailScreen`, and `ShareCardDialog`.
- **Lazy Virtualization:** `LazyVerticalGrid` uses stable `key` and `contentType` across all item classes (`hero`, `offline`, `error`, `shortcut`, `spotlight`, `header`, `skeleton`, `empty`, `game_card`, `footer`).
- **Debounced Search & Memoization:** `FpsFixerViewModel` debounces live search (`180ms` + `distinctUntilChanged`) before running catalog filtering & sorting; `GameDetailScreen`, `GameCard`, and `DataCheckScreen` memoize derived state with `remember(...)`.
- **Transform/Opacity-Only & Reduced Motion:** Animations mutate scale/translation/alpha via `graphicsLayer`, and respect system `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` via `rememberIsReducedMotion()`.

## 3. Accessibility Audit (WCAG 2.1 AA)
- **Light & Dark Theme AA Contrast (`>= 4.5:1`):** Both Dark (`#040814` / `#091326` / `#102042`) and Light (`#F1F5F9` / `#FFFFFF` / `#E2E8F0`) palettes meet WCAG AA `>= 4.5:1` for primary text, muted metadata, confidence badges, warnings, and primary buttons, verified automatically in `ExampleUnitTest.stage4_wcagContrast_meetsAAAcrossDarkAndLightPalettes`.
- **Focus & Keyboard Navigation:** `Modifier.accessibleFocusRing(...)` draws a high-contrast `2dp` focus border on D-pad / Tab focus across cards, chips, dialogs, sliders, and toolbar buttons; search and FPS forms configure `ImeAction.Search`, `ImeAction.Next`, and `ImeAction.Done`.
- **Tap Targets & Content Descriptions:** Interactive buttons, icon buttons, genre chips, and menu rows enforce `>= 44dp–48dp` touch targets and provide localized `contentDescription` labels.

## 4. Offline & Error States
- **Live Network Monitor (`ConnectivityHelper.kt`):** Observes Android `ConnectivityManager` callbacks and renders an offline status banner with a **Retry** action (`offline_status_banner`, `detail_offline_banner`) and image retry button on failed Steam covers.
- **Skeleton Loaders & Empty/Error States:** Displays 6 animated opacity skeleton cards during catalog load, dedicated **Reset Filters** empty state when a genre filter has zero matches, **Request Game** empty state for unmatched searches, and catalog error retry card if catalog parsing yields zero titles.

## 5. PWA Equivalent Mapping (Native Android)
- **Offline Data Cache:** `games.json` is bundled directly in APK assets, PC specs/badges/wins/reports persist locally in versioned `SharedPreferences`, and downloaded cover art is cached on disk (`unlag_cover_cache`).
- **Adaptive / Maskable Launcher Icon:** Configured via `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`.
- **Post-First-Tune Shortcut Prompt:** `PinShortcutHelper` (`ShortcutManagerCompat.requestPinShortcut`) is revealed only after `Badge.FIRST_TUNE` is unlocked and dismissible persistently.

## 6. Performance Budget & Lighthouse Scope Note
- **Note on Web Lighthouse:** Google Lighthouse audits browser DOM / HTTP URLs and cannot execute against a compiled native Android APK directly. Equivalent Android performance and accessibility checks were verified instead:
  - Build compiles cleanly with `compile_applet`.
  - Robolectric Compose layout & WCAG contrast suites (`gradle :app:testDebugUnitTest`) verify zero horizontal overflow, `>= 44dp` touch targets, `>= 4.5:1` contrast in Light & Dark modes, debounced filtering, and state transitions.

## 7. Test Matrix (`320` / `360` / `390` / `768` / `1440` dp × Light & Dark)

| Viewport Width | Columns | Light Mode Status | Dark Mode Status | Verification Method |
|---|---|---|---|---|
| **320 dp** (`w320dp-h640dp`) | 1 col | Pass (no overflow, 48dp targets, AA) | Pass (no overflow, 48dp targets, AA) | `ExampleRobolectricTest.stage4_matrix_320dp_*` |
| **360 dp** (`w360dp-h800dp`) | 2 cols | Pass (no overflow, 48dp targets, AA) | Pass (no overflow, 48dp targets, AA) | `ExampleRobolectricTest.stage4_matrix_360dp_*` |
| **390 dp** (`w390dp-h844dp`) | 2 cols | Pass (no overflow, offline/skeleton/pin states) | Pass (no overflow, empty-filter reset) | `ExampleRobolectricTest.stage4_matrix_390dp_*` |
| **768 dp** (`w768dp-h1024dp`) | 3 cols | Pass (centered MaxCatalog/Detail, AA) | Pass (centered MaxCatalog/Detail, AA) | `ExampleRobolectricTest.stage4_matrix_768dp_*` |
| **1440 dp** (`w1440dp-h900dp`) | 4 cols | Pass (MaxCatalogWidth = 1200dp, AA) | Pass (MaxCatalogWidth = 1200dp, AA) | `ExampleRobolectricTest.stage4_matrix_1440dp_*` |
