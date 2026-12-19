# Bootstrap a new app from this playbook

The playbook is intentionally project-agnostic. To reuse it for a new app:

1. **Copy the skill directory** `.agents/skills/app-dev-playbook/` into the new repository (tool-neutral location using standard `SKILL.md` frontmatter). Agents that auto-discover `.agents/skills` load it directly; others get pointed here from `AGENTS.md` and a thin tool-local rule stub. Do not copy PocketWeibo-specific facts or paths into the skill references; project facts belong in the new `AGENTS.md`/`docs/`.
2. **Write the new project profile `AGENTS.md`** (compact; no duplicated workflow rules).
3. **Create the `docs/` ledgers** with the same ownership split as this repo.
4. **Wire agent entry points to the same source**: thin tool-local stubs (for example Cursor `.cursor/rules/<app>-shipping.mdc`, a PR template, or `.opencode/`/`.claude/`/`.kilo/`/`.workbuddy/` links) point to `AGENTS.md` + the skill index rather than restating rules. Temporary tool directories are gitignored and hold at most pointers/symlinks to the canonical project files; never store requirements or long-term memory there.
5. **Set up verification gates and CI** so the playbook commands match reality.

## `AGENTS.md` skeleton

```markdown
# AGENTS.md

Compact, repo-specific guidance for coding agents. Load the `app-dev-playbook` skill
(`.agents/skills/app-dev-playbook/SKILL.md`) for workflow, commit/versioning,
refactoring, ledger, and testing rules. Project-specific rules/contracts live in
`docs/RULES.md`. Tool-local directories are pointers only; the project docs are canonical.

## Project shape
- Modules/stack/architecture boundaries and entry points.
- Data/persistence/network/auth policy for THIS app (local-first is not assumed).
- Navigation/state/background-work conventions.
- Supported locales (if any).

## Toolchain and environment
- Required SDK/JDK/build tools/runtime; OS-specific setup.
- Files that must exist locally and are gitignored.
- Parsing constraints (e.g. version literals on one line for CI).

## Commands
- Focused test command.
- Required verification gate before commit.
- Release build check when touching build/signing/CI.
- Device helper commands (if applicable).

## Standing rules
- Device install after feature/fix commits? Screenshot policy?
- Push/tag policy (default: only when user asks).
- Ledger language/style, docs layout.
- Never commit secrets/local config/generated output.

## Data and gotchas
- Schema/migration contract, backup/export format contract location, known traps.
```

## `docs/` skeleton

```markdown
docs/RULES.md    # project rules + format contracts (localization, version file, data formats)
docs/FEATURE.md  # heading + "| ID | Feature | Status · commit · date |" ledger + backlog
docs/FIX.md      # heading + "| Date (UTC) | Requirement | Resolution | Verified | Commit |" ledger + release notes
docs/REVIEW.md   # status legend + findings/bug register (P0–P3) + decisions + roadmap
```

Keep `docs/` to those files (plus assets); route new material to its owner. Markdown tables should match existing column order and style. The default playbook expects: newest fix row on top; feature IDs incrementing; verification command + outcome in each fix row; `PENDING` replaced by short hash in a follow-up `docs: record ... hash` commit.

## Bootstrap steps

1. Detect the toolchain and write the real commands into `AGENTS.md`; replace every example path/command in the playbook by pointing to the profile (the skill stays generic).
2. Define the version file and bump rule; keep version literals single-line if CI/scripts parse them.
3. Decide app-specific engineering rules (data/network/local-first, localization locales, persistence/backup contracts) and write them into `docs/RULES.md`; do not put them in skill references.
4. Add tests/parity checks that enforce the contracts you rely on (e.g. locale key parity, backup round-trip).
5. Configure CI to run the same verification gate as `AGENTS.md`; releases only on version tags/manual dispatch when appropriate.
6. Make the first feature/fix commit follow the playbook end to end as the reference example.

## Evolving the playbook

- Process rule that applies to every app → edit the owning skill reference.
- Stack/command/standing rule for one app → edit that app's `AGENTS.md` / `docs/RULES.md`.
- When a lesson from a fix generalizes (e.g. a data-safety trap), add it to `code-and-refactoring.md` and keep the project-specific detail in the project's `REVIEW.md`/`FIX.md`.
- Keep the index (`SKILL.md`) short: description + routing table + golden rules. Put detail only in references so agents load just what the job needs.
- Update pointers in one change whenever you move/split content.
