# Testing and verification

The project profile (`AGENTS.md`) owns the exact commands. The matrix below guides what to test and when.

## Test selection by change type

| Change | Minimum test evidence |
|---|---|
| Pure logic / formatting / parsing / input clipping | Unit test for normal, boundary, and invalid inputs. |
| Database entity/DAO/repository behavior, transactions, migrations | In-memory/real-engine data tests (this repo uses Robolectric + in-memory Room) covering round-trips, rollback on failure, and old-format compatibility. |
| Persisted/exported format (JSON/ZIP/backup) | Round-trip test writing every field and reading it back; import test for older versions with missing optional fields. Add a field to **every** export/import path. |
| Untrusted input (archives, file names, huge payloads) | Security/limits test: path traversal rejection, size caps, truncated/missing-file inputs. |
| Localization | Key-parity test across all locale resource directories; spot-check user-visible strings and accessibility labels. |
| Timers/alarms/notifications | Tests for scheduling/id uniqueness/restore rules where possible; device permission and delivery behavior manually. |
| Gestures, rendering, PDF/PNG export, audio, keyboard/IME, dialogs | Device-level verification or Robolectric approximations where meaningful. Do not trust a blank/broken render from a test environment that cannot draw text; note what needs real-device testing. |
| Bug fix | Regression test when feasible; if not feasible (device/system-only), record the manual verification in the fix row. |
| Docs-only | Link/path/reference check; no code build needed. |

Test hygiene:

- Tests must be deterministic and assert behaviour, not re-implement the code under test (avoid tautological format tests).
- Never depend on real wall-clock time or unseeded randomness: inject/pin `nowMillis`, use fixed dates away from midnight/minute rollovers, and control IDs/seeds so tests pass at any time of day.
- For async ViewModel/flow tests, explicitly await every state you assert (independent flows may emit in any order) and accept valid synchronous completion; never assert that state is still pending immediately after an action if synchronous delivery is legal. Assert the actual invariant (for example, no rows from the previous item) instead of a specific scheduling order.
- When pairing an unconfined test dispatcher with background database/flow executors, give each test a dedicated executor that is cancelled/drained in teardown before resetting the main dispatcher, so background continuations cannot race teardown or mutate state after the test ends.
- Prefer a few high-value tests around the risk without bloating runtime.
- Never delete or weaken a meaningful test to go green unless the behaviour was intentionally removed; then update the coverage accordingly and note it.
- Keep new lint warnings out of changed files; avoid expanding a baseline to hide real issues.
- Known stack caveat (Android/Robolectric): Robolectric's `PdfDocument`/Canvas does not render text/PDF output visually, so verify PDF/PNG export appearance, gestures, audio, and notifications on a real device; record what was only developer-environment-tested.

## Verification gates

Run commands from the project's `AGENTS.md`; for the current Android repo:

```bash
# macOS direct Gradle only:
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

# Focused test while iterating:
./gradlew :app:testDebugUnitTest --tests 'com.pocketweibo.ui.util.ComposeContentTest'

# Required before every feature/fix/refactor commit:
./gradlew test lint assembleDebug

# Also required when touching signing, build scripts, or CI / release behavior:
./gradlew assembleRelease
```

- Build caching: Gradle tasks can report `UP-TO-DATE` immediately after edits; if the compile result looks stale, rerun the task with `--rerun-tasks`.
- CI (this repo): `./gradlew test lint assembleDebug` on pull requests and pushes to `main`. A green local full gate is required even if CI is configured differently. When changing async tests or CI stability, also rerun the full test task with `--rerun-tasks` several times (at least 3) to catch scheduling flakes that a single pass hides.
- For workflow-file changes run `actionlint` (when available) plus the build if release behavior changed.
- Fix failures before committing. Report the exact command and outcome; do not claim a pass without observed output.
- Release/signing notes live in `docs/FIX.md` (keystore secrets, local release script, CI signing).

## Device install and manual QA

- If the project requires it (see `AGENTS.md`; this repo does), install the new build on a connected device after every feature/fix commit when a device is available. Docs-only commits are excluded.
- Use the project's device helper (`scripts/adb-wireless.sh connect`, then `install-debug` or `install-release`). Use `install-release` when the phone already has a release-signed build; debug and release signatures cannot upgrade over each other.
- The user normally tests manually and reports issues; do not claim manual UI/gesture/notification verification you did not perform.
- Screenshots: never capture a release build. Some projects (including this one) forbid device screenshots entirely; check `AGENTS.md` before capturing anything. If allowed, use a side-by-side debug build with a distinct `applicationId` suffix so the user's release install stays untouched.
- If no device is connected, report that installation was skipped and why.

## Release and push guardrails

- Do not push or tag unless the user asks.
- Releases run from version tags matching `versionName` (`v<versionName>`) or manual dispatch; pushing `main` only runs CI.
- Never commit signing secrets or local properties; verify `.gitignore` protects them before adding build/signing changes.
