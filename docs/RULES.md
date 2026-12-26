# PocketWeibo — project rules and contracts

Project-specific rules for features, fixes, and releases. The generic development process (plan → implement → verify → record → commit, commit/versioning rules, refactoring rules, ledger format, testing strategy) lives in the reusable **`app-dev-playbook`** skill: start at `.agents/skills/app-dev-playbook/SKILL.md` and read the reference for the current job. This file owns only what is specific to PocketWeibo; `AGENTS.md` is the compact project profile.

---

## 0. Workflow (project-specific constraints)

Follow `app-dev-playbook` (`references/workflow.md`). Applied to this repo:

- **One delivery unit per user request** = one commit, with the follow-up `docs: record ... hash` commit replacing `PENDING` in the ledger row.
- **Verify** with `./gradlew test lint assembleDebug` before committing; also run `./gradlew assembleRelease` when touching signing, `app/build.gradle.kts`, or CI/release behavior.
- **Record** user-facing features in `docs/FEATURE.md` and notable fixes in `docs/FIX.md`, with commit hash and date; update `docs/REVIEW.md` when a finding is resolved. Ledgers are written in Chinese.
- **Version bump** is required for shippable app changes; docs-only and CI-only changes do **not** bump the version.
- **Device install** is required after every feature/fix commit when a device is available (docs-only excluded); never take screenshots from the phone. See `AGENTS.md` → Standing rules.
- Do not push or tag unless the user asks.

---

## 1. Localized app (required)

PocketWeibo ships in **three languages**: default locale strings live in `app/src/main/res/values/strings.xml` (Simplified Chinese), with `values-en/strings.xml` (English) and `values-zh-rTW/strings.xml` (Traditional Chinese). Per-app language is controlled in settings (`UiPreferences` / `AppCompatDelegate.setApplicationLocales`) with codes `system`, `zh`, `zh-TW` and `en`.

**For every user-visible change:**

- Add or update the **same string keys** in **all three** `values/` directories (`strings.xml`, and `plurals.xml` where relevant). Do not leave a key missing from any locale used by the UI.
- Language-picker option labels are **endonyms** and stay identical in every locale: `简体中文`, `繁體中文`, `English`. Only the “follow system” label is localized.
- Prefer `stringResource(R.string.*)` in Compose and `context.getString(R.string.*)` where a `Context` is available.
- Covers **all** UI chrome: titles, tabs, placeholders, content descriptions, toasts, dialogs, empty states, relative times, clipboard labels, markdown export headings/labels, etc. (Seed/demo **data** in `DataSeeder.kt` does not need translation.)

**Parity check:** any `R.string.*` referenced in code must exist in **every** locale resource directory before you commit. `StringParityTest` enforces matching string / plurals / string-array keys across all three locales in `./gradlew test`.

---

## 2. Version bumps (project mechanics)

The semantic/versionCode bump rules are canonical in `app-dev-playbook/references/commits-and-versioning.md` (feature → MINOR, fix → PATCH, breaking → MAJOR, every shippable app change bumps `versionCode` +1; docs-only/CI-only/tooling-only changes do not bump the version).

In this repo, update only `app/build.gradle.kts` (`versionName` / `versionCode`) unless another file documents the same numbers. Keep both as single-line literals because CI and `scripts/build-pocketweibo-release.sh` parse them with `sed`.

---

## 3. Before you finish (project checklist)

Generic checklist: `app-dev-playbook/references/workflow.md`. Project-specific pass before commit:

1. **Strings:** `values/`, `values-en/`, `values-zh-rTW/` parity for all new/changed UI (`StringParityTest`).
2. **Version:** bump `versionName` (MINOR/PATCH) and `versionCode` +1 for shippable app changes; no bump for docs/CI/tooling-only.
3. **Build:** `./gradlew test lint assembleDebug` green; `assembleRelease` when touching signing, `app/build.gradle.kts`, or CI/release behavior.
4. **Ledgers:** `docs/FEATURE.md` and/or `docs/FIX.md` updated in Chinese with `PENDING` then hash follow-up; `docs/REVIEW.md` status updated if a finding is resolved.
5. **Data:** schema changes have a registered migration; new persisted fields are written/read by every export/import path and round-trip tested (see §5).
6. **Device:** install the new build on a connected phone after feature/fix commits when available; no phone screenshots; report if no device is available.
7. **Hygiene:** one commit per request; no `local.properties`, secrets, keystores, or generated build output; do not push/tag unless asked.

---

## 4. Documentation map

Only these documents are kept; add new material to the matching owner instead of creating new files.

| File | Owns |
|---|---|
| `AGENTS.md` | Compact project profile: stack, toolchain, commands, standing rules, gotchas |
| `.agents/skills/app-dev-playbook/` | Reusable, app-agnostic process: index `SKILL.md` + references (workflow, commits/versioning, documentation, testing/verification, code/refactoring, bootstrap-new-app). Tool-neutral canonical location. |
| `docs/RULES.md` | Project rules & contracts: localization, version mechanics, **backup format contract** (§5) |
| `docs/FEATURE.md` | Shipped feature ledger (F-xxx, with commit + date), design notes, **proposed backlog**, reusable pieces |
| `docs/SETTINGS_DESIGN.md` | Settings hub, theme token system & UI style architecture: rationale, decisions, invariants, extension recipes, future roadmap |
| `docs/FIX.md` | Fix ledger (with commit), release / CI / signing notes |
| `docs/REVIEW.md` | Consolidated engineering review: review passes, bug register (BUG-xxx), decisions, roadmap |
| `docs/screenshots/` | README images |

`docs/` keeps only these five Markdown files (`RULES`, `FEATURE`, `FIX`, `REVIEW`, `SETTINGS_DESIGN`). Generic process changes go in the playbook references; PocketWeibo-specific facts go in `AGENTS.md` / `docs/RULES.md`; never duplicate rules across files. Design rationale for settings/theming lives in `docs/SETTINGS_DESIGN.md` and should be updated there rather than copied into other docs.

---

## 5. Backup format contract

Every new entity column must be written by **both** exporters and read by `postFromJson` / `identityFromJson` / `commentFromJson` (BUG-001 was a missing column). Bump the export `version` and keep new fields **optional** on import so older files still load. `WeiboRepositoryDataTest` covers the round-trip. Every new appearance/UI customization field follows the **UI configuration backup contract** below as well.

### Full JSON export (`exportAllData` / `importData`)

- Single UTF-8 JSON object. **`version`: `7`** (since 3.110.0; `1`–`6` still import).
- Top-level keys: `identities`, `posts`, `comments`, `postReminders`, `identitySchedules`, `postReminderFirings`, `topicAliases`, `topicExclusions`, `uiPreferences`, `exportedAt`, `version`. With the F-117 content picker (`BackupExportSelection`) excluded sections are omitted; such exports add `"partial": true` and `"included": [...]`. Partial imports always merge (never clear omitted data), even when Replace is requested.
- **Posts:** `id`, `identityId` (nullable), `content` (may be empty for image-only posts), `imageUris`, `audioPath`, `extrasJson`, `createdAt`, `likeCount`, `commentCount`, `isLiked`, **`isPinned`** (since v4; missing → `false`), `todoDoneAt` (epoch millis or `null`; older files may omit it).
  - `imageUris` — JSON array of paths relative to `filesDir`, e.g. `["post_attachments/12/0.jpg"]`, or legacy comma-separated values. Images over ~1.5 MB may have been re-encoded to JPEG at publish time unless **本帖原图 / Original files for this post** was on.
  - `extrasJson` — JSON object string, default `{}`, reserved for future fields. Older backups may carry a legacy `location` key (no longer written). Importers should preserve unknown keys when merging.
- **Identities:** `id`, `name`, `avatarResName`, `customAvatarUri` (optional), `nationality`, `gender`, `birthYear` / `deathYear` (nullable; negative = BC), `occupation`, `motto`, `famousWork`, `bio`, `isActive`. `avatarResName` is one of `avatar_male`, `avatar_female`, `avatar_unknown`; legacy preset names in older backups resolve to one of these three on load without migration.
- **Comments:** `id`, `postId`, `identityId`, `content`, `audioPath`, `createdAt`, `replyingToCommentId`, `likeCount`, `likedBy` (comma-terminated identity ids, e.g. `"1,11,"`), `hiddenAt` (0 = visible).
- **`postReminders`** (since v5): `id`, `postId`, `fireAtMillis`, `repeatRule`. On import, past one-shot reminders are dropped, repeating ones roll forward, at most one per post, and alarms are re-armed. Calendar event ids are not exported; calendar sync re-creates events.
- **`identitySchedules`** (since v5): `id`, `identityId`, `hour`, `minute`, `daysOfWeek`, `enabled`. Duplicates (same identity, time and days) are skipped.
- **`postReminderFirings`:** delivered-notification history (`postId`, `reminderId` nullable, `scheduledForMillis`, `firedAtMillis`, `repeatRule`) used by the TODO list.
- **`topicAliases`** (`fromKey`, `toKey`) and **`topicExclusions`** (`topicKey`, `postId`), keys lower-cased.
- **`uiPreferences`** (since v6, F-103; **`version`: `2`** since F-117): `themeId`, `appearanceMode`, `dynamicColor`, `feedThumbnails`, `uiFontScalePercent`, `postFontScalePercent`, `orientationMode`, `composeBackAction`, `shakeReminder` (`eveningHour`, `eveningMinute`, `morningHour`, `morningMinute`), `uiStyle` (`version`, `postCard` + `actionButtonStyle`, `chrome` tab style/home title/search/menu visibility + `homeTitleMode`/`homeCustomTitle` + `showPhotoTab`/`showDiscoverTab`, `photo` layout + visibility, `postDetail` visibility + icon-text modes + first-comment CTA style + `commentHeaderStyle` + `remindActionPosition`, `discover` density + visibility, `surface` tints), plus since v2 `languageCode`, `calendarSyncEnabled`, `lunarCalendarEnabled` (optional bool; missing keeps current value, otherwise defaults on for Chinese UI locales and off elsewhere), `diagnosticLogCapture`, `exportSettings` (`headerAppName`, `footerAppName`, `pngResolution`, `showAuthor`, `timeFormat`), plus `composeReminderAutoPublish` (optional bool, default `true`; publishing as soon as a compose reminder time is picked), plus `composeRecentTopicsEnabled` (optional bool, default `false`; shows the optional recent-hashtag quick strip above the compose action bar), plus `reminderQuickTimes` (`eveningHour`, `eveningMinute`, `morningHour`, `morningMinute`; optional, defaults today 20:00 and tomorrow 09:00; hour 0–23, minute 0–59; missing/invalid keeps current/default). All fields are optional on import and overlaid onto the current configuration (missing/invalid keeps current/default; unknown keys ignored). Old backups without `uiPreferences` leave current UI preferences unchanged.
- JSON alone contains no binary media; paths only resolve on the same device or after a ZIP restore.

### Automatic text backup (`AutoDailyBackup`)

- Text-only JSON, `kind: "pocket_weibo_text_auto_backup"`, **`version`: `6`** (since 3.110.0; `1`–`5` still import).
- Keys: `kind`, `exportedAt`, `version`, `identities` (no `customAvatarUri`), `posts` (empty `imageUris`), `comments`, `postReminders`, `identitySchedules` (since v4), `postReminderFirings`, `topicAliases`, `topicExclusions`, `uiPreferences` (since v5, same object as full export).
- Encrypted with AES-256-GCM (`PWB1` header) under `filesDir/auto_text_backups/`, one file per day, newest **3** days kept. The key is derived from `ANDROID_ID` + package name, so files only decrypt on the same device and signing key; with no `ANDROID_ID` the backup is skipped (fail closed). Key strategy is an open decision — see REVIEW.md §5.

### ZIP (full backup, recommended when posts have media)

- `data.json` (full JSON above) plus `post_attachments/<postId>/…` (images and voice), `comment_attachments/<commentId>/…` (voice) and `identity_avatars/<identityId>.jpg`.
- **Import (both modes):** the ZIP is streamed into a private staging dir under `filesDir` (`ZipSafety`: entries escaping the root are skipped; caps 512 MB per entry / 2 GB total) and `data.json` is parsed before anything changes.
  - **Replace:** all row deletes + inserts run in one Room transaction; only after commit are the live media trees swapped for the staged ones (rolled back on failure), old alarms / calendar events cancelled and alarms re-armed.
  - **Merge:** rows get new ids; media are copied from staging into the new per-row folders.
- The export ZIP is written to `cache/shared/` for the share sheet; stale files are removed by `CacheSweeper` after 24 h.

### UI configuration backup contract (required for future versions)

All appearance and UI customization preferences are user configuration and **must survive backups and remain compatible across future versions** (rule established with F-103, 3.96.0):

- **Single source of truth:** `UiConfigSnapshot` / `UiConfigBackupCodec` (`data/prefs/UiConfigBackup.kt`) encode every portable field; `UiPreferences.readUiConfig` / `restoreUiConfig` / `applyUiConfigBackup` read/write the DataStore keys. Local DataStore style codec `UiStyleCodec` (`ui_style_v1`) and the backup JSON are both versioned.
- **Both exporters required:** any new appearance/UI customization field must be added to `UiConfigSnapshot`, encoded by `UiConfigBackupCodec.encode`, and written under `uiPreferences` by **both** `exportAllData()` (full JSON + ZIP `data.json`) and `exportTextOnlyForAutoBackup()` (`.pwb`). Missing one path is a backup bug.
- **Additive, tolerant compatibility:** new fields are optional on import. `UiConfigBackupCodec.decode(current, json)` starts from the current configuration and overlays only known fields present in the backup; missing, wrong-typed or out-of-range values keep the current/default (normalized) value; unknown keys are ignored and `version` never fails the import. Old backups (`< v6` full / `< v5` auto, or objects missing new fields) must keep importing without resetting unrelated preferences. Renaming/redefining a key requires a new version + legacy read path — never reuse a key with changed meaning. New style fields in `UiStyleCodec` must default to preserving the current appearance and stay additive inside `ui_style_v1` unless an incompatible change bumps the key.
- **Apply timing:** preferences are restored only after the import DB transaction commits and side effects run; failed imports leave UI preferences unchanged. UI preference restore is best-effort logged via `DiagnosticLog` and does not roll back imported content.
- **Scope (since F-117):** theme, appearance mode, dynamic color, feed thumbnails, UI/post font scale, orientation, compose back action, shake reminder times, all `UiStyle` sections, language, calendar sync, diagnostic capture and all single-post export settings (`exportSettings`). Export content selection and format are independent: ZIP / JSON / Markdown are formats, while posts / comments / identities / reminders / settings are content sections; Markdown renders the selected sections for reading and is not importable.
- **Tests required:** pure codec tests (round-trip every field, partial/unknown/overflow/invalid values, missing object keeps current) and repository backup tests (full export + auto backup include and restore; legacy backup without `uiPreferences` leaves prefs untouched) — see `UiStyleTest`, `UiConfigBackupCodecTest`, `UiConfigBackupRepositoryTest`; `StringParityTest` still guards all new strings.

### Timer-only restore

Settings → **从备份恢复提醒与定时 / Restore reminders & schedules** reads a ZIP, JSON or `.pwb` auto-backup and adds only `postReminders` and `identitySchedules`. Posts are matched by (`createdAt`, `content`), identities by `name`; nothing else changes and re-running it adds no duplicates.

### Markdown export

Human-readable only, honoring the selected content sections (identities, posts with optional comments, reminders/schedules, settings summary); no media files.

### Identity batch file (`IdentityBatchCodec`)

Used by Identity Management → Import/Export identities. JSON: `{ "version": 2, "identities": [ { "name": "...", "avatarId": 1, ... } ] }`. Export always writes this tagged wrapper. `avatarId` maps the three presets numerically: `1` male, `2` female, `3` unknown (`0`, omitted or invalid also resolve to unknown). Import also accepts a bare array or an object without `version`; those files use the current `1`/`2`/`3` ids and still accept legacy historical-figure ids `13`–`22` (`19` = Marie Curie → female, others → male; other legacy ids → unknown). Explicit `version: 1` files keep the legacy mapping only: old ids `1`–`12` (neutral line art) map to unknown, `13`–`22` as above, `0` default → unknown. Other fields: `nationality`, `gender` (`MALE`/`FEMALE`/`OTHER`), `birthYear`, `deathYear`, `occupation`, `motto`, `famousWork`, `bio`. Import skips blank rows and duplicate names (case-insensitive), inserts only (never `REPLACE`), and activates the first row when no identity existed.

### Schema notes

- Room **v4** added `posts.extrasJson` (default `'{}'`).
- Room **v15** added nullable `posts.todoDoneAt` and the `post_reminder_firings` table.
- Room **v16** added `topic_aliases` / `topic_exclusions`.
- New media is always stored under `filesDir/post_attachments/`, `comment_attachments/`, `identity_avatars/`.

---

## 6. Agent wiring (no duplicated rules)

- `AGENTS.md` is the project profile; `.agents/skills/app-dev-playbook/SKILL.md` is the tool-neutral process index (all references are relative to that directory). Tools that do not auto-discover `.agents/skills` get a thin pointer via `AGENTS.md` / `.cursor/rules/pocket-weibo-shipping.mdc`.
- `.cursor/rules/pocket-weibo-shipping.mdc` is **always apply** and only points to `AGENTS.md`, the playbook skill, and this file.
- `.github/pull_request_template.md` mirrors only the project checklist and links here; generic process lives in the skill.
- Temporary tool directories (`.kilo/`, `.workbuddy/`, `.opencode/`, etc.) are gitignored local scratch only; they must hold at most pointers/links to `AGENTS.md`, the playbook skill, and `docs/` — never requirements or long-term memory.
- To change a generic rule, edit the owning playbook reference and keep project docs as pointers. To change a project fact/contract, edit `AGENTS.md` or this file and update pointers.
