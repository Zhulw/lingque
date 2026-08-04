# 灵雀 GEO — AI 驱动的 GEO 增长平台

灵雀 GEO 是一款面向企业的 **Generative Engine Optimization（生成式引擎优化）** SaaS 平台，帮助企业品牌在 AI 搜索引擎（如 ChatGPT、Perplexity、Google AI Overview）中获得更高的可见度与推荐排名。

## 核心能力

| 模块 | 说明 |
|------|------|
| **AI 可见度监测** | 定时检测品牌在各大 AI 引擎中的引用、推荐和排名表现 |
| **AI 收录抓取** | 主动抓取 AI 引擎收录内容，分析品牌内容被 AI 引用的情况 |
| **AI 情感与推荐分析** | 利用大模型深度阅读结果，全自动打上正面/中性/负面情感标签及核心推荐标识 |
| **自动化防跌闭环** | 全自动化的每日监控调度任务，一旦品牌可见度下跌，即刻通过站内信触发预警 |
| **E-E-A-T 评分** | 基于 Google E-E-A-T 框架评估内容质量，给出改进建议 |
| **自动优化引擎** | AI 驱动的 SEO/GEO 优化建议，一键应用到内容 |
| **内容工坊** | AI 辅助生成符合 GEO 规范的高质量文章，支持**内容模板**与 **Brand Voice** 一致性 |
| **品牌知识库** | 管理品牌核心知识资产，支持**网页智能采集**、**文件导入**（PDF/Word/TXT/CSV/Markdown）与知识项元数据 |
| **品牌知识站** | 一键生成面向 AI 引擎优化的品牌知识网站 |
| **发布闭环** | 内容创建 → 优化 → 发布 → 监测的完整工作流 |
| **套餐与额度** | SaaS 套餐订阅、钱包充值、原子化额度管控 |
| **AI 助手** | 集成 DeepSeek / Kimi / 通义千问等多家大模型的智能助手 |
| **多语言生成** | 基于跨境 GEO 一键生成多语言内容变体 |

## 技术栈

### 后端

- **Java 21** + **Spring Boot 3.3**
- **MyBatis Plus 3.5** — ORM 与数据访问
- **PostgreSQL 16** — 关系型数据库
- **Flyway** — 数据库版本迁移
- **Spring Security + JWT (HS384)** — 认证与授权
- **DeepSeek / ChatGPT / Claude / Perplexity / Kimi / 通义千问** — 多厂商 LLM 网关
- **Jsoup** — 网页内容抓取与 HTML 清洗
- **支付宝 / 微信支付 SDK** — 在线支付集成
- **Apache POI / PDFBox** — 文档导出
- **Spring Actuator + Prometheus** — 可观测性

### 前端

- **Vue 3.5** + **TypeScript**
- **Vite 8** — 构建工具
- **Pinia** — 状态管理
- **Vue Router 5** — 路由
- **Axios** — HTTP 客户端
- **Element Plus** — UI 组件库

## 项目结构

```
lingque/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/lingque/geo/
│   │   ├── ai/                 # AI 多厂商网关（DeepSeek/Kimi/Qwen...）
│   │   ├── article/            # 文章管理
│   │   ├── assistant/          # AI 助手
│   │   ├── auth/               # JWT 认证 & 安全配置
│   │   ├── automation/         # 自动化任务
│   │   ├── brand/              # 品牌知识库
│   │   ├── common/             # 通用（API 响应、异常、分页）
│   │   ├── content/generation/ # AI 内容生成
│   │   ├── crawler/            # AI 收录抓取及 AI 情感推荐判定
│   │   ├── dashboard/          # 驾驶舱统计
│   │   ├── eeat/               # E-E-A-T 评分
│   │   ├── file/               # 文件上传/下载
│   │   ├── keyword/            # 关键词管理
│   │   ├── knowledge/          # 知识资产 & 网页采集
│   │   ├── competitor/         # 竞品情报
│   │   ├── alert/              # AI 预警
│   │   ├── health/             # 内容健康评分
│   │   ├── crossborder/        # 跨境 GEO
│   │   ├── schema/             # Schema 工具
│   │   ├── log/                # 操作日志
│   │   ├── media/              # 媒体资源
│   │   ├── monitoring/         # AI 可见度自动化调度
│   │   ├── notification/       # 通知中心 (支持可见度暴跌告警)
│   │   ├── optimizer/          # 自动优化引擎
│   │   ├── publishing/         # 文章发布
│   │   ├── recheck/            # 回测诊断
│   │   ├── search/             # 全局搜索
│   │   ├── site/               # 品牌知识站
│   │   ├── subscription/       # 套餐订阅 & 额度 & 充值
│   │   ├── supplier/           # 第三方供应商对接
│   │   ├── tenant/             # 多租户管理
│   │   ├── user/               # 用户管理
│   │   └── visibility/         # 可见度分析
│   └── src/main/resources/
│       ├── db/migration/       # Flyway 迁移脚本
│       └── application.yml     # 应用配置
├── frontend/                   # Vue 3 前端
│   ├── src/
│   │   ├── api/                # API 请求层
│   │   ├── components/         # 公共组件
│   │   ├── layouts/            # 布局组件
│   │   ├── router/             # 路由配置
│   │   ├── stores/             # Pinia 状态管理
│   │   └── views/              # 页面视图
│   └── vite.config.ts
├── docker-compose.yml          # 生产环境编排
├── docker-compose.local.yml    # 本地开发编排
└── .env.example                # 环境变量模板
```

## 快速开始

### 前置要求

- **JDK 21+**
- **Maven 3.9+**
- **Node.js 20+** & npm
- **PostgreSQL 16**（本地或远程）
- **Docker & Docker Compose**（可选，容器化部署时使用）

### 方式一：Docker Compose（推荐）

```bash
# 1. 复制环境变量并修改
cp .env.example .env
# .env 只配置数据库、JWT、存储等服务端基础设施参数。
# 登录后在「个人设置」中配置每个用户自己的 AI 模型与 SMTP 邮箱。

# 2. 启动本地开发环境（含 PostgreSQL）
docker compose -f docker-compose.local.yml up -d

# 3. 启动前端
cd frontend
npm install
npm run dev
```

前端访问 `http://localhost:3000`，后端 API 在 `http://localhost:4000/api/v1`。

### 方式二：本地手动启动

#### 1. 启动 PostgreSQL

```bash
# 使用 Docker 快速启动
docker run -d --name lingque-postgres \
  -e POSTGRES_USER=lingque \
  -e POSTGRES_PASSWORD=lingque_dev \
  -e POSTGRES_DB=lingque_geo \
  -p 5432:5432 \
  postgres:16
```

#### 2. 启动后端

```bash
cd backend

mvn spring-boot:run \
  "-Dspring-boot.run.jvmArguments=\
  -DLINGQUE_JWT_SECRET=your-jwt-secret-at-least-48-bytes-for-hs384 \
  -DPOSTGRES_HOST=localhost \
  -DPOSTGRES_PORT=5432 \
  -DPOSTGRES_USER=lingque \
  -DPOSTGRES_PASSWORD=lingque_dev \
  -DPOSTGRES_DB=lingque_geo \
  -DLINGQUE_UPLOAD_DIR=./uploads \
  -DLINGQUE_PAYMENT_SIMULATE_ENABLED=true"
```

后端启动在 `http://localhost:4000`，Flyway 会自动执行数据库迁移。

#### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

首次登录后，请进入「个人设置 → AI 引擎配置」填写 API Key、Base URL 和模型并执行连通性测试；邮件账号在同页的「通知设置」中配置。配置按用户隔离并加密保存。

前端访问 `http://localhost:3000`，开发服务器自动代理 `/api` 请求到后端。

## 许可证

私有项目，版权所有。

## 更新日志

### 2026-07-23 (最新更新)

#### 新增：智能情感与核心推荐分析 (Phase 2)
在爬虫诊断结果中，全面抛弃了原有的“字符串匹配”机制，改为让 AI 深度阅读大模型平台的内容并进行评估。
- **字段级智能更新**：引入了 `sentimentType` (正面/中性/负面) 和 `isCoreRecommendation` (核心推荐位) 两个深度的 AI 分析维度。
- **界面焕新**：前端报告详情页实时展示视觉高亮标签，品牌在各大模型中的口碑表现一目了然。
- **模型生态扩展**：底座全面支持 DeepSeek, ChatGPT, Claude, Perplexity 等多款国际主流大模型接入，为跨境 GEO 奠定基础。

#### 新增：自动化防跌预警闭环 (Phase 3)
让平台由纯被动的检测工具升级为“自动化的运营小助理”。
- **定时调度引擎**：新增 `VisibilityMonitorScheduler`，在后台静默为系统已录入的品牌每天凌晨自动发起最新一轮抓取任务，全自动复用历史查询与供应商配置。
- **可见度暴跌预警**：在 `CrawlerService` 成功完成抓取后，系统将自动对比该品牌上一期的测试可见度。一旦侦测到推荐率大幅下跌，立马调度 `NotificationService` 实时发出站内告警（VISIBILITY_DROP），打通了业务流的闭环。

### 2026-07-10

#### 新增：品牌知识库 — 网页智能采集
对标 Jasper / Copy.ai 等主流平台，为品牌知识库新增网页爬虫采集功能，用户输入 URL 即可通过 AI 自动提取结构化知识项。

**功能流程：**
1. 用户在品牌知识库页面点击「网页采集」按钮
2. 输入一个或多个 URL（最多 10 个），如官网、产品页、关于我们、FAQ 页面
3. 后端使用 Java HttpClient 抓取网页内容，Jsoup 清洗 HTML 提取纯文本
4. 通过 LLM（AiGateway）从网页内容中提取结构化知识项，支持 6 大分类：
   - `company` — 企业介绍（公司名称、历史、规模、使命等）
   - `product` — 产品/服务信息
   - `advantage` — 核心优势/差异化卖点
   - `case` — 客户案例/成功故事
   - `faq` — 常见问题与解答
   - `term` — 行业术语/专有名词解释
5. 前端展示提取结果预览，用户可勾选/取消/编辑每项
6. 确认后批量导入品牌知识库，自动更新知识完整度指标

#### 新增：内容生成模板化
对标 Jasper / Copy.ai / Writesonic 的模板工作流，在 AI 内容生成中引入 `templateId`，内置 6 个 GEO 内容模板：
- `how-to`, `comparison`, `product-page`, `faq`, `listicle`, `news`

#### 新增：Brand Voice 一致性
在品牌档案中新增 `brandVoice` 字段，用于描述品牌语气、禁用词、目标受众。内容生成时，系统会自动将 Brand Voice 注入 System Prompt，确保输出风格与品牌一致。

#### 新增：知识库文件导入
在网页采集之外，新增 `POST /knowledge/import/file` 文件导入入口，支持 PDF、Word、TXT、CSV、Markdown。

#### 新增：多语言内容生成
基于 `CrossBorderController` 扩展 `POST /cross-border/generate-localized`，可选择已有文章与多个目标市场，一键生成多语言变体并保存为独立文章。

#### 修复：驾驶舱指标数据显示异常
修复了「AI 可见度总分」与品牌提及次数计算逻辑的显示错误。
