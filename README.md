# 灵雀 GEO — AI 驱动的 GEO 增长平台

灵雀 GEO 是一款面向企业的 **Generative Engine Optimization（生成式引擎优化）** SaaS 平台。

**国内首个把「AI 引擎监测 → 优化建议 → 内容生成 → 发布 → 引用归因」做成完整闭环的平台。**
今天发的内容，7 天后能看到 AI 答案里的位置变化。

## 核心能力（GEO 闭环）

| 能力 | 说明 |
|---|---|
| **AI 引擎监测** | 定时在 DeepSeek、ChatGPT、Claude、Perplexity、Kimi、通义千问、豆包等真实 AI 引擎上检索品牌问题，记录可见度、提及率、推荐位 |
| **AI 收录检测** | 主动抓取 AI 引擎结果，分析品牌内容被引用与排名情况 |
| **内容回测** | 发布后自动追踪 AI 答案中的位置变化，量化每次优化的效果 |
| **AI 引用归因** | 把 AI 答案引流到官网的访问与转化连接成可证明的成果报告 |
| **跨境 GEO** | 多语言、多地区版本，覆盖海外 AI 引擎（Claude、Perplexity 等） |
| **关键词与 Prompt 库** | 管理客户在 AI 中真实搜索的问题，作为内容生成的输入 |
| **竞品差距** | 监控竞品被推荐、我没被推荐的问题，识别 GEO 机会 |
| **优化建议** | 基于诊断结果生成 GEO 优化方案，一键应用到内容 |
| **内容创作** | AI 辅助生成符合 GEO 规范的高质量文章，支持内容模板与 Brand Voice 一致性 |
| **发布中心** | 一键发布到站内与外部渠道，支持自动发布 |
| **品牌事实库** | 管理品牌核心知识资产（企业介绍、产品、案例、FAQ 等） |
| **E-E-A-T 证据库** | 评估品牌在经验、专业、权威、可信四个维度的表现，给出改进建议 |
| **实时预警** | 可见度暴跌、AI 负面提及的实时站内通知 |
| **套餐与额度** | SaaS 套餐订阅、钱包充值、原子化额度管控 |

## 工作台导航（精简后：3 分组 · 12 入口）

```
工作台
├─ AI 可见度总览
├─ 实时预警
└─ 检测任务

AI 可见度
├─ 多引擎诊断
├─ AI 收录检测
├─ 内容回测
├─ AI 引用归因
└─ 跨境 GEO

内容与资产
├─ 关键词与 Prompt 库
├─ 竞品差距
├─ 优化建议
├─ 内容创作
├─ 发布中心
├─ 品牌事实库
└─ E-E-A-T 证据库
```

设置类入口：企业认证、成员权限、套餐与额度、个人设置、审计日志、企业登录 SSO、集成中心、系统健康。

## 技术栈

### 后端

- **Java 21** + **Spring Boot 3.3**
- **MyBatis Plus 3.5** — ORM 与数据访问
- **PostgreSQL 16** — 关系型数据库
- **Flyway** — 数据库版本迁移
- **Spring Security + JWT (HS384)** — 认证与授权
- **DeepSeek / ChatGPT / Claude / Perplexity / Kimi / 通义千问** — 多厂商 LLM 网关（按用户配置）
- **Jsoup** — 网页内容抓取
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
│   │   ├── ai/                 # AI 多厂商网关
│   │   ├── article/            # 文章管理
│   │   ├── assistant/          # AI 助手
│   │   ├── auth/               # JWT 认证
│   │   ├── automation/         # 自动化任务
│   │   ├── brand/              # 品牌知识库
│   │   ├── common/             # 通用能力
│   │   ├── content/generation/ # AI 内容生成
│   │   ├── crawler/            # AI 收录抓取与情感判定
│   │   ├── dashboard/          # 驾驶舱统计
│   │   ├── eeat/               # E-E-A-T 评分
│   │   ├── file/               # 文件管理
│   │   ├── keyword/            # 关键词管理
│   │   ├── knowledge/          # 知识资产
│   │   ├── log/                # 操作日志
│   │   ├── media/              # 媒体资源
│   │   ├── monitoring/         # AI 可见度监测调度
│   │   ├── notification/       # 通知中心
│   │   ├── optimizer/          # 自动优化引擎
│   │   ├── publishing/         # 发布
│   │   ├── recheck/            # 回测
│   │   ├── search/             # 全局搜索
│   │   ├── site/               # 品牌知识站
│   │   ├── subscription/       # 套餐订阅
│   │   ├── supplier/           # 第三方供应商
│   │   ├── tenant/             # 多租户
│   │   ├── user/               # 用户管理
│   │   └── visibility/         # 可见度分析
│   └── src/main/resources/
│       ├── db/migration/       # Flyway 迁移
│       └── application.yml
├── frontend/                   # Vue 3 前端
│   ├── src/
│   │   ├── api/                # API 层
│   │   ├── components/         # 公共组件
│   │   ├── layouts/            # 布局
│   │   ├── router/             # 路由
│   │   ├── stores/             # Pinia
│   │   └── views/              # 视图（28 个）
│   └── vite.config.ts
├── docker-compose.yml
├── docker-compose.local.yml
└── .env.example
```

## 快速开始

### 前置要求

- **JDK 21+**
- **Maven 3.9+**
- **Node.js 20+** & npm
- **PostgreSQL 16**
- **Docker & Docker Compose**（可选）

### 方式一：Docker Compose（推荐）

```bash
cp .env.example .env
# .env 只配置数据库、JWT、存储等基础设施参数
# 登录后在「个人设置」中配置每个用户自己的 AI 模型与 SMTP 邮箱

docker compose -f docker-compose.local.yml up -d

cd frontend
npm install
npm run dev
```

前端访问 `http://localhost:3000`，后端 API 在 `http://localhost:4000/api/v1`。

### 方式二：本地手动启动

```bash
# PostgreSQL
docker run -d --name lingque-postgres \
  -e POSTGRES_USER=lingque \
  -e POSTGRES_PASSWORD=lingque_dev \
  -e POSTGRES_DB=lingque_geo \
  -p 5432:5432 \
  postgres:16

# 后端
cd backend
mvn spring-boot:run \
  "-Dspring-boot.run.jvmArguments=\
  -DLINGQUE_JWT_SECRET=your-jwt-secret-at-least-48-bytes-for-hs384 \
  -DPOSTGRES_HOST=localhost \
  -DLINGQUE_UPLOAD_DIR=./uploads \
  -DLINGQUE_PAYMENT_SIMULATE_ENABLED=true"

# 前端
cd frontend && npm install && npm run dev
```

首次登录后，请进入「个人设置 → AI 引擎配置」填写 API Key、Base URL 和模型并执行连通性测试；邮件账号在同页的「通知设置」中配置。配置按用户隔离并加密保存。

## 许可证

私有项目，版权所有。
