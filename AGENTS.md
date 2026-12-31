# AGENTS.md

Compact, repo-specific guidance for coding agents. Before any feature, fix, refactor, release, or docs/ledger update, load the **`app-dev-playbook`** skill (`.agents/skills/app-dev-playbook/SKILL.md`; tool-neutral location — any tool can read it) and read only the reference needed for the job. This file is the project profile (stack, commands, standing rules, gotchas); project-specific rules and format contracts live in `docs/RULES.md`.

## Project shape

- Single-module Android app (`:app`), Kotlin + Jetpack Compose (Material 3) + Room. No backend, network API, or auth; all data is local.
- Entry points: `MainActivity` / `MainScreen()` in `app/src/main/java/com/pocketweibo/MainActivity.kt`, `PocketWeiboApp`, and `WeiboRepository`.
- Navigation is manual: `MainScreen` uses remembered booleans/IDs and a `when` block. There is no `NavHost` despite the navigation dependency.
- Screens/ViewModels live under `ui/screens/<area>`; reusable Compose UI under `ui/components`; time/clipboard/format helpers under `ui/util`.
- `WeiboRepository` wraps Room DAOs and exposes `Flow`s; screen ViewModels expose `StateFlow`. Prefer extending these over introducing new data layers.
- UI ships in three languages: default Simplified Chinese (`values/`), English (`values-en/`) and Traditional Chinese (`values-zh-rTW/`). Every user-visible string must exist in all three locales.
- Background work is `AlarmManager` + `BroadcastReceiver` (`reminder/`), not WorkManager. `PocketWeiboApp.onCreate` reschedules reminders and identity schedules from Room; boot/package-update receivers re-register alarms.
- Automatic daily text backup runs at app startup (`AutoDailyBackup`) and retains the latest 3 local calendar days.

## Toolchain and environment

- Required: JDK 17+, Android SDK platform 34 + build-tools 34.0.0. Gradle wrapper 8.5, AGP 8.3.0, Kotlin 1.9.20, KSP 1.9.20-1.0.14, compileSdk/targetSdk 34, minSdk 26.
- `local.properties` is gitignored and must exist on every machine with `sdk.dir=...`.
- macOS: bare `./gradlew` does **not** find Java even if Android Studio is installed. Export the bundled JBR first:
  ```bash
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  ```
  The helper scripts (`scripts/*.sh`) do this fallback themselves; direct `./gradlew` invocations do not.
- Termux/Linux: set `JAVA_HOME` to a JDK 17+ and create `local.properties` with the SDK path. Use the same Gradle commands below. The release script defaults its APK copy destination to `/storage/emulated/0/Download` on non-macOS systems.
- Keep `scripts/*.sh` bash 3.2 compatible: no `mapfile`, no `${var^}`, etc. macOS system bash is used.
- Keep `versionName = "x.y.z"` and `versionCode = N` as single-line literals in `app/build.gradle.kts`; CI and `scripts/build-pocketweibo-release.sh` parse them with `sed`.
- Do not upgrade the dependency graph casually. `androidx.core` is intentionally forced to 1.12.0 to stay compatible with compileSdk 34.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"  # macOS direct Gradle only

./gradlew test lint assembleDebug     # required verification before commit (CI runs the same)
./gradlew :app:testDebugUnitTest --tests 'com.pocketweibo.ui.util.ComposeContentTest'  # focused test
./gradlew assembleRelease             # when touching signing, app/build.gradle.kts, or CI/release behavior
./gradlew :app:connectedDebugAndroidTest  # needs a connected device; not part of the normal check

./scripts/build-pocketweibo-release.sh [--no-copy]  # signed release; needs secrets/github-keystore-secrets.local.txt
./scripts/adb-wireless.sh status
./scripts/adb-wireless.sh connect [ip]              # auto-discovers the dynamic port and caches it
./scripts/adb-wireless.sh install-debug
./scripts/adb-wireless.sh install-release
```

- CI (`.github/workflows/ci.yml`) runs `./gradlew test lint assembleDebug` on pull requests and pushes to `main`. It does not publish releases.
- Releases (`.github/workflows/build-apk.yml`) run only on `v*` tag pushes or manual dispatch. A tag must match `versionName` (`v3.60.0` for `3.60.0`). Pushing to `main` never publishes a release; do not push or tag unless the user asks.
- Release/signing workflow details are in `docs/FIX.md`.

## Standing rules

- **One commit per user request**; do not bundle unrelated changes. Shipping app changes bump `versionName` (MINOR feature, PATCH fix, MAJOR rare) and `versionCode` +1; docs-only/CI-only/tooling-only changes do not bump the version.
- **Ledger hash convention:** the feature/fix commit adds the ledger row with `PENDING`, then a follow-up docs-only commit (`docs: record ... hash`) replaces it with the short commit hash.
- Record user-facing features in `docs/FEATURE.md` (next `F-xxx` row) and notable fixes in `docs/FIX.md`; engineering findings live in `docs/REVIEW.md`; the backup format contract is `docs/RULES.md` §5. Ledgers are written in Chinese; match the existing table style.
- **F-Droid packaging:** store metadata lives in `fastlane/metadata/android/{en-US,zh-CN,zh-TW}/` (keep `changelogs/<versionCode>.txt` ≤ 500 chars in sync with releases); the `fdroiddata` build recipe is `fdroid/com.pocketweibo.yml`. Submission/update steps and caveats: `docs/FIX.md` § F-Droid submission.
- **Device install:** after every feature/fix commit (docs-only excluded), when an Android device is available, install the new build on the device before finishing so the user can test manually. Use `./scripts/adb-wireless.sh connect`, then `install-debug`; if the phone has a release-signed build (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), use `install-release` instead. Debug and release signatures cannot upgrade over each other.
- **No device screenshots:** never take screenshots from the phone, regardless of debug or release build (standing user rule, 2026-12-16). The user tests manually and reports issues. This supersedes older debug-screenshot guidance.
- **Deterministic tests:** ViewModel/Room tests must explicitly await every asserted flow and drain any per-test Room query executor before resetting `Dispatchers.Main`; pin clocks/randomness instead of relying on the wall clock. When touching async tests or CI stability, rerun `./gradlew test --rerun-tasks` several times — flaky tests are fixed, not retried.
- Never `git push`, create tags, or publish releases unless the user explicitly asks.
- Never commit `local.properties`, `secrets/*`, keystores, passwords, or generated build output. `secrets/README.md` documents the signing layout.
- Temporary tool directories (`.kilo/`, `.workbuddy/`, `.opencode/`, etc.) are local scratch only and gitignored. They must not hold requirements or long-term memory; keep at most a pointer/link to `AGENTS.md`, the playbook skill, and `docs/`.

## Data and migration gotchas

- Room database is version 16 in `AppDatabase.kt`, with `exportSchema = false` and **no** destructive fallback. Any entity/schema change needs a new migration in `DatabaseMigrations.kt` and must be registered in `AppDatabase`.
- Do not use `OnConflictStrategy.REPLACE` for identity inserts. SQLite deletes the old row first, which has caused posts/comments to be cascade-deleted in this project; use insert/update paths instead.
- Posts and comments keep their content when an identity is deleted (`identityId` becomes null); comments cascade when their post is deleted.
- Media paths are stored relative to app-private storage (`filesDir`), not absolute paths. Backups and imports assume this layout.
- Every persisted field must be written and read by all export/import paths; see `docs/RULES.md` §5 for the backup contract.
