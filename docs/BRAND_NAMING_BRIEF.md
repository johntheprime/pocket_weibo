# App Marketing Name — Research Brief & Handoff Requirements

**Status:** Superseded — the Chinese display name became `我的微博笔记` on 2027-01-02 (Traditional Chinese `我的微博筆記`; English display name `PocketWeibo` unchanged). The original 2026-12-30 research brief is preserved below.
**Created:** 2026-12-30  
**Type:** Docs-only research task (no app code or resource changes)  
**Owner:** Unassigned  
**Final deliverable:** `docs/BRAND_NAMING_REPORT.md` (added on the same PR branch)

## 1. Objective

Produce a complete investigation, market research, brand strategy and naming comparison report that recommends a **marketing name** for this Android app, with a full comparison of the alternatives. The original request was:

> based on the app's features, and what's on the market, let's do the marketing side thing, what should the app's marketing name, do a full comparasion on the selection of the app name  
> use all the branding technique and marketing technique, do all necessary analysis and prepare a full investigation, research and recommendation report

No name has been chosen. Everything below is a requirement for the report, not a pre-announced decision.

## 2. Current naming baseline

| Surface | Current value |
|---|---|
| Display name, Simplified Chinese (`values/strings.xml`) | `我的微博` |
| Display name, Traditional Chinese (`values-zh-rTW/strings.xml`) | `我的微博` |
| Display name, English (`values-en/strings.xml`) | `PocketWeibo` |
| `applicationId` / `namespace` | `com.pocketweibo` |
| Repository / release script / legal notice | `pocket_weibo`, `scripts/build-pocketweibo-release.sh`, `PocketWeibo` |

Treat these as the **baseline candidate** to compare against, not as a constraint.

## 3. Product facts to anchor the work

Read `README.md`, `README.zh-CN.md`, `docs/FEATURE.md` and the three `strings.xml` files before researching. The app is:

- **Local-first and private by architecture:** no account, no backend, no network API, no cloud sync, no inbox. Posts, images, voice comments, identities and reminders live in app-private storage (or user-exported backups).
- **Weibo-style microblog format:** short posts (up to 2,000 characters), up to 9 images per post, pinning, drafts, likes/comment counts where relevant, feed/timeline presentation.
- **Multi-identity/persona writing:** multiple identities (historical figures or original characters) with name, region, gender, lifespan, occupation, motto, famous work, bio, avatars; exactly one active identity at a time; automatic identity switching by schedule; hidden anonymous identity in Zen mode; batch identity JSON import/export.
- **Interaction and depth:** text and voice comments, nested replies, @ mentions/topics, sharing/export, search with date ranges, topic discovery.
- **Planning and memory:** post reminders, identity schedules, topics, to-dos, a photo feed, calendar sync (optional).
- **Longevity and ownership:** PDF/PNG export, Markdown/ZIP/JSON import-export, encrypted auto daily backups keeping 3 calendar days, print-ready exports with configurable app-name header/footer.
- **Craft and personalization:** light/dark/system themes, Material You on Android 12+, style presets, per-area customization, font scaling.
- **Localization and platform:** Android only; Simplified Chinese (default), Traditional Chinese and English; Kotlin + Compose + Room; minSdk 26, targetSdk/compileSdk 34; CI runs `./gradlew test lint assembleDebug`; releases are signed APKs via GitHub tags.

Key positioning tensions the report must resolve:

1. The UI and vocabulary are "Weibo-style", but this is **not** a social network and has no connection to Sina Weibo.
2. The most distinctive feature is **writing as multiple identities**; the most trust-building feature is **offline/private/local-first**; the easiest-to-understand category is **private journal/notes**. The name must pick a clear lead.
3. The brand travels **off-device** through export headers/footers, print/PDF/PNG output and backups, so the name must look good as a small eyebrow/footer as well as in an app icon.
4. Chinese-first product with three locales: any Chinese name needs a natural English counterpart (and Traditional Chinese compatibility); an English-first coined name needs a natural Chinese name.

## 4. Why the current names are under review

The report must verify, date and cite all legal claims; the following are starting evidence, not a legal opinion:

- `微博` is a registered trademark in China (e.g. Registration No. **7649615**, Class 41, registered 2010-12-28; cited in a WIPO/UDRP decision at `upov.int`). Sina/Weibo entities hold and enforce `微博` and `Weibo` marks across multiple classes and domains.
- Weibo Corporation's annual report (Form 20-F) states it has an exclusive, perpetual, worldwide, royalty-free licence from SINA to use the `微博` and `Weibo` marks and domains including `weibo.com` / `weibo.cn`.
- There is an enforcement history around confusing `微博` names and services (e.g. the "微博课堂" trademark case reported by People's IP in 2020; Sina/微梦 unfair-competition suits).
- App stores prohibit copycat/impersonation and trademark misuse (Apple App Review Guidelines 4.1 and 5.2; Google Play IP/impersonation policies).
- Chinese Android stores require software copyright (`软著`) and APP filing (`APP 备案`); at least some (e.g. vivo) require the software copyright name to match the listed app name. That makes the final name a gating decision before store filing.

Working hypothesis to test: **`PocketWeibo` / `我的微博` create avoidable affiliation/impersonation risk, are weakly distinctive ("我的…" plus a third-party mark) and hide the persona differentiator; a new distinctive name is strongly preferred.** The report must confirm or challenge this with evidence.

## 5. Required workstreams

### 5.1 Brand strategy foundation (apply brand techniques, not just a list of names)

- **Product/brand audit:** map features to functional and emotional benefits; define what the brand promises and what it refuses to be (no social network, no AI companion, no cloud, no ads if applicable).
- **Segmentation and targeting:** define at least 4 candidate segments, score them, and select a primary beachhead and a secondary segment. Candidate segments to test: history/roleplay/`语C`/`OC` creators; private journalers and diarists; privacy-conscious local-first/minimalist users; writers/worldbuilders; students and educators; people who want a "personal feed" without social pressure.
- **Positioning:** write a full positioning statement (`For … who …, X is a … that … unlike …, because …`), a **Brand Key** (insight, competition, target, need, truth, benefit, reasons to believe, essence), a category frame, a value proposition, and a 2×2/perceptual positioning map showing white space.
- **Brand personality and voice:** choose an archetype (e.g. Creator/Sage/Everyman — justify), set 3–5 personality traits, tone-of-voice do/don't principles, and a brand story in ≤80 words.
- **Naming strategy:** decide the lead territory (persona/ensemble, private/quiet corner, category-descriptive, coined/abstract) from evidence, and state how the Chinese and English names relate (direct translation, same meaning different word, or independent pair).

### 5.2 Market and audience research (use web research)

Cover China and international markets with dated sources and explicit caveats:

- **Market size and trend:** digital journal/diary app market, note/journal consumption, emotional/experiential spending, roleplay/AI companion category behavior, local-first/privacy software trend. Market-size estimates vary widely across research firms (e.g. 2025–2026 figures range from ~US$1.2B to >US$6B depending on definition); report ranges and methodology caveats rather than repeating a single number as fact.
- **Category structure:** private journals/diaries (`吾记`, `念念手帐`, `微手帐`, `Day One`, `Local Journal®`, `Diarium`, `Plume`, `Personal Diary`), private-feed/microblog-style notes (`Seclog — Private Feed Journal`, `TwiNote`), roleplay/`语C`/OC social (`名人朋友圈`, `Circle by Zinkey Labs`, `TextingStory`), AI roleplay as adjacent/contrarian context (`星野`, `猫箱`, `Character.AI`), and worldbuilding/character notes (`LoreBible`, `Lore Ledger`). Note traction signals where available (ratings/downloads/claimed users with source and date) and distinguish real social apps from offline tools.
- **Audience evidence:** `语C`/`OC` culture, `名人朋友圈` (reported ~1.77M downloads on 应用宝; claimed 10M+ registered users; ~64.77% female per one product analysis), OC population estimates (~3–5M users cited by an industry talk), hand-account/手账 economy data, Gen Z emotional-consumption trends, and privacy concerns. Cite and date every figure; flag claims that come from vendor/community sources.
- **Competitor naming landscape:** at least 20 apps/adjacent products in a comparison table (name, market, category, positioning, naming typology, traction signal, lesson for us), plus synthesis of naming patterns and unclaimed white space.
- **Channels:** which communities to launch/listen in (小红书, 酷安, 微博, B站, 豆瓣, 少数派/V2EX, Reddit r/androidapps, Product Hunt, etc.) and how that affects name recall/search.

### 5.3 Naming development and full comparison

- **Longlist:** at least **25 candidate names** across at least **5 naming typologies** (descriptive, suggestive/associative, persona/character, literary/classical, coined/abstract, English-first compounds, etc.). Include both Chinese and English, with literal meaning, pronunciation, typology, target audience reaction and key risk. Include the current baseline and the preliminary leads in §7, but expand beyond them.
- **Screening:** document knockout rules and the shortlist funnel. Deep-dive at least **6–8 shortlisted names** plus baseline; document rejected names and why.
- **Strong recommendation:** one **primary** name (Chinese + English pairing) and at least one runner-up + one fallback path if the primary fails clearance. No fence-sitting: make a clear call and defend it.
- **Weighted scoring matrix** (use these weights unless the report justifies a change):

| Criterion | Weight | What "5" looks like |
|---|---|---|
| Brand strategy / positioning fit | 20% | Expresses persona/private-feed essence; stretches to new features |
| Distinctiveness and memorability | 15% | Distinct in category; easy to recall after one exposure |
| Clarity, pronunciation and spelling (zh + en) | 10% | No ambiguity; easy to say, type and search |
| Market / ASO discoverability | 10% | Works in store title/subtitle and keyword context; not buried by generic noise |
| Legal protectability / trademark risk | 15% | Low collision risk; protectable in key classes; no third-party mark |
| Domain / store / handle availability | 5% | Reasonable `.com`/`.app`/handles or a viable modifier |
| Localization and cultural nuance (zh-CN, zh-TW, en) | 10% | No unintended slang, homophone or awkward translation |
| Extensibility and verb-ability | 5% | Can become "X 一下", "我的 X", export footer, etc. |
| Emotional tone and audience resonance | 10% | Fits the intended personality; attracts target segments |

Score 1–5 per criterion, compute weighted score /5, include hard gates:
(1) no `微博`/`Weibo` in the name;
(2) no obvious existing app with an identical name in target stores;
(3) does not imply a real social network or official affiliation;
(4) acceptable in all three locales.
Legal status is a **hard gate at recommendation time**, not something a high weighted score can override.

- **Linguistic/cultural check:** for each shortlisted name, test pronunciation in Mandarin (including tones/homophones), Traditional Chinese, and English; check unintended slang or negative associations; check length and how it reads as a 2-line icon label, a small export eyebrow/footer, and a wordmark.

### 5.4 Legal, platform and availability due diligence

- Cite official/primary policy sources: Apple App Review Guidelines 4.1 & 5.2 and App Store product-page limits; Google Play IP/impersonation policy; Chinese store qualification requirements (华为开发者资质要求, 应用宝/vivo/OPPO/小米 summaries, APP 备案); CNIPA trademark classes and filing process/timeline (core classes **9** and **42**; also consider **35, 38, 41**, and **16** if print/stationery/publishing goods are relevant).
- For each top-3 candidate (plus baseline), run and date-stamp a preliminary clearance table:
  - App Store CN and US exact/near-name search (e.g. iTunes Search API or App Store search);
  - Google Play, 应用宝, 华为、小米、OPPO、vivo stores;
  - CNIPA trademark search (identical/similar in classes 9/42 and relevant classes); WIPO Global Brand Database; USPTO TESS if English market matters;
  - domain WHOIS/DNS (`.com`, `.app`, `.cn`, `.io`), Weibo/Xiaohongshu/Bilibili/WeChat official account/mini-program handle checks.
- Label results **"preliminary knock-out search, not legal advice"** and recommend a trademark attorney/agent clearance before public announcement or filing. Include filing jurisdictions, estimated cost/timeline, and the 软著/APP 备案 name-consistency dependency.
- Explicitly document all refused tactics: keeping `微博`/`Weibo` as a descriptive subtitle, using a misleading "官方/微博客户端" claim, or relying on "it's just a personal project".

### 5.5 Brand identity, messaging and store copy

- Recommended name + how to typeset it in zh-CN, zh-TW and en (app display name, full store title, subtitle).
- Positioning statement, tagline options (≥3 per locale), elevator pitch, brand-story paragraph.
- Messaging pillars mapped to features (identities/personas, private/local-first, depth of comments/reminders/export, creative writing), proof points and objection handling.
- Store listing copy samples within limits: Apple name 30/subtitle 30/keywords 100; Google Play title 30/short description 80/full description 4,000 (note: title/subtitle/keywords are indexed; verify current official limits in the report). Include ASO keyword clusters (e.g. 私密微博/个人微博/角色微博/多身份/角色扮演/语C/OC/日记/手帐/本地/离线/备忘录/时间线) and title/subtitle variants for CN/TW/EN locales.
- Visual direction brief: icon/wordmark concept (2–3 directions), color/typography feel consistent with the app's theme presets; **do not generate images in this task** unless the user asks.
- Naming architecture: descriptor/subtitle, feature names that may be worth keeping (e.g. "禅意模式") and what stays internal.

### 5.6 Validation, rollout and migration plan

- **Validation plan:** how to test the shortlist before committing — 5-second recall and comprehension tests (sample size, screener, questions), survey to target communities, ASO search-volume/competitor-keyword checks, Google Play store listing experiments if available, trademark clearance; define decision thresholds and fallback if the primary fails.
- **Rename/migration checklist** (for a future separate implementation PR, not this task): `app_name` in the three locale `strings.xml`, export header/footer strings, README/README.zh-CN, legal notices, app icon/wordmark, About/Settings text, backup filenames/extension if any, release script/repo names (optional), and the `applicationId` decision. Explain the tradeoff: keeping `com.pocketweibo` preserves install/update continuity but makes the package name legacy; changing it before any store release is cheaper but breaks direct upgrade over existing installs and requires export/import migration. Recommend a path and timing.
- **Timeline:** suggested sequence from name decision → trademark search/filing & 软著/备案 → store listing → launch/announcement, with owners and dependencies.

## 6. Required report structure (`docs/BRAND_NAMING_REPORT.md`)

Write the report in English (Chinese names/copy where relevant), with dated inline sources and a final source list. Minimum sections:

0. Executive summary & recommendation (answer first: primary name, Chinese/English pairing, taglines, why it wins, key risks)
1. Methodology and sources (sources with URLs and access dates; fact vs estimate)
2. Product and brand audit
3. Market, audience and trends (segments, TAM/SAM logic, evidence, caveats)
4. Competitive and naming landscape (comparison table, naming patterns, white space)
5. Naming territories and longlist (≥25 names, ≥5 typologies)
6. Shortlist scoring matrix and deep dives (incl. baseline and rejected names)
7. Legal, platform and availability clearance (table + caveats + classes/jurisdictions)
8. Recommendation: names, pronunciation, meaning, positioning statement, brand key, personality, taglines, messaging pillars, tone of voice, visual direction
9. Store listing and ASO copy samples (zh-CN, zh-TW, en)
10. Risks, mitigations and open decisions for the user
11. Validation and rollout/migration plan
12. Appendix: longlist table, search query log/date-stamped checks, references

## 7. Candidate leads to evaluate (starting points only — not a shortlist)

The report must verify every name and expand beyond this list. Quick web/App Store checks on 2026-12-30 found:

| Territory | Chinese / English leads | Meaning & angle | Preliminary notes / known conflicts (re-verify) |
|---|---|---|---|
| Status quo | `我的微博` / `PocketWeibo` | Weibo-style personal feed | Trademark/affiliation risk; weak distinctiveness; baseline only |
| Persona / ensemble | `群像` / `Ensemble` or `Troupe` | Many characters, each with a feed; "群像剧" is familiar to Chinese ACG/writing audiences | Top-10 App Store CN search for `群像` surfaced games/media apps but no exact-name app (not clearance); "Ensemble" is a common English word with likely collisions — full clearance required |
| Persona / biography | `列传` / `Lives` or `Personae` | Classical biographies; fits historical-figure angle | Literary and memorable; "Lives" is generic English; may read as biography tool rather than feed — test with users; no exact App Store hit in top-10 search (not clearance) |
| Many voices | `众声` / `Voices` | "众声喧哗"; multiple voices | English "Voices" generic/crowded; Chinese search noise; clearance needed |
| Private corner | `方塘` / `Pond` | From 朱熹 "半亩方塘一鉴开"; small private pool reflecting many skies | Elegant but less obvious; check app/company/tea-house collisions and English "Pond" crowding |
| Private corner | `一隅` / `Nook` | A private corner | "Nook" conflicts with Barnes & Noble Nook; likely reject English |
| Private corner | `片语` / `Phrase` | Short fragments of words | Fits short posts; English "Phrase" is a localization SaaS brand — likely reject English; check Chinese |
| Private corner | `微澜` / `Ripple` | Tiny ripples | "Ripple" is a crypto/fintech brand — likely reject English; check Chinese |
| Private corner | `留白` / `Margin` | Blank space | Crowded/likely weak protection; "Margin" has finance/tech meanings — document rejection |
| Introspection | `独白` / `Monologue` | Inner monologue | Conflicts: App Store `独白日记`, Google Play `Monologue：内心独白`, others — likely reject |
| Private feed | `微记` / `Weiji` | Small notes | Conflicts: App Store `微记 - 看见正在变化的自己` (weiji.life); `神指闪记` formerly named `微记` — likely reject |
| Coined/other | `起居注`, `人物志`, `千面`, `话本`, `署名 / Byline`, `小号 / Alt`, `笔名 / Pen Name`, `Cast` | Various persona/signature angles | Evaluate or reject with evidence: `话本` web-novel association; `人物志` likely collisions; `Cast` conflicts with Google Cast; `起居注` likely too niche for the main brand but could suit an export template |
| Rejected early | `Aside / 旁白`, `Murmur`, `Tomo`, `Lore`, `Local Journal`, `MyWeibo`, `WeiboNotes`, `角色微博`, `私密微博`, `分身`, `第二人生`, `纸飞机`, `树洞` | Various | Known conflicts/meanings: Play `Aside - Save Anything`; multiple `Murmur` journal apps; multiple `Tomo` apps; `LoreBible`/`Lore Ledger` crowd "Lore"; `Local Journal®` registered; `微博`/`Weibo` marks; `分身` = app-cloning tools; `第二人生` = Second Life; `纸飞机`/`树洞` crowded and/or imply messaging/confessions |

## 8. Research leads and sources already found (verify, extend, cite)

- **Repo facts:** `README.md`, `README.zh-CN.md`, `docs/FEATURE.md`, `docs/RULES.md`, `app/src/main/res/values*/strings.xml`.
- **Weibo rights / enforcement:**
  - UPOV/WIPO domain decision citing Chinese Registration No. 7649615 for `微博` (Class 41, 2010-12-28): <https://www.upov.int/documents/d/amc/docs-en-domains-lro-lro2013-0041.pdf>
  - Weibo Corporation Form 20-F (exclusive licence from SINA to use `微博`/`Weibo` marks and domains): <https://www.sec.gov/Archives/edgar/data/1595761/000110465926047217/wb-20251231x20f.htm>
  - "微博课堂" trademark case summary (People's IP, 2020): <http://ip.people.com.cn/n1/2020/0110/c179663-31543138.html>
- **Platform rules/limits:**
  - Apple App Review 4.1 copycat/impersonation: <https://developer.apple.com/help/app-review/guideline-reference/4-1-prevent-copycat-rejection/>
  - Apple product page limits: <https://developer.apple.com/app-store/product-page/>
  - App Store / Google Play character-limit comparison: <https://trysonar.app/blog/app-store-description-character-limits-cheat-sheet>
  - Google Play IP policy: <https://support.google.com/googleplay/android-developer/answer/9888072>
  - Huawei qualification requirements: <https://developer.huawei.com/consumer/cn/doc/app/80301>
  - Chinese Android store qualification summary (软著/ICP/备案; vivo name consistency): <https://developer.cloud.tencent.com/article/2722618>
- **Competitors / market signals:**
  - `Seclog — Private Feed Journal`: <https://play.google.com/store/apps/details?id=com.masashi.seclog&hl=en_US>
  - `TwiNote — Social Style Notes`: <https://play.google.com/store/apps/details?id=com.chartreux.twitter_style_memo&hl=en_US>
  - `Local Journal®`: <https://localjournal.app/>
  - Local-first journaling roundup (`Plume`, `Diarium`, etc.): <https://getplumeapp.com/blog/local-first-journaling-apps>
  - `Circle` fake social media for characters: <https://zinkeylabs.com/circle/fake-social-media-for-characters/>
  - `TextingStory`: <https://textingstory.com/>
  - `名人朋友圈` 应用宝 page (~177.4万 downloads): <https://sj.qq.com/appdetail/com.sencent.mm>
  - `名人朋友圈` product analysis (~64.77% female): <https://www.woshipm.com/evaluating/6017811.html>
  - Tencent Cloud article claiming 10M+ registered users: <https://cloud.tencent.com/developer/news/1225706>
  - 语C overview: <https://zh.wikipedia.org/zh-hans/语C>
  - OC population estimate (~3–5M users): <https://hub.baai.ac.cn/view/45947>
  - 手账 economy / 2025 price data: <https://m.36kr.com/p/4080596086215561>
  - 情绪经济 2024 market size (iiMedia via 21jingji): <https://www.21jingji.com/article/20260214/herald/9f4ed3924727c68087c7e1575681de3c.html>
  - AI roleplay downloads/retention (星野/猫箱): <https://m.36kr.com/p/3361524298041088> and <https://www.nbd.com.cn/articles/2025-07-04/3933446.html>
  - `吾记` App Store page (~38万 ratings): <https://apps.apple.com/cn/app/id1084747109>
  - Journal app market-size discrepancy examples: <https://straitsresearch.com/report/digital-journal-apps-market>, <https://www.htfmarketintelligence.com/report/global-journal-app-market>, <https://getdailyvox.com/voice-journaling-statistics>
- **Naming frameworks:**
  - Brand naming criteria: <https://brandesis.com/terms/brand-naming-criteria/>
  - Naming process and decision hygiene: <https://wantbranding.com/brand-naming-2/>
  - Naming techniques/typologies: <https://martinroll.com/resources/articles/branding/brand-naming-techniques/>
- **Preliminary store checks (2026-12-30, not clearance):** iTunes Search API top-10 queries for `群像`, `列传`, `众声`, `方塘`, `片语`, `微澜`, `一隅`, `笔名`, `署名`, `起居注`, `小号`, `话本`, `人物志`, `千面` (CN) and `Ensemble`, `Troupe`, `Personae`, `Bylines`, `Cast of Characters`, `Alt Accounts` (US) returned no exact/near-exact app name in the top 10; this does not establish availability.

## 9. Acceptance criteria

The job is done when `docs/BRAND_NAMING_REPORT.md` (or a clearly linked report in the repo) meets all of these:

- [ ] Answers "what should the marketing name be?" in the executive summary with a clear **primary Chinese + English name**, runner-up and fallback, and rationale tied to the app's features.
- [ ] Includes all required report sections in §6, written in English with Chinese names/copy where relevant.
- [ ] Contains a longlist of **≥25 names** across **≥5 naming typologies**, including the baseline and the preliminary leads above; explains why rejected names were dropped.
- [ ] Contains a **weighted scoring matrix** (using §5.3 criteria/weights or documented alternatives) for **≥6–8 shortlisted names** plus baseline, with 1–5 scores, hard-gate results and a final ranking.
- [ ] Every legal/market/traction claim has a dated source URL; estimations and vendor/community claims are labeled as such; no fabricated numbers.
- [ ] Includes preliminary, date-stamped clearance checks for the **top 3 names** (App Store CN/US, Google Play, Chinese Android stores, CNIPA/WIPO/USPTO, domains, social/WeChat handles as relevant), with the explicit "not legal advice" caveat.
- [ ] Recommends trademark classes/jurisdictions, a counsel/filing step and timeline, and accounts for 软著 / APP 备案 / store-name consistency.
- [ ] Includes positioning statement, Brand Key, personality/archetype, ≥3 taglines per locale (or documented minimum), messaging pillars, tone of voice and store listing/ASO copy samples within character limits.
- [ ] Includes validation plan and rename/migration checklist, including the `applicationId` tradeoff.
- [ ] Lists open decisions for the user (primary market, Chinese-first vs bilingual, willingness to change `applicationId`, budget/timing, preferred positioning).
- [ ] Changes are **docs-only**: no app code, resources, strings, `app/build.gradle.kts` version bump, Room schema or ledgers; no `local.properties`, secrets or generated files; no pushing outside the PR branch / no tags or releases.
- [ ] Follows `AGENTS.md` and the PR template; update the PR body with a short executive summary when the report is added and mark the PR ready for review.

## 10. Non-goals and guardrails

- **Do not rename anything in this task.** No changes to `app_name`, strings, package/namespace, `versionName`/`versionCode`, README, export headers, icon or scripts. A rename is a separate feature PR after the user picks a name.
- No trademark applications, no legal opinions or guarantees, no outreach/posting to external communities or store listings.
- Do not treat `微博`/`Weibo` variants, `Local Journal` or other registered/crowded names as viable without documented clearance.
- If a decisive fact is unavailable (e.g. paid trademark database, private store analytics), say so, state the limitation, and give the next verification step instead of guessing.
- Keep the report self-contained and skimmable: tables for comparisons, inline source links, and a clear "what to do next" at the end.
