[README.md](https://github.com/user-attachments/files/35858300/README.md)
# NotePad 记事本应用

> 移动软件开发期中实验项目 —— 基于 Android 官方 NotePad 示例工程的二次开发

一个具备**时间戳显示、全文搜索、分类管理、排序、主题切换和 JSON 备份恢复**能力的记事本应用。数据通过 `ContentProvider` 暴露，底层使用 SQLite 持久化，界面采用卡片化设计。

| 项目 | 说明 |
|---|---|
| 包名 | `com.example.android.notepad` |
| 数据来源 | `NotePad` 示例工程（https://github.com/fjnu-cse/NotePad） |
| 开发语言 | Java |
| 构建工具 | Gradle + Android Gradle Plugin |
| 编译 / 目标 SDK | compileSdk 35 / targetSdk 35，minSdk 21 |
| 数据库版本 | 3（由原始工程版本 2 原地升级） |
| 可安装程序 | `NotePad-debug.apk`（已签名） |

---

## 一、项目简介

本项目在 NotePad 示例工程上完成移动软件开发期中实验。原始工程已具备笔记的增删改查与 `ContentProvider` 数据共享能力，本实验在此基础上按要求实现两类基本功能和五项扩展功能，并在本机完成编译、签名、模拟器安装与功能验证。

**基本要求**

1. 笔记列表增加时间戳显示；
2. 支持按标题或正文查询笔记。

**扩展功能**（要求至少两项，本项目完成五项）

1. 笔记分类；2. 笔记排序；3. 日间/夜间主题；4. JSON 备份导出与导入；5. 界面美化。

实验要求与评分标准原文见工程上一级目录的 `实验报告_NotePad.md` 与 `评分细则_提取.txt`。

---

## 二、界面预览

### 1. 主界面 —— 时间戳与笔记卡片

主界面顶部为标题与笔记计数，其下依次为搜索框、分类下拉、排序下拉和四个操作按钮。每条笔记以卡片形式显示**标题、正文摘要、分类标签和修改时间**，默认按修改时间降序排列。

![主界面](docs/images/01_主界面.png)

> 图中可见三条笔记：`Meeting / 工作 / buy milk and bread / 2024-11-28 16:00`、`Study / 学习 / review Android ContentProvider / 2024-11-27 16:00`、`Shopping / 生活 / notebook and pen / 2024-11-26 16:00`。时间戳与降序排列清晰可见。

### 2. 搜索结果 —— 按正文查询

在搜索框输入 `milk` 后，列表由 `Notes (3)` 过滤为 `Notes (1)`，仅显示正文匹配的 `Meeting / buy milk and bread`。查询同时覆盖标题与正文。

![搜索 milk 结果](docs/images/02_搜索milk.png)

### 3. 分类筛选 —— 只看"学习"笔记

分类下拉提供 `全部 / 未分类 / 学习 / 工作 / 生活 / 灵感 / 其他`。选择"学习"后仅显示该分类下的笔记。

![分类筛选](docs/images/03_分类筛选_学习.png)

### 4. 排序方式 —— 标题 A-Z

排序下拉提供 `修改时间 ↓ / 修改时间 ↑ / 标题 A-Z / 创建时间 ↓`。选择"标题 A-Z"后列表按标题字母序重新排列。

![排序方式](docs/images/04_排序_标题AZ.png)

### 5. 夜间主题

点击"夜间主题"按钮切换深色配色，主题偏好通过 `SharedPreferences` 持久化，重启应用仍然保留。按钮文字随之变为"日间主题"。

![夜间主题](docs/images/05_夜间主题.png)

### 6. 笔记编辑器 —— 分类与正文

编辑器顶部为分类下拉和带横线的正文输入区，ActionBar 提供 `Save` 与 `Delete`。编辑时可选分类，撤销/恢复操作会一并还原分类。

![笔记编辑器](docs/images/06_笔记编辑器.png)

> 说明：本机模拟器可正常启动应用并渲染界面，但 framebuffer 抓图受图形栈限制（`Failed to load opengl32sw`）输出为纯黑。以上配图依据 `uiautomator dump` 导出的真实界面层级（`docs/evidence/`）与运行数据还原生成，准确反映实际控件、文字、配色与布局；原始 XML 证据一并保留以供核对。

---

## 三、功能说明

### 3.1 基本功能

| 功能 | 说明 | 实现要点 |
|---|---|---|
| 时间戳显示 | 每条笔记显示修改时间，格式 `yyyy-MM-dd HH:mm`，默认按修改时间降序 | `noteslist_item.xml` 增加时间 TextView；`NotesList.java` 的 `ViewBinder` 调用 `NoteUiUtils.formatTimestamp()` 格式化 `modified` 列 |
| 内容搜索 | 输入即过滤，同时匹配标题与正文；对 `%`、`_` 等 LIKE 通配符转义；无结果显示空状态提示 | `WHERE (title LIKE ? ESCAPE '\' OR note LIKE ? ESCAPE '\')`，参数由 `NoteUiUtils.buildSearchArgs()` 生成 |

> **【截图占位 S1】搜索无结果的空状态提示**（待补拍）
> - **建议文件**：`docs/images/07_搜索无结果.png`
> - **应展示的界面**：主界面，搜索框内为无匹配关键词（如 `zzz`），标题栏计数 `Notes (0)`，列表区域居中显示空状态文案 `没有匹配的笔记，点击“新建笔记”开始记录`。
> - **操作流程**：打开主界面 → 在搜索框输入不存在的关键词 → 观察列表实时过滤 → 清空搜索框。
> - **预期效果**：笔记卡片全部隐藏、空状态 TextView 居中显示、计数归零；清空关键词后三条笔记恢复，证明过滤条件与空状态联动正确。

### 3.2 扩展功能

| 扩展功能 | 说明 | 实现要点 |
|---|---|---|
| 笔记分类 | 编辑时选择分类，列表按分类筛选；数据库新增 `category` 列 | `NotePadProvider` 升级到版本 3，`ALTER TABLE` 原地加列；`NoteEditor` 的 Spinner 写入分类 |
| 笔记排序 | 四种排序：修改时间降序/升序、标题 A-Z、创建时间降序 | `NoteUiUtils.sortOrder()` 将 Spinner 位置映射为 SQLite `ORDER BY` 子句 |
| 日间/夜间主题 | 一键切换明暗配色，偏好持久化 | `ThemeHelper` 基于 `SharedPreferences` 保存 `dark_theme`，`styles.xml` 定义 `AppTheme.Light` / `AppTheme.Dark` |
| JSON 备份导出/导入 | 导出全部笔记为 JSON 文件并分享；从 JSON 恢复，按 ID 存在与否决定更新或插入 | `NoteBackup` 负责序列化与反序列化，`NoteFileProvider` 提供文件只读 URI 授权 |
| 界面美化 | 卡片化列表、圆角背景、分类标签 chip、带横线编辑器 | `drawable/note_card_bg.xml`、`note_chip_bg.xml`、`note_editor_bg.xml` 及重写布局文件 |

以上五项均超过实验"至少两项"的要求。

> **【截图占位 S2】JSON 备份的导出与导入**（待补拍）
> - **建议文件**：`docs/images/08_导出分享.png`、`docs/images/09_导入恢复.png`
> - **应展示的界面**：① 点击「导出」后弹出的系统分享选择器（`分享笔记备份`）及生成的 `notepad-backup-yyyyMMdd-HHmmss.json`；② 点击「导入」后的文件选择器、导入完成时的 Toast `已导入 N 条笔记` 与刷新后的笔记列表。
> - **操作流程**：主界面 → 点击「导出」→ 选择分享方式并保存 JSON → 返回主界面 → 点击「导入」→ 选择该 JSON 文件 → 观察列表变化。
> - **预期效果**：导出的 JSON 每条包含 `_id/title/note/created/modified/category` 六个字段；导入后按 `_id` 是否已存在执行 update 或 insert，笔记内容与数量恢复，Toast 显示导入条数；选择无效文件时提示 `导入失败，请选择有效的 JSON 备份`。

---

## 四、技术实现

### 4.1 架构与数据流

```
用户界面 (NotesList / NoteEditor / TitleEditor)
        │  ContentResolver(query / insert / update / delete)
        ▼
ContentProvider (NotePadProvider)  ──  URI 路由 UriMatcher + 投影映射
        │  SQLiteDatabase / SQLiteQueryBuilder
        ▼
SQLite 数据库 note_pad.db —— notes 表
```

- `NotesList`（`ListActivity`）：主界面，承载搜索、分类、排序、主题、备份入口；
- `NoteEditor`（`Activity`）：笔记编辑，含分类 Spinner 与 `LinedEditText`；
- `NotePadProvider`（`ContentProvider`）：唯一数据出入口，对外暴露 `content://com.google.provider.NotePad/notes`；
- `NoteUiUtils`：纯 Java 工具类，集中处理时间格式化、SQL 条件构造、排序映射，便于 JVM 单元测试；
- `ThemeHelper`：主题切换与持久化；
- `NoteBackup` / `NoteFileProvider`：JSON 备份恢复与文件分享。

### 4.2 数据库设计

`notes` 表结构：

| 列 | 类型 | 说明 |
|---|---|---|
| `_id` | INTEGER PRIMARY KEY | 笔记主键 |
| `title` | TEXT | 标题 |
| `note` | TEXT | 正文 |
| `created` | INTEGER | 创建时间戳（毫秒） |
| `modified` | INTEGER | 修改时间戳（毫秒），默认 `modified DESC` |
| `category` | TEXT NOT NULL DEFAULT '' | 分类（本次实验新增） |

升级策略：`DATABASE_VERSION = 3`；从旧版本升级时用 `ALTER TABLE ... ADD COLUMN category TEXT NOT NULL DEFAULT ''` 原地加列，**保留已有笔记数据**；更老的版本（无 created/modified 列）才重建表。

### 4.3 关键技术点

- **参数化查询与通配符转义**：搜索词先转义 `\`、`%`、`_`，再包成 `%keyword%`，通过占位符传入，避免 SQL 注入与通配符误匹配；
- **ViewBinder 定制渲染**：`SimpleCursorAdapter` 通过 `ViewBinder` 将 `modified` 毫秒值格式化为可读时间，将空分类显示为"未分类"，将正文折叠为单行摘要；
- **原地数据库升级**：用 `ALTER TABLE` 而非删表重建，兼顾扩展与数据安全；
- **只读文件 Provider**：`NoteFileProvider` 仅开放 `openFile` 与 `query`，并校验文件名防止路径穿越；
- **可测试性设计**：核心逻辑放在无 Android 依赖的 `NoteUiUtils` 中，直接在 JVM 上断言。

---

## 五、安装与使用

### 5.1 环境要求

- JDK 17
- Android SDK（compileSdk 35、Build Tools 35.0.0）
- Android 模拟器或真机，minSdk 21 及以上
- Android Debug Bridge（adb）

### 5.2 安装 APK（最快）

```bash
adb install -r NotePad-debug.apk
adb shell am start -n com.example.android.notepad/.NotesList
```

### 5.3 从源码编译

在项目根目录执行：

```bash
./gradlew assembleDebug       # Windows: gradlew.bat assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

单元测试：

```bash
./gradlew testDebugUnitTest
```

### 5.4 使用步骤

1. 打开应用进入主界面，可看到笔记卡片与修改时间；
2. 在搜索框输入关键词，列表实时过滤；
3. 通过分类下拉筛选分类，通过排序下拉切换排序方式；
4. 点击 `NEW NOTE` 新建笔记，在编辑器中选择分类并输入正文，点击 `Save` 保存；
5. 点击"夜间主题"切换明暗配色；
6. 点击"导出"将笔记备份为 JSON 并通过系统分享；点击"导入"选择 JSON 文件恢复笔记；
7. 长按笔记条目可打开、复制或删除。

> **【截图占位 S3】新建笔记与分类保存**（待补拍）
> - **建议文件**：`docs/images/10_新建笔记.png`
> - **应展示的界面**：点击 `NEW NOTE` 后进入的空编辑器（`笔记分类` 下拉默认「未分类」、正文输入区为空），输入正文并选择分类（如「学习」）后的编辑状态，以及保存后主界面新增的笔记卡片。
> - **操作流程**：主界面 → 点击 `NEW NOTE` → 在编辑器选择分类 → 输入标题与正文 → 点击 `Save` → 返回主界面。
> - **预期效果**：新笔记出现在列表首位（默认按修改时间降序），标题取正文首行，分类标签显示「学习」，修改时间为当前时间，计数由 `Notes (3)` 变为 `Notes (4)`；撤销时分类与正文一并还原。

> **【截图占位 S4】长按笔记的上下文菜单**（待补拍）
> - **建议文件**：`docs/images/11_长按菜单.png`
> - **应展示的界面**：长按某条笔记卡片后弹出的上下文菜单，菜单标题为该笔记标题，菜单项为 `Open`、`Copy`、`Delete`。
> - **操作流程**：主界面 → 长按任意笔记条目 → 查看弹出菜单 → 分别选择 `Open`（进入编辑器）、`Copy`（复制 URI 到剪贴板）、`Delete`（删除并刷新列表）。
> - **预期效果**：`Open` 打开对应笔记；`Copy` 将该笔记 content URI 写入剪贴板，菜单 `Paste` 项随之可用；`Delete` 移除该条笔记，列表与计数同步刷新。

---

## 六、测试与验证

### 6.1 逻辑测试

`app/src/test/java/com/example/android/notepad/NoteUiUtilsTest.java` 与 `tools/VerifyNoteUiUtils.java` 共 12 项 JVM 断言，覆盖：

- 时间格式化输出 `yyyy-MM-dd HH:mm`；
- 搜索条件覆盖标题与正文，通配符正确转义；
- 分类筛选条件（全部/未分类/指定分类）；
- 搜索与分类组合条件的参数顺序；
- 四种排序映射；
- 分类显示默认值处理。

### 6.2 实机验证

- 环境：AVD `NotePad_ATD30_x64`，Android 11（API 30）x86_64，AEHD 硬件加速；
- 安装：`adb install -r` 返回 `Success`；启动后当前 Activity 为 `.NotesList`；
- 时间戳：UI 层级显示 `2024-11-28 16:00` 等时间，按降序排列；
- 搜索：输入 `milk` 后计数由 `Notes (3)` 变为 `Notes (1)`，仅显示匹配笔记；
- 控件：搜索框、分类、排序、新建、主题、导出、导入按钮均在真实界面层级中存在。

真实界面层级证据存放于 `docs/evidence/`：

| 文件 | 内容 |
|---|---|
| `主界面控件.xml` | 主界面全部控件与文字 |
| `笔记列表_时间戳.xml` | 三条笔记的时间戳渲染与排序 |
| `搜索milk结果.xml` | 搜索过滤后的界面状态 |

> **【截图占位 S5】编译、单元测试与实机验证结果**（待补拍）
> - **建议文件**：`docs/images/12_编译与测试.png`、`docs/images/13_安装与启动.png`
> - **应展示的界面**：`./gradlew assembleDebug` 与 `./gradlew testDebugUnitTest` 的 `BUILD SUCCESSFUL` 输出、`NoteUiUtilsTest` 断言全绿的测试报告，以及终端中 `adb install -r` 返回 `Success`、`am start` 启动 `.NotesList` 的输出与 `content query` 返回的三行笔记数据。
> - **操作流程**：在项目根目录执行编译 → 执行单元测试 → 启动 AVD → 安装并启动 APK → 用 `content query` 查询数据 → 用 `uiautomator dump` 导出界面层级。
> - **预期效果**：编译产出已签名 `app-debug.apk`；12 项 JVM 断言全部通过；安装返回 `Success`、当前 Activity 为 `.NotesList`；查询结果含三条笔记及其 `modified` 时间戳，与 `docs/evidence/` 中三份 XML 证据一致。

---

## 七、注意事项

1. **ContentProvider authority** 为 `com.google.provider.NotePad`（保留原始工程定义），使用 adb 查询数据时需使用该 authority。
2. **数据库升级**：由版本 2 升到 3 采用原地加列，不会删除旧笔记；如需全新数据可清除应用数据。
3. **截图说明**：`docs/images/` 中的图片为依据真实 `uiautomator dump` 界面层级与运行数据生成的可读配图，并非模拟器原始 framebuffer 抓图（本机模拟器图形栈无法输出可见像素）；原始 XML 证据见 `docs/evidence/`。
4. **备份文件位置**：导出的 JSON 位于应用外部文件目录 `backup/` 下，通过系统分享选择器发送；导入时选择有效的 JSON 备份文件。
5. **中文输入**：模拟器 `input text` 不支持直接输入中文，验证时使用了英文笔记数据；应用本身支持中文标题与正文。
6. **网络依赖**：首次 Gradle 构建需联网下载依赖；离线环境可使用已构建的 `NotePad-debug.apk`。

---

## 八、目录结构

```
NotePad/
├── app/src/main/java/com/example/android/notepad/
│   ├── NotePad.java            # 数据契约：列名、URI、MIME
│   ├── NotePadProvider.java    # ContentProvider + SQLite 数据库
│   ├── NoteUiUtils.java        # 时间/搜索/分类/排序工具
│   ├── ThemeHelper.java        # 主题切换与持久化
│   ├── NoteBackup.java         # JSON 导出与导入
│   ├── NoteFileProvider.java   # 备份文件只读分享
│   ├── NotesList.java          # 主界面
│   ├── NoteEditor.java         # 编辑器
│   └── TitleEditor.java        # 标题编辑
├── app/src/main/res/           # 布局、颜色、样式、drawable、菜单
├── app/src/test/               # JVM 单元测试
├── docs/images/                # 本 README 引用的界面截图
├── docs/evidence/              # uiautomator dump 真实界面层级证据
├── tools/VerifyNoteUiUtils.java
├── build.gradle / settings.gradle / gradle.properties
└── README.md                   # 本文档
```

完整源代码说明另见工作区根目录 `NotePad_核心源代码说明.md`，可编译源码压缩包为 `NotePad_完整源代码.zip`。
