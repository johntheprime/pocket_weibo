# Settings Hub, Themes & UI Style — Design and Rationale

Status: shipped with **F-102, version 3.95.0 (275)** (commits `9399beb`, `9cbb244`).
Companion documents: [FEATURE.md](FEATURE.md) (shipped ledger), [RULES.md](RULES.md) (project contracts),
[REVIEW.md](REVIEW.md) (engineering reviews and backlog).

This document records **what was built, why each choice was made, which alternatives were rejected, and how
future work should extend the system without breaking its invariants**. Read it before adding settings,
themes, or post-card style options.

---

## 1. Problem statement

The previous settings screen was a single flat `LazyColumn` that mixed four different jobs:

1. **Navigation** (identities, schedules, export settings).
2. **Simple preferences** (thumbnails, compose back action, calendar sync).
3. **Dense widgets** (font-size chip rows, four language chips, shake reminder times, three-day backup
   decryption, storage measurement, diagnostic log controls).
4. **Explanatory copy** (long paragraphs pasted between controls).

Consequences reported by the user and visible in the code:

- **No scannable hierarchy.** Section titles used one typographic style while inline content blocks had their
  own bold headings, padding, and colors. It read like unrelated pieces stitched together.
- **High cognitive load for simple users.** Destructive and diagnostic tools sat in the same visual flow as
  everyday preferences, and the "advanced" group was collapsed without a clear reason to open it.
- **Every new preference copied layout code.** `FilterChip` rows, switch rows, and white `Surface` blocks were
  duplicated across section files, so visual inconsistencies accumulated.
- **No theme seam.** Screens referenced top-level color constants (`WeiboOrange`, `GrayDark`, `Background`,
  ...). Dark mode only partially adapted because many call sites used literals, and swapping an entire visual
  identity was impossible.
- **No presentation customization.** Users could change font scale and thumbnails, but not whether a post card
  shows avatar/author/timestamp, or whether action buttons are icon-only or icon-plus-label.

The product tension is explicit: **minimalist users want calm, concise defaults; power users want deep,
granular tweaks.** The design resolves this with progressive disclosure rather than one compromise screen.

---

## 2. Goals, non-goals, and design principles

### Goals

- Make the default settings page a calm, scannable list of grouped cards where every row uses one visual and
  interaction grammar.
- Move dense or risky workflows to focused subpages while keeping the main page informative at a glance
  (current value summaries).
- Keep advanced customization (card element visibility, button presentation, diagnostics, compose back
  behavior) one level down and collapsed by default.
- Introduce a **theme system** that owns colors, corners, and overall identity for the whole app, plus
  light/dark/system mode, with instant switching and previews.
- Introduce a **user style overlay** that independently controls what elements post cards show and how action
  buttons are presented.
- Make adding a future setting, theme, or style option a **data edit** rather than a new layout implementation.
- Preserve all existing behaviors and persisted data; no database migration, no backup-contract change, all
  strings localized in `values/`, `values-en/`, and `values-zh-rTW/`.

### Non-goals (for F-102)

- No Room schema or backup format change. UI preferences stay device-local, consistent with existing
  `ui_prefs` entries (language, font scale, thumbnails, dynamic color).
- No big-bang rewrite of every screen. The theme bridge restyles existing call sites globally; migrating
  untouched screens to direct tokens is incremental.
- No arbitrary user-authored themes, color pickers, or theme import/export.
- No style controls for post detail, comment sheet, title bar, or tab bar yet. The model has an explicit seam
  for these.
- No dependency additions (no JSON serialization library for the style codec).

### Principles used to resolve trade-offs

| Principle | Application |
|---|---|
| Calm by default, depth on demand | Advanced section collapsed; dense controls moved to subpages. |
| One row grammar | Every settings row is a typed `SettingsItem` rendered by shared components. |
| Theme is identity; style is presentation | Theme owns palette + shapes; `UiStyle` owns visibility + button presentation. |
| Tokens over literals | New UI reads `PocketTheme.colors` / `PocketTheme.shapes`; legacy aliases bridge old call sites. |
| Data over bespoke layout | Adding a row means adding an item; bespoke content uses `SettingsItem.Custom` inside a card. |
| Safe evolution | Missing/corrupt preferences fall back to defaults; new style fields default to current behavior. |
| Accessibility is not optional | Radio/switch semantics, labels for values, row-wide tap targets, endonyms for languages. |

---

## 3. Information architecture

### 3.1 Settings home

| Section | Rows | Row type / destination |
|---|---|---|
| **Appearance & language** | Theme | Nav, value = theme name, summary = mode + theme summary → Theme page |
| | Interface language | Nav, value = current language → single-choice dialog (recreates activity) |
| | Display & reading | Nav, summary = UI % · post % · orientation → Display page |
| **Content & identities** | Identities | Nav → existing identity list |
| | Identity schedule | Nav → existing schedule screen |
| **Reminders** | Shake to remind | Nav, summary = evening/next-morning times → Shake page |
| | System calendar | Nav, value = on/off → Calendar sync page |
| **Data & backup** | Export data | Nav → existing export dialog |
| | Export settings | Nav → existing export settings screen |
| | Import data | Nav → existing import dialog |
| | Automatic text backup | Nav, summary = cadence → Auto backup page |
| | Restore reminders & schedules | Nav → file picker (existing action) |
| | Storage | Nav, summary = usage/cache → Storage page |
| **Advanced** (collapsed) | Style presets | Nav → Style presets page (Living / Zen / Focus bundles) |
| | List & comment colors | Nav → Surface color page (list / detail / comment tints) |
| | Post card style | Nav, value = button style → Post card style page |
| | Compose · when going back | Nav, value = current action → Compose back page |
| | Diagnostic log | Nav, value = on/off → Diagnostic log page |
| **About** | App info block | `Custom` info block with version, description, authors |
| | Project | Nav → GitHub repository |
| | License | Nav → MIT license URL, value = "MIT License" |

Why this grouping:

- **Frequency and intent first.** Everyday appearance, language, and reading settings sit at the top;
  identity/inbox configuration follows; data safety tools are grouped together; destructive/diagnostic tools
  are last before About and collapsed.
- **No duplicated controls.** Language is a dialog, not four chips in the page. Calendar sync and shake times
  are value rows that open focused pages, so state-heavy permission flows never push the home list around.
- **Values are visible before tapping.** Theme name, language, font percentages, reminder times, calendar
  state, backup cadence, and advanced current values are summarized in the row trailing area or summary.
- **About is not mixed with settings.** It is a quiet read-only card at the bottom, matching how users look
  for version and license information.

### 3.2 Subpages

Navigation stays in `MeSettingsScreen` using a `rememberSaveable` route string (`PAGE_*` constants in
`SettingsSupport.kt`). Each page is a small composable that preserves the exact previous logic and persistence
calls; pages are separated by responsibility to respect the 500-line file budget.

| Route | Page | File | Preserved behavior |
|---|---|---|---|
| `theme` | Theme | `SettingsThemePages.kt` | Theme selection, light/dark/system mode, preview cards, instant apply |
| `display` | Display & reading | `SettingsThemePages.kt` | UI/post font steps, orientation, feed thumbnails, dynamic color (Android 12+) |
| `shake` | Shake to remind | `SettingsReminderPages.kt` | Evening/morning time pickers via shared `PocketTimePickerDialog`, collapsed help |
| `calendar` | System calendar | `SettingsReminderPages.kt` | Runtime calendar permission request, backfill, partial-failure toast, disable removes events |
| `auto_backup` | Automatic text backup | `SettingsDataPages.kt` | Last backup day, 3-day slot listing, per-slot decrypt/share, decrypt-from-file |
| `storage` | Storage | `SettingsDataPages.kt` | Measure data/cache on IO, clear cache, re-measure |
| `presets` | Style presets | `SettingsPresetsPage.kt` | Curated `UiStyle` bundles (living / zen / focus) applied as editable starting points |
| `surface` | List & comment colors | `SettingsSurfacePage.kt` | Independent `SurfaceTone` for post list, detail and comment cards (AUTO = theme-derived distinct tints) |
| `post_style` | Post card style | `SettingsAdvancedPages.kt` | Element toggles, action toggles, button presentation, per-group reset |
| `chrome` | Interface & navigation | `SettingsChromePage.kt` | Bottom tab style; Photo/Discover tab visibility; Home title/search/quick-access/more visibility; Home title default/app name/custom text; per-group reset |
| `compose_back` | Compose back behavior | `SettingsAdvancedPages.kt` | Discard / Ask first / Save draft |
| `diagnostic` | Diagnostic log | `SettingsAdvancedPages.kt` | Capture toggle + buffer sync, export text file, clear buffer |

`ExportSettingsScreen` remains a separate route owned by `MainActivity` (opened from Settings), now using the
same `SettingsSubpage` shell and shared `ExportOptionsContent` rows with a restore-defaults control. The
collapsed Advanced section also exposes a global "restore all advanced defaults" action while every style
group subpage (post card, chrome, photo, detail, discover, surface, presets, compose back) has its own
per-group restore button; Display & reading likewise restores its own defaults.

Subpage back handling: each `SettingsSubpage` registers `BackHandler(onBack)`. Because it is composed deeper
than `MainActivity`'s `SwipeBackHandler`, system Back closes the subpage before closing Settings. The edge
swipe gesture still belongs to the outer `SwipeBackHandler` and closes Settings; this is a known polish item.

---

## 4. Visual and interaction system

All settings UI is rendered from `ui/settings/`:

- `SettingsSectionLabel` — 12sp semibold, secondary text, slight tracking, 20dp top / 8dp bottom. When
  `onToggle` is supplied it becomes an expandable header with an optional action word ("Expand"/"Collapse")
  and chevron. Used for the collapsed Advanced group.
- `SettingsGroupCard` — rounded surface (`shapes.groupCorner`), 1dp border at 60% divider alpha. Rows are
  separated by 0.6dp dividers inset to align with text (58dp when the next row has an icon tile, else 14dp).
- Row anatomy — 32dp rounded icon tile (`accentSoft` background, accent icon; danger variant for destructive
  actions), title 15sp medium, optional 12sp secondary summary up to two lines, optional 13sp trailing value
  up to 132dp, trailing chevron/switch/control. Minimum height 56dp; disabled rows fade to 45% alpha.
- `Toggle` rows are tappable across the whole row and also expose the trailing Material switch; both paths
  call the same callback.
- `Choice` items present equal-width chips (`SettingsChoiceChips`) in one row (`columns = 0`) or a wrapping
  grid (`columns = 2`, used for four-time-format export choices and language dialog alternatives). Chips are
  semantic radio buttons with selected accent border/soft fill.
- `SettingsRadioOption` renders multi-line choices (PNG resolution export options).
- `SettingsPillButton` is the only button style for subpage actions (tonal/primary/destructive).
- `SettingsDisclosureRow` hides explanatory copy behind a "Details" row (shake help, calendar sync hint).
- `SettingsSelectionDialog` is a generic single-choice dialog used for interface language.

Rationale for these details:

- **Icon tiles give quick recognition** without turning rows into loud controls; they reuse the accent family
  so themes automatically re-skin them.
- **Trailing values** answer "what is it set to?" without opening the page.
- **Summaries are capped** so descriptions cannot become paragraphs on the home page; long explanations are
  moved into subpage notes or disclosures.
- **One card per group** makes section boundaries visible through background contrast instead of relying on
  dividers between every row.
- **Subpages use the same `WeiboTitleBar`** as the rest of the app plus a thin divider and a vertical scroll
  column with `weight(1f)`, so headers stay fixed and content scrolls correctly under edge-to-edge insets.

Every row type also carries a `key` for stable identity; it is currently informational in Column rendering but
lets a future switch to `LazyColumn` add stable keys without changing model call sites.

---

## 5. Settings framework and how to extend it

### 5.1 Model

`ui/settings/SettingsModels.kt` defines a sealed `SettingsItem`:

| Type | Purpose | Trailing affordance | Interaction |
|---|---|---|---|
| `Nav` | Navigate to page/dialog or run an external action | Optional value + chevron | Row click, optional disabled |
| `Toggle` | Boolean preference with a switch | Material 3 switch themed from palette | Row click or switch toggles |
| `Action` | Inline action (export, restore, clear buffer) | Optional value + chevron, destructive tint | Row click |
| `Choice` | Inline single-choice chips with title/summary/icon | Chip group | Chip click |
| `Custom` | Escape hatch inside a card (preview/info/disclosure) | Caller-defined | Caller-defined |

A `SettingsSection` bundles an id, title, and items. Home sections are composed in
`SettingsHomeSections.kt` and rendered as `SettingsSectionLabel` + `SettingsGroupCard(items)`. Pages compose
cards the same way.

### 5.2 Why a declarative model instead of a registry or code generation

Considered alternatives:

1. **Keep writing row functions per section** — flexible but that is exactly what produced the inconsistent
   styles and duplicated padding. Rejected.
2. **A `Preference<T>` registry with key → flow → setter, rendered generically** — tempting for "zero code"
   settings, but Compose state must be collected in composition and callbacks need access to
   `Context`/`CoroutineScope`/activity recreation/permission launchers. A reflection-like registry would end up
   injecting a `SettingsScope` anyway and hide special flows (navigations, dialogs, exporters).
3. **Sealed `SettingsItem` composed in composables** — keeps state binding explicit and testable in the
   composable while still guaranteeing uniform layout via shared renderers. Chosen.

Trade-off: adding a row still touches a section file, but it is one typed expression with no layout code.

### 5.3 Recipe: add a simple preference

1. Add keys/flow/setter to `UiPreferences` or `BackupPreferences` (single source of truth).
2. Add localized strings to **all three** `values/`, `values-en/`, `values-zh-rTW/` files.
3. Append a `SettingsItem.Toggle` / `Choice` / `Nav` to the owning section in `SettingsHomeSections.kt` (or a
   page). Choose an icon and concise summary; keep explanation short.
4. Add unit tests for normalization/codec if the value is non-trivial.
5. Run `./gradlew test lint assembleDebug`; update the ledger. No layout component should be needed.

### 5.4 Recipe: add a subpage

1. Add a `PAGE_*` constant in `SettingsSupport.kt`.
2. Create a composable wrapping `SettingsSubpage(title, onBack) { ... }` in a page file sized by concern.
3. In `MeSettingsScreen`, add the route branch and a home `SettingsItem.Nav` with a value summary.
4. Preserve any platform flows (permissions, file pickers) in the page itself; keep the hub free of them.
5. Keep nav state in `MeSettingsScreen`; pages own only their feature state.

### 5.5 Recipe: add an advanced option

Add it under the existing collapsed Advanced group (or a new advanced subpage) rather than on the home list.
The rule is: if an option changes discoverable surface behavior or is diagnostic/troubleshooting, it belongs
behind Advanced or a dedicated page.

---

## 6. Theme system

### 6.1 Token model

`ui/theme/ThemeSpec.kt` defines:

- `PocketColors` — semantic tokens: `isDark`, `background`, `surface`, `card`, `surfaceMuted`, `textPrimary`,
  `textSecondary`, `textTertiary`, `accent`, `onAccent`, `accentPressed`, `accentSoft`, `secondary`,
  `divider`, `outline`, `danger`, `success`, `warning`, `likeActive`, `pressedOverlay`, `avatarDefault`.
- `PocketShapes` — `cardCorner`, `groupCorner`, `controlCorner`, `chipCorner`, `cardPadding`,
  `screenPadding`.
- `ThemeSpec` — `id`, localized `nameRes`/`summaryRes`, independent `light`/`dark` palettes, and `shapes`.

Every visual concern is tokenized **once**. A theme is coherent because colors, contrast pairs
(`accent`/`onAccent`), soft fills (`accentSoft`), outlines, and corner radii move together.

### 6.2 Resolution pipeline

```
DataStore ui_prefs
  ├─ theme_id        → ThemeIds.normalize → ThemeSpecs.byId(id) → light/dark palette + shapes
  ├─ appearance_mode → AppearanceMode.resolveDark(mode, isSystemInDarkTheme())
  ├─ dynamic_color   → Android 12+ ColorScheme → dynamicPocketColors(scheme, dark)
  └─ ui_style_v1     → UiStyleCodec.decode → UiStyle
MainActivity (setContent)
  → PocketWeiboTheme(themeId, darkTheme, dynamicColor, uiFontScale, postFontScale, uiStyle)
      → CompositionLocals: LocalPocketColors, LocalPocketShapes, LocalUiStyle, LocalDarkTheme,
        LocalUiFontScale, LocalPostFontScale, LocalDensity
      → MaterialTheme(colorScheme = PocketColors.toColorScheme())
```

Why MainActivity resolves the theme instead of each screen:

- The palette must be available to the entire composition including `Scaffold`, dialogs, and dropdown
  overlays, which are separate windows/popups in Compose.
- Changing appearance mode must recompose all screens; collecting flows once at the root guarantees that.
- Pages remain pure consumers of `PocketTheme.colors` / `PocketTheme.shapes` / `PocketTheme.style`.

### 6.3 Legacy color bridge (and its caveat)

`ui/theme/Color.kt` keeps the old names (`WeiboOrange`, `Background`, `Surface`, `GrayLight`, `GrayMiddle`,
`GrayDark`, `Divider`, `TabBackground`, `TabSelected`, `TabUnselected`, `TodoPending`, `TodoDone`), but each is
now a `@Composable @ReadOnlyComposable` getter reading the active `LocalPocketColors`.

Why this was chosen:

- The app had roughly 600 references to those names across ~50 files. Replacing every call site in the same
  change would have been a large, risky diff unrelated to the settings redesign.
- With the bridge, every existing screen adopting the theme is automatic, including dark mode correctness
  (for example `GrayDark` becomes `textPrimary` instead of staying a hard-coded dark gray).
- It kept the feature small enough to verify.

Trade-off and rule:

- Composable getters cannot be called from non-composable lambdas or constant initializers. Two real cases in
  `SelectableCopy.kt` and `TopicText.kt` hoist `val linkColor = WeiboOrange` before `remember { ... }` and
  include it in the key. Any future compile error of this shape is fixed by hoisting, not by reverting to a
  literal.
- **New/modified UI should use `PocketTheme.colors.*`, `PocketTheme.shapes.*`, and `MaterialTheme` tokens.**
  Legacy aliases exist for untouched screens and should be migrated opportunistically.
- Some surfaces still use literal colors (for example the warm paper gradient in `PostDetailSurface.kt` and
  scattered `Color.White` usages). They are not yet theme-aware; see §12.

### 6.4 Built-in themes

| ID | Name | Light identity | Dark identity | Shape character |
|---|---|---|---|---|
| `paper` (default) | Warm Paper / 暖纸 | Warm gray canvas, white cards, amber-orange accent `#FD8225` | Charcoal surfaces, brighter orange `#FF9A45`, dark text on accent | Balanced 12/16/10 corners |
| `ink` | Ink / 墨白 | Near-monochrome editorial: off-white canvas, black accent `#1E1E1E`, restrained danger | Black surfaces, warm white accent `#F5F5F0`, dark text on accent | Sharper 8/12/8 corners |
| `pine` | Pine / 松绿 | Calm off-white/green canvas, green accent `#2F7D58` | Deep forest surfaces, mint accent `#6FCB9F` | Softer, rounder 14/18/12 corners |
| `ocean` | Ocean / 海蓝 | Cool pale-blue canvas, blue accent `#2F6FB5` | Deep navy surfaces, sky accent `#7DB5F2` | Medium 12/16/10 corners |

Rationale:

- **Curated, not infinite.** Four themes demonstrate that a theme changes identity, not just one accent
  color. Every palette pairs `accent` with a readable `onAccent` and `accentSoft`; users do not need to
  understand contrast rules.
- **Independent light and dark palettes.** Dark mode is not a mechanical inversion; for example `paper`
  brightens the accent in dark mode and sets `onAccent` to a dark ink tone for contrast, while `ink` flips to
  a light accent.
- **Shapes are part of identity.** `ink` is crisp with 8dp corners; `pine` is soft with 14–18dp corners.
- **Theme names/summaries are localized**, while preview swatches are drawn from each theme's light/dark
  palette using the active dark state, so the picker shows what the user will actually get.

Default compatibility: `paper` preserves the previous light palette family (with slightly improved contrast
for secondary/primary text), and `theme_id` missing or invalid normalizes to `paper`.

### 6.5 Appearance mode

`appearance_mode` stores `system`, `light`, or `dark`. `AppearanceMode.resolveDark(mode, systemDark)` maps
`light -> false`, `dark -> true`, else delegates to `isSystemInDarkTheme()`. This is separate from the
theme: users can like `ink` in light mode while keeping system dark switching.

### 6.6 Dynamic color (Material You)

The previous `dynamic_color` boolean is retained unchanged. When enabled on Android 12+:

- `dynamicLightColorScheme` / `dynamicDarkColorScheme` are generated from the wallpaper.
- `dynamicPocketColors(scheme, dark)` maps the scheme into the same token set (background/surface/card/
  surfaceMuted/text/accent/onAccent/accentSoft/secondary/divider/outline/danger/likeActive/pressedOverlay/
  avatarDefault), keeping semantic warning/success from the base palette.
- Dynamic colors **override the selected theme's palette** but keep its shape tokens. The Theme page and
  Display page tell the user this; keep that hint if behavior changes.

Why not fold dynamic color into the theme picker now: changing where the preference lives would break users who
already enabled `dynamic_color` and would complicate the "theme ID + appearance mode" model. A future cleanup
can migrate it into a "Dynamic" theme option if desired.

### 6.7 Adding a new theme

1. Pick a stable id; add it to `ThemeIds` (`data/prefs/AppearancePreferences.kt`, also `all`).
2. Add localized name/summary strings in all three locales.
3. Define `light` and `dark` `PocketColors` in `ThemeSpecs.kt` using the `palette(...)` helper; verify
   `textPrimary`/`background`, `accent`/`background`, `surface`/`background`, and `accent`/`onAccent` differ
   and remain readable. Choose optional `PocketShapes`.
4. Create a `ThemeSpec` in `ThemeSpecs.BuiltInThemes`; the picker, normalization, and resolution update
   automatically. `ThemeSpecsTest` validates flags, token distinctness, shape positivity, and coverage of
   `ThemeIds.all`.
5. Check dark and light rendering on the settings page, settings subpages, title/tab bars, dropdowns, post
   cards, dialogs, and switches. Update the tests if new invariants are introduced.

---

## 7. UI style overlay (`UiStyle`)

### 7.1 Boundary: theme vs. style

- **Theme** = identity: colors, surfaces, corner radii, gutters. Changing theme restyles everything; users
  expect their card visibility choices to persist.
- **Style** = information density/presentation within that identity: which post-card elements are visible,
  which actions exist, whether action buttons carry labels.

Keeping them independent means a user can pair a minimal card with any theme, and switching from `paper` to
`ink` does not silently change which elements they hid.

### 7.2 Model (`data/prefs/UiStyle.kt`)

`PostCardStyle` fields (all default to current behavior):

| Field | Default | Effect |
|---|---|---|
| `showAvatar` | true | Author avatar at top-left |
| `showAuthor` | true | Author name line |
| `showTimestamp` | true | Relative timestamp in meta row |
| `showPinnedBadge` | true | Pin icon beside timestamp |
| `showReminderBadge` | true | Orange reminder badge when a reminder exists |
| `showImageIndicator` | true | Image icon/count beside time when thumbnails are off |
| `showActionRow` | true | Bottom Share/Remind/Comment row |
| `showShareAction` | true | Share button |
| `showRemindAction` | true | Remind button |
| `showCommentAction` | true | Comment button |
| `actionButtonStyle` | `ICON_ONLY` | `ICON_ONLY` or `ICON_WITH_LABEL` |

`UiStyle` is a container (`postCard: PostCardStyle`, `chrome: ChromeStyle` since F-103) so future domains can
be added without breaking the codec shape or callers: e.g. `val postDetail: PostDetailStyle =
PostDetailStyle()`. This is the deliberate extension seam for detail cards, comment sheets, and other
surfaces.

`ChromeStyle` fields (F-103, all default to stock behavior):

| Field | Default | Effect |
|---|---|---|
| `tabBarItemStyle` | `ICON_AND_LABEL` | Bottom tabs show `ICON_AND_LABEL`, `ICON_ONLY`, or `LABEL_ONLY` |
| `showHomeSearch` | true | Home top-left search button; when off the search bar/state is cleared |
| `showHomeTitle` | true | Show the Home title in the top bar; off leaves center empty |
| `showHomeQuickAccessMenu` | true | Title dropdown arrow + quick-access sheet; gated by `showHomeTitle` |
| `showHomeMoreMenu` | true | Top-right "Quick access" more dropdown menu |
| `homeTitleMode` | `DEFAULT` | Home title source: localized default, `app_name`, or `CUSTOM` |
| `homeCustomTitle` | `""` | Custom Home title (trimmed, max 24 chars; blank falls back to default) |

`ChromeStyle.resolvedHomeTitle(defaultTitle, appName)` is the single pure resolution rule used by
`HomeTopBar` (extracted from `HomeScreen` to keep the 500-line budget); it is unit-tested. Tab bar rendering
in `WeiboBottomTabBar` consumes `tabBarItemStyle` and preserves the existing 56dp bar height and plus button.

### 7.3 Persistence and codec

Stored in DataStore under `ui_style_v1` as a compact `key=value;...` string:

```
v=1;pc.avatar=1;pc.author=1;pc.time=1;pc.pin=1;pc.reminder=1;pc.image=1;
pc.actions=1;pc.share=1;pc.remind=1;pc.comment=1;pc.button=icon;
ch.tabs=both;ch.home_search=1;ch.home_title=1;ch.home_quick_menu=1;
ch.home_more=1;ch.title_mode=default;ch.title_custom=
```

`UiStyleCodec` rules:

- `decode(null/blank)` returns `UiStyle.Default`.
- Missing or unknown keys are ignored; every missing field falls back to its default.
- Boolean accepts `1/true/yes/on` and `0/false/no/off`; anything else keeps the default.
- `pc.button` uses `ActionButtonStyle.storageValue` (`icon` / `label`); unknown values fall back to
  `ICON_ONLY`.
- F-103 chrome keys (`ch.*`) are additive inside `ui_style_v1`: old payloads without them decode with
  `ChromeStyle()` defaults. `ch.tabs` accepts `both` / `icon` / `label`; `ch.title_mode` accepts
  `default` / `app_name` / `custom`; unknown values fall back to defaults. `ch.title_custom` is
  URL-encoded UTF-8 so `;`, `=`, `%`, spaces and non-ASCII titles round-trip through the key=value format.
- The `v=1` field is written for future migrations; the decoder tolerates any version value.

Why key-value instead of JSON/protobuf/individual DataStore keys:

- **No dependency and no protobuf plugin.** The project intentionally keeps the dependency graph small.
- **One key, atomic write, trivial reset.** `setUiStyle` overwrites one string; reset writes
  `UiStyle.Default`.
- **Forward/backward tolerant.** A newer app can add keys; an older app ignores them and still loads the
  rest with defaults. No crash path from corrupted preferences.
- **Pure unit-testable.** `UiStyleTest` covers round-trip, partial payloads, unknown keys, invalid booleans,
  invalid button styles, and unknown storage values.

If a future change renames a key or changes semantics incompatibly, write `ui_style_v2` and decode `v1`
into the new model; never reuse an old key with different meaning.

**Backup (F-103 rule, `RULES.md` §5):** appearance/UI customization is portable user configuration and is
included in every backup. `UiConfigSnapshot` / `UiConfigBackupCodec` encode theme, appearance mode, dynamic
color, feed thumbnails, UI/post font scale, orientation, compose back action, shake reminder times, and the
whole `UiStyle` (`postCard` + `chrome` + future groups) under the top-level `uiPreferences` key in full JSON
exports (`version: 6`, also ZIP `data.json`) and automatic text backups (`version: 5`). Import overlays only
known fields present in the backup onto current values (missing/invalid keeps current/default, unknown keys
ignored); old backups without `uiPreferences` leave preferences untouched. Local codec stays `ui_style_v1`;
backup JSON carries its own `version: 1`. Language/diagnostic capture remain device-level and excluded.
Reset is available per page (post-card style pill, defaults via re-selecting options).

### 7.4 PostCard integration

`PostCard` reads `PocketTheme.style.postCard` and `PocketTheme.colors`/`shapes`:

- Header renders only if avatar, author, or any meta element is enabled. If all header elements are hidden,
  the body starts at the top padding of the card.
- Meta row renders timestamp/pin/image indicator/reminder badge independently; if author is hidden but meta
  is shown, meta moves up with no extra top gap.
- Image thumbnails/gallery behavior is unchanged (still driven by the existing `showThumbnails` preference);
  `showImageIndicator` only gates the fallback badge when thumbnails/images are not shown.
- If `showActionRow` is false, all three action buttons are hidden. If it is true, individual `show*Action`
  flags control each button; spacing is inserted only between visible buttons.
- In `ICON_WITH_LABEL` mode, each button shows the existing icon followed by the localized label and count;
  in `ICON_ONLY` mode the previous icon + 20dp count slot layout is preserved.
- Accessibility: the interactive row carries a merged content description combining label and count (icon is
  decorative), so label mode does not double-announce.
- Like/active, press feedback, card background, avatar fallback color, pin, reminder badge, and separators all
  read theme tokens rather than literals.

### 7.5 Adding a new style option

1. Add a field with a default that preserves current behavior (`true` for visibility, existing enum value
   otherwise) to `PostCardStyle`, `ChromeStyle`, or a new nested style domain in `UiStyle`.
2. Add a stable codec key and encode/decode handling in `UiStyleCodec`; add tests for default, custom value,
   and malformed input.
3. **Backup rule:** add the field to `UiConfigSnapshot` (if it is a new top-level preference) and to
   `UiConfigBackupCodec.encode/decodeStyle` with tolerant overlay semantics; update
   `UiConfigBackupCodecTest` and `UiConfigBackupRepositoryTest` for round-trip and legacy compatibility.
4. Consume it in the target composable via `PocketTheme.style`.
5. Add a `SettingsItem.Toggle`/`Choice` in the owning advanced page (`SettingsAdvancedPages.kt` for post
   cards, `SettingsChromePage.kt` for chrome/navigation) under the relevant section; keep the reset-to-default
   pill and disabled child rows gated appropriately.
6. Add localized strings in all three locales.

---

## 8. Persistence and compatibility summary

| DataStore key | Values | Default | Notes |
|---|---|---|---|
| `theme_id` | `paper`, `ink`, `pine`, `ocean` | `paper` | Unknown values normalize to `paper` |
| `appearance_mode` | `system`, `light`, `dark` | `system` | Resolved with system dark flag |
| `ui_style_v1` | encoded style string (`pc.*` + `ch.*`) | `UiStyle.Default` | Tolerant codec; additive keys; versioned payload |
| `dynamic_color` (existing) | boolean | false | Retained; overrides theme palette on Android 12+ |
| `feed_thumbnails`, font scales, orientation, compose back, shake times (existing) | unchanged | unchanged | Now also included in `uiPreferences` backups |
| language, diagnostic capture (existing) | unchanged | unchanged | Device-level; not in backups |

- **No Room change**, no migration. Backup contract extends additively (F-103): full JSON `version: 6` and
  auto backup `version: 5` add optional `uiPreferences`; older files (`1`–`5` / `1`–`4`) still import.
  `RULES.md` §5 owns the full contract and the mandatory future-compatibility rule.
- Existing users upgrade to defaults that match previous appearance and behavior.
- DataStore write failures are not specially handled (same as existing prefs): values simply remain at last
  persisted state.

---

## 9. Code map

```
data/prefs/
  AppearancePreferences.kt   ThemeIds, AppearanceMode (normalize + resolveDark)
  UiStyle.kt                 ActionButtonStyle, PostCardStyle, TabBarItemStyle, HomeTitleMode,
                             ChromeStyle, UiStyle, UiStyleCodec
  UiConfigBackup.kt          UiConfigSnapshot, UiConfigBackupCodec (portable backup JSON, F-103)
  UiPreferences.kt           themeId/appearanceMode/uiStyle flows + setters; read/restore/apply UiConfig

ui/theme/
  ThemeSpec.kt               PocketColors, PocketShapes, ThemeSpec, composition locals
  ThemeSpecs.kt              4 built-in palettes/themes, byId lookup
  Theme.kt                   PocketTheme accessor, PocketWeiboTheme, dynamic mapping, Material scheme
  Color.kt                   Legacy color names as @Composable token getters

ui/settings/                   (shared, reusable settings framework)
  SettingsModels.kt          sealed SettingsItem, SettingsChoice, SettingsSection
  SettingsRows.kt            section label, group card, row renderers, subpage shell, note, dialog
  SettingsControls.kt        icon tile, choice chips, pill button, radio option, disclosure row

ui/screens/me/
  MeSettingsScreen.kt        hub shell, page routing, BackHandler, export/import/timer dialogs
  SettingsHomeSections.kt    home sections built from SettingsItem lists
  SettingsAboutSection.kt    about info block + repo/license rows
  SettingsThemePages.kt      theme picker page (preview cards) + display/reading page
  SettingsReminderPages.kt   shake reminder + calendar sync pages
  SettingsDataPages.kt       auto backup + storage pages
  SettingsAdvancedPages.kt   post card style + compose back + diagnostic log pages
  SettingsChromePage.kt      interface & navigation page (tab style, Home title/search/menus, title text)
  SettingsSupport.kt         route constants, URL constants, time/version/language/style label helpers
  SettingsDialogs.kt         existing export/import dialogs (logic untouched)
  ExportSettingsScreen.kt    export settings page using SettingsSubpage + ExportOptionsContent

ui/screens/home/
  HomeTopBar.kt              Home title/quick-access/search/more-bar honoring ChromeStyle (extracted from HomeScreen)

ui/components/
  PostCard.kt                consumes PostCardStyle + theme tokens
  ExportOptionsPanel.kt      export customization rows using shared settings components
  WeiboBottomTabBar.kt       uses theme onAccent instead of literal white for plus icon
```

Removed files: `SettingsComponents.kt`, `SettingsDisplayStorageSections.kt`,
`SettingsLanguageAboutSections.kt`, `SettingsShakeSections.kt`, `SettingsBackupSections.kt`,
`SettingsComposeCalendarSections.kt` (replaced by the files above; no external call sites remained).

Layering rule: `data/prefs` holds plain models/codecs; `ui/theme` resolves tokens; `ui/settings` renders
generic rows; `screens/me` wires state and product flows; `ui/components` consumes theme/style. Avoid
importing screen pages from `ui/settings` (only shared components flow downward).

---

## 10. Implementation sequence (why it was ordered this way)

1. **Theme core first** (`ThemeSpec`, palettes, `Theme.kt`, legacy token bridge). This de-risked the largest
   visual change (global color adaptation) before building UI on top of it. The compile check caught exactly
   two non-composable token uses, proving the bridge approach.
2. **Style model and PostCard integration second** (`UiStyle`, codec, `PostCard`). Independent of settings
   navigation; could be verified with unit tests and compile before any page existed.
3. **Settings framework third** (`SettingsItem`, rows, controls, subpage shell). Established one language for
   all pages and kept each page small.
4. **Pages and home migration fourth** (rewrite hub, extract pages, delete old section files, restyle export
   panel). Logic was copied carefully and verified by compile + full gate. `SettingsHomeSections` was split
   into `SettingsAboutSection` to stay under the 500-line budget.
5. **Localization and tests throughout/final pass**: strings added in three locales in one pass; unit tests
   for codec and theme specs; parity test guarded all keys.
6. **Verification and delivery**: `./gradlew test lint assembleDebug` green; version bump MINOR 3.95.0 (275);
   release build installed on the connected device (debug could not upgrade over an existing release
   signature).

---

## 11. Invariants and guardrails

Future changes should preserve these unless a new explicit decision supersedes them:

1. **Settings home rows are `SettingsItem`s inside `SettingsGroupCard`s.** No bespoke row layouts on the hub.
2. **No dead controls or duplicated actions.** One entry point per capability; pages own complex flows.
3. **All user-visible strings exist in three locales.** `StringParityTest` must pass; language option labels
   stay endonyms.
4. **New UI reads theme tokens.** Literal colors require a documented reason; prefer `PocketTheme.colors`/
   `shapes` in new code; migrate legacy alias call sites when touching them.
5. **Every theme defines both palettes and positive shape tokens**; IDs unique; unknown IDs fall back to
   `paper`; palette contrasts (`textPrimary/background`, `accent/background`, `accent/onAccent`) stay
   distinct.
6. **Style defaults preserve current appearance.** New fields default on / previous enum value. Codec stays
   tolerant; version only for incompatible key semantics; round-trip tests updated.
7. **All appearance/UI customization is backed up, additively and tolerantly** (`RULES.md` §5): extend
   `UiConfigSnapshot`/`UiConfigBackupCodec` and both exporters (`exportAllData`, `exportTextOnlyForAutoBackup`)
   with every new style/chrome/preference field; absent/malformed fields on import keep current/default;
   old backups must keep importing without resetting preferences. Bump full export / auto backup versions and
   extend codec + repository tests. Language and diagnostic capture remain device-level unless product adds
   them explicitly to the same contract.
8. **No DB schema impact from presentation features;** backup-format changes are additive/optional and
   documented in `RULES.md` §5 with version history.
9. **Keep source files under 500 lines**; split pages/controls by responsibility (the framework and pages
   are already near the limit — `SettingsRows.kt` is 448 lines, `SettingsHomeSections.kt` 419).
10. **Back handling:** subpage `BackHandler` must remain inside `SettingsSubpage` so system Back exits
    subpages first; hub navigation state stays saveable.
11. **Accessibility:** interactive controls need semantics roles and labels; icon-only controls need content
    descriptions; rows keep at least 56dp touch height.

---

## 12. Known limitations and gaps

These are intentional or accepted for this iteration; future work can pick them up.

- **Style coverage is home feed `PostCard` + app chrome (`WeiboBottomTabBar` bottom tabs and Home top bar).**
  Post detail card, comments, the other title bars, dialogs, and labels inside tab items (only tab style, not
  custom tab names) do not yet honor `UiStyle`. `UiStyle`/`LocalUiStyle` are ready for more domains.
- **Home title customization applies to Home only**; Photo/Discover text, tab names, and app name override
  are not separately editable yet. Custom Home title is limited to 24 chars and blank falls back to default.
- **Backup scope excludes language and diagnostic-capture toggle**; they are device-level, not appearance
  customization. Import applies `uiPreferences` after DB commit best-effort; UI language never changes
  during import.
- **No live preview in Post card style page.** Changes apply immediately to the feed, but the page shows no
  mock card. A preview using `PostCard` with a sample post would improve confidence.
- **Theme preview is a stylized swatch card**, not a live miniature of real components. It accurately shows
  background/surface/accent/text hierarchy but not typography/density.
- **No custom themes.** No accent picker, seed color, font family, or theme import/export. Only four curated
  themes.
- **Appearance mode is independent of theme defaults.** A theme cannot declare "prefer dark"; it only
  supplies both palettes. If needed, add a per-theme preferred mode and fall back to `system`.
- **Cold-start flash:** theme and appearance flows use initial values until DataStore emits (no sync mirror
  like language/orientation). Usually imperceptible; add a SharedPreferences mirror if it becomes visible.
- **Dynamic color overrides theme colors**, which can surprise users who picked a specific theme while
  wallpaper colors are on. The hint text explains this; a future version could turn dynamic colors into a
  theme entry or auto-disable on theme selection.
- **Legacy color bridge limitations:** `@Composable` getters cannot be used in non-composable lambdas;
  remaining literal colors in untouched components (`Color.White`, `PostDetailSurface` gradients) do not
  re-theme automatically. A full contrast and theming audit is still pending.
- **Swipe-back on subpages:** edge swipe is handled by the outer `SwipeBackHandler` and closes Settings rather
  than stepping back one subpage; system Back and title-bar back behave correctly.
- **Settings home uses a scrollable `Column`, not `LazyColumn`.** Fine for the current ~20 rows; switch if
  the list grows large.
- **Advanced expansion state is `rememberSaveable` only** (not persisted across app restarts), which keeps
  the default calm on every fresh launch.
- **Legacy settings strings** from removed layouts remain in `strings.xml`; they are harmless but should be
  pruned only after verifying no call sites remain.
- **No screenshot/UI automation for these screens** (project rule forbids phone screenshots); verification is
  compile + lint + unit tests + manual device testing.

---

## 13. Future improvement roadmap

Priority reflects user value vs effort; treat as proposals, not commitments.

### P1 — visible polish and consistency

- Add a **live mini post-card preview** at the top of Post card style page (sample post rendered with current
  `PostCardStyle`), so toggles show immediate visual feedback on the page itself.
- **Extend `UiStyle` to post detail card** (e.g. author/time/badges/actions style) and optionally to title
  bar action buttons (icon-only vs label) and other chrome controls. Use nested fields with codec keys
  (`pd.*`, etc.), default-on, add page sections, and wire them through `UiConfigBackupCodec` per §5 rules.
- **Theme audit**: replace remaining literals in core surfaces (detail card gradient, composer bars, menus,
  dialogs) with tokens where the visual identity should follow the theme; keep decorative values tokenized.
- **Swipe-back parity on subpages**: allow inner subpage navigation to consume horizontal swipe before the
  outer Settings swipe closes the whole screen.

### P2 — power-user depth

- **Style presets** (e.g. Minimal, Comfortable, Compact) that set multiple `PostCardStyle` fields at once;
  store as derived/default mapping, do not replace the granular fields.
- **Custom theme builder**: start from a built-in theme, pick accent seed, derive `accentSoft`/`onAccent`
  with contrast clamping, persist as a custom theme entry; ensure migration path and picker previews.
- **Settings search / shortcuts**: a lightweight row filter on the hub or deep links into subpages (e.g.
  from troubleshooting screens to Diagnostic log).
- **Theme metadata**: optional preferred dark/light hint per theme, optional font family/density tokens in
  `ThemeSpec` if future typography themes are added.

### P3 — portability and maintenance

- **Optional export/import of appearance preferences** (theme id, appearance mode, UiStyle) as a separate
  UI-settings envelope, not part of content backup; only if users want cross-device consistency.
- **Migrate legacy aliases**: gradually switch screens from `WeiboOrange`/`Gray*` getters to
  `PocketTheme.colors.*`, then delete aliases when zero call sites remain; keeps the model explicit and
  removes the non-composable hoisting caveat.
- **Unify dynamic color with theme model** as a selectable "Wallpaper" theme or appearance sub-option, with
  a migration that maps old `dynamic_color=true` to it.
- **Prune dead strings/resources** left by the old settings layouts via verified-unused search and parity
  test.
- **More tests**: Robolectric/Compose tests for settings row semantics and `PostCardStyle` branching
  conditions where feasible (pure rendering logic can be extracted for unit tests); manual QA covers visual
  output.

---

## 14. Verification and manual QA checklist

Automated:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew test lint assembleDebug
```

- `UiStyleTest` — codec round-trip for post card + chrome fields (including escaped custom title), defaults,
  partial/old payloads, invalid values, button/tab/title enums, Home title resolution.
- `UiConfigBackupCodecTest` — backup JSON round-trip of every portable field, partial/unknown/out-of-range
  values overlay onto current config, missing backup object is a no-op.
- `UiConfigBackupRepositoryTest` — full export (v6) and auto backup (v5) include `uiPreferences` and restore
  on import; legacy backups without `uiPreferences` leave current UI prefs untouched.
- `ThemeSpecsTest` — theme ID coverage/normalization, light/dark palette distinctness, paper defaults,
  appearance mode resolution, dynamic color mapping.
- `StringParityTest` — all keys exist in `values/`, `values-en/`, `values-zh-rTW/`.
- Lint currently reports no warnings in the changed settings/theme/style files.

Manual device QA checklist for future changes:

1. Open Settings from Me; verify sections, spacing, values, and that Advanced is collapsed on fresh launch.
2. Expand/collapse Advanced; open each advanced page; system Back returns to hub (not directly out of
   Settings); title-bar back works.
3. Change theme in Theme page: preview selection updates, full app colors/dialog/switch colors change
   instantly in light and dark; switch appearance modes; verify both system and explicit modes.
4. With dynamic color supported, toggle wallpaper colors and confirm hint and palette override; verify
   disabled state on older Android.
5. Language dialog: switch to each locale; labels stay endonyms; activity recreates and settings remain.
6. Display page: font step changes apply; orientation locks; thumbnails toggle affects home feed.
7. Post card style page: toggle avatar/author/time/badges/actions; verify card layout does not leave gaps;
   switch button style icon-only ↔ icon+label; verify counts and content descriptions; reset restores
   defaults.
8. Reminders: shake time pickers confirm values; calendar sync permission grant/deny/disable paths preserve
   old behavior; help disclosure expands.
9. Data: export/import dialogs, restore timers file picker, auto backup decrypt slots/file, storage measure
   and clear cache; confirm last backup day and missing-slot state.
10. Diagnostic log: capture toggle, export share sheet, clear buffer; About version/URLs.
