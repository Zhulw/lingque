# 灵雀 GEO

灵雀 GEO（AI Answer Growth OS）是一套面向企业的生成式搜索优化平台，帮助企业将品牌知识、关键词与用户问题转化为可生成、可发布、可监测、可回测的内容资产。

## 核心能力

- 企业知识库：维护企业、产品、优势、案例、资质等可信事实。
- 关键词与目标：配置五类组合词，并维护正式关键词与用户问题。
- GEO 内容工坊：基于知识库和关键词生成结构化内容。
- 全渠道发布：管理官网、公众号及其他内容渠道。
- AI 引擎监测：跟踪不同 AI 搜索平台中的品牌提及与推荐情况。
- 效果回测与归因：分析文章效果、关键词覆盖和转化表现。
- 七步飞轮：从知识建档到内容生成、发布、监测和持续优化。

## 业务流程

```text
企业知识库
    ↓
关键词与用户问题
    ↓
AI 可见度监测
    ↓
GEO 内容创作
    ↓
全渠道发布
    ↓
效果回测
    ↓
数据归因与持续优化
```

## 当前关键词工作区

关键词模块分为两个部分：

### 组合词组

组合词组只保存配置，不直接写入正式词条库。

支持五类词：

1. 地区词
2. 修饰词
3. 核心词
4. 行业词
5. 用户问题

默认组合规则：

```text
1234
134
234
12345
1345
```

### 正式词条库

正式词条统一存储在 `keyword_question_item` 表中，供内容生成和效果回测使用。

支持：

- 手工新增、编辑和删除
- CSV 批量导入
- AI 扩展关键词和用户问题
- 关键词 / 用户问题分类
- 内容生成用途开关
- 效果回测用途开关
- 品牌提及目标
- 意图、主题、场景和优先级管理

组合词组的预览结果不会自动污染正式词条库，只有经过人工确认后才进入正式词条库。

## 技术栈

### 后端

- Java 21
- Spring Boot 3.5
- Spring Security
- MyBatis-Plus
- PostgreSQL
- Flyway
- Redis
- JWT
- Springdoc OpenAPI

### 前端

- Vue 3
- TypeScript
- Vite
- Vue Router
- Pinia
- Element Plus
- ECharts

### 发布助手

`publisher-agent` 是可选的本地发布助手，用于连接用户自己的内容平台账号。

平台账号凭据、Cookie 和浏览器配置只保存在用户本机，不上传到灵雀服务器。

## 项目结构

```text
lingque/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/
│   │   └── com/lingque/geo/
│   │       ├── knowledge/   # 企业知识库
│   │       ├── keyword/     # 关键词与用户问题
│   │       ├── content/     # 内容生成
│   │       ├── publishing/  # 内容发布
│   │       ├── visibility/  # AI 可见度监测
│   │       ├── recheck/     # 效果回测
│   │       └── growth/      # 增长与自动化
│   └── src/main/resources/
│       └── db/migration/    # Flyway 数据库迁移
├── frontend/                # Vue 前端
├── publisher-agent/         # 本地发布助手
├── scripts/                 # 运维脚本
└── docker-compose.yml       # Docker 部署配置
```

## 运行容器

生产环境默认运行三个容器：

| 容器 | 作用 |
|---|---|
| `lingque-frontend` | Nginx 托管前端并代理 API |
| `lingque-backend` | Spring Boot 后端服务 |
| `lingque-redis` | 缓存、JWT 黑名单、限流和分布式任务锁 |

PostgreSQL 由外部数据库环境提供。

## 环境变量

生产环境必须通过 `.env` 注入配置，禁止将真实密钥提交到仓库。

至少需要配置：

```dotenv
POSTGRES_HOST=数据库地址
POSTGRES_PORT=5432
POSTGRES_DB=lingque_geo
POSTGRES_USER=数据库用户
POSTGRES_PASSWORD=数据库密码

REDIS_HOST=redis
REDIS_PORT=6379
REDIS_PASSWORD=

LINGQUE_JWT_SECRET=至少32字节的随机密钥
LINGQUE_CONFIG_ENCRYPTION_KEY=配置加密密钥

CORS_ALLOWED_ORIGINS=https://www.example.com
```

AI 服务、验证码和第三方平台配置也应通过环境变量提供。

## 本地开发

### 启动后端

```bash
cd backend

mvn -B -s mvn-settings.xml -DskipTests package
```

### 启动前端

```bash
cd frontend

npm ci
npm run dev
```

### 前端构建检查

```bash
cd frontend

npm run build
```

## Docker 部署

```bash
docker compose build backend frontend
docker compose up -d --no-deps backend frontend
```

查看容器状态：

```bash
docker compose ps
```

检查后端健康状态：

```bash
curl -fsS http://127.0.0.1:4000/api/v1/health
```

后端 API 默认前缀：

```text
/api/v1
```

## 数据库迁移

数据库结构由 Flyway 管理，迁移文件位于：

```text
backend/src/main/resources/db/migration/
```

当前关键词工作区迁移：

```text
V20260905_1__create_keyword_workspace.sql
```

该迁移负责：

- 恢复正式关键词问题库
- 创建 `keyword_group`
- 补充正式词条用途字段
- 兼容旧 `keyword` 表中的有效数据
- 不写入模拟行业模板或演示数据

已经执行过的历史迁移文件不要删除或修改，否则可能导致 Flyway 校验失败。

## 开发约定

- 按业务领域组织代码，避免继续创建重复的平行模块。
- `keyword_question_item` 是正式词条库，不再创建第三套关键词表。
- `keyword_group` 只保存组合配置和预览规则。
- 前端页面应优先保持信息清晰，避免无真实数据支撑的宣传卡片和模拟统计。
- 所有生产密钥、数据库密码和第三方 API 密钥不得提交到 Git。
- 涉及数据库结构的调整必须新增迁移，不修改历史迁移。
- 删除旧模块前，必须确认没有后端服务、前端页面或定时任务继续引用。

## 当前开发状态

项目目前处于持续重构阶段，重点方向包括：

- 简化工作台导航
- 统一企业知识库、关键词和内容生成流程
- 删除重复实现和模拟数据
- 拆分过大的前端页面和后端服务
- 完善内容发布、监测和效果回测闭环
