# Switch2Codex

IntelliJ IDEA 插件：把当前文件或选中的代码直接交给 [Codex 桌面版](https://github.com/openai/codex)，在新对话里预填 `@文件路径[:行号]`，方便你立刻围绕这个文件或代码段开始对话。

## 功能

- **Open in Codex**
  在编辑器、Project 视图或 Navbar 中右键文件，打开一个挂在当前项目下的 Codex 新对话，输入框预填 `@<绝对路径>`。
- **Send Selection to Codex**
  在编辑器里选中一段代码后右键，打开 Codex 新对话，输入框预填 `@<绝对路径>:<起始行>-<结束行>`。

## 安装

1. 从 [Releases](../../releases) 下载最新版 `switch2codex-x.y.z.zip`。
2. 完全关闭 IDEA（插件 jar 在运行中会被锁定，无法覆盖）。
3. 把 zip 解压到插件目录：

   ```text
   <IDEA 配置目录>/plugins/switch2codex/
   ├── META-INF/
   │   └── plugin.xml
   └── lib/
       └── switch2codex.jar
   ```

4. 重启 IDEA。

> 注意：`switch2codex.jar` 必须放在 `lib/` 子目录里。若把 jar 直接放到 `plugins/switch2codex/` 根目录，会报 `ClassNotFoundException`。

Windows 下常见插件目录为 `%APPDATA%\JetBrains\<IntelliJIdea 版本>\plugins\switch2codex`。

## 使用

| 操作 | 位置 | Codex 输入框预填 |
| --- | --- | --- |
| **Open in Codex** | 编辑器右键 / Project 视图右键 | `@D:\project\src\Main.java` |
| **Send Selection to Codex** | 编辑器选中代码后右键 | `@D:\project\src\Main.java:12-18` |

## 实现原理

唯一稳定生效的入口是 Codex 桌面版的 deep link：

```text
codex://threads/new?path=<项目目录>&prompt=<文本>
```

- `path` 必须是**已存在的目录**（插件传 IDEA 项目根目录），用于把新对话挂到该项目。
- `prompt` 会预填进 Codex 输入框，内容为 `@<绝对路径>[:<行号范围>]`；按回车后 agent 会用文件工具读取该路径。

## 已知限制

- **`@` 不是引用卡片**：deep link 的 `prompt` 只会生成纯文本节点，不会变成 Codex 的 `@` 引用卡片。真正的 `@` 引用只能在 Codex 输入框里手动输入 `@`，从弹出的文件选择器里选文件。
- **不会自动在侧边栏打开文件**：侧边栏打开本地文件只能由 Codex 内部的 MCP App `file_open` 工具触发，外部插件无法调用。
- **不能走附件通道**：Codex 桌面版的本地文件关联有扩展名白名单（`.csv .docx .pptx .tsv .xls .xlsm .xlsx .skill`），`.java/.vue/.ts/.py/.md` 等会被静默丢弃，因此本插件选择把路径放进 `prompt`。

## 从源码构建

要求 JDK 17+。

- 用 IntelliJ IDEA 直接打开本项目（IDEA 自带 Gradle 支持），运行 Gradle 任务 `buildPlugin`。
- 或本机安装 Gradle 后执行：

  ```bash
  gradle buildPlugin
  ```

产物位于 `build/distributions/`。

## 目录结构

```text
src/main/java/com/github/hitan/switch2codex/
├── CodexLauncher.java            # 构造 codex:// deep link 并调用系统 URL 处理器
├── OpenFileInCodexAction.java    # Open in Codex 动作
└── SendSelectionToCodexAction.java  # Send Selection to Codex 动作

src/main/resources/META-INF/
└── plugin.xml                    # 插件描述与菜单注册
```
