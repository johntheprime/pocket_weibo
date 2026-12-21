# PocketWeibo

**English** | [简体中文](README.zh-CN.md)

A local-first, Weibo-style notes app for Android. Write short posts as historical figures, attach
images, comment (with text or voice), schedule system reminders, organize topics and to-dos, and
browse everything offline.

Everything is stored on the device: **no account, no backend, no network API**. The UI is available
in Simplified Chinese (default), Traditional Chinese and English (switch in Settings), ships with
four themes (light/dark/system, optional Material You dynamic color), and adds configurable style
presets and per-area customization.

## Highlights

### Identities

- Multiple identities (historical figures) with name, nationality/region, gender, birth/death years,
  occupation, motto, famous work, and bio.
- Exactly one **active identity** at a time; switch from the identity list (Settings → Identities),
  from the Home identity filter, or automatically with a schedule.
- 3 built-in preset avatars: male and female portraits from Lina's "500 AI-generated avatars"
  (CC BY 4.0) plus a warm-yellow vector "unknown" avatar; custom avatars can be picked from the
  gallery and removed to return to a preset.
- **Batch identity import/export**: import/export identities as JSON from the identity list ⋮ menu
  (identities array, optional avatarId and profile fields; empty entries and duplicate names are
  skipped; import never overwrites existing identities).
- **Identity detail**: grouped profile cards, avatar large-preview with pinch zoom (1×–4×), edit
  pencil in the top bar, delete from the ⋮ menu. Deleting an identity keeps its posts and comments
  (shown as **deleted account**); if the deleted identity was active, the oldest remaining identity
  becomes active.
- **Scheduled identity switching**: add rules (identity + time + repeat days) in a full-screen
  editor with identity picker sheet (search when there are 6+ identities), calendar/time picker,
  daily/weekdays/weekends presets or 7-day circles; `AlarmManager` switches the active identity
  automatically. Exact-alarm permission hints and delete confirmation are included.
- **Zen mode anonymous posting**: Zen mode posts through a hidden anonymous sentinel account that
  does not appear in identity management and cannot be deleted.

### Posts

- Text posts up to **2,000 characters**; draft text is saved and restored between composer sessions.
  Settings → Advanced → **Compose · return** can discard, ask, or save the draft on back; the close
  (×) button always saves a draft.
- Up to **9 images** per post, from the gallery or camera. Images over ~1.5 MB are re-encoded to
  high-quality JPEG (longest edge 2560 px, quality 92); GIFs and smaller files are kept as-is.
  Attached images can be **reordered** with left/right arrows, and a per-post **original / no
  compression** switch is available.
- Image handling runs in the background before sending; duplicate sends are blocked while preparing
  or sending.
- **Pin posts** from the detail ⋮ menu; pinned posts sort to the top of the feed.
- Long-press a post to select and copy its body; relative timestamps ("3 hours ago") can be tapped
  to toggle the full date/time (including weekday).
- Feed cards optionally show up to **3 image thumbnails** (last one marked "+N" for more); turn
  this off in Settings → Display & reading to show a compact **image** badge instead. Open the
  detail page for the full gallery.
- `#hashtag` / `＃hashtag` text in posts is tappable and opens the derived topic. Posts starting
  with uppercase `TODO` (or containing `#TODO`) automatically enter the **To-do** list.

### Comments

- Comment on posts with text or a **voice recording** (send voice only, or text + voice).
- Comments are listed **newest first**, and the list scrolls to the newest comment after sending.
- Long-press a comment to copy its body, or to **hide** it: hidden comments collapse into a bar at
  the bottom of the comment list and can be expanded or restored later.
- The detail dropdown menu can **copy all comments** as numbered plain text (oldest first, without
  authors or timestamps) when comments exist.
- Delete your own comments within **48 hours** of posting (from the home comment sheet). Older
  comments no longer show a delete action.
- Comment voice clips play inline; the shared comment composer supports a recording mode with
  timer/waveform and a playable voice draft before sending.
- Home search matches comments too, surfacing the owning post.

### Reminders — examples

- Add a **system alarm reminder** to any post from the detail page's visible reminder action, the
  clock button on a feed card, or the compose screen's reminder tool.
- **Reminder picker sheet**: quick presets (15/30 minutes, 1/3/6/10 hours, today 20:00, tomorrow
  09:00 — the most-used three are reordered first) plus always-visible repeat rules: once, daily,
  workdays, weekly, monthly. Custom date & time opens a full-screen calendar/time page (42-cell
  month grid, past dates disabled, default next full hour, repeat summary).
- In the composer, selecting a reminder **publishes the post immediately** when the draft is valid
  (Settings → Advanced → **Compose · reminder** can switch to attach-only + manual Send; the
  attached reminder can then be replaced or removed before sending).
- Uses `AlarmManager.setAlarmClock` with notifications; reminders are restored after boot or app
  update and overdue reminders are delivered on next launch. Exact-alarm/battery-optimization
  hints appear when needed.
- **Shake to remind**: shake the post detail screen to schedule a reminder for that post. Settings
  → Reminders lets you choose the evening time (default 20:00) and next-morning fallback (default
  09:00).
- **Pending reminders** are listed on the Me page with countdown refresh, cancel, and open-post
  actions. Feed cards show an orange reminder badge, the detail page shows the next fire time and
  repeat rule, and tapping the detail reminder card jumps to the pending list.
- **System calendar sync** (optional): mirror reminders into the device calendar (with `RRULE` for
  repeats) so the calendar can notify even when PocketWeibo is not running.
- **Restore reminders & schedules**: from Settings → Data & backup, restore only post reminders and
  identity schedules from a ZIP, JSON or `.pwb` auto-backup, matching existing posts and identities
  without replacing other data.
- Every actual reminder firing is recorded; posts that were ever notified also enter the To-do
  list as a reminder reason, even if the reminder row was later removed.

### Home, Photos, Discover, Me

- **Home**: reverse-chronological feed (pinned first), inline real-time search under the title bar
  with keyword highlighting, `|` / `｜` multi-keyword matching (any keyword, case-insensitive) over
  post bodies, authors and comments, plus a date-range menu (all time / today / last 7 days / last
  30 days / custom dates). Search state survives detail navigation. The title sheet filters the
  feed by identity; double-tap the Home tab scrolls to the newest post and clears filters. The top
  bar search button and right-side quick-access menu can be toggled in Advanced → Interface &
  navigation.
- **Photos**: configurable layouts (Gallery cards, two-column grid, immersive full-screen) and
  card info toggles. Images keep their real aspect ratio, support pinch zoom (1×–4×), panning, and
  double-tap zoom (about 2× at the touch point); tapping the image toggles overlays. Tapping a
  gallery card opens the post detail.
- **Discover** (Topics + To-do):
  - **Topics** are derived from `#hashtags`, showing post/identity counts and latest activity.
    Topic details group/filter by year; the "post again" button pre-fills the hashtag. Merge
    duplicate spellings into another topic, unmerge, exclude posts, and batch-manage topics
    (multi-select merge/unmerge/restore, batch move posts out) from the topic card menu or the
    Manage topics page. Full-width `＃` is supported.
  - **To-do** collects posts starting with uppercase `TODO` (or containing `#TODO`) plus posts
    whose reminders have fired; mark done/reopen, with completion time and reason labels. Lowercase
    `todo` does not trigger.
  - A local topic-name filter helps narrow long topic lists. Discover density, metadata, year
    grouping, status dots, reason pills and counters are configurable in Advanced → Discover page
    style.
- **Me**: current identity card, profile details, compact activity statistics (posts, comments,
  topics, identities and posts in the last 7 days), pending reminders (hidden when there are none),
  and the settings gear.

### Compose and sharing

- Dedicated composer with identity picker, character counter, image/camera tools, per-post original
  switch, reminder tool, and draft restore.
- The composer auto-focuses the text field and opens the keyboard; state survives rotation
  (`rememberSaveable`), and back behavior is configurable.
- **Shake to send** or **double-tap the blank area below the editor** to publish.
- Accepts `ACTION_SEND` (`text/plain`) from other apps, prefilled as a new post.
- Long-pressing the launcher icon exposes a **New post** app shortcut that opens a **private
  compose flow**: the draft is not loaded or saved, the screen uses `FLAG_SECURE`, only a
  "published post" result is shown, and the app exits automatically about 1 second after
  publishing (or immediately with Done).
- Android-style swipe-back navigation is supported on secondary screens.
- **Post detail export**: export the post to PDF or PNG, or print (system print can save as PDF);
  the share/export flow records a timestamped filename, and the built-in preview supports 1×–3×
  pinch/double-tap zoom plus a live-customizable style panel.

### Appearance and customization

- **4 built-in themes**: Warm Paper (default), Ink, Pine and Ocean, each with light and dark
  palettes plus shape/spacing tokens; appearance follows system or can be forced light/dark.
  Optional **Material You dynamic color** (Android 12+) follows the system wallpaper and overrides
  the theme tint. Theme and appearance changes apply immediately.
- **Display & reading**: continuous **interface text size** and **post body text size** sliders
  (75%–160%, independent), feed-thumbnail toggle, screen orientation (follow system / portrait /
  landscape), dynamic color, and restore display defaults.
- **Style presets** (Advanced → Style presets): one-tap bundles for **Living** (warm, labeled
  actions, full cards), **Zen** (no avatars/times/author/comment buttons, icon-only actions,
  immersive photos, compact Discover, bottom-right detail menu, hidden empty comment block) and
  **Focus** (text-first cards, photo tab hidden, icon-only menus, sky comment tint). Each preset
  offers optional "show time / author / avatar" tweaks synced to cards and detail, remains fully
  fine-tunable, and can be restored to the default style.
- **Advanced per-area pages**:
  - **List & comment colors**: independent surface tints for list cards, detail cards and comment
    cards (Auto, Card, Warm Paper, Sage, Sky, Rose, Lavender).
  - **Post card style**: visible author/avatar/time/badges/actions and action-button presentation
    (icon+text / icon only / text only).
  - **Interface & navigation**: bottom tab bar style (icon+text / icon only / text only), toggle
    Photo and Discover tabs, show/hide Home title and quick menu, search button, More menu, and
    title source (default / app name / custom text up to 24 chars).
  - **Photo page style**: layout and card info toggles.
  - **Post detail style**: avatar/author/time/reminder/share visibility, action-button style,
    comment header style, first-comment CTA style, reminder action position, menu position and
    detail/comment surface colors.
  - **Discover page style**: card density, topic metadata, year groups, to-do status/reason/count
    visibility.
  - **Compose · return** and **Compose · reminder** behavior switches, diagnostic log capture, and
    per-group or full advanced-settings reset.
- All appearance/UI customization is captured in backups under `uiPreferences` and remains
  backward/forward tolerant (missing or invalid fields fall back safely).

### Backup and data

- Export data lets you choose **content** (Posts, Comments, Identities, Reminders & schedules,
  App & UI settings) and **format**:
  - **ZIP** — `data.json` plus post images, comment voice clips, and custom avatars (recommended
    full backup),
  - **JSON** — importable text backup (no binary media),
  - **Markdown** — human-readable export for selected content.
  Partial exports are marked `partial` and always import as merge.
- **Post export settings**: control header/footer app name, show-author, time format
  (date+time / date only / time only / hidden) and PNG resolution (1080 / 1620 / 2160), shared
  between Settings and the live preview.
- Import JSON text, ZIP backup, or pasted text, choosing **merge** or **replace** existing data.
  ZIP imports are streamed to private staging with path-traversal checks and size caps; validation
  happens before replacing data, and database/media replacement is transactional with rollback on
  failure.
- **Automatic daily text backup**: on the first launch of each local calendar day, a text-only
  JSON snapshot is written to app-private storage, encrypted with AES-GCM using a key derived from
  the device Android ID + package name. The latest **3 calendar days** are retained. Settings can
  decrypt and share a day's `.pwb` file, or decrypt a `.pwb` selected from storage.
- **Storage**: shows data and cache usage and can **clear cache** (only regenerable temp files,
  never posts, images or backups).
- **Diagnostic log** capture/export toggle in Advanced for troubleshooting reminders.

### Settings

The settings hub (Me → gear icon) groups:

1. **Appearance & language**: Theme (4 themes, light/dark/system, dynamic color), Display language
   (system / Simplified Chinese / Traditional Chinese / English), Display & reading.
2. **Content & identities**: Identities, Identity Switch Schedule.
3. **Reminders**: Shake to remind (evening/morning times), System calendar reminders.
4. **Data & backup**: Export data, Post export settings, Import data, Automatic text backup,
   Restore reminders & schedules, Storage.
5. **Advanced** (collapsed by default): Style presets, List & comment colors, Post card style,
   Interface & navigation, Photo page style, Post detail style, Discover page style, Compose return
   behavior, Compose · reminder, Diagnostic log, Restore all advanced settings.
6. **About**: version, description, GitHub project, preset avatar credit (Lina / Figma Community)
   and license.

### Not included

- No accounts, cloud sync, or network API — everything is local.
- No push notifications; reminders are local system alarms/notifications.
- Like buttons and like counts are hidden in the current UI (legacy fields remain in the database
  for backup compatibility).
- No comment editing or threaded reply UI (`replyingToCommentId` remains a backup-compatible
  field).

## Screens

| Screen | Description |
|--------|-------------|
| **Home** | Main feed with identity filter, inline search + date range, reminders, comment sheet |
| **Photos** | Image-first feed with gallery / grid / immersive layouts, zoom and overlay toggling |
| **Discover** | Topics and To-do with topic merge/management and local topic filter |
| **Me** | Active identity, profile details, activity stats, pending reminders, settings entry |
| **Compose** | New post: text, images, camera, original switch, reminder, shake/double-tap send |
| **Post Detail** | Full post, image gallery, comments, reminder info, export/print, pin/delete menu |
| **Identity List** | Create, edit, activate, delete, and batch import/export identities |
| **Identity Detail** | Profile cards, avatar preview/edit, edit in top bar, delete menu |
| **Settings** | Hub with Appearance/Theme, Display & reading, reminders, data & backup, Advanced style pages, About |
| **Identity Schedules** | Full-screen schedule list/editor for automatic identity switching |
| **Topics / To-do** | Derived topics with detail/manage pages and a to-do list from TODO/reminder posts |

There is no message/notification inbox tab; the old Message tab was replaced by the **Photos**
feed. Reminders are surfaced as system notifications, feed badges, and the Me page list.

## Tech stack

- **Language**: Kotlin 1.9.20
- **UI**: Jetpack Compose (BOM 2023.10.01), Material 3, Material icons
- **Architecture**: MVVM with `WeiboRepository` exposing Room `Flow`s and screen `StateFlow`s
- **Database**: Room 2.6.1 (KSP), schema version **16**, explicit migrations only
- **Preferences**: DataStore Preferences (theme/appearance, UI/style customization, language,
  draft, backup state, reminder preset stats, shake-reminder times) with `uiPreferences` backup
  snapshots
- **Images**: Coil Compose; attachments stored in app-private `filesDir`; post export renderer for
  PDF/PNG/print
- **Background work**: `AlarmManager` + `BroadcastReceiver` (no WorkManager)
- **Build**: Gradle 8.5, AGP 8.3.0, KSP 1.9.20-1.0.14, JDK 17 target; dependency versions in
  `gradle/libs.versions.toml`
- **SDK**: minSdk 26, compileSdk/targetSdk 34
- **Release**: R8 code shrinking (resource shrinking intentionally off because avatars are resolved
  by resource name)

## Project structure

```
app/src/main/java/com/pocketweibo/
├── MainActivity.kt            # Entry point + manual navigation (no NavHost)
├── MyWeiboApp.kt              # Application class; restores alarms, runs startup maintenance/backup
├── data/
│   ├── local/                 # Room database v16, migrations, DAOs, entities
│   ├── backup/                # Encrypted automatic daily backup, ZIP safety, identity batch codec
│   ├── export/                # Post PDF/PNG/print renderer, preview and export models
│   ├── media/                 # Post/comment attachments, avatars, voice recording, storage usage
│   ├── prefs/                 # DataStore-backed appearance, UI/style presets, language, backup
│   └── repository/            # WeiboRepository: Room flows, export/import, reminders
├── diagnostic/                # In-memory diagnostic log ring buffer
├── reminder/                  # AlarmManager scheduling, receivers, calendar sync
└── ui/
    ├── components/            # PostCard, comment composer/sheet, dropdown menu, time picker, etc.
    ├── reminder/              # Reminder picker sheet and custom date/time/calendar pickers
    ├── screens/               # home, photo, topics, me/settings, compose, detail, identity
    ├── settings/              # Declarative settings framework (items, rows, cards, subpage shell)
    ├── theme/                 # ThemeSpecs (Paper/Ink/Pine/Ocean), colors, shapes, PocketTheme
    └── util/                  # Time, clipboard, search, formatting, export helpers
```

Navigation is intentionally manual: `MainScreen` keeps remembered/saveable state and renders
screens with a `when` block, so list scroll positions survive detail navigation and configuration
changes keep composer state.

## Data model (Room v16)

| Table | Key fields |
|-------|------------|
| `identities` | `id`, `name`, `avatarResName`, `customAvatarUri`, nationality, gender, birth/death year, occupation, motto, famousWork, bio, `createdAt`, `isActive` |
| `posts` | `id`, `identityId` (nullable), `content`, `imageUris`, `audioPath`, `extrasJson`, `createdAt`, `likeCount`, `commentCount`, `isLiked`, `isPinned`, `todoDoneAt` |
| `comments` | `id`, `postId`, `identityId` (nullable), `content`, `audioPath`, `createdAt`, `replyingToCommentId`, `likeCount`, `likedBy`, `hiddenAt` |
| `post_reminders` | `id`, `postId`, `fireAtMillis`, `repeatRule`, `calendarEventId`, `calendarId` |
| `identity_schedules` | `id`, `identityId`, `hour`, `minute`, `daysOfWeek`, `enabled` |
| `post_reminder_firings` | `id`, `postId`, `reminderId`, `scheduledForMillis`, `firedAtMillis`, `repeatRule` |
| `topic_aliases` | `fromKey`, `toKey` |
| `topic_exclusions` | `topicKey`, `postId` |

Important rules:

- Comments cascade-delete with their post; posts/comments survive identity deletion with
  `identityId = NULL`.
- Media paths are stored **relative to app-private `filesDir`**, not as absolute paths.
- Any schema change needs a new migration in `DatabaseMigrations.kt` registered in `AppDatabase`.
  There is no destructive fallback.
- Do not use `OnConflictStrategy.REPLACE` for identity inserts; SQLite deletes the old row first and
  has previously cascade-deleted a user's posts.
- Every persisted field must be written and read by all export/import paths; the complete backup
  contract (including `uiPreferences` and partial exports) lives in [`docs/RULES.md`](docs/RULES.md)
  §5.

## Getting started

### Requirements

- JDK 17+
- Android SDK platform 34 and build-tools 34.0.0
- `local.properties` with `sdk.dir=...` (gitignored)
- Android Studio is recommended, but the Gradle wrapper works from the command line

### Build and test

```bash
./gradlew test lint assembleDebug   # required verification before committing
./gradlew assembleRelease           # signed locally when secrets/keystore.properties exists
./gradlew :app:testDebugUnitTest --tests 'com.pocketweibo.ui.util.ComposeContentTest'
```

On macOS, a bare `./gradlew` may not find Java even when Android Studio is installed. Export the
bundled JetBrains Runtime first:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

The helper scripts (`scripts/*.sh`) apply that fallback automatically.

### Install

- Open the project in Android Studio, sync Gradle, and run on a device/emulator.
- Or install a published APK from the GitHub **Releases** page.
- Or build and install over Wi-Fi with the scripts below.

Use `install-release` when the phone already has a release-signed build: Android refuses to upgrade
across different signatures (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

## Wireless debugging

On the phone, enable **Settings → Developer options → Wireless debugging**. First-time pairing:

```bash
./scripts/adb-wireless.sh pair <phone-ip:pair-port> <6-digit-code>
./scripts/adb-wireless.sh connect <phone-ip>   # dynamic port is auto-scanned (30000–50000)
```

After that, the working address is cached locally, so each session only needs:

```bash
./scripts/adb-wireless.sh connect
./scripts/adb-wireless.sh install-debug     # build + install debug
./scripts/adb-wireless.sh install-release   # build + install signed release
```

Other commands:

```bash
./scripts/adb-wireless.sh status            # devices, mDNS services, cached address
./scripts/adb-wireless.sh logcat            # follow full logcat
./scripts/adb-wireless.sh crash             # follow fatal exceptions only
./scripts/adb-wireless.sh disconnect        # drop the Wi-Fi connection
./scripts/adb-wireless.sh enable-tcpip      # USB device → legacy fixed :5555 mode
```

Environment overrides: `DEVICE_IP`, `DEVICE_PORT` (default 5555), `PORT_SCAN_START` /
`PORT_SCAN_END` (default 30000 / 50000), `PORT_SCAN_JOBS`. The cache lives at
`~/.cache/pocketweibo-adb`; no device address is stored in the repository.

## Release builds and CI

- **CI** (`.github/workflows/ci.yml`) runs `./gradlew test lint assembleDebug` on pull requests and
  pushes to `main`. It never publishes releases.
- **Release** (`.github/workflows/build-apk.yml`) runs on `v*` tag pushes or manual dispatch. A tag
  must match `versionName` in `app/build.gradle.kts` (for example `v3.126.3` for `3.126.3`).
  Pushing to `main` never publishes a release.
- **Versioning**: bump `versionCode` by 1 for every shippable app change. Bump `versionName` MINOR
  for a new user-facing feature, PATCH for a fix. Docs-only, CI-only, and tooling-only changes do not
  bump the version. Full workflow/rules:
  [`.agents/skills/app-dev-playbook/SKILL.md`](.agents/skills/app-dev-playbook/SKILL.md).

### Local signed release

`scripts/build-pocketweibo-release.sh` uses the same signing inputs as CI:

```bash
./scripts/build-pocketweibo-release.sh              # build, copy APK to ~/Downloads (macOS) or /storage/emulated/0/Download, remove root copy
./scripts/build-pocketweibo-release.sh --no-copy    # keep the APK in the repo root only
./scripts/build-pocketweibo-release.sh --copy-dest /path/to/dir
```

It reads `secrets/github-keystore-secrets.local.txt` (gitignored) with `KEYSTORE_PASSWORD` plus the
keystore base64 (companion file, `ANDROID_KEYSTORE_BASE64_FILE`, or inline
`ANDROID_KEYSTORE_BASE64`). Optional keys: `KEY_PASSWORD`, `KEY_ALIAS` (default `pocketweibo`).

For GitHub Actions, configure repository secrets `ANDROID_KEYSTORE_BASE64` and
`KEYSTORE_PASSWORD` (plus optional `KEY_PASSWORD` / `KEY_ALIAS`). See
[`secrets/README.md`](secrets/README.md) and [`docs/FIX.md`](docs/FIX.md) for the full signing flow.
Never commit keystores, passwords, base64 blobs, or `local.properties`.

## Screenshots

[![English UI screenshots](docs/screenshots/thumbnails/all_thumbnails_en.png)](docs/screenshots/home_en.png)

All captures were retaken from the current English UI on a device; the status bar is cropped out:

- **Home, writing & reminder examples:** [Home](docs/screenshots/home_en.png) · [Search + date filter](docs/screenshots/home_search_en.png) · [Post detail](docs/screenshots/post_detail_en.png) · [Comments](docs/screenshots/comments_en.png) · [Compose](docs/screenshots/compose_en.png) · [Reminder picker](docs/screenshots/reminder_en.png) · [Pending reminders](docs/screenshots/reminders_en.png) · [Reminder detail](docs/screenshots/reminder_detail_en.png)
- **Style presets & Zen mode:** [Style presets](docs/screenshots/style_presets_en.png) · [Zen home](docs/screenshots/zen_home_en.png) · [Zen detail](docs/screenshots/zen_detail_en.png)
- **Photos & discover:** [Photos](docs/screenshots/photos_en.png) · [Image post](docs/screenshots/post_detail_image_en.png) · [Topics](docs/screenshots/discover_topics_en.png) · [To-do](docs/screenshots/todo_en.png)
- **Identity & settings:** [Me](docs/screenshots/me_en.png) · [Settings](docs/screenshots/settings_en.png) · [Identities](docs/screenshots/identities_en.png) · [Identity detail](docs/screenshots/identity_detail_en.png) · [Schedule](docs/screenshots/identity_schedule_en.png) · [Schedule editor](docs/screenshots/identity_schedule_edit_en.png)

For Simplified Chinese UI captures, see [README.zh-CN.md](README.zh-CN.md). The images were captured from a side-by-side debug build (`./gradlew assembleDebug -PscreenshotSuffix=.shots`), so an installed release app is left untouched.

## Documentation

- [`AGENTS.md`](AGENTS.md) — compact project profile for coding agents (commands, standing rules, gotchas)
- [`.agents/skills/app-dev-playbook/SKILL.md`](.agents/skills/app-dev-playbook/SKILL.md) — tool-neutral development playbook (workflow, commits/versioning, ledgers, testing, refactoring; reusable for new apps)
- [`docs/RULES.md`](docs/RULES.md) — project rules: localization, version mechanics, backup format contract
- [`docs/FEATURE.md`](docs/FEATURE.md) — shipped feature ledger (F-xxx) and backlog detail
- [`docs/FIX.md`](docs/FIX.md) — fix ledger, CI/signing notes
- [`docs/REVIEW.md`](docs/REVIEW.md) — consolidated engineering review, bug register, remaining roadmap
- [`docs/SETTINGS_DESIGN.md`](docs/SETTINGS_DESIGN.md) — settings framework and theme/style customization design
- Backup formats (JSON/ZIP/Markdown): [`docs/RULES.md` §5](docs/RULES.md)
- [Chinese README](README.zh-CN.md) — full Chinese translation

## Privacy and license

PocketWeibo works entirely offline. Posts, comments, images, voice clips, identities, and reminders
stay in the app's private storage (or in backups you explicitly export). Reminders optionally create
events in the system calendar when you enable that setting.

The project is released under the [MIT License](LICENSE). The male and female preset identity
avatars are adapted from **500 AI-generated avatars** by **Lina** (Figma Community, CC BY 4.0);
the unknown preset is an original vector illustration. Attribution is shown in Settings → About and
in [`legal/avatar_notice.txt`](legal/avatar_notice.txt).
