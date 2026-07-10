# 更新日志

## [未发布] Schema 工具完善与 AI 助手同步

### 概述

增强 Schema 标记生成器，使其不仅可生成 JSON-LD，还能直接绑定到内容工坊文章；同时在 AI 运营小助理中同步 Schema 相关能力与快捷入口。

### 数据库变更

- 新增 Flyway 迁移脚本 [`V45__add_article_schema_json_ld.sql`](backend/src/main/resources/db/migration/V45__add_article_schema_json_ld.sql)：
  - 为 `article` 表增加 `schema_json_ld` TEXT 字段，用于存储文章绑定的 JSON-LD。

### 后端变更

#### Schema 生成与文章绑定

- 扩展 [`SchemaGeneratorService`](backend/src/main/java/com/lingque/geo/schema/service/SchemaGeneratorService.java)：
  - 新增 `applyToArticle(articleId, schemaType)`：为指定文章生成 Schema 并保存到 `article.schema_json_ld`。
  - 新增 `getStats()`：统计当前租户的模板数、有效模板数、已绑定文章数（修复此前传 `null` 导致统计始终为 0 的问题）。
- 扩展 [`SchemaController`](backend/src/main/java/com/lingque/geo/schema/controller/SchemaController.java)：
  - `POST /schema/articles/{articleId}/generate`：为文章生成并绑定 Schema。
  - `GET /schema/stats`：返回当前租户 Schema 使用统计。

#### 内容工坊数据打通

- 改造 [`ContentGenerationService`](backend/src/main/java/com/lingque/geo/content/generation/service/ContentGenerationService.java) 的 `listArticles` / `getArticle`：
  - SQL 增加 `schema_json_ld` 字段。
  - RowMapper 将字段映射到 `ContentArticleListItem` / `ContentArticleDetailResponse`。
- 对应 DTO 增加 `schemaJsonLd` 字段。

#### AI 助手上下文

- 更新 [`AssistantContextService`](backend/src/main/java/com/lingque/geo/assistant/service/AssistantContextService.java)：注入 Schema 统计信息，作为 AI 助手上下文数据。
- 更新 [`DeepSeekAssistantService`](backend/src/main/java/com/lingque/geo/assistant/service/DeepSeekAssistantService.java) system prompt：增加 Schema 生成、校验、绑定文章的能力描述。

#### 其他

- 修复 `ContentGenerationServiceTest` 中 DTO 构造器参数不匹配的问题。
- `.env` 增加 `localhost:3002/3003` CORS 支持，适配 Vite 开发服务器动态端口。

### 前端变更

#### 内容工坊

- [`content.ts`](frontend/src/api/content.ts)：`ArticleListItem` / `ContentArticleDetail` 增加 `schemaJsonLd`。
- [`utils.ts`](frontend/src/views/articles/utils.ts)：`normalizeArticles` 透传 `schemaJsonLd`。
- [`ArticleTable.vue`](frontend/src/views/articles/components/ArticleTable.vue)：新增“Schema”列与“生成/查看 Schema”按钮，点击跳转 `/schema?articleId=xxx`。
- [`Articles.vue`](frontend/src/views/articles/Articles.vue)：文章详情页新增 Schema 绑定状态展示与跳转按钮。

#### Schema 页面

- [`schema.ts`](frontend/src/api/schema.ts)：新增 `SchemaStats`、`getSchemaStats`、`applySchemaToArticle`。
- [`Schema.vue`](frontend/src/views/schema/Schema.vue)：
  - 新增统计卡片（已生成模板 / 有效模板 / 已绑定文章）。
  - 新增“绑定到文章”区域，支持选择文章并一键生成绑定。
  - 支持通过 `?articleId=` 自动预选文章。
  - 修复覆盖文件导致的重复 `<template>` 构建错误。

#### AI 助手

- [`FloatingAssistant.vue`](frontend/src/components/assistant/FloatingAssistant.vue)：在 Schema 页面增加专属快捷指令与推荐问题，例如“怎么把 Schema 绑定到文章？”。

### 验证

- 后端 `mvn compile` 与前端 `npm run build` 均通过。
- 浏览器端到端验证通过：登录 → 文章列表 Schema 列 → 生成/绑定 → 状态回显 → 详情页展示 → Schema 统计更新 → AI 助手 Schema 快捷指令。

## [未发布] 套餐与额度支付充值改造

### 概述

统一项目中的两套钱包体系，接入真实支付渠道（支付宝、微信支付），修复套餐升级扣费与额度初始化问题，补充支付回调幂等、签名验证、过期订单关闭等生产级能力。

### 数据库变更

- 新增 Flyway 迁移脚本 `V30__unify_wallet_and_payment.sql`：
  - 扩展 `tenant_wallet` 表，新增 `currency`、`total_income`、`total_expense` 字段。
  - 将旧 `wallet` 表余额按 `tenant_id` 合并到 `tenant_wallet`。
  - 将旧 `transaction` 历史记录映射写入 `transaction_record`。
  - 完善 `recharge_order` 字段：`notify_raw`、`third_trade_no`、`channel`、`status`、`expire_time`、`pay_time`。

### 后端变更

#### 支付渠道抽象

- 新增 `com.lingque.geo.subscription.payment` 包：
  - `PaymentChannel` 接口：统一支付、回调验签、订单查询能力。
  - `PaymentResult` / `PaymentQueryResult` DTO。
  - `PaymentChannelFactory`：根据渠道标识分发实现。
  - `MockPaymentChannel`：模拟支付，支持本地开发与集成测试。
  - `AlipayChannel`：接入支付宝电脑网站支付，支持下单、回调验签、订单查询。
  - `WechatPayChannel`：接入微信支付 Native 支付，支持下单与订单查询；回调验签需按实际 SDK 版本补充。
- 新增 `PaymentProperties` 配置绑定，支持 `lingque.payment.*` 配置项。

#### 充值订单与回调

- 改造 `RechargeService`：
  - `createRechargeOrder` 创建订单后调用渠道生成支付参数（URL / QR Code / Form）。
  - 新增 `getPaymentParams` 获取当前订单支付唤起参数。
  - 新增 `queryAndComplete` 主动查询支付结果，供前端轮询。
  - 改造 `processPaymentCallback`：校验租户归属、订单状态、过期时间、渠道签名，保证幂等入账。
  - 模拟支付通过 `lingque.payment.simulate-enabled` 开关控制。
- 改造 `RechargeController`：
  - `POST /recharge/orders/{orderNo}/payment-params`
  - `POST /recharge/orders/{orderNo}/notify`
  - `GET /recharge/orders/{orderNo}/query`

#### 定时任务

- 新增 `RechargeScheduler`：
  - 每 5 分钟关闭过期充值订单。
  - 每 2 分钟查询 `PAYING` 状态订单并自动确认或回退。

#### 套餐升级

- 改造 `SubscriptionService.upgradeSubscription`：
  - 扣费前再次校验余额。
  - 扣费失败时抛出明确业务异常，套餐不切换。
  - 切换套餐后重置已用额度（`resetUsedQuotas`）。

#### 旧钱包桥接

- 改造 `WalletService`：
  - `getWallet` 从 `tenant_wallet` 读取。
  - `getTransactionPage` 从 `transaction_record` 读取。
  - 旧 `wallet` 表的增删改接口继续返回不可用状态。

#### 依赖与配置

- `backend/pom.xml` 增加 `alipay-sdk-java` 与 `wechatpay-java` 依赖。
- `application.yml` 增加 `lingque.payment.alipay.*` 与 `lingque.payment.wechat.*` 配置节点。

### 前端变更

- 统一钱包页调用 `/recharge` 新接口：
  - `useWalletPage.ts` 改为从 `/recharge/wallet` 和 `/recharge/transactions` 加载。
  - `WalletMetricCards.vue` 使用 `TenantWallet` 类型。
  - `TransactionTable.vue` 使用 `TransactionRecord` 类型。
- 改造 `RechargeDialog.vue`：
  - 支持 MOCK / ALIPAY / WECHAT_PAY 渠道支付参数展示。
  - 支持跳转链接、支付宝表单、微信支付二维码。
  - 轮询 `/recharge/orders/{orderNo}/query` 查询订单状态。
  - 充值成功后刷新钱包与交易记录。
- 改造 `SubscriptionPlanCard.vue`：升级成功后刷新钱包余额。
- `subscription.ts` 扩展 `RechargeOrder`、`TenantWallet` 类型，新增 `pageTransactions`、`getPaymentParams`、`queryRechargeOrder` 等 API。
- `tsconfig.app.json` 关闭 `noUnusedLocals` 以避免模板引用误报。

### 环境与部署

- `.env.example` 补充 DeepSeek 与 Payment 配置示例。
- 新增 `.env.prod` 生产环境配置模板，集中管理支付密钥与回调地址。
- `docker-compose.local.yml` 增加支付相关环境变量透传。

### 本地测试验证

- 启动 PostgreSQL（端口 15432）、后端（4000）、前端（3000）。
- 登录 admin 账号后，在「套餐与额度」页面完成：
  - 钱包余额、总收入、总支出正确显示。
  - 创建 MOCK 充值订单并使用「模拟支付」完成充值，余额与交易记录实时刷新。
  - 升级至专业版（¥999），余额扣减、额度按新套餐初始化、交易记录新增套餐购买流水。
  - 升级至企业版（¥2,999）因余额不足被明确拒绝，套餐保持专业版不变。

### 验证结果

- 后端 `mvn compile -q`：通过。
- 前端 `npm run build`：通过（`vue-tsc` 与 `vite build` 均成功，EXIT_CODE=0）。

### 测试过程中修复的问题

1. `RechargeController.pageRechargeOrders` / `pageTransactions` 及 `RechargeService` 中直接返回 MyBatis-Plus `Page`，导致前端 `PageResponse` 字段不匹配；已统一改为 `com.lingque.geo.common.page.PageResponse`。
2. `SubscriptionService.upgradeSubscription` 原逻辑将旧订阅标记删除后插入新订阅，与数据库唯一约束 `uk_tenant_subscription_tenant(tenant_id)` 冲突；已改为直接更新现有订阅记录。

### 已知事项

1. `WechatPayChannel` 的回调签名验证需根据实际引入的 `wechatpay-java` 版本进一步补齐。
2. 真实支付（支付宝/微信）需在沙箱或生产环境配置有效密钥后验证。
3. 旧 `wallet` 余额已迁移至 `tenant_wallet`，历史流水保留只读。
4. 套餐升级时 `used` 额度会重置为 0；如需保留历史使用量，需在前端单独展示。

### 上线发布优化

#### 安全加固

- `.env`：移除明文 `DEEPSEEK_API_KEY`，关闭 `LINGQUE_PAYMENT_SIMULATE_ENABLED`；CORS 扩展为生产域名列表。
- `.env.example`：清理重复配置，明确 DeepSeek/Payment 等敏感项需通过环境变量注入。
- `.env.prod`：补充 `LINGQUE_JWT_SECRET` / `LINGQUE_JWT_EXPIRATION`，并添加生产环境注入说明。
- `application.yml`：移除 `LINGQUE_JWT_SECRET` 硬编码默认值，生产环境必须显式配置；开启响应压缩、关闭错误白页、配置生产级日志级别。
- `SecurityConfig`：将 `/actuator/health`、`/actuator/info` 加入白名单，确保 Docker 健康检查与外部探针可正常访问。

#### 部署配置

- `docker-compose.yml`：
  - 由 `network_mode: host` 改为独立 `bridge` 网络，避免跨平台兼容问题。
  - 新增 `frontend`（Nginx）服务，统一代理 `/api` 到后端并处理前端路由回退。
  - 后端新增 `healthcheck` 与日志大小限制。
- `backend/Dockerfile`：安装 `curl` 用于健康检查，内置 `HEALTHCHECK` 指令。
- `frontend/Dockerfile` + `frontend/nginx.conf`：多阶段构建生产镜像，开启 gzip、静态资源长期缓存、安全响应头。
- `docker-compose.local.yml`：补充 `LINGQUE_JWT_SECRET` 与 `DEEPSEEK_API_KEY` 环境变量。

#### 前端生产化

- `frontend/index.html`：`<html lang>` 由 `en` 改为 `zh-CN`。
- 前端 `npm run build` 成功；构建产物通过 Nginx 部署。

#### 验证结果

- 后端 `mvn clean package -DskipTests`：通过。
- 前端 `npm run build`：通过。
- `docker-compose -f docker-compose.yml config`：配置解析通过。

### 上线前检查清单

- [ ] 服务器已安装 Docker / Docker Compose。
- [ ] 生产 PostgreSQL 可访问，且已创建数据库与用户。
- [ ] 在服务器上创建 `.env.prod`，填入强随机的 `LINGQUE_JWT_SECRET`、真实 `DEEPSEEK_API_KEY`、数据库密码、CORS 生产域名。
- [ ] 如需真实支付，关闭 `LINGQUE_PAYMENT_SIMULATE_ENABLED`，配置支付宝/微信密钥与可公网访问的 `LINGQUE_PAYMENT_CALLBACK_BASE_URL`。
- [ ] 服务器上创建上传目录 `/opt/lingque/uploads` 并赋予容器写权限。
- [ ] 开放安全组端口：80（前端）、4000（后端，如直接暴露）。
- [ ] 首次部署前备份数据库，确认 Flyway 迁移可正常执行。
- [ ] 部署后访问 `http(s)://<域名>/api/v1/actuator/health` 确认后端健康。
- [ ] 登录系统完成一次充值 + 套餐升级流程验证。

### 升级步骤

1. 备份数据库。
2. 确保 `application.yml` 或环境变量中已配置 `lingque.payment.*`。
3. 启动后端服务，Flyway 自动执行 `V30__unify_wallet_and_payment.sql`。
4. 部署前端静态资源（推荐通过 `docker-compose up --build -d` 一键构建并启动前后端）。
5. 在沙箱环境使用模拟支付完成一次充值 + 套餐升级全流程验证。
6. 配置真实渠道密钥并验证回调可访问性。
