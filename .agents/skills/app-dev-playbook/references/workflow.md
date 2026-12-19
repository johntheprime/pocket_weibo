# Per-request workflow

Every user request is one delivery unit. Follow the steps in order for features, fixes, refactors, and other code changes; skip only the steps that do not apply (for example, a docs-only request skips the code build and version bump, but still verifies the docs and records the change if notable).

## 0. Orient

1. Read the project profile (`AGENTS.md`) and any project rules it points to (`docs/RULES.md` or equivalent). The profile is the source of truth for stack, exact commands, version file, standing rules, and architecture constraints.
2. Read the relevant ledgers (`docs/FEATURE.md`, `docs/FIX.md`, `docs/REVIEW.md`) when the request touches existing behaviour or an open finding.
3. Classify the request:
   - **Feature** — new user-facing behaviour or capability.
   - **Fix** — corrects existing behaviour without adding capability.
   - **Refactor** — behavior-preserving restructuring.
   - **Docs / CI / chore** — documentation, workflows, tooling, or maintenance with no user-visible app change.
   - **Mixed** — a single request that explicitly contains both a fix and a feature. One commit is correct for one mixed request; separate requests get separate commits.
4. Restate the goal, scope (screens/files/data/contracts affected), and risks in your own working notes. For multi-step work, use a todo list and keep it updated. Mark every item completed or cancelled before ending the session.

## 1. Plan

- Inspect the existing code, patterns, helpers, and tests in the affected area before designing anything. Reuse existing pieces instead of adding parallel abstractions.
- Identify impacted contracts: persisted data, database schema, backup/export formats, localization, notifications/alarms, permissions, and release/signing configuration.
- Decide the version bump type up front (feature → MINOR, fix → PATCH, breaking → MAJOR, docs/CI-only → none) so the record step is mechanical.
- Keep the plan proportional to the request. Ask the user only when a product decision is genuinely ambiguous; otherwise make the smallest reasonable choice and state it.

## 2. Implement

- Make the smallest change that satisfies the request and matches surrounding patterns. Do not mix opportunistic refactors or unrelated cleanup into the commit.
- Apply the project-specific rules and the checks in [`code-and-refactoring.md`](code-and-refactoring.md): compatibility, data safety, concurrency, lifecycle, localization, security.
- Add or update tests for the changed behaviour as part of the change, not as an afterthought.
- Update every place the change requires: UI strings in all supported locales, migrations registered with the database, import/export paths for new persisted fields, accessibility labels, documentation contracts.
- Respect project-specific architecture and data policy (for example, local-only storage is a choice of the current app, not a default of this playbook).

## 3. Verify

- Run focused tests while iterating, then the project's full verification gate before committing. See [`testing-and-verification.md`](testing-and-verification.md) for the test-selection matrix, exact commands, release checks, and device checks.
- Fix failures before committing; never weaken or delete a meaningful test to make a build green unless the behaviour was intentionally removed.
- Only report a result from observed output. Record the exact command and outcome in the ledger.
- If the change touches release/signing behavior, build scripts, or CI, run the release build check as well as the normal gate.

## 4. Record

- Feature → add or update an `F-xxx` row in `docs/FEATURE.md` (or the project's equivalent).
- Fix → add a row at the top of the `docs/FIX.md` ledger with root cause, resolution, version, verification command + outcome, and commit hash.
- Engineering finding / audit → update `docs/REVIEW.md` (id, severity, status, commit + date).
- Bump `versionName` and `versionCode` in the version file only when the change is a shippable app change. Docs/CI/tooling-only changes do not bump the version.
- Follow [`documentation.md`](documentation.md) for row formats, language/style, IDs, and the ledger hash convention.

## 5. Commit

- Create **one commit per user request** after the verification gate is green. Do not bundle unrelated work.
- Follow the project's commit-message convention; see [`commits-and-versioning.md`](commits-and-versioning.md).
- Because a commit cannot contain its own hash, the repo records `PENDING` in the ledger row inside the feature/fix commit, then makes a small follow-up docs-only commit (`docs: record ... hash`) that replaces `PENDING` with the short hash. That follow-up is the only sanctioned extra commit for one request.
- Never push or create tags unless the user explicitly asks.

## 6. Finish

- If the project requires device installation after feature/fix commits and a device is available, install the new build before finishing (docs-only excluded). Follow the exact debug/release procedure from `AGENTS.md`; the user tests manually unless asked otherwise.
- Do not take device screenshots unless the project explicitly permits it; never screenshot a release build.
- Leave the working tree clean except for intentional untracked local files that are gitignored.
- Report what changed, the exact verification outcome, the version/feature/fix IDs, and any follow-up the user needs to do (for example, manual testing or unavailable device).

## Quick pre-commit checklist

1. Scope matches one user request; no unrelated changes.
2. Code follows existing patterns and relevant rules in the project profile.
3. User-visible strings exist in every supported locale.
4. Tests cover the change; full verify command is green (release check too if applicable).
5. Version bumped if shippable; ledger row added with correct ID/status/version/verify result.
6. Commit message matches convention; no secrets or generated output staged.
7. Todos closed; device installed when required.
