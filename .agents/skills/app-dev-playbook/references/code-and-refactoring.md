# Code changes and refactoring rules

## General principles

- **Smallest correct diff.** Change only what the request requires; match surrounding naming, file layout, state patterns, and error handling. Prefer extending existing helpers/repository/ViewModels over introducing a new architecture layer or dependency.
- **Read before writing.** Inspect the affected screen/data/util and its callers, tests, and related ledger/review notes so the fix addresses the root cause rather than the symptom.
- **Single source of truth.** Keep a piece of state, constant, or derived rule in one place (database row, repository method, shared constant/helper). Do not duplicate logic in UI and data layers.
- **Preserve compatibility unless asked to break it.** Existing user data, exported/backup files, deep links, shortcuts, and public functions should keep working. When a persisted format changes: bump its version, write new fields in every export path, keep new fields optional on import so older files still load, preserve unknown keys when merging, and test round-trips.
- **Backward-compatible schema changes.** Any entity/schema change needs a registered migration and no destructive fallback; add an import/export round-trip test. Prefer SQL-fixture migration tests if schema JSON should not be published. New columns must be written by both exporters and read by all importers.
- **Do not upgrade dependencies casually.** Respect intentional version pins (document why in code/build comments); keep app version literals on one line if CI parses them with `sed`; use the version catalog for library versions.
- **Do not add a dependency** when the platform or an existing library covers the need.

## Refactoring

- Behavior-preserving refactors must not silently change user-visible behavior, persisted data, or public contracts.
- If a refactor is part of a larger request, keep it minimal and in service of that request; if it is the request itself, do not mix in behavior changes or drive-by cleanups.
- Establish a safety net first when the area has no tests: add characterization tests around the risky behavior, then restructure.
- **File size budget:** any source file that grows past **500 lines** must be refactored before handoff. Split along existing boundaries (screen vs components vs widgets vs ViewModel vs util, or delegates for repository/export code). Every resulting file should also stay under 500 lines; a small overflow of about 10–20 lines is tolerable, not a reason to defer the split.
- Prefer small, mechanical steps: extract cohesive components/helpers, split oversized files along existing boundaries (screens vs components vs util vs ViewModel), move shared UI to `ui/components` and pure helpers to `ui/util` with unit tests.
- Split large classes/objects with thin delegates or pure helper functions; keep public signatures and call sites working (wrappers/overloads) so the refactor stays behavior-preserving.
- **One oversized file per commit:** when slimming files over the limit, make one behavior-preserving commit per original file (including all files extracted from it), each with the verification gate green. Do not bundle refactors of several files into one commit unless the user asks.
- Remove dead code only when verified unused (search call sites, reflection/getIdentifier, tests); delete its strings from all locales and its tests/params together. If removal invalidates a planned database change, don't add the migration.
- Don't reformat or rename unrelated code; keep diffs reviewable.

## State, threading, and lifecycle (Compose/Android guidance)

- UI reads state; ViewModels/repository expose `Flow`/`StateFlow`. Collect with lifecycle awareness (`collectAsStateWithLifecycle`).
- Do not write to the database or launch unscoped fire-and-forget coroutines from composables; move writes into ViewModels or an application scope. Use structured concurrency and cancel collection jobs when switching targets/clearing.
- Use sentinel `initialValue = null` for a loading state instead of `emptyList()`, so a remount does not flash an empty-state screen before the first emission.
- Keep expensive parsing/formatting in testable pure helpers; avoid `runBlocking` on the main thread (read launch-critical prefs synchronously from a small mirror, hydrate async).
- Prepare/release media players and recorders off the main thread and release on failure.
- Handle configuration changes and process death: use `rememberSaveable` for navigation/edit state; don't delete user work in `DisposableEffect` on configuration change; route system back/swipe through the owning screen.

## Data safety and side effects

- Wrap multi-step writes in a database transaction; apply external side effects (delete media files, cancel/arm alarms, calendar events, notifications) only after the DB commit, and clean up/re-arm on failure paths as appropriate.
- Never use `OnConflictStrategy.REPLACE` for rows referenced by `ON DELETE CASCADE`: SQLite deletes the old row first and cascades to children. Use insert/update paths; keep identity rows stable.
- Store media paths relative to app-private storage (`filesDir`), not absolute paths; sweep orphan files safely; clean temp/cache with bounded retention and fixed filenames where exports are shared.
- Validate untrusted archives/files: guard against path traversal, stream entries to disk, enforce per-entry/total size caps, validate manifests before mutating live data; restore replace-mode by staging and swapping only after commit (rollback on failure).
- Reminders/alarms: DB is the source of truth; re-arm on boot/package-replace/time/timezone changes; use unique stable notification IDs; cancel alarms/events when deleting/clearing data; don't rely on in-memory state surviving process death.
- Keep exported/imported data complete: every new persisted field must flow through full export/import, merge/replace modes, auto-backup, and timer/schedule restore where applicable.

## Localization and UI

- If the app is localized, every user-visible string (titles, tabs, placeholders, content descriptions, toasts, dialogs, empty states, relative times, clipboard/export labels) must exist in every supported locale; use resource lookups, never hardcoded UI text.
- Language-picker option names are endonyms and stay identical in every locale; only "follow system" is localized.
- Keep a parity test that compares string/plural/array keys across all locale directories.
- Prefer theme tokens (`MaterialTheme.colorScheme`) over hardcoded colors; RTL/long text should ellipsize/wrap; add accessibility labels to icon-only controls; verify keyboard/IME insets use a single source.
- **Shared chrome first:** repeated interactive chrome (dropdown menus, time pickers, composer bars, action pills) belongs in one shared component instead of per-screen copies. Dropdown menus use the shared anchored menu shell (rounded surface, border/shadow, auto flip/clamp placement, icon tiles, selected check, destructive styling) rather than stock `DropdownMenu` defaults.
- **Clean, intuitive UI/UX:** separate content from actions with clear visual hierarchy; never duplicate the same action in two places and remove dead/no-op controls; empty states should explain the state and offer the primary action; replace walls of explanatory or permission hint text with compact actionable rows or collapsed disclosures; keep destructive actions visually distinct and separated.
- **One page/menu improvement per commit:** when the user asks to improve pages or menus one by one, give each one its own verified commit with its own ledger row and version bump. When behavior and visual design change together, prefer redesigning the whole flow (picker, entry paths, empty states) rather than reskinned controls alone.
- Avoid blank renders in test environments as verification of visual output; state what needs device/manual review.

## Security and privacy

- No secrets, keystores, passwords, local SDK paths, or generated build output in git; keep signing material in ignored locations and templates as `.example`.
- Expose only the narrowest needed directory through file providers; use immutable PendingIntents and non-exported receivers; limit permissions to what the feature needs (add `maxSdkVersion` where relevant).
- Don't log user content in release builds; gate debug logging to debug builds or an explicit diagnostics toggle.
- Backups/exports: follow the project's stated data policy; keep cloud backup exclusion rules when private data should stay device-local, and ensure encrypted/derived keys fail closed when unavailable.

## Dependencies and tooling hygiene

- Prefer existing stack and patterns. If a new library is unavoidable, justify it, keep version in the catalog, and avoid transitive version conflicts with the pinned compile SDK.
- Keep CI and local verification commands aligned; if a workflow changes, validate with `actionlint` and the relevant Gradle tasks.
- When fixing a bug found in review, add/update the `REVIEW.md` finding and the fix ledger entry rather than leaving the register stale.
