# 2026-06-28 开发日志

## 概述

本次开发的主要目标是：
1. 构建真正的前后端联动项目（从静态HTML到Vue 3项目）
2. 全面排查和修复系统中的Bug
3. 补全未完成的功能模块

---

## 1. 前端项目重构

### 1.1 新建 Vue 3 项目

**项目路径**: `web-app/`

使用 Vite 创建 Vue 3 + TypeScript 项目：
```bash
npm create vite@latest web-app -- --template vue-ts
```

**技术栈**:
- Vue 3 + TypeScript
- Vite 8.x
- Element Plus (UI组件库)
- Vue Router 4 (路由管理)
- Pinia (状态管理)
- Axios (HTTP客户端)

### 1.2 项目结构

```
web-app/
├── src/
│   ├── api/                    # API服务层
│   │   ├── request.ts          # Axios配置 + 拦截器
│   │   ├── auth.ts             # 认证接口
│   │   ├── wallet.ts           # 钱包接口
│   │   ├── dashboard.ts        # 仪表盘接口
│   │   └── article.ts          # 文章接口
│   ├── stores/                 # Pinia状态管理
│   │   └── auth.ts             # 用户认证状态
│   ├── router/                 # 路由配置
│   │   └── index.ts            # 路由表 + 路由守卫
│   ├── layouts/                # 布局组件
│   │   └── MainLayout.vue      # 主布局（侧边栏+顶部导航）
│   ├── views/                  # 页面组件
│   │   ├── Login.vue           # 登录页
│   │   ├── Dashboard.vue       # 仪表盘
│   │   ├── Wallet.vue          # 钱包管理
│   │   └── Articles.vue        # 文章列表
│   ├── styles/                 # 样式文件
│   │   └── main.css            # 全局样式
│   ├── main.ts                 # 应用入口
│   └── App.vue                 # 根组件
├── vite.config.ts              # Vite配置
├── tsconfig.json               # TypeScript配置
└── package.json                # 依赖管理
```

### 1.3 Axios 配置

**文件**: [web-app/src/api/request.ts](file:///d:/code/lingque/lingque/web-app/src/api/request.ts)

**配置说明**:
- baseURL: `/api/v1`（通过Vite代理转发）
- 请求拦截器：自动添加 `Authorization: Bearer ${token}`
- 响应拦截器：401时自动跳转登录页，统一错误处理
- Token 存储：localStorage

**分页响应类型修正**:
```typescript
// 修正前（与后端不匹配）
interface PageResponse<T> {
  list: T[]
  total: number
  pageNo: number
  pageSize: number
  totalPages: number
}

// 修正后（与后端MyBatis-Plus Page一致）
interface PageResponse<T> {
  records: T[]
  total: number
  pageNo: number
  pageSize: number
}
```

### 1.4 Vite 配置

**文件**: [web-app/vite.config.ts](file:///d:/code/lingque/lingque/web-app/vite.config.ts)

**关键配置**:
```typescript
server: {
  host: '0.0.0.0',    // 监听所有地址，解决仅IPv6监听问题
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:4000',
      changeOrigin: true
    }
  }
}
```

**修复的问题**:
- 添加 `host: '0.0.0.0'` 解决 Vite 仅监听 `[::1]:3000`（IPv6）导致无法通过 `localhost:3000` 访问的问题

---

## 2. 前端类型修复（前后端数据结构对齐）

### 2.1 Article 接口修复

**文件**: [web-app/src/api/article.ts](file:///d:/code/lingque/lingque/web-app/src/api/article.ts)

**修复内容**:
- `id` 类型从 `string` 改为 `number`（与后端 Long 类型一致）
- 添加 `tenantId`, `coverImage`, `authorId`, `tags` 字段
- 修正函数参数类型

### 2.2 Dashboard 接口修复

**文件**: [web-app/src/api/dashboard.ts](file:///d:/code/lingque/lingque/web-app/src/api/dashboard.ts)

**原有问题**: 前端定义的 DashboardStats 与后端返回结构完全不匹配

**修正后的结构**:
```typescript
export interface DashboardStats {
  articleCount: number
  mediaCount: number
  keywordCount: number
  taskCount: number
  completedTaskCount: number
  mentionRate: number
  recommendRate: number
  growthRate: number
}
```

### 2.3 Wallet 接口修复

**文件**: [web-app/src/api/wallet.ts](file:///d:/code/lingque/lingque/web-app/src/api/wallet.ts)

**修复内容**:
- Transaction 接口添加 `tenantId`, `balanceBefore`, `description`, `relatedType`, `relatedId`, `createdBy` 字段
- RechargeRequest 字段名 `remark` 改为 `description`（与后端一致）

### 2.4 Wallet 页面修复

**文件**: [web-app/src/views/Wallet.vue](file:///d:/code/lingque/lingque/web-app/src/views/Wallet.vue)

**修复内容**:
- 显示字段从 `remark` 改为 `description`
- 交易类型映射：后端返回大写枚举值（`RECHARGE`, `WITHDRAW` 等）
- 状态映射：后端返回 `COMPLETED`/`PENDING`/`FAILED` 而非中文

### 2.5 Dashboard 页面修复

**文件**: [web-app/src/views/Dashboard.vue](file:///d:/code/lingque/lingque/web-app/src/views/Dashboard.vue)

**修复内容**:
- 完全重写模板以匹配后端返回的简单统计数据
- 删除不再适用的复杂图表和平台数据展示

---

## 3. 后端 Bug 修复

### 3.1 MyBatis-Plus 自动填充处理器

**文件**: [backend/src/main/java/com/lingque/geo/common/config/MyBatisPlusMetaHandler.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/common/config/MyBatisPlusMetaHandler.java)

**问题描述**:
- 所有 Entity 都使用了 `@TableField(fill = FieldFill.INSERT)` 和 `FieldFill.INSERT_UPDATE` 注解
- 但缺少 `MetaObjectHandler` 实现类
- 导致 `created_at` 和 `updated_at` 字段为 null，违反 NOT NULL 约束

**解决方案**:
```java
@Component
public class MyBatisPlusMetaHandler implements MetaObjectHandler {

  @Override
  public void insertFill(MetaObject metaObject) {
    this.strictInsertFill(metaObject, "createdAt", OffsetDateTime.class, OffsetDateTime.now());
    this.strictInsertFill(metaObject, "updatedAt", OffsetDateTime.class, OffsetDateTime.now());
  }

  @Override
  public void updateFill(MetaObject metaObject) {
    this.strictUpdateFill(metaObject, "updatedAt", OffsetDateTime.class, OffsetDateTime.now());
  }
}
```

### 3.2 CORS 配置修复

**文件**: [backend/src/main/java/com/lingque/geo/auth/SecurityConfig.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/auth/SecurityConfig.java)

**问题描述**:
- 最初版本：使用通配符 `*` 且 `allowCredentials(false)`
- 第二个版本：`setAllowedOrigins` 传入数组，类型不匹配导致编译错误
- 还存在重复的 CorsConfig.java 配置冲突

**解决方案**:
```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
  CorsConfiguration configuration = new CorsConfiguration();
  if ("*".equals(allowedOrigins)) {
    configuration.setAllowedOriginPatterns(List.of("*"));
  } else {
    List<String> origins = Arrays.stream(allowedOrigins.split(","))
        .map(String::trim)
        .toList();
    configuration.setAllowedOrigins(origins);
  }
  configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
  configuration.setAllowedHeaders(List.of("*"));
  configuration.setAllowCredentials(true);
  configuration.setMaxAge(3600L);

  UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
  source.registerCorsConfiguration("/**", configuration);
  return source;
}
```

**要点**:
- 使用 `setAllowedOriginPatterns("*")` 配合 `allowCredentials(true)`
- 从配置文件读取 `lingque.cors.allowed-origins`，默认值为 `*`
- 删除了独立的 CorsConfig.java，避免配置冲突

### 3.3 全局异常处理器日志增强

**文件**: [backend/src/main/java/com/lingque/geo/common/exception/GlobalExceptionHandler.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/common/exception/GlobalExceptionHandler.java)

**问题描述**:
- 原 GlobalExceptionHandler 捕获异常但不打日志
- 排查问题时无法定位错误原因

**解决方案**:
- 添加 SLF4J Logger
- `BizException`: warn 级别
- `MethodArgumentNotValidException`: warn 级别
- `Exception`: error 级别（打印完整堆栈）

### 3.4 数据库迁移脚本 V6

**文件**: [backend/src/main/resources/db/migration/V6__fix_automation_is_active.sql](file:///d:/code/lingque/lingque/backend/src/main/resources/db/migration/V6__fix_automation_is_active.sql)

**问题描述**:
- `automation` 表缺少 `is_active` 字段
- 但 `AutomationEntity` 中定义了 `isActive` 属性
- 导致查询时报错：列不存在

**解决方案**:
```sql
ALTER TABLE automation ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT true;
CREATE INDEX IF NOT EXISTS idx_automation_is_active ON automation(is_active);
```

---

## 4. 自动化功能补全

### 4.1 JSON 配置解析

**文件**: [backend/src/main/java/com/lingque/geo/automation/executor/AutomationExecutor.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/automation/executor/AutomationExecutor.java)

**原有问题**: `parseConfig()` 方法直接返回空 Map

**修复**:
```java
@SuppressWarnings("unchecked")
private Map<String, Object> parseConfig(String configJson) {
  if (configJson == null || configJson.isEmpty()) {
    return new HashMap<>();
  }
  try {
    return objectMapper.readValue(configJson, HashMap.class);
  } catch (Exception e) {
    log.warn("解析自动化配置失败: {}", e.getMessage());
    return new HashMap<>();
  }
}
```

### 4.2 媒体同步任务实现

**文件**: [AutomationExecutor.java#L133-L203](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/automation/executor/AutomationExecutor.java#L133-L203)

**功能**:
- 调用 `MeijieheziClient` 获取媒体列表
- 遍历媒体资源，更新或插入到本地 `media_outlet` 表
- 记录同步结果（成功/失败数量）

### 4.3 监测任务实现

**文件**: [AutomationExecutor.java#L205-L235](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/automation/executor/AutomationExecutor.java#L205-L235)

**功能**:
- 根据关键词在指定平台执行监测
- 生成 `MonitoringRecordEntity` 监测记录
- 计算提及率、推荐率等指标

### 4.4 报告生成任务实现

**文件**: [AutomationExecutor.java#L237-L259](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/automation/executor/AutomationExecutor.java#L237-L259)

**功能**:
- 汇总指定时间范围内的监测数据
- 生成统计报告数据
- 返回报告摘要

### 4.5 调度间隔解析

**文件**: [backend/src/main/java/com/lingque/geo/automation/scheduler/AutomationScheduler.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/automation/scheduler/AutomationScheduler.java)

**原有问题**: `parseIntervalMinutes()` 硬编码返回 60 分钟

**修复**:
```java
private int parseIntervalMinutes(String triggerConfig) {
  if (triggerConfig == null || triggerConfig.isEmpty()) {
    return 60;
  }
  try {
    Map<String, Object> config = objectMapper.readValue(triggerConfig, HashMap.class);
    Object interval = config.get("interval");
    if (interval != null) {
      return Integer.parseInt(interval.toString());
    }
  } catch (Exception e) {
    log.warn("解析调度间隔失败，使用默认值60分钟: {}", e.getMessage());
  }
  return 60;
}
```

---

## 5. 媒介盒子 API 响应解析增强

**文件**: [backend/src/main/java/com/lingque/geo/supplier/MeijieheziClient.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/supplier/MeijieheziClient.java)

### 5.1 媒体列表解析

**原有问题**: 直接返回空列表，未解析响应

**修复**: 智能解析多种可能的响应结构
- `data.list` / `data.data` / `list` / `data` 数组
- 字段名多别名匹配（`code`/`media_code`/`id` 等）
- 字段归一化（统一为内部 MediaOutlet 结构）

### 5.2 创建订单解析

**原有问题**: orderId 硬编码为 `PLACEHOLDER_ORDER_ID`

**修复**: 从响应中提取真实订单ID
- 支持 `data.order_id` / `data.id` / `order_id` / `id` 等多种路径

### 5.3 订单状态解析

**原有问题**: 状态固定返回 `UNKNOWN`

**修复**: 智能识别状态并归一化
- 中文状态：待处理 → PENDING, 进行中 → PROCESSING, 已完成 → COMPLETED, 失败 → FAILED
- 英文状态：直接匹配
- 未知状态：返回 UNKNOWN

---

## 6. 操作日志 AOP 切面

### 6.1 操作日志注解

**文件**: [backend/src/main/java/com/lingque/geo/log/annotation/OperationLog.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/log/annotation/OperationLog.java)

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
  String module();
  String operation();
  String description() default "";
}
```

### 6.2 操作日志切面

**文件**: [backend/src/main/java/com/lingque/geo/log/aspect/OperationLogAspect.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/log/aspect/OperationLogAspect.java)

**功能**:
- 拦截标注 `@OperationLog` 的方法
- 自动记录操作人、操作时间、操作模块、请求参数、返回结果
- 异步写入数据库，不影响业务性能

### 6.3 钱包模块应用示例

**文件**: [backend/src/main/java/com/lingque/geo/wallet/WalletController.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/wallet/WalletController.java)

```java
@OperationLog(module = "钱包", operation = "充值", description = "钱包充值")
@PostMapping("/recharge")
public ApiResponse<TransactionResponse> recharge(@RequestBody RechargeRequest request) {
  // ...
}
```

---

## 7. UserContext 增强

**文件**: [backend/src/main/java/com/lingque/geo/auth/UserContext.java](file:///d:/code/lingque/lingque/backend/src/main/java/com/lingque/geo/auth/UserContext.java)

**新增**:
- `username` 线程变量支持
- `setUsername()` / `getUsername()` 方法

**同步更新**:
- `JwtAuthenticationFilter` 中同步设置 username 到 UserContext
- 操作日志切面可以直接获取操作用户名

---

## 8. 新增依赖

### 后端依赖

| 依赖 | 说明 |
|------|------|
| spring-boot-starter-aop | AOP 切面支持（操作日志） |

### 前端依赖

| 依赖 | 说明 |
|------|------|
| vue-router | 路由管理 |
| pinia | 状态管理 |
| axios | HTTP 客户端 |
| element-plus | UI 组件库 |

---

## 9. 新增/修改文件清单

### 9.1 前端 - 新增文件

```
web-app/
├── src/
│   ├── api/
│   │   ├── request.ts
│   │   ├── auth.ts
│   │   ├── wallet.ts
│   │   ├── dashboard.ts
│   │   └── article.ts
│   ├── stores/
│   │   └── auth.ts
│   ├── router/
│   │   └── index.ts
│   ├── layouts/
│   │   └── MainLayout.vue
│   ├── views/
│   │   ├── Login.vue
│   │   ├── Dashboard.vue
│   │   ├── Wallet.vue
│   │   └── Articles.vue
│   ├── styles/
│   │   └── main.css
│   ├── main.ts
│   └── App.vue
├── vite.config.ts
├── tsconfig.app.json (修改)
└── package.json (修改)
```

### 9.2 后端 - 新增文件

```
backend/src/main/java/com/lingque/geo/
├── common/
│   └── config/
│       └── MyBatisPlusMetaHandler.java
├── log/
│   ├── annotation/
│   │   └── OperationLog.java
│   └── aspect/
│       └── OperationLogAspect.java
└── (多个修改文件)
```

### 9.3 数据库 - 新增迁移脚本

```
backend/src/main/resources/db/migration/
└── V6__fix_automation_is_active.sql
```

### 9.4 后端 - 修改文件

| 文件 | 修改内容 |
|------|---------|
| `SecurityConfig.java` | CORS 配置、类型修复 |
| `GlobalExceptionHandler.java` | 添加日志输出 |
| `AutomationExecutor.java` | 实现3种任务执行逻辑、配置解析 |
| `AutomationScheduler.java` | 调度间隔解析 |
| `MeijieheziClient.java` | API 响应解析实现 |
| `WalletController.java` | 添加 @OperationLog 注解 |
| `UserContext.java` | 新增 username 支持 |
| `JwtAuthenticationFilter.java` | 同步设置 username |
| `pom.xml` | 添加 aop 依赖 |

---

## 10. 服务启动信息

### 后端服务
- 地址: http://localhost:4000/api/v1
- 端口: 4000
- Context Path: /api/v1
- 数据库: PostgreSQL 16 (127.0.0.1:5432/lingque_geo)

### 前端服务
- 地址: http://localhost:3000
- 端口: 3000
- API 代理: /api/v1 → http://localhost:4000

### 测试账号
- 用户名: `demo`
- 密码: `demo123`
- 角色: ADMIN

---

## 11. 已验证的接口

| 接口 | 方法 | 状态 |
|------|------|------|
| /auth/register | POST | ✅ 正常 |
| /auth/login | POST | ✅ 正常 |
| /wallet | GET | ✅ 正常 |
| /wallet/recharge | POST | ✅ 正常 |
| /dashboard/stats | GET | ✅ 正常 |

---

## 12. 修复的 Bug 汇总

| 编号 | 模块 | 问题 | 严重程度 |
|------|------|------|---------|
| 1 | 全局 | MyBatis-Plus 自动填充缺失，created_at/updated_at 为 null | 高 |
| 2 | 认证 | CORS 配置错误，前端跨域请求失败 | 高 |
| 3 | 数据库 | automation 表缺少 is_active 字段 | 高 |
| 4 | 自动化 | 三种任务执行逻辑只有占位符 | 高 |
| 5 | 供应商 | 媒介盒子 API 响应解析为空实现 | 高 |
| 6 | 异常 | 全局异常处理器不打日志，无法排错 | 中 |
| 7 | 前端 | 类型定义与后端数据结构不匹配 | 高 |
| 8 | 前端 | Vite 仅监听 IPv6，localhost 无法访问 | 中 |
| 9 | 自动化 | 调度间隔硬编码为60分钟 | 低 |
| 10 | 操作日志 | 只有 Service 没有 AOP 自动记录 | 中 |
