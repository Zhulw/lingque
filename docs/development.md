# 灵雀 GEO 增长平台开发与部署说明

## 1. 项目定位

灵雀 GEO 增长平台当前采用本地开发、GitHub 私有仓库管理代码、阿里云服务器 Docker 部署的开发模式。

当前主线流程：

```text

本地 IDEA 开发

→ Git 提交

→ GitHub 私有仓库

→ 服务器 git pull

→ Docker Compose 构建与启动

→ Nginx 对外提供访问

```

当前服务器访问地址：

```text

http://www.lingquegeo.com

http://www.lingquegeo.com/api/v1/health

```

---

## 2. 代码目录

本地开发目录：

```text

D:\\code\\lingque

```

服务器部署目录：

```text

/opt/lingque

```

远程仓库：

```text

https://github.com/Zhulw/lingque

```

主要目录：

```text

lingque

├─ backend              Java Spring Boot 后端

├─ frontend             前端静态页面 / 前端资源

├─ docs                 项目文档

├─ docker-compose.yml   Docker Compose 配置

├─ deploy.sh            服务器一键部署脚本

└─ .gitignore           Git 忽略规则

```

不要手动修改或提交以下运行产物：

```text

backend/target/

backend/app.jar

logs/

uploads/

node\_modules/

.idea/

```

---

## 3. 本地开发环境

本地主要使用：

```text

IntelliJ IDEA

JDK 21 或更高兼容版本

Maven

Git

PowerShell

```

Java 后端入口：

```text

backend/src/main/java/com/lingque/geo/LingqueGeoApiApplication.java

```

后端配置文件：

```text

backend/src/main/resources/application.yml

```

本地后端默认地址：

```text

http://localhost:4000/api/v1

```

健康检查接口：

```text

http://localhost:4000/api/v1/health

```

---

## 4. 本地连接服务器数据库

当前本地不单独安装 PostgreSQL，而是通过 SSH 隧道连接服务器数据库。

本地新开 PowerShell 窗口：

```powershell

ssh -L 15432:127.0.0.1:5432 root@47.97.188.106

```

这个窗口保持不关闭。

IDEA 运行配置中使用环境变量：

```text

SERVER\_PORT=4000

POSTGRES\_HOST=127.0.0.1

POSTGRES\_PORT=15432

POSTGRES\_DB=lingque\_geo

POSTGRES\_USER=lingque

POSTGRES\_PASSWORD=<数据库密码>

LINGQUE\_UPLOAD\_DIR=D:/code/lingque/uploads

```

说明：

```text

本地 Java 后端连接 127.0.0.1:15432

SSH 隧道把请求转发到服务器 127.0.0.1:5432

PostgreSQL 不需要暴露公网端口

```

---

## 5. 本地开发流程

每次开始开发前：

```powershell

cd D:\\code\\lingque

git pull

git status

```

打开数据库 SSH 隧道：

```powershell

ssh -L 15432:127.0.0.1:5432 root@47.97.188.106

```

使用 IDEA 启动：

```text

LingqueGeoApiApplication

```

测试本地接口：

```text

http://localhost:4000/api/v1/health

```

修改代码后，先本地验证，再提交：

```powershell

git status

git add .

git commit -m "feat: xxx"

git push

```

提交信息建议：

```text

feat: 新功能

fix: 修复问题

refactor: 重构

docs: 文档

chore: 配置、构建、清理

```

---

## 6. 服务器部署流程

服务器登录：

```powershell

ssh root@47.97.188.106

```

进入项目目录：

```bash

cd /opt/lingque

```

推荐使用一键部署脚本：

```bash

bash deploy.sh

```

`deploy.sh` 会自动执行：

```text

1. 检查 Git 状态

2. 从 GitHub 拉取最新代码

3. 使用 docker-compose 重新构建并启动后端

4. 显示容器状态

5. 检查服务器本机健康接口

6. 检查公网健康接口

```

手动部署命令如下：

```bash

cd /opt/lingque

git pull

docker-compose up -d --build

docker logs -f lingque-backend

```

接口验证：

```bash

curl http://127.0.0.1:4000/api/v1/health

curl http://www.lingquegeo.com/api/v1/health

```

---

## 7. Docker 后端管理

当前后端由 Docker Compose 管理。

容器名：

```text

lingque-backend

```

查看容器：

```bash

docker ps

```

查看后端日志：

```bash

docker logs -f lingque-backend

```

重启后端：

```bash

cd /opt/lingque

docker-compose restart backend

```

停止后端：

```bash

cd /opt/lingque

docker-compose down

```

重新构建并启动：

```bash

cd /opt/lingque

docker-compose up -d --build

```

当前服务器使用的是旧版 Docker Compose 命令：

```bash

docker-compose

```

不是新版：

```bash

docker compose

```

---

## 8. 当前运行架构

线上请求链路：

```text

用户浏览器

→ www.lingquegeo.com

→ Nginx

→ 127.0.0.1:4000

→ Docker 容器 lingque-backend

→ Spring Boot 后端

→ PostgreSQL

```

本地开发链路：

```text

本地 IDEA

→ localhost:4000

→ Spring Boot 后端

→ SSH 隧道 localhost:15432

→ 服务器 PostgreSQL 5432

```

代码同步链路：

```text

本地 D:\\code\\lingque

→ git push

→ GitHub 私有仓库

→ 服务器 git pull

→ docker-compose up -d --build

```

---

## 9. 常见问题

### 9.1 本地 `git status` 提示不是 Git 仓库

需要确认当前目录是：

```powershell

cd D:\\code\\lingque

```

而不是其他备份目录。

---

### 9.2 本地后端启动卡在 HikariPool

通常是数据库连接问题。需要确认 SSH 隧道已打开：

```powershell

ssh -L 15432:127.0.0.1:5432 root@47.97.188.106

```

并确认 IDEA 环境变量里：

```text

POSTGRES\_PORT=15432

```

---

### 9.3 Docker 构建报 `release version 21 not supported`

说明 Dockerfile 使用的 JDK 版本低于项目要求。当前项目需要 Java 21，Dockerfile 应使用：

```text

maven:3.9.9-eclipse-temurin-21

eclipse-temurin:21-jre

```

---

### 9.4 服务器 `git pull` 被本地修改阻止

先查看：

```bash

git status

```

如果只是服务器临时权限或无效改动，可以谨慎执行：

```bash

git reset --hard HEAD

git pull

```

不要在服务器直接修改业务代码。

---

## 10. 新增模块与能力说明

近期为对标 Jasper / Copy.ai / Writesonic 等内容型 GEO 平台，落地了以下内容生成与品牌知识库增强：

### 10.1 内容生成模板化

- 后端内置 6 个 GEO 模板：`how-to`、`comparison`、`product-page`、`faq`、`listicle`、`news`
- 接口：`GET /api/v1/content/templates` 获取模板列表
- 生成接口 `POST /api/v1/content/generations` 支持 `templateId` 参数
- 关键类：`ContentTemplateService`、`ContentGenerationService`

### 10.2 Brand Voice 一致性

- 品牌档案新增 `brandVoice` 字段（JSON 文本）
- 内容生成时自动注入 System Prompt，控制语气、禁用词、目标受众
- 关键类：`BrandProfileService`、`ContentGenerationService`

### 10.3 知识库文件导入

- 接口：`POST /api/v1/knowledge/import/file`（multipart/form-data）
- 支持 PDF、Word（DOC/DOCX）、TXT、CSV、Markdown
- 关键类：`KnowledgeImportController`、`KnowledgeImportService`
- 依赖：Apache PDFBox、Apache POI（已包含在 `backend/pom.xml`）

### 10.4 多语言内容生成

- 接口：`POST /api/v1/cross-border/generate-localized`
- 基于已有文章与目标市场生成多语言变体
- 关键类：`CrossBorderController`、`CrossBorderGeoService`

### 10.5 冒烟测试脚本

本地回归可执行：

```powershell

.\api-smoke-test.ps1

```

该脚本会验证健康检查、登录以及 20+ 核心模块 GET/POST 接口是否返回 5xx。

---

## 11. 开发原则

1. 本地 IDEA 是开发环境。

2. GitHub 是代码版本中心。

3. 服务器只负责部署和运行。

4. 不直接在服务器修改源码。

5. 每次上线前先本地测试，再提交，再部署。

6. Docker Compose 是当前后端启动方式。

7. Nginx 和 PostgreSQL 暂时仍运行在服务器宿主机。

8. 敏感配置后续应逐步迁移到 `.env` 或服务器环境变量中。

