# DeepSeek Chat

在 Minecraft 聊天栏里和 DeepSeek 对话，支持 **Forge 1.20.1** 与 **NeoForge 1.21.1**。

## 功能

- **聊天命令**：`/d <消息>`、`/deepseek`、`/deepseekchat`（别名互通）
- **实体对话**：潜行右键生物；或准星对着生物按 **V**，直接弹出原版聊天栏，输入内容只会发给该生物
- **聊天气泡**：生物头顶显示回复（客户端需装模组；原版客户端自动跳过）
- **村民交易**：对话时读取交易列表，按玩家口语模糊匹配（如 地狱疣/下界疣），有货就推荐并报价，没货回答「我这里不卖」
- **图书管理员**：若在卖经验修补 / 耐久 III / 保护 IV，会时不时在对话里顺口提到
- **配方查询**：`/d recipe [数量]` 查看主手物品配方；带数量时输出材料统计；自然语言「做 64 个要多少材料」也会自动附材料表
- **谁是卧底**：`/d undercover` 开/关，`/d undercover all` 或 `/d undercover <玩家...>` 发词（用 `/title` 显示）
- **预设**：村民默认启用；狼/猫/马预置但**默认关闭**，可在配置或 `/d preset` 里开启
- **主人判定**：已驯服宠物才知道主人；未驯服不会乱叫主人

## 命令

| 命令 | 说明 |
| --- | --- |
| `/d <消息>` | 和 DeepSeek 对话 |
| `/d clear` | 清空自己的对话历史 |
| `/d status` | 查看模型、密钥状态、历史条数 |
| `/d recipe [数量]` | 主手物品配方 / 材料统计 |
| `/d talk <实体id> <内容>` | 指定实体对话（V 键会自动用它） |
| `/d preset list/add/remove/on/off/default` | 实体对话预设管理 |
| `/d undercover [on\|off\|all\|<玩家...>]` | 谁是卧底 |
| `/d help` | 帮助 |

## 配置

服务端配置：`config/deepseekchat-common.toml`

- `api.apiKey`：DeepSeek API 密钥（服务端保存，客户端不会收到）
- `api.model` / `api.baseUrl` / `api.temperature`
- `interaction.*`：实体对话开关、是否要求潜行、冷却、预设列表
- `bubble.*`：气泡开关、时长、距离、背景色
- `commands.*`：是否允许 AI 执行命令、白名单、权限等级
- `chat.*`：历史条数、冷却、广播、语言等

Forge 使用自定义六标签配置页；NeoForge 使用自带配置页 + 预设入口。

## 构建

需要 JDK 17（Forge）/ JDK 21（NeoForge）：

```bash
cd forge-1.20.1 && ./gradlew build
cd neoforge-1.21.1 && ./gradlew build
```

产物在各自 `build/libs/`。开发运行：`gradlew runClient` / `gradlew runServer`（NeoForge 需加 `-I ../tools/init-local-repo.gradle`）。

## 目录

- `common/`：与 Minecraft 无关的核心（配置模型、请求、会话、命令解析）
- `platform-shared/`：两个加载器共用的 Minecraft 侧代码（命令树、交易、配方上下文）
- `forge-1.20.1/`、`neoforge-1.21.1/`：平台实现、网络、界面
- `tools/`：本地构建/启动辅助脚本
- `other/`：测试机器人、代理、临时资料等非发布内容

## 已知限制

- 气泡需要客户端也安装本模组；原版客户端不会显示
- 谁是卧底在没有 API Key 时使用内置词对（可乐/雪碧等），有 Key 时由模型生成
- NeoForge 的配置页是自带页面，无法像 Forge 那样完全自定义

## 许可证

MIT，详见 [LICENSE](LICENSE)。本项目在 AI 辅助下完成。
