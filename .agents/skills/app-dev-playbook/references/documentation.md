# Documentation and ledgers

## Single source of truth

Each fact lives in exactly one file; everything else links to it.

| File | Owns |
|---|---|
| `AGENTS.md` | Compact project profile: stack, shape, toolchain/environment, exact commands, version file, standing rules, project-specific gotchas. Always-loaded by agents; keep it short and point to the playbook for process. |
| `docs/FEATURE.md` | Product feature ledger (`F-xxx`), proposed backlog, reusable pieces/notes. |
| `docs/FIX.md` | Fix ledger (newest first), release/CI/signing notes. |
| `docs/REVIEW.md` | Engineering review: findings/bug register (`BUG-xxx`, `OBS-xx`), severity, status, decisions, roadmap. |
| `docs/RULES.md` | Project-specific engineering rules and contracts that must survive refactors (localization requirements, version-file mechanics, backup/data format contracts). |
| Playbook skill (`.agents/skills/app-dev-playbook/`) | Generic, reusable process: workflow, commits/versioning, documentation format, testing/verification, code/refactoring rules, bootstrapping. Project-agnostic; never put project facts here. Tool-local directories (`.kilo/`, `.workbuddy/`, `.opencode/`, etc.) are temporary scratch/pointers only. |
| `README*` | User-facing description, build/run instructions, links. |
| Agent wiring (`.cursor/rules/*.mdc`, PR template) | Thin pointers to `AGENTS.md` + the playbook; never restate rules. |

Rules for keeping it clean:

- Add new material to the owning file instead of creating another document. In this repo `docs/` keeps only the four files above (plus `docs/screenshots/`).
- When moving or splitting content, move it (not copy) and update every pointer/reference in one commit.
- When the process changes, edit the playbook reference; when the project's stack/commands/rules change, edit `AGENTS.md` / `docs/RULES.md`. Never duplicate a rule in multiple files.
- Match the ledger's existing language and table style (this repo's ledgers are written in Chinese; `AGENTS.md` states this explicitly).
- Keep historical rows; never renumber existing IDs or rewrite resolved history. Add a new row for reversals/supersessions pointing at the original commit.

## Feature ledger (`docs/FEATURE.md`)

- Give each feature the next `F-xxx` ID. IDs are never reused.
- While planning/unstarted, add a row to the proposed backlog (`FP-Px`) or the feature log with `⬜ Todo`; after shipping set status to `✅ Done · \`<hash>\` <YYYY-MM-DD>`.
- Feature description cell: concise but complete user-visible behaviour, including edge cases and the version in the form `版本 **x.y.z (code)**` (or project language equivalent).
- Status cell format: `✅ Done · \`<short-hash>\` <YYYY-MM-DD>`; during the feature commit use `PENDING` in place of the hash; use `⬜ Todo` / `🟡 Partly done` where appropriate.
- Feature-specific workflow details: plan (backlog or Todo row) → implement → verify → mark Done with version/hash/date → bump MINOR + `versionCode` → commit.
- Add reusable UI/util/repository pieces to the "Reusable pieces" section so future work extends them instead of duplicating.

## Fix ledger (`docs/FIX.md`)

- Newest row goes at the top of the table.
- Columns: date (UTC, `YYYY-MM-DD`), requirement/problem, resolution, verification, commit hash.
- Resolution: state the **root cause** for bugs (not just the symptom) and the concrete fix/behaviour change; include version `**x.y.z (code)**` for shipping app fixes. For docs/CI-only changes state **no version bump** (e.g. `**不 bump 版本**` / `no version bump`) and what was verified.
- Verification: exact command(s) run and observed outcome (for example `./gradlew test lint assembleDebug` — BUILD SUCCESSFUL). Docs-only rows can record "docs-only change" / link checks instead of a build.
- Commit column: `PENDING` in the fix commit, replaced by the short hash in the follow-up docs commit.
- If a change is reverted or superseded, add a new row pointing back to the original commit instead of deleting history.
- Release/CI/signing notes belong in this file's dedicated sections (or project equivalent), not in group chat or new files.

## Engineering review (`docs/REVIEW.md`)

- Record findings with stable IDs (`BUG-xxx` for defects, `OBS-xx` for design observations), severity (P0 data loss/security, P1 correctness/reliability, P2 maintainability/performance, P3 polish), and status.
- Status legend: `✅` done with commit + date, `🟡` partly done, `⬜` open, `↩️` reverted, `❓` needs a product decision.
- Every resolved row names the commit and date; partly-done rows list what remains.
- Keep decisions, roadmap phases, and an ID index for old section references when consolidating reviews. Completed plans can stay as historical sections.
- When a fix resolves a finding, update both the finding status and the `FIX.md` row.

## Docs-only changes

- Docs-only requests do not bump `versionName`/`versionCode` and do not require a code build; verify links, paths, and table formatting instead.
- Record notable documentation/CI/tooling changes as a row in `FIX.md` (no version bump) using the normal ledger format, unless the change is trivial typo cleanup.
- Still follow the one-commit-per-request and hash follow-up convention.
