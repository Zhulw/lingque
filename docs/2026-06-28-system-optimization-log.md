# 2026-06-28 系统优化与前后端联调日志

## 概述

本次优化目标是让整个系统前后端联合运行，修复所有阻止系统正常启动和使用的编译错误、数据库问题和运行时 Bug。经过全部修复，系统已可在本地完整运行。

---

## 1. 前端编译错误修复

### 1.1 问题描述

7 个 Vue 文件中存在大量中文字符 UTF-8 编码损坏，导致字符串截断和 TypeScript 编译错误，`npm run build` 无法通过。

### 1.2 修复的文件

| 文件 | 修复内容 |
|------|----------|
| `web-app/src/views/Automations.vue` | 修复约 15 处编码损坏的中文字符串（如任务状态、删除确认提示等） |
| `web-app/src/views/Publish.vue` | 修复约 11 处编码损坏字符串（如发布状态标签：待发布、已发布、发布失败、已完成） |
| `web-app/src/views/Records.vue` | 修复约 11 处编码损坏字符串（与 Publish.vue 类似的状态标签问题） |
| `web-app/src/views/Members.vue` | 修复约 16 处编码损坏字符串（包括用户名、状态、最后登录等表头和角色选项） |
| `web-app/src/views/Media.vue` | 修复约 13 处编码损坏字符串（包括媒体资源库标题、第三方媒体、自媒体平台等选项） |
| `web-app/src/views/Monitoring.vue` | 修复约 10 处编码损坏字符串（包括 AI 可见度监测标题、提及率、推荐率等指标） |
| `web-app/src/views/Site.vue` | 修复约 8 处编码损坏字符串（包括品牌知识站标题、状态、SEO 关键词等） |

### 1.3 验证结果

```bash
cd web-app && npm run build
# ✓ vite v8.1.0 building... 
# ✓ built successfully
```

---

## 2. 数据库迁移修复

### 2.1 V7 迁移：补建缺失表

**文件**: `backend/src/main/resources/db/migration/V7__create_missing_tables.sql`

**问题**: Flyway 显示 V1-V6 迁移全部成功，但 `media_outlet`、`publishing_task`、`monitoring_record` 三张表在数据库中不存在。

**原因**: V3 迁移使用 `CREATE TABLE IF NOT EXISTS`，但这些表可能被其他迁移（如 V4）以不同的结构提前创建，导致 V3 跳过了表创建。

**修复**: 创建 V7 迁移，使用 `CREATE TABLE IF NOT EXISTS` 重新创建这三张表及对应索引。

### 2.2 V8 迁移：补充缺失列

**文件**: `backend/src/main/resources/db/migration/V8__add_tenant_id_to_media_outlet.sql`

**问题**: `media_outlet` 表缺少 `tenant_id` 列，但 `MediaOutletEntity` 实体类中定义了 `tenantId` 字段，`DashboardService` 尝试按 `tenant_id` 过滤时抛出 `PSQLException: 字段 "tenant_id" 不存在`。

**修复**:
```sql
ALTER TABLE media_outlet ADD COLUMN IF NOT EXISTS tenant_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_media_outlet_tenant_id ON media_outlet(tenant_id);
ALTER TABLE media_outlet ADD COLUMN IF NOT EXISTS description TEXT;
```

---

## 3. 后端运行时 Bug 修复

### 3.1 UserContext ThreadLocal 泄漏

**文件**: `backend/src/main/java/com/lingque/geo/auth/JwtAuthenticationFilter.java`

**问题**: `JwtAuthenticationFilter` 在 `doFilterInternal()` 中调用 `UserContext.setUserId()`、`UserContext.setTenantId()` 等方法设置 ThreadLocal，但请求结束后从未调用 `UserContext.clear()` 清理，可能导致线程池复用时用户数据串漏。

**修复**: 用 `try-finally` 包裹核心逻辑，确保 `filterChain.doFilter()` 执行完毕后调用 `UserContext.clear()`：

```java
try {
    if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
        if (jwtService.validateToken(jwt, username)) {
            // ... 设置 UserContext ...
        }
    }
    filterChain.doFilter(request, response);
} finally {
    UserContext.clear();
}
```

### 3.2 用户状态检查大小写不匹配

**文件**: `backend/src/main/java/com/lingque/geo/user/service/SysUserService.java`

**问题**:
- 后端 `login()` 方法使用 `"ACTIVE".equals(user.status)` 检查状态（大写）
- 后端 `create()` 方法设置 `entity.status = "ACTIVE"`（大写）
- 前端 `Members.vue` 的状态选项使用 `active`/`inactive`（小写）
- 当用户通过前端编辑状态后，数据库中存的是小写 `active`，导致登录时状态检查失败

**修复**:
- `login()` 中改为 `"ACTIVE".equalsIgnoreCase(user.status)` 大小写不敏感
- `update()` 中将状态统一转为大写：`entity.status = request.status().toUpperCase()`

### 3.3 种子数据角色名不匹配

**文件**: `backend/mock-data/seed-test-user.sql`

**问题**: 种子数据中用户角色为 `ADMIN`，但前端 `MainLayout.vue` 和 `user.ts` 期望的角色值为 `platform-admin`、`client`、`agent`、`media-operator`、`finance`。

**修复**:
- 种子数据角色从 `ADMIN` 改为 `platform-admin`
- 数据库中已有用户也同步更新：`UPDATE sys_user SET role='platform-admin' WHERE username='testuser'`

### 3.4 种子数据密码哈希不匹配

**文件**: `backend/mock-data/seed-test-user.sql`

**问题**: 种子数据中的 BCrypt 哈希 `$2a$10$N9qo8uLOickgx2ZMRZoMye.IjzqAKL9xL5jvMFVdNJHvGCgTq/VEq` 实际对应密码 `password`，而非文档中标注的 `123456`，导致登录时始终返回"密码错误"。

**修复**: 使用 Python `bcrypt` 库生成正确的 `123456` 哈希：
```
$2b$12$e.2n931RJMWF9Mt6QWIN8.svR1iyiK6L10EgllBZ7JA6QZxgPt0oG
```

---

## 4. 前端修复

### 4.1 错误拦截器提取业务错误消息

**文件**: `web-app/src/api/request.ts`

**问题**: 后端返回 400 状态码时，响应体包含 `{ code: 400, message: "密码错误", data: null }`，但前端 Axios 错误拦截器只检查 HTTP 状态码（401/403/500），未从响应体中提取 `message` 字段，导致用户看到的是 `Request failed with status code 400` 而非中文错误提示。

**修复**: 在错误拦截器中提取响应体的 `message` 字段：

```typescript
(error) => {
    if (error.response) {
      const status = error.response.status
      const data = error.response.data as ApiResponse | undefined
      if (status === 401) {
        localStorage.removeItem(TOKEN_KEY)
        localStorage.removeItem('lingque_user')
        window.location.href = '/login'
      }
      // 提取后端返回的业务错误消息
      if (data && data.message) {
        return Promise.reject(new Error(data.message))
      }
    }
    return Promise.reject(error)
  }
```

### 4.2 Members 页面状态值修复

**文件**: `web-app/src/views/Members.vue`

**问题**: 前端使用小写 `active`/`inactive` 作为状态值，与后端大写 `ACTIVE`/`INACTIVE` 不一致。

**修复**:
- 状态下拉选项值改为大写：`ACTIVE` / `INACTIVE`
- 表单初始值改为 `status: 'ACTIVE'`
- 状态显示判断改为大小写不敏感：`user.status?.toLowerCase() === 'active'`

---

## 5. 新增/修改文件清单

### 5.1 新增文件

| 文件路径 | 说明 |
|----------|------|
| `backend/src/main/resources/db/migration/V7__create_missing_tables.sql` | 补建 media_outlet、publishing_task、monitoring_record 三张缺失表 |
| `backend/src/main/resources/db/migration/V8__add_tenant_id_to_media_outlet.sql` | 为 media_outlet 表补充 tenant_id 和 description 列 |

### 5.2 修改文件

| 文件路径 | 修改内容 |
|----------|----------|
| `backend/src/main/java/com/lingque/geo/auth/JwtAuthenticationFilter.java` | 添加 try-finally 清理 UserContext ThreadLocal |
| `backend/src/main/java/com/lingque/geo/user/service/SysUserService.java` | 状态检查改为大小写不敏感，更新时统一转大写 |
| `backend/mock-data/seed-test-user.sql` | 角色改为 platform-admin，密码哈希修正为 123456 |
| `web-app/src/api/request.ts` | 错误拦截器提取后端业务错误消息 |
| `web-app/src/views/Members.vue` | 状态值改为大写，状态显示判断改为大小写不敏感 |
| `web-app/src/views/Automations.vue` | 修复中文编码损坏字符串 |
| `web-app/src/views/Publish.vue` | 修复中文编码损坏字符串 |
| `web-app/src/views/Records.vue` | 修复中文编码损坏字符串 |
| `web-app/src/views/Media.vue` | 修复中文编码损坏字符串 |
| `web-app/src/views/Monitoring.vue` | 修复中文编码损坏字符串 |
| `web-app/src/views/Site.vue` | 修复中文编码损坏字符串 |

---

## 6. 本地启动方式

### 6.1 前置条件

- PostgreSQL 16 运行在本地 127.0.0.1:5432
- 数据库名: `lingque_geo`，用户: `lingque`，密码: `Lq2024!@#$`
- JDK 21+（实际运行环境为 JDK 25）
- Maven 3.9.x
- Node.js 18+

### 6.2 启动后端

```powershell
cd d:\code\lingque\lingque\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.3"
$env:Path = "d:\code\lingque\lingque\apache-maven-3.9.9\bin;" + $env:Path
$env:POSTGRES_PASSWORD = 'Lq2024!@#$'
$env:LINGQUE_UPLOAD_DIR = "d:\code\lingque\lingque\uploads"
mvn spring-boot:run
```

后端地址: http://localhost:4000/api/v1

### 6.3 启动前端

```powershell
cd d:\code\lingque\lingque\web-app
npm run dev
```

前端地址: http://localhost:3000

### 6.4 测试账号

| 字段 | 值 |
|------|------|
| 用户名 | `testuser` |
| 密码 | `123456` |
| 角色 | `platform-admin`（平台管理员） |
| 租户 ID | 1 |

---

## 7. 验证结果

### 7.1 API 端点测试

| 端点 | 方法 | 状态 | 说明 |
|------|------|------|------|
| `/auth/login` | POST | ✓ 成功 | 返回 JWT Token 和用户信息 |
| `/dashboard/stats` | GET | ✓ 成功 | 返回统计数据（文章/媒体/关键词/任务计数） |
| `/users?pageNo=1&pageSize=10` | GET | ✓ 成功 | 返回用户列表，角色和状态正确 |

### 7.2 前端页面测试

| 页面 | URL | 状态 | 说明 |
|------|-----|------|------|
| 登录页 | `/login` | ✓ 正常 | 表单提交成功，跳转 Dashboard |
| 全局驾驶舱 | `/dashboard` | ✓ 正常 | 统计数据从后端加载，显示"早上好，Test User" |
| 成员权限 | `/members` | ✓ 正常 | 用户列表加载，角色标签正确（平台管理员） |
| 媒体资源库 | `/media` | ✓ 正常 | 页面渲染正常，分类筛选器可用 |
| 余额与订单 | `/wallet` | ✓ 正常 | 余额和交易记录从后端加载 |

### 7.3 控制台错误

所有页面均无 JavaScript 控制台错误（仅 Vite 连接的 debug 日志）。

---

## 8. 技术架构概览

```
用户浏览器 (localhost:3000)
    ↓ Vite Dev Server 代理 /api → localhost:4000
Spring Boot 后端 (localhost:4000/api/v1)
    ↓ HikariCP 连接池
PostgreSQL 16 (localhost:5432/lingque_geo)
```

**认证流程**:
```
1. 前端 POST /auth/login {username, password}
2. 后端 BCrypt 验证密码 → 生成 JWT Token
3. 前端存储 Token 到 localStorage
4. 后续请求携带 Authorization: Bearer <token>
5. JwtAuthenticationFilter 解析 Token → 设置 UserContext (ThreadLocal)
6. 请求处理完成后 finally 块清理 UserContext
```
