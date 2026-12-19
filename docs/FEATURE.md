# Product features (backlog and shipped)

Use this file for **new product behavior** (not small bugfixes; those go in [FIX.md](FIX.md)).

---

## Workflow for every new feature

Follow the reusable `app-dev-playbook` skill (`.agents/skills/app-dev-playbook/SKILL.md`): `references/workflow.md` for the request loop and commit/versioning rules, `references/documentation.md` for ledger format. Project-specific rules for this repo:

1. **Plan** — Add a row to the **Proposed backlog** (below the log) or directly to the log with status `⬜ Todo`; reuse existing pieces (see **Reusable pieces**).
2. **Implement + Verify** — Follow the skill; this repo's gate is `./gradlew test lint assembleDebug` (plus `assembleRelease` when signing / release build changes). Install on a connected phone after the commit when available; never screenshot the phone.
3. **Record** — Use the next `F-xxx` ID, include the version in the row text (`版本 **x.y.z (code)**`), set status to `✅ Done · \`PENDING\` <YYYY-MM-DD>`, bump `versionName` MINOR + `versionCode` +1. The follow-up `docs: record ... hash` commit replaces `PENDING` with the short hash.
4. **Commit** — One commit per user request (see `references/commits-and-versioning.md`), with the ledger row included.

---

## Feature log

| ID | Feature | Status · commit · date |
|----|---------|--------|
| F-001 | **评论长按复制**：在评论列表/详情/底部评论表中，长按一条评论将**整条评论正文**复制到剪贴板并提示。 | ✅ Done |
| F-002 | **微博长按选择复制**：在首页列表卡片、发现页热门与搜索结果、微博详情中，长按微博区域可**选择部分正文并复制**（详情页正文为内联可选中；列表/发现为对话框内 `SelectionContainer`）。 | ✅ Done |
| F-003 | **消息页评论长按**：在「消息」收到的评论/发出的评论列表行上长按，复制该条**评论正文**。 | ✅ Done |
| F-004 | **我 · 设置**：右上角设置图标可进入**设置**页；**导入/导出**迁入设置；**关于本软件**展示版本号、简介、作者/贡献说明与 **GitHub** 相关链接。 | ✅ Done · `889b84a` 2026-05-03 |
| F-005 | **中英界面**：默认中文 `values`；英文 `values-en`；设置中可选**跟随系统 / 简体中文 / English**（`UiPreferences` + `AppCompatDelegate.setApplicationLocales`）；主要界面文案与相对时间、剪贴板、导出 Markdown 标签等均走资源。 | ✅ Done · `8d89d39` 2026-05-03 |
| F-006 | **摇一摇发微博**：在写微博界面，除点「发送」外，**用力摇一摇**也可发布；通过输入停顿、进入页面暖机、发送冷却、线性加速度/加速度阈值与短时多脉冲识别，降低走路打字时的误发。 | ✅ Done · `8b592a7` 2026-05-03 |
| F-007 | **微博配图与备份**：发布时保存配图到应用私有目录并在首页/详情/发现等展示；导出支持 **ZIP（data.json + post_attachments）** 与原有 JSON/Markdown；导入支持 JSON 文本与 ZIP；数据库增加 `extrasJson` 预留扩展（如可见范围）。 | ✅ Done · `3375d7c` 2026-05-03 |
| F-008 | **配图体积控制**：超过约 **1.5 MB** 的待存图片（非 GIF）经 **高质量 JPEG** 重编码（最长边 **2560**、质量 **92**，参见 **F-022**）；**发微博**可从 **拍照** 添加图片（经同一预处理）；可按本条开启 **原图（不压缩）**（仅影响本条中新添加的图片）。 | ✅ Done · `3375d7c` 2026-05-03 |
| F-009 | **配图体验**：写微博选图后在后台 **预先处理**（压缩/复制），发送时仅移动文件并 **防重复发送**（发送中/处理中禁用按钮与摇一摇）；详情页配图可 **全屏查看**（滑动换图、双指缩放；**单击 / 双击** 手势见 **F-021**）。 | ✅ Done · `aaf6582` 2026-05-03 |
| F-010 | **主导航与首页控件**：首页 **下拉**、**搜索**、**首页** 按钮、**更多** 等当前无实际行为 — 实现明确能力或（短期）改为隐藏/禁用并附说明，避免永久“死控件”。 | ✅ Done · `60b301e` 2026-05-03 |
| F-011 | **消息页定位**：将「消息」改为 **仅当前身份相关**（收到/发出的评论与 @ 等），或经产品确认后 **移除入口**；若保留，统一空态与导航文案。 | ✅ Done · `104d237` 2026-05-03 |
| F-012 | **评论删除时间窗**：评论 **删除** 仅在发布后 **48 小时内**可用；超时后 **仅隐藏删除**（无额外说明文案；规则仍基于 `createdAt` 与设备时间）。 | ✅ Done · `4fc9b8c` 2026-05-03 |
| F-013 | **消息页 UI**：去掉消息页上 **异常的笔形图标**（若无对应功能则移除；若有草稿入口则换为明确文案/图标）。 | ✅ Done · `de86714` 2026-05-03 |
| F-014 | **发微博 · 位置与 @**（历史）：曾实现 **@** 与 **位置**；**位置** 已按 **F-023** 移除，本条仅保留 **@** 能力说明。 | ✅ Done · `453af71` 2026-05-03 |
| F-015 | **我 · 身份可编辑**：在 **我** 页点击 **当前身份** 进入与身份列表一致的 **编辑**（名称、头像等），保存后全局刷新展示。 | ✅ Done · `4b897cb` 2026-05-03 |
| F-016 | **发帖时间展示增强**：在卡片与详情中，在现有相对/绝对时间旁增加 **星期**（如「周一」/ `EEE`），并走 **中英资源** 与设置语言一致。 | ✅ Done · `f5ac30d` 2026-05-03 |
| F-017 | **从其他应用分享文本为新微博**：注册 `ACTION_SEND` / `text/plain`（及合理 MIME 变体），将分享正文 **预填写微博** 并进入发布流程；处理超长文本与草稿冲突策略。 | ✅ Done · `237ab17` 2026-05-03 |
| F-018 | **评论排序**：评论列表统一为 **最新在上**（按创建时间降序）；确认详情页、底部评论表、消息列表等所有入口一致。 | ✅ Done · `237ab17` 2026-05-03 |
| F-019 | **提醒 / 闹钟**：为单条内容设置 **系统闹钟**（`AlarmManager.setAlarmClock` + `Notification`，声明 **`SCHEDULE_EXACT_ALARM`**）；详情 ⋮ **设置提醒**：快捷 **15 / 30 分钟、1 / 3 / 6 小时、明天 9:00** 与 **自选日期时间**（任意未来日）；文案说明 **系统调度**、**精确闹钟** 与 **电池优化** 入口；**我** 页 **待处理提醒** 列表（可滚动、约 **30s** 刷新「还有多久」、取消 / 点行进详情）；**通知栏**：点按进入详情后 **通知保留**（`autoCancel=false`），需 **手动划掉** 才消失；通知标题 **不含「微博」**；**DB 为准** + **开机 / 更新** 重挂、过期补投；**Android 13+** 通知权限；**F-024** 诊断导出。 | ✅ Done · `237ab17` 2026-05-03 |
| F-020 | **微博详情 · 右上角菜单**：详情页 **⋮** 提供 **删除微博**（二次确认）、以及其它合适操作（如 **编辑**（若数据模型支持）、**复制全文**、**导出/分享** 等按现有能力迭代）。 | ✅ Done · `60b301e` 2026-05-03 |
| F-021 | **详情附图预览手势（单击 / 双击）**：详情缩略图 **单击** 打开全屏预览；预览内 **双击** 在约 **1×** 与约 **2.5×** 间切换，放大以 **触点为缩放中心**（非始终屏幕中心；双指缩回约 1× 时恢复中心锚点）；预览内 **单击** 关闭（仍保留关闭按钮与左右切图、双指缩放）。 | ✅ Done · `299cb0a` 2026-05-03 |
| F-022 | **配图压缩质量优先**：大图用 **BitmapFactory** 采样解码 + 必要时缩放，输出 **JPEG 质量 92**、最长边 **2560**；若输出体积 **不小于** 原文件则放弃重编码、保留原拷贝；**小于约 1.5 MB** 或 **GIF** 不转码。 | ✅ Done · `299cb0a` 2026-05-03 |
| F-023 | **移除发微博「位置」**：去掉写微博区 **位置** 图标与条、**定位权限**声明与请求；新帖不再写入 `extrasJson.location`（`extrasJson` 列仍保留作其它扩展）；**@** 与配图等不变。 | ✅ Done · `12ba598` 2026-05-04 |
| F-024 | **设置 · 诊断日志导出**：设置中可开启 **内存诊断捕获**（提醒等 `DiagnosticLog` 写入环形缓冲），**导出** 为文本经系统分享保存；**清空** 或关闭开关即停止累积（缓冲不跨进程持久化）。 | ✅ Done · `3cbe67d` 2026-05-04 |
| F-025 | **提醒 · 重复**：详情 **设置提醒** 可选 **一次 / 每天 / 每周 / 每月**（`post_reminders.repeatRule`）；到时通知后 **更新 `fireAtMillis` 并重挂** 下一响，取消仍删行。 | ✅ Done · `f13fd9f` 2026-05-04 |
| F-026 | **列表返回保持滚动位置**：`MainScreen` 为 **首页 / 发现（热门与搜索各一）** 持有 `LazyListState`，从帖子详情返回时 **不丢列表滚动位置**。 | ✅ Done · `f13fd9f` 2026-05-04 |
| F-027 | **我页与首页信息架构**：**我** 页顶部为简介与资料区；**身份管理** 迁入 **设置** 首项；**待处理提醒** 在 **身份扩展资料**（国籍/职业/代表作等）**之后**、**我** 页靠下，列表限高可滚动；**重复提醒** 仅展示 **下一次** 与重复说明；**首页 / 发现列表** 微博卡片 **不展示配图缩略图**（详情仍可看图）。**（F-044）** 首页标题面板改为 **当前页身份筛选**，不再使用独立「我的发布」全屏页。 | ✅ Done · `7cc0f17` 2026-05-04 |
| F-028 | **首页标题快捷面板**：点击 **首页** 标题打开 **底部面板**；**全部动态** 与 **按身份** 区块同列；**全部** 清除筛选；点身份行 **仅看该身份微博** 并 **设为当前身份**；每身份最多 **3** 条预览，点预览行 **打开对应微博**；**（F-044）** 移除跳转独立「我的发布」页。 | ✅ Done · `d4e4b6f` 2026-05-04 |
| F-029 | **列表附图提示**：首页 **PostCard** 与 **发现** 列表行在隐藏缩略图时，对含配图的微博展示 **浅色「附图」角标**（图标 + 文案），无障碍说明可在详情查看；**详情页** 仍为完整图库。 | ✅ Done · `1a70cd7` 2026-05-04 |
| F-030 | **提醒 · 工作日与快捷排序**：重复规则增加 **工作日（周一至周五）**；详情快捷时长 **按本地使用次数** 将 **最常用 3 个** 排在前面，**第 4 个固定为「明天 9:00」**，其余时长排在后面（仍横向滚动）。 | ✅ Done · `cbabe78` 2026-05-04 |
| F-031 | **评论一键复制**：帖子详情 **评论** 标题行右侧 **复制全部**（有评论时显示），将全部评论正文导出为 **纯文本**：按 **发表时间从早到晚** 排序，**1. 2. …** 顺序编号，**不含作者与时间**；块之间空行；与单条评论 **长按复制**（仅正文）并存。 | ✅ Done · `03614d5` 2026-05-04 |
| F-032 | **设置 · 界面语言**：语言选项改为 **单行三枚 FilterChip**，收紧内边距与标题字号，减少占用空间。 | ✅ Done · `2243ffb` 2026-05-04 |
| F-033 | **列表附图提示弱化**：**附图** 改为 **低对比度小图标**，并与 **时间行 / 统计行 / 昵称行** 同排展示，不再单独占一行、不再使用醒目主题色。 | ✅ Done · `65c2dc4` 2026-05-04 |
| F-034 | **首页 Tab 双击回顶**：在 **首页** 选中状态下 **快速双击** 底栏 **首页** 按钮，**滚动到列表顶部**（最新一条）并 **清除搜索与身份筛选**、触发与下拉一致的 **刷新动效**（本地数据仍为 Flow 即时更新）。 | ✅ Done · `043a945` 2026-05-04 |
| F-035 | **预设身份头像（萌系矢量）**：内置 **8** 款身份可选头像改为统一 **萌系卡通** 风格矢量图（圆脸、腮红、大眼高光、柔和配色）；资源为 **项目内原创绘制**，可 **自由商用**，无需第三方署名。 | ✅ Done · `a832eb9` 2026-05-04 |
| F-036 | **发微博页自动聚焦输入**：进入 **写微博** 页后，**正文输入框**自动获得焦点并 **唤起系统键盘**（在草稿/分享预填加载完成后触发）。 | ✅ Done · `9735b5e` 2026-05-04 |
| F-037 | **身份头像 · 萌系男卡通分区与相册自定义**：编辑身份时 **萌系卡通（男）** 四款矢量预设 **单独分区**；**从相册上传** 经系统选图写入 `IdentityAvatarStorage`，保存走 **`saveIdentityWithAvatarOptions`**；可 **移除照片** 回到预设；详情/列表头图与全局 **`Avatar`** 一致展示自定义图。 | ✅ Done · `34386ff` 2026-05-05 |
| F-038 | **自动每日文本备份**：**本地日历日** 首次打开应用时生成 **纯文本** JSON（无配图、无自定义头像路径），写入 **`filesDir/auto_text_backups`**，**AES-GCM** 密钥由 **Android ID + 包名** 派生；**仅保留最近 3 天**；**设置** 中固定展示 **最近 3 个日历日** 各一条 **解密并分享 JSON**（有则按钮、无则提示），并支持从 **.pwb 文件** 解密。 | ✅ Done · `89136e7` 2026-05-05 |
| F-039 | **自定义头像全链路展示**：`IdentityAvatarStorage` 私有文件；**`Avatar`** 加载 **filesDir 相对路径** 与 **content/file** URI；**`PostWithIdentity`** 增加 **`identityCustomAvatarUri`**；首页卡片/评论表/详情/发现/消息/写微博栏统一展示；**男萌系卡通** 四款 **矢量 drawable** 入库（与 **F-037** 选区一致）。 | ✅ Done · `527c18f` 2026-05-05 |
| F-040 | **删除身份保留内容**：删除身份后，其微博与评论仍保留；作者展示为 **已注销账号**（中英资源）；`posts` / `comments` 对身份 **ON DELETE SET NULL**；若删的是当前身份则自动激活最早创建的另一身份。**入口**：**设置 → 身份管理** 列表每行 **删除图标**；**身份详情 / 编辑** 顶栏 **⋮ → 删除身份**。 | ✅ Done · `aef13ee` 2026-05-05 |
| F-041 | **我页待处理提醒 · 按需展示**：**无**定时提醒时 **不显示**「待处理提醒」整块（含分隔线与空态）；存在至少一条时再显示标题、数量与列表（与 **F-019** / **F-027** 一致，减少空页面噪音）。 | ✅ Done · `e5a07bc` 2026-05-05 |
| F-042 | **评论与键盘**：**微博详情** 评论列表 **`LazyColumn`** 增加 **`imePadding()`**，正文区可 **上滑** 而不被键盘挡住；底栏输入与 **`OutlinedTextField`**（多行）**底对齐**。**评论底部弹层** 根 **`Column`** 使用 **`fillMaxHeight(0.92f)` + `imePadding()` + `navigationBarsPadding()`**，列表 **`weight(1f)`** 占满中间；空态用 **`weight(1f)`** 居中，输入条贴底；弹层内输入 **`maxLines = 5`** 自动换行。 | ✅ Done · `cac465e` 2026-05-05 |
| F-043 | **发微博 · 原图开关按需展示**：**本帖原图（不压缩）** 行与 **`Switch`** 仅在 **已附加至少一张配图** 时显示；删光配图后 **自动关闭** 原图开关，避免无图时误显压缩选项。 | ✅ Done · `359f11c` 2026-05-05 |
| F-044 | **首页 · 标题筛选（当前页）**：点击 **首页** 标题打开面板；**全部动态** 为默认（列表含所有身份）；选某身份则 **首页列表就地筛选** 为该身份帖子，并 **设为当前身份**；标题下 **浅色条** 显示「仅看：某身份」与 **清除**；双击首页 Tab **一并清除身份筛选**（与 **F-034** 一致）；**移除** 独立 **`MyPostsScreen`** 全屏入口。 | ✅ Done · `782d925` 2026-05-05 |
| F-045 | **身份预设头像 · Open Peeps 速写风**：内置 **Open Peeps**（Pablo Stanley，**CC0** 可商用）经 **DiceBear** Open Peeps 样式导出的 **PNG**（透明底）；身份编辑中 **男 / 女** 各 **4** 款速写预设（`drawable-nodpi`），取代原萌系矢量卡通选区；旧卡通 **`drawable`** 仍保留以兼容已存 `avatarResName`。许可说明见 **`legal/open_peeps_notice.txt`**。 | ✅ Done · `575c13c` 2026-05-05 |
| F-046 | **Release · R8 代码压缩**：**`release`** 启用 **`isMinifyEnabled`**（`proguard-android-optimize.txt` + `proguard-rules.pro`），显著减小 **release APK / DEX**；**未** 启用 **`shrinkResources`**（身份头像等经 **`getIdentifier`** 按名加载，避免误删资源）。 | ✅ Done · `f3e2f2b` 2026-05-05 |
| F-047 | **写微博 · 提醒替代艾特**：发微博页底栏第三枚由 **艾特** 改为 **提醒**（闹钟图标）；弹出与详情 **设置提醒** 一致的快捷时间与重复规则；选好时间后 **立即发布** 并为**新帖**写入 `post_reminders` 挂闹钟（含通知权限流程）。若当时 **不可发布**（无正文且未配图、未选身份、或仍在处理配图），则 **仅保存待应用提醒**，补全后需手动点「发送」。退出或返回关闭时清除未发送的待应用提醒。 | ✅ Done · `61ec9bc` 2026-05-06 |
| F-048 | **隐藏微博点赞入口**：**首页卡片**、**微博详情** 底部操作区 **不再显示点赞按钮与计数**；操作区仅保留 **转发（分享）** 与 **评论**（详情评论数旁使用 **聊天气泡** 图标，与列表一致）；**发现 · 热门** 行去掉点赞数，**评论数 + 附图角标** 同一行 **两端对齐**（左统计、右角标），避免留白失衡。 | ✅ Done · `17b5704` 2026-05-07 |
| F-049 | **评论可搜索**：**发现** 搜索增加 **评论** 结果区（点按进所属微博）；**首页** 搜索在匹配评论正文、评论者或所属微博正文/作者时 **展示对应微博**。 | ✅ Done · `17b5704` 2026-05-07 |
| F-050 | **发微博 · 空白区双击发送**：写微博页在 **正文卡片下方** 保留可滚动 **空白区**（最小高度约 **160dp**），**连点两下** 与点「发送」相同（需已选身份、有正文或配图、非发送中/处理图中）；与 **摇一摇发送**（加速度传感器）**互不干扰**。 | ✅ Done · `ad339a5` 2026-05-07 |
| F-051 | **发表评论后列表回到最新**：评论按 **时间降序**（最新在上）；发送成功后 **自动滚动** 到 **最新一条**（详情页滚到 **评论区首项**；首页/消息 **评论底栏** 同步），避免长列表仍停在旧位置看不到刚发的评论。 | ✅ Done · `804cf07` 2026-05-07 |
| F-052 | **首页列表 · 快捷提醒**：`PostCard` 在 **评论** 旁增加 **时钟（Schedule）** 入口，打开与详情一致的 **`ReminderPickerDialog`**，含通知权限与 **精确闹钟 / 电池** 引导；提醒快捷栏新增 **10 小时** 预设，以及 **今天 20:00**（若已过则 **次日 20:00**）按钮。 | ✅ Done · `0220cc1` 2026-05-07 |
| F-053 | **原「消息」Tab → 图片流**：底栏 **图片**（`Image` 图标）；**仅展示带配图的微博**，大图纵向滚动优先；**作者、时间、正文**叠在图底部渐变上；**点按图片**切换叠层显隐以便纯看图；无转发/提醒/评论入口。移除 **`MessageScreen` / `MessageViewModel`** 与旧评论消息列表。 | ✅ Done · `58f8de4` 2026-05-07 |
| F-054 | **图片流 · 缩放与居中**：每条配图按 **实际宽高比** 计算行高（夹在 **最小 / 最大高度** 之间）；**`ContentScale.Fit`** 保证竖长图 **完整可见**（顶到最大高度时上下留白由暗底填充）；**`TransformOrigin.Center`**；**双指捏合**缩放（约 **1×～4×**）、放大后可 **单指拖动**；缩放时 **`nestedScroll`** 减少与外层列表抢竖滑；文字条仅在底部 **渐变+点击收起**。 | ✅ Done · `4888819` 2026-05-07 |
| F-055 | **详情 · 摇一摇设提醒**：微博详情页 **摇一摇** 为当前帖 **安排一次系统提醒**（检测比发帖页 **摇一摇发送** 更 **灵敏**：更短预热/冷却、更低加速度阈值、**两次**冲量即可）；默认 **今天 20:00**，若该时刻已过则 **次日 09:00**；成功 Toast **含提醒触发的绝对时间**（与 **`time_full_format`** 一致）；**设置** 可改 **晚间 / 早间**；复用与对话框 **提醒** 相同的权限与调度路径。 | ✅ Done · `ce8c6d8` 2026-05-08 |
| F-056 | **图片流 · 双击缩放**：**1×** 时 **双击** 放大至约 **2×**（以触点为中心，位移经边界夹紧）；**已放大** 时 **双击** 恢复 **1×** 并清零位移，便于继续 **顺滑竖滑**；仍可用 **双指捏合**；无障碍文案区分两种双击。 | ✅ Done · `5c265b8` 2026-05-08 |
| F-057 | **评论语音**：详情底栏与首页评论底栏支持 **麦克风录制**（最短时长等限制与同套录音组件一致）、**发送纯语音或文字+语音**；列表展示 **语音条播放**；发现评论搜索展示 **语音评论** 标签；ZIP 备份含 **`comment_attachments`**；删帖/删评/清空数据时清理语音文件。**写微博** 不提供语音录制入口（仅文字与配图）。**评论** 在 **输入框聚焦或已输入文字** 时 **隐藏麦克风**（空且未聚焦时显示；**录音中** 始终显示以便结束录制）。 | ✅ Done · `56d2e7d` 2026-05-08 |
| F-058 | **评论语音 · 横幅快捷发送**：录音中 **点击红色录音横幅** 即 **结束录音并立即发送**（等同停录 + 发送）；副文案提示可点区域。 | ✅ Done · `6fc9c01` 2026-05-08 |
| F-059 | **身份切换定时管理**：**设置** → **身份切换定时** 管理列表；支持添加定时规则（身份 + 时间 + 可选重复日）；**AlarmManager** 到时自动切换；支持每天/工作日/周末/自定义日；DB 迁移 v11。 | ✅ Done · `0b1de2e` 2026-05-10 |
| F-060 | **微博置顶**：微博详情页 ⋮ 菜单增加「置顶微博」/「取消置顶」；置顶微博在列表（首页/身份筛选）靠前显示（`ORDER BY isPinned DESC`）；卡片带 📌 小图标。DB 迁移 v12。 | ✅ Done · `b39d766` 2026-05-11 |
| F-061 | **长按选择复制 · 按钮改为复制全文**：首页/发现等长按弹出的正文选择对话框底部的「完成」按钮改为「复制全文」，点击即复制全部正文到剪贴板（仅正文，不含作者/时间）并关闭对话框。 | ✅ Done · `9c4302b` 2026-05-17 |
| F-062 | **长按应用图标（logo）→ 发微博快捷方式**：桌面（启动器）长按 PocketWeibo 图标，菜单出现「发微博」静态 App Shortcut（Android 7.1+）；点击直接打开写微博页（`MainActivity.ACTION_NEW_POST`，自动关闭已打开的详情/列表/设置页）；中英文标签。 | ✅ Done · `c15b0cd` 2026-11-02 |
| F-063 | **相对时间点按查看具体时间**：首页卡片、微博详情（正文与评论）、评论底部弹层、图片流叠层中的相对时间（如「3小时前」）**点按**后切换为**具体日期时间**（`time_full_format`，含星期与 `时:分`），再次点按恢复相对时间；本身已是绝对时间的旧内容不响应。 | ✅ Done · `d3233ab` 2026-11-04 |
| F-064 | **多关键词搜索**：发现页与首页搜索支持用 **`\|`**（兼容全角 **`｜`**）分隔多个关键词，**匹配任意一个**即命中（不区分大小写）；同时作用于身份、微博正文/作者、评论正文/评论者/所属微博；空关键词会被忽略，只有分隔符时显示无结果；搜索提示中英双语说明用法，如 `苏轼\|李白`。 | ✅ Done · `602c4ca` 2026-11-04 |
| F-065 | **系统日历提醒**：设置新增「系统日历提醒」开关（需 `READ_CALENDAR` / `WRITE_CALENDAR` 权限）；开启后提醒会写入系统日历（优先主日历，事件在提醒时刻立即提示），即使本应用未运行系统日历也能提醒；重复规则映射为 `RRULE`（每天/每周/每月/工作日）；开启时回填现有提醒，关闭/取消提醒/删除微博/清空数据时删除本应用创建的日历事件；提醒对话框在未开启时显示提示；DB 迁移 v13。 | ✅ Done · `d9f9354` 2026-11-05 |
| F-066 | **待提醒标记与详情提醒信息**：首页卡片会在时间旁显示橙色提醒徽标（下次提醒时间，随提醒变更/响铃实时更新）；微博详情在正文下方、评论上方显示「提醒」区块，列出下次提醒时间与重复规则（每天/每周/每月/工作日/一次）；该微博无提醒时整块不显示。 | ✅ Done · `033f997` 2026-11-06 |
| F-067 | **评论面板固定半屏 + 原微博置顶**：首页评论弹层不再固定为屏幕 **92%**，改为固定 **50%**（键盘弹出时保留 92% 以便输入框与列表位于键盘上方），因此面板上方始终保留原微博；点按评论时列表会先把该微博滚动到顶部（列表底部在面板打开期间预留半屏空间，最后一条微博也能置顶），弹层在下方展开，不在弹层内重复显示微博；评论列表在面板内滚动，评论少时也保持稳定的半屏高度。 | ✅ Done · `439be31` 2026-11-06 |
| F-068 | **首页搜索一键聚焦**：点击首页左上角搜索图标后，搜索对话框中的输入框**自动获得焦点**并**弹出键盘**，无需再次点击；提示文字以**灰色占位符**显示，输入后自动消失；键盘 **搜索** 键可直接应用搜索并关闭对话框。 | ✅ Done · `48b499f` 2026-11-11 |
| F-069 | **隐藏评论（折叠至列表底部）**：微博详情中**长按评论**弹出**底部操作面板**（复制评论 / 隐藏该评论）；被隐藏的评论从列表消失，折叠为列表底部一条「已隐藏 N 条评论 · 点击展开/收起」收起栏；展开后每条隐藏评论带**恢复显示**按钮，恢复后回到正常列表。隐藏状态**持久保存**（Room 新增 `hiddenAt`，DB v14），重启与备份/导入均保留，直到用户主动恢复。 | ✅ Done · `3f18247` 2026-11-12 |
| F-070 | **发现页 → 话题页**：原「发现」Tab 改为**话题**；从微博正文的 `#话题` 标签自动派生话题（忽略小写 `todo` 保留标记），展示帖子数、身份数、时间跨度与最近活动；话题详情按**年份分组、时间正序**呈现多年讨论，可点「再来一帖」预填 `#话题` 写新微博；原身份/微博/评论多关键词搜索保留为话题页右上角搜索入口。 | ✅ Done · `a78cbe9` 2026-11-21 |
| F-071 | **TODO 待办清单**：话题页新增「待办」分段。微博开头的大写 `TODO`（或正文任意位置的 `#TODO`）自动成为待办；小写 `todo` 与词中匹配不生效。曾**实际发出过通知**的微博（含重复/延期提醒的历史响铃，即使提醒行已删除或时间已推进）也自动进入待办，并显示进入原因。可标记完成/重新打开，完成时间持久保存；待办与提醒历史随 Room v15 迁移、备份与导入保留。 | ✅ Done · `867ca6c` 2026-11-21 |
| F-072 | **发现页整理**：原「话题」页/Tab 恢复为**发现 / Discover**，主题「话题」仍指 hashtag 话题；「话题 / 待办」分段显示数量。首页、详情、发现页正文中的 `#话题` / `＃话题` 可点击直达话题详情，保留正文选择与长按复制；全局搜索新增**话题**分区并支持全角 `＃`，身份结果提供明确的**查看微博**入口。话题显示名按出现次数稳定选取（同频按字典序），深色主题配色与长标题省略号统一；搜索自动聚焦、键盘动作、返回层级与「再来一帖」回跳一并整理。版本 **3.68.0 (211)**。 | ✅ Done · `2715540` 2026-11-21 |
| F-073 | **话题手动整理**：话题可从卡片 **⋮** 或长按进入「合并到其他话题」，合并后不同写法共享同一话题（含链式合并、循环保护）；话题详情 **⋮** 可取消合并、恢复被移出的微博，每条微博右侧可「从该话题移出」。合并/移出随 Room v16 迁移并纳入 JSON 与自动备份；话题详情列表改为**最新在前**，话题卡片去掉重复的 `#` 前缀，页面标题改为「话题与待办」。版本 **3.69.0 (212)**。 | ✅ Done · `3059eaf` 2026-11-24 |
| F-074 | **搜索命中高亮**：首页搜索、发现全局搜索（身份 / 话题 / 微博 / 评论）对命中的关键词绘制 **浅黄底高亮**，支持 `\|` 多关键词与大小写不敏感，且与话题可点击 span 叠加。版本 **3.69.0 (212)**。 | ✅ Done · `3059eaf` 2026-11-24 |
| F-075 | **我 · 动态统计**：在「我」页身份资料下方增加紧凑统计区，展示 **微博 / 评论 / 话题 / 身份** 总数与最近 7 天发布量；数据来自现有 Room Flow，实时更新，不占用首页或发现页。版本 **3.69.0 (212)**。 | ✅ Done · `3059eaf` 2026-11-24 |
| F-076 | **发现页顶部整理与话题集中管理**：移除原「话题与待办」标题栏及右上角搜索按钮（身份/微博/评论搜索仍保留在首页），顶部改为整行 **话题 / 待办** 标签与单一「管理话题」入口，话题筛选输入框保留；话题卡片不再显示每项 **⋮**（长按也不再触发合并）；新增 **话题管理** 页：选中一个话题后可 **合并到… / 取消合并 / 恢复移出的微博**，话题详情 ⋮ 的合并等操作保留。版本 **3.70.0 (213)**。 | ✅ Done · `f4be8e1` 2026-11-24 |
| F-077 | **话题批量管理**：话题管理页支持 **多选 / 全选**，可同时选中多个话题；「合并到…」把全部所选话题一次性合并到同一个目标话题，「取消合并 / 恢复移出的微博」也作用于整批所选话题，底部显示已选数量。话题详情的合并弹窗同步支持批量来源。版本 **3.71.0 (214)**。 | ✅ Done · `da004bd` 2026-11-26 |
| F-078 | **话题内批量移出微博**：话题详情中每条微博右侧的移除图标已移除，不再逐条显示干扰视觉的「尾巴」；改由详情页 ⋮ 的 **批量移出微博** 进入选择模式，点按多条微博选中后一次确认移出，取消即退出；选择模式下用底色与勾选图标标示已选微博，普通模式保留原有的点按详情与长按复制。版本 **3.71.0 (214)**。 | ✅ Done · `da004bd` 2026-11-26 |
| F-079 | **长按图标发微博 · 隐私模式**：桌面长按应用图标的「发微博」快捷方式改为**隔离发布**流程；快捷方式以 `CLEAR_TASK` 启动，不保留旧首页列表在后台。进入后仅显示写微博页，禁用返回/侧滑回列表，**不读取也不保存草稿**。发布成功仅展示一条**「仅新帖」结果页**（作者、时间、正文与附图数量，正文不可点话题），点「完成」或系统返回即**退出应用**，绝不回到含其他微博的首页；流程中开启 `FLAG_SECURE`，禁止截图与最近任务缩略图。中英文案与快捷方式说明同步更新。版本 **3.72.0 (216)**。 | ✅ Done · `da004bd` 2026-11-26 |
| F-080 | **隐私发布结果页自动退出**：通过桌面长按「发微博」快捷方式隐私发布后，「仅新帖」结果页展示 **1 秒后自动退出应用**，无需再点「完成」；「完成」按钮保留，可立即退出。计时只在进入结果页时启动一次，列表数据刷新不会重置计时；提前点「完成」会取消计时，不会重复退出。版本 **3.73.0 (217)**。 | ✅ Done · `b62f3e7` 2026-11-26 |
| F-081 | **分支功能整合发版**：把此前分散在功能分支上的话题批量管理与桌面快捷方式隐私发布流程合并到同一版本，并保留 P0–P3 数据安全修复（事务化写入、生命周期感知 Flow、安全备份与沙盒路径、自动退出）。新增隐私请求标记与话题批量合并/恢复的数据层测试。版本 **3.74.0 (224)**。 | ✅ Done · `da004bd` 2026-11-26 |
| F-082 | **存储空间与导出不占缓存**：设置新增「存储空间」，显示**数据 / 缓存**大小并可一键**清除缓存**（只删可再生成的临时文件，不动微博、图片与备份）；导出 ZIP 时可选「**保存到文件…**」，通过系统文件选择器直接写到所选位置，不再在缓存里留一份完整副本；分享用的 ZIP、诊断日志、解密备份改用固定文件名覆盖写入，重复导出不再累积。版本 **3.75.0 (225)**。 | ✅ Done · `7092c96` 2026-11-27 |
| F-083 | **界面细节（FP-P3）**：首页微博卡片显示最多 **3 张配图缩略图**（多于 3 张时最后一张标「+N」，按缩略图尺寸解码以省内存），设置 → 显示可关闭；首页空状态增加操作按钮（**写第一条微博** / **显示全部动态** / **清除搜索**）；写微博时附图可用 **左右箭头调整顺序**，发布按新顺序保存；字数计数临近 2000 字变红并以无障碍方式播报剩余字数；身份定时时间选择的四个箭头按钮补上无障碍标签；设置 → 显示新增 **跟随壁纸配色**（Material You，Android 12+，默认关闭）。版本 **3.76.0 (228)**。 | ✅ Done · `a1c2046` 2026-11-26 |
| F-084 | **首页搜索改版 + 日期范围**：搜索由弹窗改为标题栏下方的**内联搜索栏**，输入即实时筛选（无需再点「搜索」），显示「找到 N 条微博」；新增日期范围 **全部时间 / 今天 / 近 7 天 / 近 30 天 / 选择日期**（日期区间选择器，按本地日期含首尾）；搜索词、光标位置与日期范围在进入微博详情再返回后保留，重新打开时**光标在末尾**便于继续追加；清空按钮先清搜索词、再点关闭搜索（关闭行为已于 3.79.2 优化为一步收起并保留内容，见 FIX）；双击首页标签仍清除搜索。版本 **3.77.0 (229)**。 | ✅ Done · `7d9f709` 2026-11-27 |
| F-085 | **新增繁體中文界面語言**：设置 → 界面语言新增第四种选择「繁體中文」（与跟随系统 / 简体中文 / English 并排两行显示），语言码 `zh-TW` 经 DataStore 与启动镜像持久化，应用启动时同步应用 `zh-TW` locale；新增完整的 `values-zh-rTW` 字符串与复数资源，所有 494 个文案与默认语言逐键对齐；`StringParityTest` 扩展为校验全部三种语言资源目录的键一致性。版本 **3.78.0 (230)**。 | ✅ Done · `8e010ce` 2026-11-27 |
| F-086 | **字号独立设置**：设置 → 显示新增两组四档字号选择（小 / 标准 / 大 / 特大，对应 85% / 100% / 115% / 130%）。「界面文字大小」通过根 `LocalDensity` 的 `fontScale` 缩放全应用 `sp` 文案（菜单、设置、标签等），「微博正文大小」独立缩放首页/详情/话题列表/私密预览/图片说明的正文与长按复制弹窗，以及评论正文，行高同步缩放；两项设置分别存于 DataStore 并自动纠正非法值。新增 `FontScaleTest`，三种语言补齐文案并通过 `StringParityTest`。版本 **3.79.0 (231)**。 | ✅ Done · `c5ebd3e` 2026-11-29 |
| F-087 | **独立使用指引（how-to）模块**：把散落在各页面的说明/提示文案集中到一个统一入口（如设置中的「使用指引」或按需弹出的帮助面板），包含搜索多关键词 `\|` 用法、日期范围、提醒权限与省电策略、附图/语音等；首页搜索占位符当前只保留「搜索」，详细规则待迁入该模块。三种语言同步，入口按需展示，不占用主流程空间。版本待定。 | ⬜ Todo |
| F-088 | **屏幕方向设置**：设置 → 显示新增「屏幕方向」三档选择（跟随系统 / 竖屏 / 横屏）。选择竖屏或横屏后通过 `Activity.requestedOrientation` 锁定主窗口方向，选择即时生效并跨重启保留（DataStore + SharedPreferences 同步镜像，`MainActivity.onCreate` 同步读取，避免主线程 `runBlocking`）；默认跟随系统自动旋转。三种语言同步，版本 **3.81.0 (241)**。 | ✅ Done · `c173e04` 2026-12-14 |
| F-089 | **微博导出 PDF / PNG 与打印**：详情页 ⋮ 新增「导出为 PDF」「导出为 PNG 图片」「打印 / 存为 PDF」。同一套排版渲染作者、绝对时间、正文、配图与可见评论；PDF 自动分页，PNG 为长图（过长时仅导出前面部分并注明）；PDF/PNG 写入 `cache/shared` 后经系统分享，打印走系统打印服务（可在打印面板另存为 PDF）。不新增依赖，三种语言同步。版本 **3.82.0 (242)**。 | ✅ Done · `61fd023` 2026-12-16 |
| F-090 | **导出排版重设计 + 应用名称开关**：按 UI 设计稿改为暖纸色「编辑式」版式（橙眉标、作者竖线、层次化字号/行距、圆角配图、评论右对齐时间、PDF 两遍分页含「第 N / M 页」页脚）；设置 → 数据与备份新增「导出样式」，可分别开关**页眉应用名称**（默认开）与**页脚应用名称**（默认关），打印预览与 PDF 完全一致。三种语言同步，版本 **3.83.0 (243)**。 | ✅ Done · `ca17549` 2026-12-17 |
| F-091 | **微博导出改进**：① 导出文件带时间戳命名（`pocket_weibo_post_yyyyMMdd_HHmmss.ext`，冲突自动加后缀）；② 导出前提供 PDF 分页 / PNG 长图应用内预览，可再分享；③ PNG 默认提升至 **2160 px** 高清并新增设置项（1080 / 1620 / 2160，配图按目标分辨率解码，PDF 配图 3× 解码）；④ 设置独立成「微博导出设置」二级页（位于导出数据下），集中管理 PNG 清晰度与页眉/页脚应用名称；⑤ 导出时间去掉中文星期，改为无星期编辑式日期（文章时间右对齐、评论时间紧凑右对齐、使用可读次要色，长名字自动换行）。三种语言同步，版本 **3.84.0 (244)**。 | ✅ Done · `2ffc1f7` 2026-12-17 |
| F-092 | **微博导出自定义增强 + 预览内实时调整**：① 新增「显示作者」开关（关闭后正文直接开始，评论仍显示评论作者）；② 新增时间格式选项（日期时间 / 仅日期 / 仅时间 / 不显示），微博与评论同步生效；③ 导出预览内新增「自定义」面板，可直接切换显示作者、页眉/页脚应用名称、时间格式与 PNG 清晰度（PNG 导出时显示），每次修改立即持久化并**自动刷新预览**；设置页共用同一套控件，两处保持同步。三种语言同步，版本 **3.85.0 (245)**。 | ✅ Done · `0c5a679` 2026-12-18 |
| F-093 | **身份切换定时体验重设计**：列表页新增当前身份与定时统计概览、圆角规则卡片（大号时间、重复徽标、身份头像、启用开关、当前/已停用标记）、空状态引导、精确闹钟权限提示横幅与删除二次确认；新增/编辑改为全屏编辑页（身份卡、可点击的大号时间卡 + Material 时钟选择器、每天/工作日/周末预设与 7 日圆形选择，至少保留一天）；身份选择改为底部弹层，标题显示身份总数、默认定位当前选中项、6 个及以上身份提供搜索，编辑器身份卡始终显示「共 N 个身份」与「更换」入口，避免用户不知道还有更多身份可选。兼容原重复日 CSV 约定（空 = 每天，全选规范化为空）。三语言同步，版本 **3.86.0 (247)**。 | ✅ Done · `22e4a31` 2026-12-19 |
| F-094 | **提醒设置与日期时间选择重设计**：提醒弹窗改为底部面板：快捷时间按常用度排成两行三列，今天 20:00 / 明天 9:00 独立成行，重复选项常驻显示（一次/每天/工作日/每周/每月）；自定义改为全屏日期时间选择页（今天/明天/一周后快捷日、按区域首日排列的 42 格月历、仅可回看当月且过去日期禁用、系统 12/24 小时时钟弹窗、重复摘要、过去时间校验并禁用确认、默认下一个整点）；抽取共享 `PocketTimePickerDialog` 供身份定时、提醒和摇一摇设置使用。提示降噪：系统说明与日历同步提示默认折叠在「提醒说明」/「说明」中，仅精确闹钟或电池优化缺失时显示紧凑可操作卡片并在返回时刷新；设置页摇一摇提醒改为时间值行 + 可折叠说明，日历同步提示默认收起。入口优化：详情页新增可见的「提醒」操作并移除溢出菜单里的隐藏项；写微博选提醒不再自动发布，改为附加可更换/移除的提醒条，点「发送」才生效，重新打开时预填原时间与重复。新增日期网格、默认整点、过去时间校验与格式化测试，三语言同步，版本 **3.87.0 (248)**。 | ✅ Done · `44bd0f0` 2026-12-20 |
| F-095 | **微博详情与评论体验重设计**：① 详情内容改为灰底独立圆角卡片，作者栏改为 48dp 头像 + 作者名 + 「相对时间 · 编辑式绝对时间」；移除正文下方无功能的评论计数按钮，分享收敛为正文下方一处胶囊操作（移除 ⋮ 菜单重复项），提醒同为胶囊操作；详情正文卡片（白）与评论区（灰底 + 独立标题带数量胶囊 + 白色圆角评论卡）明确分层，隐藏评论折叠条改圆角卡片。② 无评论时不再常驻底部输入栏：评论区显示空态引导卡与「写第一条评论」按钮，点击后才唤起输入栏并聚焦键盘；有评论后输入栏常驻。③ `CommentVoiceComposerBar` 重做并复用于详情与首页评论面板：空闲仅显示圆角输入框 + 单个语音按钮，输入后出现麦克风与橙色发送按钮（IME 发送键同样可用）；输入框 1–6 行自动增高；录音时整条切换为专注录音面板（取消 · 红点 · 计时 · 动态波形 · 停止并附加），停止后生成可试听（播放/暂停）与移除的语音草稿条，可同时附带文字，点发送才发布。新增录音计时格式化测试；三语言同步，版本 **3.88.0 (249)**。 | ✅ Done · `13c3a82` 2026-12-20 |
| F-096 | **下拉菜单统一重设计 · 首页右上角**：新增共享菜单组件 `PocketDropdownMenu` / `PocketMenuItem`（圆角 20dp 面板、细描边与阴影、跟随锚点尾部对齐并在下方空间不足时自动上翻；菜单头、圆角图标底块、可选副标题/数量徽标/选中勾选/危险操作红色态）。首页右上角「更多」菜单改为「快速前往」带图标与副标题（设置：身份、备份与偏好；发现：热门微博与话题）。新增菜单定位计算单元测试，三语言同步，版本 **3.89.0 (250)**。 | ✅ Done · `9e40fc1` 2026-12-20 |
| F-097 | **下拉菜单统一重设计 · 首页搜索日期范围**：日期范围菜单改为圆角带图标面板，顶部「日期范围」标题；全部时间 / 今天 / 近 7 天 / 近 30 天逐项显示当前选中勾选与高亮，分隔线后为「选择日期」，自定义范围直接以副标题展示当前起止日期并在选中时高亮。三语言沿用现有文案，版本 **3.90.0 (251)**。 | ✅ Done · `6b3cdb9` 2026-12-20 |
| F-098 | **下拉菜单统一重设计 · 微博详情操作菜单**：详情 ⋮ 菜单改为圆角带图标面板，标题「微博操作」；复制全文 / 导出 PDF / 导出 PNG / 打印 为第一组，分隔线后置顶或取消置顶，再分隔承载红色危险态「删除微博」，降低误删与扫读成本。三语言同步，版本 **3.91.0 (252)**。 | ✅ Done · `509c506` 2026-12-20 |
| F-099 | **下拉菜单统一重设计 · 身份详情菜单**：身份详情右上角 ⋮ 菜单改为圆角带图标面板，标题「身份操作」，唯一操作「删除身份」使用红色危险样式并附带说明「删除后微博与评论仍会保留」，降低误删顾虑。三语言同步，版本 **3.92.0 (253)**。 | ✅ Done · `0f3ae1e` 2026-12-20 |
| F-100 | **下拉菜单统一重设计 · 话题详情操作菜单**：话题详情 ⋮ 菜单改为圆角带图标面板，标题「话题操作」；「批量移出微博」独立成组，分隔线后依次为合并到其他话题、取消合并（含写法数）与恢复移出的微博（条件显示），保留原有操作与计数。三语言沿用现有文案，版本 **3.93.0 (254)**。 | ✅ Done · `d1e94d3` 2026-12-20 |
| F-101 | **首页评论面板与评论创建重设计**：点按微博卡片「评论」后弹出的面板改为暖纸色分层样式——顶部为「评论 + 数量胶囊 + 圆形关闭按钮」标题栏；评论改为独立圆角卡片（头像、作者、相对时间、正文随正文字号缩放、语音条，本人 48 小时内评论的「删除」收至卡片右下）；无评论时显示居中空态引导卡；底部固定评论输入坞（顶部分隔线 + 当前身份头像与「以 X 的身份评论」提示 + 共享 `CommentVoiceComposerBar`，录音/语音草稿/发送逻辑不变），无当前身份时输入坞提示先在「我」页面添加身份；深色模式使用主题色。保留半屏高度与键盘弹出 92% 上限，新增布局比例与删除时间窗测试，三语言同步，版本 **3.94.0 (274)**。 | ✅ Done · `4caf089` 2026-12-20 |
| F-102 | **设置页重设计 + 主题与界面样式系统**：设置首页改为干净的分组圆角卡片（外观与语言、内容与身份、提醒、数据与备份、关于），高级选项默认折叠；复杂控件收敛到独立二级页：主题（4 套内置主题：暖纸/墨白/松绿/海蓝，浅色/深色/跟随系统，实时生效并带配色预览卡）、显示与阅读、摇一摇提醒、系统日历提醒、自动文本备份、存储空间、微博卡片样式、发微博返回行为、诊断日志；界面语言改为单选对话框。新增全局主题系统：`ThemeSpec` / `PocketColors` / `PocketShapes` 定义配色、圆角与间距，原颜色常量改为读取当前主题语义令牌，全应用即时换肤（含深色/动态取色映射）；新增用户样式 `UiStyle`（`PostCardStyle`，DataStore 容错键值编码）控制首页微博卡片元素显隐（头像、作者名、时间、置顶/提醒/配图标记、操作区及各按钮）与按钮呈现（仅图标 / 图标+文字），在「高级 → 微博卡片样式」即时生效并可恢复默认；设置框架为声明式 `SettingsItem`（Nav/Toggle/Action/Choice/Custom），新增设置只需追加条目；导出设置复用同一套分组组件。新增 `UiStyleCodec` 与主题/外观/动态配色单元测试，三语言同步，版本 **3.95.0 (275)**。设计与扩展说明见 [`docs/SETTINGS_DESIGN.md`](SETTINGS_DESIGN.md)。 | ✅ Done · `9399beb` 2026-12-20 |
| F-103 | **界面与导航自定义 + UI 配置备份契约**：高级 → 界面与导航新增二级页：底部标签栏样式（图标+文字 / 仅图标 / 仅文字）实时作用于首页/图片/发现/我的标签栏；首页顶栏可开关标题、标题快速访问菜单（标题隐藏时联动禁用）、左上搜索按钮（关闭时清除并隐藏搜索栏）、右上更多菜单；首页标题支持默认、应用名（`app_name`）或自定义文字（弹窗编辑，最多 24 字符，留空回退默认）。扩展 `UiStyle` 新增 `ChromeStyle`（`ui_style_v1` 以 `ch.*` 键向后兼容编码，自定义标题 URL 编码）。备份契约（写入 `docs/RULES.md` §5 规则）：新增 `UiConfigSnapshot` / `UiConfigBackupCodec`，完整导出（JSON/ZIP，version 6）与自动文本备份（version 5）统一写入顶层 `uiPreferences`（主题、外观模式、动态取色、缩略图、界面/正文字号、方向、发帖返回、摇一摇时间、完整 `UiStyle`）；旧备份（无该键）保持当前配置不变，缺失/非法字段按当前/默认回退且忽略未知键，导入在数据库事务成功后应用。新增样式编解码、备份编解码与仓库往返/旧备份兼容测试，三语言同步，版本 **3.96.0 (277)**。 | ✅ Done · `8787a4c` 2026-12-20 |
| F-104 | **下拉菜单观感重设计**：首页右上角「更多」等共享 `PocketDropdownMenu` 在真机上偏小且紧贴右边缘；调整为更舒适的紧凑尺寸：面板最小/最大宽度 200–280dp、圆角 18dp、阴影 10dp、主题描边；行最小高度 44dp、标题 14.5sp/行高 19sp、图标 20dp、图标与文字间距 10dp，行内左右留白 12dp 并加 6dp 面板内边距；选中/按下背景改为圆角 12dp 胶囊并裁剪波纹，计数徽标与勾选图标略放大；表头 11.5sp 半粗体、分隔线间距加大。定位与安全边距分离：水平距窗口边缘至少 16dp（不再贴右边缘）、垂直距锚点 8dp，保留右对齐/自动上翻/RTL 与窄屏夹取逻辑；新增安全边距与独立锚点间距单元测试。版本 **3.97.0 (278)**。 | ✅ Done · `4846d9c` 2026-12-20 |
| F-105 | **中性线稿头像 + 历史人物专属线稿**：原头像选择仅有 8 张 Open Peeps 速写（肤色偏单一）且历史人物共用通用头像。新增 12 个中性线稿矢量头像（`avatar_neutral_01`–`12`，无肤色填充/仅中性线稿与柔和中性底色，多种发型与眼镜/胡须等变化，不按性别分组），以及 10 个与预设历史人物匹配的专属线稿头像（孔子、苏格拉底、达芬奇、李时珍、牛顿、苏轼、居里夫人、王阳明、莎士比亚、曹雪芹）；头像选择页改为「中性线稿（不含肤色）」与「历史人物线稿」两组。预设种子数据改用专属头像名；`Avatar` 组件通过 `resolveAvatarResourceName` 按身份名称把旧通用头像名（`avatar_chinese_scholar` 等）解析为对应人物线稿，已有用户数据/备份无需迁移即可显示新头像。新增 `AvatarMappingTest`，三语言同步，版本 **3.98.0 (279)**。 | ✅ Done · `cbf1861` 2026-12-20 |
| F-106 | **详情页配色向微博列表靠拢**：详情页原先独立的暖纸画布与渐变白卡与列表配色偏差过大；改为基于当前主题语义令牌派生的「列表同源」表面：详情画布直接使用列表背景色 `background`，卡片从列表卡片色 `card` 出发仅叠加柔和纵向渐变（向背景色 35% 过渡）、主题分隔线描边与轻微阴影，输入栏背景使用 `surface`，头像默认底色与按钮前景也改用主题令牌（`avatarDefault` / `onAccent`）。保留层次与质感但不再显得割裂，并随主题/深色模式自动变化。新增 `PostDetailSurfaceTest`，版本 **3.99.0 (281)**。 | ✅ Done · `c57e08a` 2026-12-20 |
| F-107 | **文字大小连续调节**：设置 → 显示与阅读中的界面文字大小与微博正文大小不再局限于 4 个离散档位；`FontScale` 改为 75%–160% 连续整数百分比范围（`normalize` 仅钳制范围、不吸附档位），两处改用带实时百分比数值与区间标注的连续滑块，松手时写入偏好（保留原有显示/正文字号独立缩放与既有备份字段/旧存储值兼容）。更新 `FontScaleTest` 覆盖连续值保留与越界钳制，版本 **3.100.0 (282)**。 | ✅ Done · `c233bfb` 2026-12-20 |
| F-108 | **图片页重设计 + 可配置样式**：图片页从单调全幅图流改为默认的圆角卡片画廊（主题卡片表面、头像/作者/时间头部、圆角可缩放图片区、多图数量徽标、正文摘要最多 3 行、点击进入微博详情），并新增「双列宫格」与「沉浸全屏」两种布局；空状态改为主题卡片样式，图片页支持点击打开详情。高级 → 图片页样式新增二级页：布局（画廊卡片 / 双列宫格 / 沉浸全屏）与卡片信息开关（作者、时间、文字说明、图片数量），即时生效。扩展 `UiStyle.PhotoStyle`（`ui_style_v1` `ph.*` 键）并同步纳入 `uiPreferences` 备份（完整导出/自动备份/兼容旧备份），新增样式与备份编解码测试，三语言同步，版本 **3.101.0 (283)**。 | ✅ Done · `PENDING` 2026-12-20 |
_Add new rows for upcoming work; keep IDs incrementing. F-001–F-003 predate the git history (initial import) and have no commit reference. F-077–F-079 shipped on feature branches and reached `main` through the integration commit `da004bd`._

---

## Design notes F-010–F-020 (shipped)

Merged from the former `F010-F020-rollout-log.md` and the pre-implementation drafts. One commit and one version bump per step.

| ID | Commit | Date | Version | Summary |
|----|--------|------|---------|---------|
| F-010 | `60b301e` | 2026-05-03 | 3.7.0 (108) | 首页下拉刷新、搜索对话框（正文/名称）、标题点击刷新、⋮ → 设置 / 发现；`WeiboTitleBar` 左侧 48dp 触控。 |
| F-011 | `104d237` | 2026-05-03 | 3.8.0 (109) | 「收到」仅显示非本人评论；无当前身份时的空态说明；横幅提示当前身份范围。 |
| F-012 | `4fc9b8c` | 2026-05-03 | 3.9.0 (110) | 评论删除限 48 小时（`isCommentWithinDeleteWindow`）；超时显示 `comment_delete_locked_hint`。 |
| F-013 | `de86714` | 2026-05-03 | 3.9.1 (111) | 消息页移除无功能的笔形图标。 |
| F-014 | `453af71` | 2026-05-03 | 3.10.0 (112) | 定位 + @ 提及（定位已于 F-023 移除，@ 保留）。 |
| F-015 | `4b897cb` | 2026-05-03 | 3.11.0 (113) | 点「我」页身份区进入 `IdentityDetailScreen` 编辑。 |
| F-016 | `f5ac30d` | 2026-05-03 | 3.12.0 (114) | 时间格式含星期（`time_full_format` / `time_short_format`），`RelativeTime` 使用 `appLocale()`。 |
| F-017–F-020 | `237ab17` | 2026-05-03 | 3.16.0 (118) | 分享文本发微博（`ComposeIntentViewModel` + `singleTop` + SEND）、评论最新在上、提醒（`post_reminders` + `setAlarmClock`）、详情 ⋮ 菜单（复制/分享/提醒/删除）。 |
| F-023 | `12ba598` | 2026-05-04 | 3.18.0 (123) | 移除写微博「位置」：无定位权限，不再写 `extrasJson.location`；@ 与 `extrasJson` 列保留。 |

Design decisions kept for reference: F-011 chose option A (filter by active identity); F-012 hides delete after 48 h with no extra greyed label; F-018 sorts in SQL (`ORDER BY DESC`) as the single source; F-019 is one-shot + notification opens the post, DB rows re-armed on boot; F-020 uses hard delete consistent with backup/export.

---

## Proposed backlog (not started)

Merged from the former `FEATURE-PROPOSALS.md` (2026-11-26). Engineering items from that file live in [REVIEW.md](REVIEW.md) §6.

| # | Topic | Status | Notes |
|---|---|---|---|
| FP-P1 | **Cache ≈ user data size** | ✅ Done (F-082, `7092c96` 2026-11-27) | ✅ Startup sweep of stale temp files — `CacheSweeper`, `7894874` 2026-11-26. ✅ Only `cache/shared/` is shareable — `f0c2f70` 2026-11-26. ✅ Import staging always cleaned (`finally`) and moved to `filesDir` — `7894874` 2026-11-26. ✅ Export ZIP via SAF `ACTION_CREATE_DOCUMENT` (“保存到文件…”, streamed, no cache copy) — F-082. ✅ Fixed filenames for share files (ZIP, diagnostic log, decrypted backup), overwritten per share; older timestamped ZIPs removed — F-082. ✅ **Settings → Storage** panel: data / cache size + Clear cache — F-082. ✅ Test: export twice → 1 ZIP in cache (`ShareCacheExportTest`) — F-082. Not done: deleting the share copy the moment the share sheet returns (Android gives no reliable "share finished" signal; the fixed name + 24 h sweep bound it to one copy). |
| FP-P2 | **Offline location (province / country)** | ⬜ Todo | GPS via `LocationManager` (last-known first, 15–30 s timeout); bundled province boundary data + point-in-polygon, no `Geocoder`; never store lat/lng. `PostEntity.provinceCode` (GB/T 2260) via a new migration (needs migration tests, REVIEW.md decision 3). Opt-in 📍 chip in composer (off by default), manual picker fallback, footer display, optional Discover filter, permission rationale. Include in every export/import path (avoid repeating BUG-001); update the backup contract in RULES.md, README (both languages). Tests: known cities, border points, migration, backup round-trip. **Answered:** outside China → show the **country name**; location is editable **before** posting but **not after**; **comments** can carry a location too. |
| FP-P3 | **UI improvements** | 🟡 Partly done (F-083, `a1c2046` 2026-11-26) | ✅ Feed thumbnails (≤ 3, Coil `size()` + `memoryCacheKey`, toggle in Settings → Display). ✅ Empty / first-run states with actions (home feed, identity filter, search). ✅ Character counter near 2,000: turns red and is announced (counter already existed). ✅ Reorder attached images (left/right buttons; order kept on publish). ✅ Optional dynamic color (Android 12+, off by default). 🟡 Accessibility: labels added to the identity-schedule time arrows; ⬜ full 200 % font-scale pass and screen-by-screen TalkBack review need a device. ⬜ Edge-to-edge / predictive back — with targetSdk 35 (REVIEW.md §6 Phase 6). ✅ `docs/screenshots/` retaken from the current UI in EN/ZH (2026-11-30). |

Suggested order: finish FP-P1 → migration tests → FP-P2 → FP-P3 anytime.

---

## Reusable pieces

- `com.pocketweibo.ui.util.copyPlainToClipboard` — label + text + optional toast.
- `com.pocketweibo.ui.components.SelectablePostBody` — inline selectable post body (detail).
- `com.pocketweibo.ui.components.SelectableCopyDialog` — dialog with scroll + selection for compact rows.
- `com.pocketweibo.ui.screens.me.MeSettingsScreen` — settings hub (F-102): grouped-card home + focused subpages (theme, display, reminders, backup, storage, post card style, compose back, diagnostics); opened from **我** via `WeiboTitleBar.onRightIconClick`.
- `com.pocketweibo.ui.settings.SettingsItem` / `SettingsSection` / `SettingsGroupCard` / `SettingsSubpage` / `SettingsChoiceChips` — declarative settings framework: add future preferences as typed `Nav` / `Toggle` / `Action` / `Choice` / `Custom` items; shared themed rows, icon tiles, cards, choice chips and subpage shell.
- `com.pocketweibo.ui.theme.ThemeSpecs` / `ThemeSpec` / `PocketColors` / `PocketShapes` / `PocketTheme` — built-in theme catalog (paper/ink/pine/ocean) owning light+dark palettes, shape tokens and localized names; `PocketWeiboTheme(themeId, darkTheme, dynamicColor, uiStyle)` resolves tokens for the whole app.
- `com.pocketweibo.data.prefs.UiStyle` / `PostCardStyle` / `ChromeStyle` / `ActionButtonStyle` / `TabBarItemStyle` / `HomeTitleMode` / `UiStyleCodec` — persisted user style overrides for post-card visibility, action-button presentation, bottom tab style and Home top-bar title/search/menus; tolerant versioned key=value format (`ui_style_v1`).
- `com.pocketweibo.data.prefs.UiConfigSnapshot` / `UiConfigBackupCodec` / `UiPreferences.readUiConfig` / `restoreUiConfig` / `applyUiConfigBackup` — portable appearance/UI customization backup object (`uiPreferences`, full export v6 / auto backup v5) with additive tolerant decoding (`docs/RULES.md` §5).
- `com.pocketweibo.ui.components.WeiboTitleBar` / `PocketDropdownMenu` / `PocketMenuItem` / `PocketMenuDivider` — shared rounded anchored dropdown menu (F-104: 200–280dp width, 18dp corners, 44dp rows, 16dp window-edge inset + 8dp anchor gap, auto flip/clamp placement, rounded selected row, selected/danger states).
- `com.pocketweibo.ui.components.PocketTimePickerDialog` — shared Material clock-face time dialog used by reminder scheduling, identity switch schedules and shake-reminder settings.
- `com.pocketweibo.ui.components.CommentVoiceComposerBar` — shared comment composer (auto-growing 1–6 line field, clean text/voice mode switch, recording panel with timer/waveform, playable voice draft chip); used by post detail and the home comment sheet.
- `com.pocketweibo.ui.screens.compose.ShakeToSendEffect` — optional shake-to-send while composing (guarded; see F-006).
