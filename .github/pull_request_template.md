<!-- One user request per PR. Entry point: AGENTS.md and the app-dev-playbook skill (.agents/skills/app-dev-playbook/SKILL.md); project rules: docs/RULES.md. -->

## Summary

<!-- What user-visible behavior changed, and why. -->

## Screenshots / recordings

<!-- For UI changes; delete this section when not applicable. -->

## Checklist

- [ ] One user request only; no unrelated changes bundled in
- [ ] `./gradlew test lint assembleDebug` passes locally; `./gradlew assembleRelease` run when touching signing, `app/build.gradle.kts`, or CI
- [ ] `versionCode` +1 and `versionName` bumped (MINOR for a feature, PATCH for a fix; docs-only/CI-only changes do not bump)
- [ ] New/changed UI strings exist in all three locales (`values/`, `values-en/`, `values-zh-rTW/`)
- [ ] `docs/FEATURE.md` (next `F-xxx` row) or `docs/FIX.md` entry added in Chinese with `PENDING` hash (follow-up `docs: record ... hash` commit fills it); `docs/REVIEW.md` status updated if a finding is resolved
- [ ] Device install performed after feature/fix commit when a device was available; no phone screenshots taken
- [ ] Room schema change: new migration added and registered in `AppDatabase`
- [ ] No `local.properties`, `secrets/*`, keystores, or generated build output committed
