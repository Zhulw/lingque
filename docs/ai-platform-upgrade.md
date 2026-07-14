# AI Provider 企业级统一层重构升级文档

## 1. 背景与目标

本次升级将分散在 `visibility`、`assistant`、`content-generation`、`eeat`、`crawler`、`recheck`、`knowledge`、`optimizer` 等模块的 LLM 调用收敛到独立的 `com.lingque.geo.ai` 平台层，解决以下问题：

- Provider 配置硬编码、无法按租户/场景覆盖
- 缺少统一的重试、限流、降级、异常处理
- 缺少全链路调用记录与成本估算
- 缺少 Micrometer 指标监控
- 各业务模块重复实现 AI 调用

## 2. 主要改动

### 2.1 新增 ai-platform 核心域模型

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.model.AiChatRequest` | 统一请求模型，支持 systemPrompt、userPrompt、params、scenario、traceId |
| `com.lingque.geo.ai.model.AiChatResponse` | 统一响应模型，含 provider、model、answer、tokens、durationMs、rawJson、fallback |
| `com.lingque.geo.ai.model.AiScenario` | 调用场景枚举：VISIBILITY、CONTENT_GENERATION、KEYWORD_EXPAND、EEAT、RECHECK、ASSISTANT、CRAWLER、OPTIMIZER |
| `com.lingque.geo.ai.provider.AiProvider` | Provider 统一接口 |
| `com.lingque.geo.ai.exception.AiException` | 统一异常，含 providerCode、scenario、statusCode、retryable、costMs |

### 2.2 统一 Provider 配置模型

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.config.AiProviderProperties` | `@ConfigurationProperties("lingque.ai")` 环境变量默认配置 |
| `com.lingque.geo.ai.config.AiProviderConfig` | 生效配置值对象 |
| `com.lingque.geo.ai.config.AiProviderRegistry` | Provider 注册表 |
| `com.lingque.geo.ai.service.AiProviderConfigService` | 配置解析：环境变量默认 + 数据库按租户覆盖 |
| `visibility_provider_config` 表扩展 | 新增 scenario、api_key_encrypted、cost_per_1k_prompt、cost_per_1k_completion |

配置优先级：**数据库按租户覆盖 > 环境变量默认配置 > 代码默认值**。

### 2.3 重构 OpenAI 兼容 Provider 实现

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.provider.openai.OpenAiCompatibleProvider` | OpenAI 兼容协议基类，统一超时、异常转换、token 解析 |
| `DeepSeekAiProvider` / `KimiAiProvider` / `QwenAiProvider` / `DoubaoAiProvider` / `BaiduAiProvider` / `HunyuanAiProvider` | 各厂商实现，从 `AiProviderConfigService` 读取配置 |
| `com.lingque.geo.visibility.provider.*` | 旧 Provider 与 Factory 标记为 `@Deprecated`，保留一个迭代周期做兼容 |

### 2.4 构建 AI 调用网关

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.gateway.AiGateway` | 统一调用入口，提供场景路由、本地并发限流、失败重试、主备切换、调用记录、降级 |
| `com.lingque.geo.ai.fallback.AiFallbackStrategy` | 降级策略函数式接口 |
| `com.lingque.geo.ai.fallback.AiFallbackRegistry` | 按场景注册降级策略 |

`AiGateway` 内部流程：

1. 根据 scenario 选择可用 Provider 列表（可指定首选 Provider）
2. 本地并发限流（`Semaphore`，按 provider + scenario）
3. 调用 Provider，仅对 `retryable` 异常重试
4. 主 Provider 失败后备到其他可用 Provider
5. 成功/失败统一记录 `ai_api_usage`
6. 全部失败且场景允许时返回降级结果

### 2.5 统一 API 调用记录与成本估算

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.entity.AiApiUsageEntity` | 统一调用记录实体 |
| `com.lingque.geo.ai.mapper.AiApiUsageMapper` | Mapper |
| `com.lingque.geo.ai.usage.AiApiUsageService` | 调用记录服务 |
| `com.lingque.geo.ai.usage.AiCostCalculator` | 按 1K tokens 估算成本 |
| `ai_api_usage` 表 | 新表，记录 tenant_id、user_id、scenario、provider、model、tokens、duration、status、cost |

### 2.6 统一异常处理

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.common.exception.GlobalExceptionHandler` | 新增 `AiException`、`IllegalArgumentException`、`IllegalStateException` 处理器 |

- `AiException.retryable() == true` → 返回 503，提示"AI 服务暂不可用，请稍后重试"
- `AiException.retryable() == false` → 返回 400，返回具体业务错误
- `IllegalArgumentException` / `IllegalStateException` → 返回 400，避免直接 500

### 2.7 接入 Micrometer 指标

| 文件 | 说明 |
|------|------|
| `com.lingque.geo.ai.metrics.AiMetrics` | 记录 `ai.calls.total`、`ai.calls.duration`、`ai.tokens.total` |
| `pom.xml` | 新增 `micrometer-registry-prometheus` |
| `application.yml` | 暴露 `/actuator/prometheus`、`/actuator/metrics` |

指标 tag：

- `ai.calls.total`：provider、model、scenario、status
- `ai.calls.duration`：provider、model、scenario
- `ai.tokens.total`：provider、model、type=prompt|completion

### 2.8 业务模块迁移

以下服务已从旧的 `AiProviderFactory` 迁移到 `AiGateway.invoke`：

| 业务模块 | 服务 | 场景 |
|----------|------|------|
| visibility | `VisibilityAnalysisService` | VISIBILITY |
| visibility | `VisibilityJobRunner` | VISIBILITY |
| crawler | `CrawlerService` | CRAWLER |
| assistant | `DeepSeekAssistantService` | ASSISTANT |
| content generation | `ContentGenerationService` | CONTENT_GENERATION |
| eeat | `EeatService` | EEAT |
| recheck | `ArticleRecheckService` | RECHECK |
| knowledge | `KnowledgeBaseService` | KEYWORD_EXPAND |
| optimizer | `OptimizerService` | OPTIMIZER |

## 3. 配置说明

### 3.1 application.yml

新增 `lingque.ai.providers.*` 节点，同时保留旧 `deepseek.*` 节点做兼容：

```yaml
lingque:
  deepseek:
    api-key: ${DEEPSEEK_API_KEY:}
    base-url: ${DEEPSEEK_BASE_URL:https://api.deepseek.com}
    model: ${DEEPSEEK_MODEL:deepseek-chat}
  ai:
    providers:
      deepseek:
        base-url: ${DEEPSEEK_BASE_URL:https://api.deepseek.com}
        api-key: ${DEEPSEEK_API_KEY:}
        model: ${DEEPSEEK_MODEL:deepseek-chat}
        timeout-seconds: ${DEEPSEEK_TIMEOUT_SECONDS:60}
        max-retries: ${DEEPSEEK_MAX_RETRIES:2}
        concurrency-limit: ${DEEPSEEK_CONCURRENCY_LIMIT:1}
      kimi:
        base-url: ${KIMI_BASE_URL:https://api.moonshot.cn}
        api-key: ${KIMI_API_KEY:}
        ...
```

### 3.2 环境变量

`.env.example` / `.env.prod` 已补充所有厂商配置项：

```bash
# DeepSeek
DEEPSEEK_API_KEY=
DEEPSEEK_BASE_URL=https://api.deepseek.com
DEEPSEEK_MODEL=deepseek-chat
DEEPSEEK_TIMEOUT_SECONDS=60
DEEPSEEK_MAX_RETRIES=2
DEEPSEEK_CONCURRENCY_LIMIT=1

# Kimi / Qwen / Doubao / Baidu / Hunyuan
...
```

## 4. 数据库迁移

新增 Flyway 脚本：

- `V31__expand_ai_provider_config.sql`：扩展 `visibility_provider_config` 表
- `V32__create_ai_api_usage.sql`：创建 `ai_api_usage` 统一调用记录表

部署时会自动执行。

## 5. 验证结果

| 验证项 | 命令 | 结果 |
|--------|------|------|
| 后端编译 | `mvn clean compile -DskipTests` | ✅ BUILD SUCCESS |
| 后端单元测试 | `mvn test -Dtest="AiCostCalculatorTest,AiProviderPropertiesTest"` | ✅ 5 tests passed |
| 前端构建 | `npm run build` | ✅ 成功 |

## 6. 后续建议

1. **生产高可用**：建议至少配置 2 个厂商 API Key，网关会自动在主 Provider 失败时切换到备用 Provider。
2. **分布式限流**：当前为本地 `Semaphore`，多实例部署后可接入 Redis 分布式限流。
3. **成本校准**：当前按 "每 1K tokens" 估算，后续可对接厂商真实账单接口校准。
4. **额度管控**：可基于 `ai_api_usage` 表扩展租户级日限额、月限额控制。
5. **旧代码清理**：保留的 `@Deprecated` 旧 Provider 与 `AiProviderFactory` 可在下一迭代确认无遗漏引用后删除。
