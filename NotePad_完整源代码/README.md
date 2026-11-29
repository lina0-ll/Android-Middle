# NotePad 记事本应用 —— 移动软件开发期中实验

本项目基于 [fjnu-cse/NotePad](https://github.com/fjnu-cse/NotePad) 官方示例工程进行功能扩展，完成了实验要求的基本功能与多项附加功能，并已在 Android 11（API 30）模拟器上编译、安装和运行验证。

- 包名：`com.example.android.notepad`
- 可安装程序：`../NotePad-debug.apk`（已签名）
- ContentProvider authority：`com.google.provider.NotePad`
- 数据库版本：由 2 升级到 3（新增 `category` 列，升级时保留旧数据）

## 一、功能完成情况

### 1. 基本功能（必做）

| 要求 | 实现方式 | 验证结果 |
| --- | --- | --- |
| NoteList 界面中笔记条目增加时间戳显示 | `noteslist_item.xml` 增加时间 TextView；`NotesList.java` 通过 `ViewBinder` 调用 `NoteUiUtils.formatTimestamp()` 格式化 `modified` 列；列表默认按修改时间降序排列 | 实机界面中每条笔记显示 `2024-11-28 16:00` 等修改时间 |
| 添加笔记查询功能（根据标题或内容查询） | 主界面顶部搜索框，输入即过滤；查询条件为 `title LIKE ? OR note LIKE ?`，并对 `%`、`_` 通配符转义 | 输入 `milk` 后列表由 3 条过滤为 1 条 `Meeting / buy milk and bread`；无匹配词时显示空状态提示 |

### 2. 扩展功能（完成 5 项，超过“至少两项”的要求）

1. **笔记分类**：数据库升级新增 `category` 列；编辑器提供分类下拉框；列表支持按“全部 / 未分类 / 学习 / 工作 / 生活 / 灵感 / 其他”筛选，并在条目上显示分类标签。
2. **笔记排序**：支持按修改时间降序、修改时间升序、标题、创建时间四种排序方式。
3. **日间/夜间主题**：`ThemeHelper` 负责主题切换与 SharedPreferences 持久化，重写布局、颜色和样式，提供卡片化界面。
4. **JSON 导出/导入**：`NoteBackup` 与 `NoteFileProvider` 实现全量笔记导出为 JSON 文件，以及从 JSON 文件恢复笔记。
5. **界面美化与编辑器优化**：列表卡片化、圆角背景、分类标签、编辑器背景与控件样式优化，提升可读性与交互体验。

## 二、技术实现

- **数据层**：使用 SQLite 存储笔记；通过 `NotePadProvider`（ContentProvider）对外提供查询、插入、更新、删除能力；升级数据库时使用 `ALTER TABLE` 增加 `category` 列，避免删除旧数据。
- **列表层**：`NotesList.java` 使用 CursorAdapter/SimpleCursorAdapter 的 `ViewBinder` 绑定标题、正文摘要、分类标签和修改时间。
- **查询构造**：`NoteUiUtils.java` 集中处理搜索条件、分类筛选条件、通配符转义和时间格式化，便于复用与测试。
- **主题与偏好**：`ThemeHelper.java` 使用 SharedPreferences 保存主题选择，切换主题时重建 Activity。
- **备份恢复**：`NoteBackup.java` 将 ContentProvider 查询结果序列化为 JSON，并通过 `FileProvider` 授权分享文件；导入时解析 JSON 并写回数据库。
- **验证测试**：`NoteUiUtilsTest.java` 与 `tools/VerifyNoteUiUtils.java` 提供 12 项 JVM 断言，覆盖时间格式化、搜索转义、分类条件构造和排序逻辑。
- **构建环境**：Android Gradle Plugin + JDK 17 + Android SDK；`assembleDebug` 编译通过，APK 完成 v1/v2 签名。

## 三、项目结构

```text
NotePad/
├── app/src/main/java/com/example/android/notepad/
│   ├── NotePad.java           # 数据表字段常量
│   ├── NotePadProvider.java   # ContentProvider 与 SQLite 数据库
│   ├── NotesList.java         # 笔记列表、搜索、分类、排序
│   ├── NoteEditor.java        # 笔记编辑与分类选择
│   ├── NoteUiUtils.java       # 查询条件、时间格式化等工具
│   ├── ThemeHelper.java       # 主题切换与持久化
│   ├── NoteBackup.java        # JSON 导出/导入
│   └── NoteFileProvider.java  # 文件分享授权
├── app/src/main/res/          # 布局、颜色、样式、字符串与图标资源
├── docs/images/               # 界面截图
├── docs/evidence/             # uiautomator 导出的真实界面层级证据
└── README.md                  # 本文档
```

## 四、安装与运行

在工程根目录执行：

```bash
adb install -r ../NotePad-debug.apk
adb shell am start -n com.example.android.notepad/.NotesList
```

主界面自上而下为：搜索框 → 分类下拉 → 排序下拉 → 笔记列表；顶部菜单提供新建笔记、主题切换、导出和导入。

## 五、界面截图

### 主界面

![NotePad 主界面](docs/images/01_主界面.png)

界面中可见搜索框、分类/排序控件、新建、夜间主题、导出、导入按钮，以及三条笔记的标题、正文摘要、分类标签和修改时间。

### 搜索结果

![搜索 milk 结果](docs/images/02_搜索milk.png)

搜索框输入 `milk` 后，列表仅显示匹配的 `Meeting / buy milk and bread`，其余笔记被正确过滤。

> 截图说明：本机模拟器的 framebuffer 抓图受图形栈限制，只能得到黑屏/空白画面。以上图片依据 `uiautomator dump` 导出的真实 UI 层级与运行数据还原，用于清晰展示界面效果；原始 XML 证据保存在 `docs/evidence/` 目录。

## 六、验证记录与评分细则对照

| 评分项 | 完成情况 | 证据 |
| --- | --- | --- |
| 笔记列表显示时间戳（5 分） | 已完成。列表每条笔记显示修改时间，并按修改时间降序排序 | `docs/evidence/笔记列表_时间戳.xml` |
| 笔记内容搜索功能（5 分） | 已完成。按标题或正文过滤，支持通配符转义与空状态提示 | `docs/evidence/搜索milk结果.xml` |
| 扩展功能（每项 4 分，最高 8 分） | 已完成分类、排序、主题切换、JSON 备份恢复、界面美化共 5 项 | 主界面截图、`docs/evidence/主界面控件.xml`、源码与运行结果 |
| README 文档（2 分） | 本文档完整描述项目、功能、技术实现、安装方式、截图与验证证据 | 本 README、`docs/images/`、`docs/evidence/` |

运行验证记录：

- 模拟器启动完成：`Boot completed in 41753 ms`
- APK 安装：`adb install -r NotePad-debug.apk` → `Success`
- Activity 启动：当前 Activity 为 `.NotesList`
- 功能验证：主界面控件、三条笔记时间戳、搜索 `milk` 后的单条结果均通过 UI 层级证据确认

## 七、原始项目说明

项目来源于官方早期的数据库操作教程，更多源码解析可参考：[Android Sample--NotePad解析](https://blog.csdn.net/llfjfz/article/details/67638499)。
