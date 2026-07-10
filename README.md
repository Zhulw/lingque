# 灵雀 GEO — AI 驱动的 GEO 增长平台

灵雀 GEO 是一款面向企业的 **Generative Engine Optimization（生成式引擎优化）** SaaS 平台，帮助企业品牌在 AI 搜索引擎（如 ChatGPT、Perplexity、Google AI Overview）中获得更高的可见度与推荐排名。

## 核心能力

| 模块 | 说明 |
|------|------|
| **AI 可见度监测** | 定时检测品牌在各大 AI 引擎中的引用、推荐和排名表现 |
| **AI 收录抓取** | 主动抓取 AI 引擎收录内容，分析品牌内容被 AI 引用的情况 |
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
- **DeepSeek / Kimi / 通义千问 / 豆包 / 文心 / 混元** — 多厂商 LLM 网关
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
│   │   ├── crawler/            # AI 收录抓取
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
│   │   ├── monitoring/         # AI 可见度监测
│   │   ├── notification/       # 通知中心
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
# 编辑 .env，填入 DEEPSEEK_API_KEY 等必要配置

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
  -DDEEPSEEK_API_KEY=your-deepseek-api-key \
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

前端访问 `http://localhost:3000`，开发服务器自动代理 `/api` 请求到后端。

## 环境变量

复制 `.env.example` 为 `.env`，按需配置：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `POSTGRES_HOST` | 数据库地址 | `127.0.0.1` |
| `POSTGRES_PORT` | 数据库端口 | `5432` |
| `POSTGRES_DB` | 数据库名 | `lingque_geo` |
| `POSTGRES_USER` | 数据库用户 | `lingque` |
| `POSTGRES_PASSWORD` | 数据库密码 | — |
| `LINGQUE_JWT_SECRET` | JWT 签名密钥（HS384，≥48字节） | — |
| `DEEPSEEK_API_KEY` | DeepSeek API Key | — |
| `LINGQUE_UPLOAD_DIR` | 文件上传目录 | `/opt/lingque/uploads` |
| `LINGQUE_PAYMENT_SIMULATE_ENABLED` | 模拟支付开关 | `false` |

多厂商 AI 配置（Kimi / 通义千问 / 豆包 / 文心 / 混元）详见 `.env.example`。

## API 文档

启动后端后访问 Swagger UI：

```
http://localhost:4000/api/v1/swagger-ui.html
```

## 生产部署

```bash
# 构建并启动所有服务
docker compose up -d --build

# 查看日志
docker compose logs -f backend
```

生产环境**必须**：
- 配置真实的 `LINGQUE_JWT_SECRET`（≥48 字节随机字符串）
- 关闭模拟支付 `LINGQUE_PAYMENT_SIMULATE_ENABLED=false`
- 配置支付宝或微信支付真实密钥
- 使用外部托管的 PostgreSQL（RDS / Cloud SQL）

## 许可证

私有项目，版权所有。

## 更新日志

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

**技术实现：**

| 层次 | 文件 | 说明 |
|------|------|------|
| 后端 API | `WebCrawlController.java` | `POST /knowledge/web-crawl/extract`（预览）<br>`POST /knowledge/web-crawl/import`（导入） |
| 后端服务 | `WebCrawlService.java` | HttpClient 抓取 + Jsoup 清洗 + AiGateway LLM 提取 + 批量入库 |
| 后端 DTO | `WebCrawlRequest.java` / `WebCrawlResult.java` | 请求/响应数据传输对象 |
| AI 场景 | `AiScenario.WEB_CRAWL` | 新增 AI 调用场景，复用统一网关限流与成本核算 |
| 前端 API | `knowledge.ts` | `extractKnowledgeFromUrls` / `importCrawledKnowledge` |
| 前端组件 | `WebCrawlDialog.vue` | 三步式采集对话框（输入 URL → 预览勾选 → 导入完成） |
| 前端集成 | `BrandKnowledgeSection.vue` / `Brand.vue` | 新增采集按钮与对话框集成 |

#### 新增：内容生成模板化

对标 Jasper / Copy.ai / Writesonic 的模板工作流，在 AI 内容生成中引入 `templateId`，内置 6 个 GEO 内容模板：

| 模板 ID | 名称 | 适用场景 |
|---------|------|----------|
| `how-to` | How-to 指南 | 教程、操作步骤 |
| `comparison` | 对比评测 | 产品/方案对比 |
| `product-page` | 产品页 | 产品详情与卖点 |
| `faq` | FAQ 合集 | 常见问题解答 |
| `listicle` | 清单/Listicle | 要点清单类内容 |
| `news` | 新闻稿 | 品牌动态发布 |

**前端**：`Articles.vue` 新增模板选择器，生成请求自动携带 `templateId`。
**后端**：`ContentTemplateService` 内置模板；`ContentGenerationService` 将模板指令注入 System/User Prompt；`GET /content/templates` 返回模板列表。

#### 新增：Brand Voice 一致性

在品牌档案中新增 `brandVoice` 字段，用于描述品牌语气、禁用词、目标受众。内容生成时，系统会自动将 Brand Voice 注入 System Prompt，确保输出风格与品牌一致。

**前端**：`BrandProfileDialog.vue` 新增 Brand Voice 文本域。
**后端**：`BrandProfileEntity` / DTO 扩展 `brandVoice`；`ContentGenerationService.buildSystemPrompt/buildUserPrompt` 注入 Brand Voice 指令。

#### 新增：知识库文件导入

在网页采集之外，新增 `POST /knowledge/import/file` 文件导入入口，支持：

- PDF（Apache PDFBox）
- Word（Apache POI）
- TXT / CSV / Markdown

导入后写入 `brand_knowledge_item`，自动记录 `source_type='file'`、`source_url`、`tags`、`version`、`citation_count` 等元数据。

**前端**：`BrandKnowledgeSection.vue` 可扩展「文件导入」按钮（当前后端 API 已就绪）。
**后端**：`KnowledgeImportController` / `KnowledgeImportService` 实现文本提取与入库；`KnowledgeBaseService` 返回扩展字段；Flyway `V41__extend_knowledge_item_metadata.sql` 扩展表结构。

#### 新增：多语言内容生成

基于 `CrossBorderController` 扩展 `POST /cross-border/generate-localized`，可选择已有文章与多个目标市场（`localeIds`），一键生成多语言变体并保存为独立文章。

**后端**：`CrossBorderGeoService.generateLocalizedContent` 复用 `ContentGenerationService`，注入目标市场语言与本地化要求。

#### 修复：驾驶舱指标数据显示异常

- **问题**：「AI 可见度总分」显示为 `5510%`（实际应为 `55.1%`），品牌提及次数显示不正确
- **原因**：后端返回的 `recommendRate` 已是百分比值，前端又乘以 100 导致二次换算
- **修复**：后端 `DashboardService` 新增 `totalMentions` 字段返回；前端 `dashboard.ts` 去掉多余的 `* 100`，改用 `totalMentions` 映射品牌提及次数
