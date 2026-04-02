# Claude Code IntelliJ Plugin

完全对标 VSCode 版 Claude Code 的 IntelliJ IDEA 插件，支持本地 Claude Code CLI 和远程 API 两种模式。

## 功能特性

✅ **右侧 ToolWindow 聊天界面** (Swing + JB 组件，完美适配 IDEA 主题)
✅ **流式输出** (打字机效果)
✅ **消息气泡**：用户(右)/AI(左)，不同颜色区分
✅ **代码块高亮**、复制按钮、行号显示
✅ **代码 Diff 预览**：绿色新增、红色删除、行内对比
✅ **一键接受/拒绝 Diff**
✅ **命令系统**：
   - `/focus 文件/路径` - 聚焦特定文件
   - `/review` - 代码审查
   - `/review --fix` - 自动修复审查
   - `/compact` - 压缩上下文
   - `/drop N` - 丢弃最后 N 条消息
   - `/clear` - 清空上下文
   - `/undo` - 撤销上次更改
✅ **自动上下文收集**：当前选中代码、当前打开文件
✅ **智能截断**：防止 Token 爆炸 (默认 8000 tokens)
✅ **配置页面**：API Key、BaseURL、模型选择、超时设置
✅ **消息历史保存**：重启不丢失
✅ **编辑器右键菜单**："Send to Claude"
✅ **双模式支持**：
   - **本地 CLI 模式**：直接调用电脑内部的 Claude Code CLI (无需 API Key)
   - **远程 API 模式**：使用 Claude API (需要 API Key)

## 项目结构

```
src/main/java/com/yourname/claude/
├── api/
│   ├── ClaudeApiClient.kt      # 远程 API 客户端 (OkHttp + 流式请求)
│   ├── LocalClaudeClient.kt    # 本地 CLI 客户端 (进程调用)
│   └── ClaudeService.kt        # 统一服务层 (路由到本地/远程)
├── ui/
│   ├── ClaudeToolWindowFactory.kt     # 右侧工具窗口工厂
│   ├── ClaudeToolWindowPanel.kt       # 主聊天面板
│   ├── MessageBubblePanel.kt          # 消息气泡组件
│   ├── SendToClaudeAction.kt          # 编辑器右键菜单
│   └── diff/
│       ├── DiffRenderer.kt            # Diff 预览渲染
│       └── AcceptRejectDiffPanel.kt   # 接受/拒绝 Diff 按钮
├── command/CommandProcessor.kt        # 命令解析器
├── context/ContextManager.kt          # 上下文管理
└── config/
    ├── ClaudeSettings.kt              # 持久化设置
    ├── ClaudeConfigurable.kt          # 设置页面
    └── ChatHistoryService.kt          # 消息历史保存
```

## 快速开始

### 1. 环境要求
- **IntelliJ IDEA 2024.1+** 或兼容版本
- **Java 17+**
- **Claude Code CLI** (可选，用于本地模式)
  - 已安装 Claude Code：`claude --version` 应显示版本号
  - Windows 需要 Git Bash：`C:\Program Files\Git\bin\bash.exe`

### 2. 构建插件

```bash
# 使用 Gradle 构建
./gradlew buildPlugin

# 运行测试
./gradlew runIde
```

### 3. 配置插件

1. 启动 IntelliJ IDEA 并安装插件
2. 打开 **Settings > Tools > Claude Code**
3. 选择模式：
   - **本地 CLI 模式** (默认)：无需 API Key，直接使用电脑内部的 Claude Code
     - 确保 `claude` 或 `claude.exe` 在 PATH 中
     - Windows 用户：确保 Git Bash 已安装
   - **远程 API 模式**：需要 Claude API Key
     - 填写 API Key 和 Base URL
     - 选择模型：ark-code-latest、kimi-k2.5、deepseek-v3.2 等

### 4. 使用插件

1. **打开 Claude 面板**：右侧工具栏点击 "Claude"
2. **发送消息**：
   - 在输入框输入文本，按 `Ctrl+Enter` 发送
   - 使用 `/` 命令：`/review`、`/focus` 等
3. **发送代码**：
   - 在编辑器中选中代码，右键选择 "Send to Claude"
   - 或手动粘贴代码到聊天框
4. **查看 Diff**：
   - AI 返回的代码变更会以 Diff 格式显示
   - 点击 "Accept" 应用更改，或 "Reject" 拒绝

## 本地 CLI 模式配置

### Windows 用户
1. 安装 [Git for Windows](https://git-scm.com/downloads/win)
2. 安装 Claude Code CLI（通常已随 VSCode 插件安装）
3. 验证安装：
   ```cmd
   claude.exe --version
   # 应输出: 2.1.77 (Claude Code)
   ```
4. 如果遇到 "Claude Code on Windows requires git-bash" 错误：
   - 设置环境变量：`CLAUDE_CODE_GIT_BASH_PATH=C:\Program Files\Git\bin\bash.exe`
   - 或在插件设置中指定 Git Bash 路径

### macOS/Linux 用户
1. 确保 `claude-code` 或 `claude` 在 PATH 中
2. 验证安装：
   ```bash
   claude --version
   ```

## 技术栈

- **语言**：Java 17 + Kotlin 混编
- **HTTP 客户端**：OkHttp 4.12.0 (流式请求)
- **JSON 解析**：Jackson 2.16.1
- **UI 框架**：IntelliJ Platform Swing 组件
- **持久化**：PropertiesComponent + PersistentStateComponent
- **构建工具**：Gradle Kotlin DSL

## API 格式 (远程模式)

```json
POST ${baseUrl}/v1/chat/completions
Headers:
  Authorization: Bearer ${apiKey}
  Content-Type: application/json

Body:
{
  "model": "${model}",
  "messages": [
    {
      "role": "system",
      "content": "你是专业Java/Kotlin编码助手，只输出可运行代码，不废话、不解释、不添加注释。"
    },
    {
      "role": "user",
      "content": "${prompt}"
    }
  ],
  "temperature": 0.1,
  "stream": true
}
```

## 故障排除

### 本地 CLI 模式问题

**问题**：`Claude Code on Windows requires git-bash`
**解决**：
1. 安装 Git for Windows
2. 在系统环境变量中添加 `CLAUDE_CODE_GIT_BASH_PATH`
3. 或在插件设置中指定 Git Bash 路径

**问题**：`claude command not found`
**解决**：
1. 确保 Claude Code CLI 已安装
2. 将 Claude Code 安装目录添加到 PATH
3. 或在插件设置中指定完整的 CLI 路径

### 插件构建问题

**问题**：Gradle 构建失败
**解决**：
1. 使用 IntelliJ IDEA 打开项目
2. 等待 Gradle 同步完成
3. 运行 `./gradlew clean build`

### 运行时问题

**问题**：插件无法加载
**解决**：
1. 检查 IntelliJ IDEA 版本兼容性
2. 检查 Java 版本 (需要 17+)
3. 查看 IDEA 日志文件

## 开发指南

### 添加新命令
1. 在 `CommandProcessor.kt` 中添加新的命令处理函数
2. 更新命令帮助文本
3. 测试命令功能

### 修改 UI
1. 修改 `ClaudeToolWindowPanel.kt` 主面板
2. 修改 `MessageBubblePanel.kt` 消息气泡
3. 使用 IntelliJ Platform UI 组件确保主题兼容

### 扩展上下文管理
1. 修改 `ContextManager.kt` 中的 `collectContext` 方法
2. 添加新的上下文来源
3. 调整 token 截断逻辑

## 许可证

MIT License

## 支持

如有问题或建议，请提交 Issue 或 Pull Request。