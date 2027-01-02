# 我的微博笔记

[English](README.md) | **简体中文**

我的微博笔记（PocketWeibo）是一款本地优先（local-first）的 Android 微博风格笔记应用。你可以用不同历史人物的身份写短微博、添加配图、发表文字或语音评论、设置系统提醒、整理话题与待办，并完全离线浏览所有内容。

所有数据都保存在设备上：**没有账号、没有后端、没有网络 API**。应用界面支持简体中文（默认）、繁體中文和 English（可在设置中切换），内置四套主题（浅色/深色/跟随系统，Android 12+ 可选 Material You 动态取色），并提供可配置的风格预设与分区微调。

## 功能亮点

### 身份

- 支持多个身份（历史人物），每个身份包含姓名、国籍/地区、性别、生卒年份、职业、名言、代表作和简介。
- 同一时间只有一个**当前身份**；可通过身份列表（设置 → 身份管理）、首页身份筛选面板切换，或使用定时规则自动切换。
- 内置 3 款预设头像：男、女两款来自 Lina 的《500 AI-generated avatars》（CC BY 4.0）并裁剪为圆形，未知头像为原创暖黄色矢量；也可从相册选择自定义头像，移除后会恢复预设头像。
- **身份批量导入/导出**：在身份列表右上角 ⋮ 菜单中以 JSON 形式导入/导出身份（`identities` 数组，可选 `avatarId` 和资料字段；空条目和重名会被跳过；导入不会覆盖已有身份）。
- **身份详情**：分组资料卡片；头像大图预览支持双指缩放（1×–4×）；标题栏有编辑铅笔按钮；⋮ 菜单可删除。删除身份后其微博和评论仍会保留（作者显示为**已注销账号**）；如果删除的是当前身份，最早创建的其他身份会自动成为当前身份。
- **身份定时切换**：在整屏编辑器中添加规则（身份 + 时间 + 可选重复日），包含身份选择面板（身份达到 6 个及以上时支持搜索）、日历/时间选择器、每天/工作日/周末快捷预设或 7 天圆点；由 `AlarmManager` 自动切换当前身份；包含精确闹钟权限提示和删除确认。
- **禅意模式匿名发布**：禅意模式下发布微博会使用隐藏的匿名占位身份，不出现在身份管理中，也无法删除。

### 微博

- 微博正文最多 **2,000 字符**；草稿文本会在发微博页面之间保存并恢复。设置 → 高级 → **发微博 · 返回** 可选择返回时丢弃、询问或保存草稿；左上角关闭（×）按钮始终保存草稿。
- 每条微博最多 **9 张图片**，可从相册选择或拍照。超过约 1.5 MB 的图片会重新编码为高质量 JPEG（最长边 2560 px，质量 92）；GIF 和较小的文件保持原样。添加的图片可用左右箭头**调整顺序**，并可为单条微博开启**原图/不压缩**开关。
- 图片处理在发送前后台进行；处理或发送过程中会阻止重复发送。
- 可在详情页 ⋮ 菜单中**置顶微博**；置顶微博会排在信息流顶部。
- 长按微博可选择并复制正文；相对时间（如「3 小时前」）可点击切换为完整日期时间（含星期）。
- 信息流卡片可选择显示最多 **3 张配图缩略图**（图片更多时最后一张标记「+N」）；可在设置 → 显示与阅读 中关闭，改为显示紧凑的**配图**角标。完整图库请在详情页查看。
- 正文中的 `#话题` / `＃话题` 可点击并直达派生话题。以大写 `TODO` 开头（或包含 `#TODO`）的微博会自动进入**待办**清单。

### 评论

- 支持文字评论和**语音评论**（可只发语音，也可文字 + 语音）。
- 评论按**最新在前**排列，发送后列表会自动滚动到最新评论。
- 长按评论可复制正文，或将其**隐藏**：隐藏的评论折叠为评论列表底部一条收起栏，可展开或恢复显示。
- 有评论时，详情页下拉菜单可将全部评论**复制为编号纯文本**（按时间从早到晚，不含作者和时间）。
- 可在发布后 **48 小时**内删除自己的评论（在首页评论面板中操作）；超过时限后不再显示删除操作。
- 评论语音片段可直接内联播放；公共评论输入区支持录音模式，带计时/波形以及发送前可试听的语音草稿。
- 首页搜索也会匹配评论内容，并显示所属微博。

### 提醒 — 示例

- 可在微博详情页可见的提醒操作、信息流卡片上的时钟按钮或发微博页面的提醒工具中为任意微博添加**系统闹钟提醒**。
- **提醒选择面板**：快捷预设（15/30 分钟、1/3/6/10 小时、今天 20:00、明天 09:00，最常用的三项会排到前面）以及始终可见的重复规则：一次、每天、工作日、每周、每月。选择「自定义日期与时间」会打开整屏日历/时间页面（42 格月历、禁用过去日期、默认下一个整点、重复摘要）。
- 在发微博页面中，草稿有效时选择提醒会**立即发布微博**（设置 → 高级 → **发微博 · 提醒** 可切换为仅附加提醒 + 手动发送；已附加的提醒在发送前可替换或移除）。
- 使用 `AlarmManager.setAlarmClock` 并发送通知；重启或应用更新后会恢复提醒，错过的提醒在下次启动时补发。
- **摇一摇提醒**：在微博详情页摇动手机可为该微博设置提醒。设置 → 提醒 中可配置晚间时间（默认 20:00）和次日早晨兜底时间（默认 09:00）。
- **待处理提醒**列在「我」页面，带倒计时刷新、取消和打开微博操作。信息流卡片显示橙色提醒角标，详情页显示下次触发时间和重复规则，点击详情页的提醒卡片可跳转到待处理列表。
- **系统日历同步**（可选）：将提醒镜像到设备日历（重复提醒写入 `RRULE`），即使我的微博笔记未运行，日历也能发出通知。
- **恢复提醒与定时**：在设置 → 数据与备份 中，可从 ZIP、JSON 或 `.pwb` 自动备份恢复微博提醒和身份切换定时，只匹配已有微博和身份，不替换其他数据。
- 每次实际响铃都会被记录；曾经实际响过通知的微博（即使提醒行后来被删除）也会以提醒记录原因进入待办清单。

### 首页、图片、发现、我

- **首页**：倒序信息流（置顶在前），标题栏下方有内联实时搜索，支持关键词高亮、`|` / `｜` 多关键词匹配（匹配任意一个，不区分大小写，覆盖正文、作者和评论），以及日期范围菜单（全部时间 / 今天 / 近 7 天 / 近 30 天 / 自定义日期）。搜索状态在进入详情再返回后保留。点击标题可打开身份筛选面板；双击首页 Tab 会回到最新微博并清除筛选。右上角搜索按钮和首页右侧快捷菜单可在「高级 → 界面与导航」中开关。
- **图片**：可配置布局（卡片画册、双列网格、沉浸全屏）和卡片信息开关。图片保持真实宽高比，支持双指缩放（1×–4×）、平移以及双击缩放（在触点处放大至约 2 倍）；点击图片可切换叠层显隐。点击画册卡片进入微博详情。
- **发现**（话题 + 待办）：
  - **话题**由 `#话题` 标签自动派生，展示微博数、身份数和最近活动。话题详情按年份分组/筛选；「再来一帖」按钮会预填该话题标签。可从话题卡片菜单或「管理话题」页面将不同写法合并到其他话题、取消合并、将微博移出话题，并批量管理话题（多选合并/取消合并/恢复、批量移出微博）。支持全角 `＃`。
  - **待办**收集以大写 `TODO` 开头（或包含 `#TODO`）的微博，以及提醒曾实际响过的微博；可标记完成/重新打开，显示完成时间和进入原因标签。小写 `todo` 不会触发。
  - 本地话题名筛选可快速缩小长话题列表。发现页的卡片密度、元数据、年份分组、状态圆点、原因标签和计数可在「高级 → 发现页样式」中配置。
- **我**：当前身份卡片、资料详情、紧凑的动态统计（微博、评论、话题、身份以及近 7 天微博数）、待处理提醒（没有时隐藏）和设置齿轮入口。

### 发微博与分享

- 独立发微博页面，带身份选择、字数统计、图片/相机工具、单条原图开关、提醒工具和草稿恢复。
- 进入发微博页面会自动聚焦输入框并弹出键盘；状态在旋转后保留（`rememberSaveable`），返回行为可配置。
- **摇一摇发送**或**连点正文下方空白区域两次**即可发布。
- 接受其他应用的 `ACTION_SEND`（`text/plain`），预填为新微博。
- 长按启动器图标会显示**新建微博**应用快捷方式，打开**私密发微博流程**：不读取也不保存草稿、页面使用 `FLAG_SECURE`、只显示「已发布」结果，发布后约 1 秒自动退出应用（点击「完成」会立即退出）。
- 二级页面支持 Android 风格的侧滑返回导航。
- **微博详情导出**：可将微博导出为 PDF 或 PNG，或打印（系统打印可另存为 PDF）；分享/导出流程会记录带时间戳的文件名，内置预览支持 1×–3× 双指/双击缩放，并可实时自定义样式面板。

### 外观与自定义

- **4 套内置主题**：暖纸（默认）、墨韵、松青、海蓝，每套都包含浅色/深色调色板以及圆角/间距令牌；外观可跟随系统或强制浅色/深色。Android 12+ 可选 **Material You 动态取色**，跟随系统壁纸并覆盖主题色调。主题和外观切换立即生效。
- **显示与阅读**：**界面文字大小**和**正文字号**两个连续滑块（75%–160%，相互独立）、首页缩略图开关、屏幕方向（跟随系统 / 竖屏 / 横屏）、动态取色以及恢复显示默认设置。
- **风格预设**（高级 → 风格预设）：一键应用整套搭配，包括**生活模式**（温暖、按钮带文字、完整卡片）、**禅意模式**（隐藏头像/时间/作者/评论按钮、仅图标操作、沉浸图片、紧凑发现页、详情菜单右下角、隐藏空评论块）和**专注模式**（纯文字卡片、收起图片页、仅图标菜单、晴空评论色）。每个预设都提供可选的「显示时间 / 作者 / 头像」微调（卡片与详情同步），套用后仍可继续微调，也可恢复默认样式。
- **高级分区页面**：
  - **列表与评论配色**：分别设置列表卡片、详情卡片和评论卡片的背景色（自动、卡片、暖纸、青苔、晴空、玫瑰、薰衣草）。
  - **微博卡片样式**：作者/头像/时间/徽标/操作栏显隐，以及操作按钮形态（图标+文字 / 仅图标 / 仅文字）。
  - **界面与导航**：底部 Tab 栏样式（图标+文字 / 仅图标 / 仅文字）、图片页和发现页 Tab 开关、首页标题和快捷菜单显隐、搜索按钮、更多菜单，以及标题来源（默认 / 应用名 / 最多 24 字的自定义文字）。
  - **图片页样式**：布局和卡片信息开关。
  - **微博详情样式**：头像/作者/时间/提醒/分享显隐、操作按钮样式、评论标题样式、首条评论引导按钮样式、提醒操作位置、菜单位置以及详情/评论背景色。
  - **发现页样式**：卡片密度、话题元数据、年份分组，以及待办状态/原因/计数显隐。
  - **发微博 · 返回** 和 **发微博 · 提醒** 行为开关、诊断日志捕获，以及按分组或全部恢复高级设置。
- 所有外观/UI 自定义都会保存在备份的 `uiPreferences` 中，并保持向后/向前兼容（缺失或无效字段会安全回退）。

### 备份与数据

- 导出数据时可选择**内容**（微博、评论、身份、提醒与定时、应用与 UI 设置）和**格式**：
  - **ZIP** — `data.json` 加上微博图片、评论语音和自定义头像（推荐用于完整备份），
  - **JSON** — 可导入的文本备份（不含二进制媒体），
  - **Markdown** — 面向阅读的所选内容导出。
  部分导出会标记 `partial`，导入时始终按合并处理。
- **导出样式设置**：控制页眉/页脚是否显示应用名、是否显示作者、时间格式（日期+时间 / 仅日期 / 仅时间 / 隐藏）以及 PNG 分辨率（1080 / 1620 / 2160），在设置和实时预览之间共享。
- 导入支持 JSON 文本、ZIP 备份或粘贴文本，可选择**合并**或**替换**现有数据。ZIP 导入会流式写入应用私有暂存区，带路径穿越检查和大小上限；替换前先校验，数据库/媒体替换事务化并在失败时回滚。
- **每日自动文本备份**：每个本地日历日首次启动时，会把只含文本的 JSON 快照写入应用私有存储，并使用由设备 Android ID + 包名派生密钥的 AES-GCM 加密。只保留最近 **3 个日历日**。可在设置中解密并分享某天的 `.pwb` 文件，或解密从存储中选择的 `.pwb`。
- **存储**：显示数据和缓存占用，并可**清除缓存**（只清理可再生的临时文件，不会删除微博、图片或备份）。
- **诊断日志**：高级设置中可开启捕获/导出，用于排查提醒问题。

### 设置

设置中心（我 → 齿轮图标）分组如下：

1. **外观与语言**：主题（4 套主题、浅色/深色/跟随系统、动态取色）、界面语言（跟随系统 / 简体中文 / 繁體中文 / English）、显示与阅读。
2. **内容与身份**：身份管理、身份切换定时。
3. **提醒**：摇一摇提醒（晚间/早晨时间）、系统日历提醒。
4. **数据与备份**：导出数据、导出样式设置、导入数据、每日自动文本备份、恢复提醒与定时、存储空间。
5. **高级**（默认折叠）：风格预设、列表与评论配色、微博卡片样式、界面与导航、图片页样式、微博详情样式、发现页样式、发微博返回行为、发微博 · 提醒、诊断日志、恢复全部高级设置。
6. **关于**：版本、应用说明、GitHub 项目、预设头像署名（Lina / Figma Community）和许可。

### 不包含

- 没有账号、云同步或网络 API —— 所有内容都在本地。
- 没有推送通知；提醒是本地系统闹钟/通知。
- 当前界面隐藏了点赞按钮和点赞数（数据库保留旧字段以兼容备份）。
- 没有评论编辑或楼中楼回复界面（`replyingToCommentId` 仅作为备份兼容字段保留）。

## 页面

| 页面 | 说明 |
|------|------|
| **首页** | 主信息流，支持身份筛选、内联搜索 + 日期范围、提醒和评论面板 |
| **图片** | 以图片为主的信息流，支持卡片画册 / 网格 / 沉浸布局、缩放和叠层切换 |
| **发现** | 话题与待办，支持话题合并/管理和本地话题名筛选 |
| **我** | 当前身份、资料详情、动态统计、待处理提醒、设置入口 |
| **发微博** | 新建微博：文字、图片、相机、原图开关、提醒、摇一摇/双击发送 |
| **微博详情** | 完整微博、图库、评论、提醒信息、导出/打印、置顶/删除菜单 |
| **身份列表** | 创建、编辑、激活、删除身份，以及批量导入/导出身份 |
| **身份详情** | 分组资料卡片、头像预览/编辑、标题栏编辑按钮、删除菜单 |
| **设置** | 设置中心：外观/主题、显示与阅读、提醒、数据与备份、高级样式页面、关于 |
| **身份切换定时** | 整屏定时列表/编辑器，用于自动切换当前身份 |
| **话题 / 待办** | 派生话题及详情/管理页面，以及来自 TODO/提醒的待办清单 |

没有消息/通知收件箱 Tab；旧的「消息」Tab 已被**图片**信息流取代。提醒通过系统通知、信息流角标和「我」页面列表展示。

## 技术栈

- **语言**：Kotlin 1.9.20
- **UI**：Jetpack Compose（BOM 2023.10.01）、Material 3、Material icons
- **架构**：MVVM；`WeiboRepository` 暴露 Room `Flow`，各界面 ViewModel 暴露 `StateFlow`
- **数据库**：Room 2.6.1（KSP），schema 版本 **16**，仅使用显式 migration
- **偏好存储**：DataStore Preferences（主题/外观、UI/风格自定义、语言、草稿、备份状态、提醒预设统计、摇一摇提醒时间），并在备份中保存 `uiPreferences` 快照
- **图片**：Coil Compose；附件存储在应用私有 `filesDir`；微博导出渲染器支持 PDF/PNG/打印
- **后台任务**：`AlarmManager` + `BroadcastReceiver`（不使用 WorkManager）
- **构建**：Gradle 8.5、AGP 8.3.0、KSP 1.9.20-1.0.14，JDK 17 target；依赖版本集中在 `gradle/libs.versions.toml`
- **SDK**：minSdk 26，compileSdk/targetSdk 34
- **Release**：R8 代码压缩（刻意关闭 resource shrinking，因为头像通过资源名解析）

## 项目结构

```
app/src/main/java/com/pocketweibo/
├── MainActivity.kt            # 入口 + 手动导航（无 NavHost）
├── MyWeiboApp.kt              # Application 类；恢复闹钟、执行启动维护/自动备份
├── data/
│   ├── local/                 # Room 数据库 v16、migration、DAO、entity
│   ├── backup/                # 加密的每日自动备份、ZIP 安全校验、身份批量编解码
│   ├── export/                # 微博 PDF/PNG/打印渲染器、预览和导出模型
│   ├── media/                 # 微博/评论附件、头像、录音、存储占用
│   ├── prefs/                 # 基于 DataStore 的外观、UI/风格预设、语言、备份状态
│   └── repository/            # WeiboRepository：Room flow、导入导出、提醒
├── diagnostic/                # 内存诊断日志环形缓冲
├── reminder/                  # AlarmManager 调度、receiver、日历同步
└── ui/
    ├── components/            # PostCard、评论输入区/面板、下拉菜单、时间选择器等
    ├── reminder/              # 提醒选择面板及自定义日期/时间/日历选择器
    ├── screens/               # home、photo、topics、me/settings、compose、detail、identity
    ├── settings/              # 声明式设置框架（条目、行、卡片、子页壳）
    ├── theme/                 # ThemeSpecs（暖纸/墨韵/松青/海蓝）、颜色、形状、PocketTheme
    └── util/                  # 时间、剪贴板、搜索、格式化、导出工具
```

导航刻意采用手动方式：`MainScreen` 用 remembered/saveable 状态和 `when` 分支渲染界面，因此
从详情返回时列表滚动位置不会丢失，配置变更后发微博页面的状态也能保留。

## 数据模型（Room v16）

| 表 | 关键字段 |
|----|----------|
| `identities` | `id`、`name`、`avatarResName`、`customAvatarUri`、国籍、性别、生卒年份、职业、名言、代表作、简介、`createdAt`、`isActive` |
| `posts` | `id`、`identityId`（可为空）、`content`、`imageUris`、`audioPath`、`extrasJson`、`createdAt`、`likeCount`、`commentCount`、`isLiked`、`isPinned`、`todoDoneAt` |
| `comments` | `id`、`postId`、`identityId`（可为空）、`content`、`audioPath`、`createdAt`、`replyingToCommentId`、`likeCount`、`likedBy`、`hiddenAt` |
| `post_reminders` | `id`、`postId`、`fireAtMillis`、`repeatRule`、`calendarEventId`、`calendarId` |
| `identity_schedules` | `id`、`identityId`、`hour`、`minute`、`daysOfWeek`、`enabled` |
| `post_reminder_firings` | `id`、`postId`、`reminderId`、`scheduledForMillis`、`firedAtMillis`、`repeatRule` |
| `topic_aliases` | `fromKey`、`toKey` |
| `topic_exclusions` | `topicKey`、`postId` |

重要规则：

- 评论会随所属微博级联删除；删除身份后微博/评论仍保留，`identityId = NULL`。
- 媒体路径以**相对于应用私有 `filesDir`** 的形式存储，而不是绝对路径。
- 任何 schema 变更都需要在 `DatabaseMigrations.kt` 中新增 migration，并在 `AppDatabase` 中注册。没有 destructive fallback。
- 不要对身份插入使用 `OnConflictStrategy.REPLACE`；SQLite 会先删除旧行，曾导致用户微博被级联删除。
- 每个持久化字段都必须在所有导出/导入路径中写入和读取；完整备份契约（含 `uiPreferences` 和部分导出）见 [`docs/RULES.md`](docs/RULES.md) §5。

## 开始使用

### 环境要求

- JDK 17+
- Android SDK platform 34 和 build-tools 34.0.0
- 包含 `sdk.dir=...` 的 `local.properties`（gitignored）
- 推荐使用 Android Studio，但 Gradle wrapper 也可在命令行使用

### 构建与测试

```bash
./gradlew test lint assembleDebug   # 提交前的必需验证
./gradlew assembleRelease           # 存在 secrets/keystore.properties 时本地签名
./gradlew :app:testDebugUnitTest --tests 'com.pocketweibo.ui.util.ComposeContentTest'
```

在 macOS 上，即使安装了 Android Studio，直接运行 `./gradlew` 也可能找不到 Java。请先导出内置 JetBrains Runtime：

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

辅助脚本（`scripts/*.sh`）会自动应用该回退逻辑。

### 安装

- 在 Android Studio 中打开项目，同步 Gradle，然后在设备/模拟器上运行。
- 或从 GitHub **Releases** 页面安装已发布的 APK。
- 或使用下方脚本通过 Wi-Fi 构建并安装。

如果手机已安装 release 签名的版本，请使用 `install-release`：Android 不允许跨签名升级（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）。

## 无线调试

在手机上开启 **设置 → 开发者选项 → 无线调试**。首次配对：

```bash
./scripts/adb-wireless.sh pair <phone-ip:pair-port> <6-digit-code>
./scripts/adb-wireless.sh connect <phone-ip>   # 自动扫描动态端口（30000–50000）
```

之后可用地址会缓存在本地，每次会话只需：

```bash
./scripts/adb-wireless.sh connect
./scripts/adb-wireless.sh install-debug     # 构建并安装 debug
./scripts/adb-wireless.sh install-release   # 构建并安装签名 release
```

其他命令：

```bash
./scripts/adb-wireless.sh status            # 设备、mDNS 服务、缓存地址
./scripts/adb-wireless.sh logcat            # 跟踪完整 logcat
./scripts/adb-wireless.sh crash             # 仅跟踪 fatal exception
./scripts/adb-wireless.sh disconnect        # 断开 Wi-Fi 连接
./scripts/adb-wireless.sh enable-tcpip      # USB 设备 → 传统固定 :5555 模式
```

环境变量覆盖：`DEVICE_IP`、`DEVICE_PORT`（默认 5555）、`PORT_SCAN_START` / `PORT_SCAN_END`（默认 30000 / 50000）、`PORT_SCAN_JOBS`。缓存位于 `~/.cache/pocketweibo-adb`；仓库中不会保存设备地址。

## Release 构建与 CI

- **CI**（`.github/workflows/ci.yml`）在 pull request 和 push 到 `main` 时运行 `./gradlew test lint assembleDebug`，不会发布 release。
- **Release**（`.github/workflows/build-apk.yml`）在推送 `v*` tag 或手动触发时运行。tag 必须与 `app/build.gradle.kts` 中的 `versionName` 一致（例如 `3.126.3` 对应 `v3.126.3`）。推送到 `main` 不会发布 release。
- **版本号**：每个可发布的应用变更都要将 `versionCode` +1；新增用户可见功能时提升 `versionName` MINOR，修复时提升 PATCH；仅文档、CI 或工具变更不提升版本号。完整流程与规则见 [`.agents/skills/app-dev-playbook/SKILL.md`](.agents/skills/app-dev-playbook/SKILL.md)。

### 本地签名 Release

`scripts/build-pocketweibo-release.sh` 使用与 CI 相同的签名输入：

```bash
./scripts/build-pocketweibo-release.sh              # 构建，复制 APK 到 ~/Downloads（macOS）或 /storage/emulated/0/Download，然后删除仓库根目录副本
./scripts/build-pocketweibo-release.sh --no-copy    # 只在仓库根目录保留 APK
./scripts/build-pocketweibo-release.sh --copy-dest /path/to/dir
```

它读取 `secrets/github-keystore-secrets.local.txt`（gitignored），其中包含 `KEYSTORE_PASSWORD` 和 keystore base64（companion file、`ANDROID_KEYSTORE_BASE64_FILE` 或内联 `ANDROID_KEYSTORE_BASE64`）。可选键：`KEY_PASSWORD`、`KEY_ALIAS`（默认 `pocketweibo`）。

在 GitHub Actions 中，请配置 repository secrets `ANDROID_KEYSTORE_BASE64` 和 `KEYSTORE_PASSWORD`（以及可选的 `KEY_PASSWORD` / `KEY_ALIAS`）。完整签名流程见 [`secrets/README.md`](secrets/README.md) 和 [`docs/FIX.md`](docs/FIX.md)。永远不要提交 keystore、密码、base64 blob 或 `local.properties`。

## 截图

[![简体中文界面截图](docs/screenshots/thumbnails/all_thumbnails_zh.png)](docs/screenshots/home_zh.png)

以下截图均在真机上按当前简体中文 UI 重新截取，并已裁去状态栏：

- **首页、发布与提醒示例：** [首页](docs/screenshots/home_zh.png) · [搜索与日期范围](docs/screenshots/home_search_zh.png) · [微博详情](docs/screenshots/post_detail_zh.png) · [评论](docs/screenshots/comments_zh.png) · [发微博](docs/screenshots/compose_zh.png) · [设置提醒](docs/screenshots/reminder_zh.png) · [待处理提醒](docs/screenshots/reminders_zh.png) · [提醒详情](docs/screenshots/reminder_detail_zh.png)
- **风格预设与禅意模式：** [风格预设](docs/screenshots/style_presets_zh.png) · [禅意首页](docs/screenshots/zen_home_zh.png) · [禅意详情](docs/screenshots/zen_detail_zh.png)
- **图片与发现：** [图片](docs/screenshots/photos_zh.png) · [配图详情](docs/screenshots/post_detail_image_zh.png) · [话题](docs/screenshots/discover_topics_zh.png) · [待办](docs/screenshots/todo_zh.png)
- **身份与设置：** [我](docs/screenshots/me_zh.png) · [设置](docs/screenshots/settings_zh.png) · [身份管理](docs/screenshots/identities_zh.png) · [身份详情](docs/screenshots/identity_detail_zh.png) · [身份定时](docs/screenshots/identity_schedule_zh.png) · [编辑定时](docs/screenshots/identity_schedule_edit_zh.png)

英文界面截图见 [README.md](README.md)。截图来自可共存的 debug 构建（`./gradlew assembleDebug -PscreenshotSuffix=.shots`），不会影响已安装的正式版。

## 文档

- [`AGENTS.md`](AGENTS.md) — 面向 coding agent 的精简项目档案（命令、常驻规则、注意事项）
- [`.agents/skills/app-dev-playbook/SKILL.md`](.agents/skills/app-dev-playbook/SKILL.md) — 与工具无关的开发手册（流程、提交/版本、台账、测试、重构；可复用于新应用）
- [`docs/RULES.md`](docs/RULES.md) — 项目规则：本地化、版本机制、备份格式契约
- [`docs/FEATURE.md`](docs/FEATURE.md) — 已交付功能记录（F-xxx）和 backlog 说明
- [`docs/FIX.md`](docs/FIX.md) — 修复记录、CI/签名说明
- [`docs/REVIEW.md`](docs/REVIEW.md) — 工程评审汇总、缺陷清单与后续路线图
- [`docs/SETTINGS_DESIGN.md`](docs/SETTINGS_DESIGN.md) — 设置框架与主题/样式自定义设计
- 备份格式（JSON/ZIP/Markdown）：[`docs/RULES.md` §5](docs/RULES.md)
- [English README](README.md) — 英文版说明

## 隐私与许可

我的微博笔记完全离线运行。微博、评论、图片、语音、身份和提醒都保存在应用私有存储中（或你主动导出的备份中）。启用相应设置后，提醒会可选地创建系统日历事件。

项目基于 [MIT License](LICENSE) 发布。男/女预设身份头像改编自 Lina 的 **500 AI-generated avatars**（Figma Community，CC BY 4.0），未知预设头像为项目原创矢量。署名信息亦展示在应用「设置 → 关于」中，详见 [`legal/avatar_notice.txt`](legal/avatar_notice.txt)。
