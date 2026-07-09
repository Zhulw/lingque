# 更新日志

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

### 升级步骤

1. 备份数据库。
2. 确保 `application.yml` 或环境变量中已配置 `lingque.payment.*`。
3. 启动后端服务，Flyway 自动执行 `V30__unify_wallet_and_payment.sql`。
4. 部署前端静态资源。
5. 在沙箱环境使用模拟支付完成一次充值 + 套餐升级全流程验证。
6. 配置真实渠道密钥并验证回调可访问性。
