# 2026-06-27 开发日志

## 1. 完成的未完成功能

### 1.1 Dashboard 数据修复
- 修复了 `DashboardService` 中的数据统计逻辑
- 添加了 `MediaOutletEntity` 的 `tenantId` 字段和 getter/setter

### 1.2 Wallet 钱包功能
- 实现了充值接口 (`POST /wallet/recharge`)
- 实现了提现接口 (`POST /wallet/withdraw`)
- 实现了冻结余额接口 (`POST /wallet/freeze`)
- 实现了解冻余额接口 (`POST /wallet/unfreeze`)
- 实现了钱包信息查询 (`GET /wallet`)
- 实现了交易记录列表 (`GET /wallet/transactions`)
- 实现了单笔交易详情 (`GET /wallet/transactions/{id}`)

### 1.3 Supplier 供应商集成
- 完成了媒介盒子供应商集成
- 实现了 `MeijieheziClient` 客户端
- 实现了媒体资源同步、订单创建、订单状态查询等功能

### 1.4 Automation 自动化任务
- 完成了自动化任务的创建、更新、删除、执行等功能
- 实现了 `AutomationScheduler` 定时任务调度
- 实现了 `AutomationExecutor` 任务执行器

### 1.5 Global Search 全局搜索
- 完成了全局搜索功能，支持文章、媒体、关键词等多类型搜索
- 修复了 `SearchService` 中的编译错误

### 1.6 Notifications 通知功能
- 创建了通知表 (`V5__create_notification_table.sql`)
- 实现了通知的创建、查询、标记已读等功能
- 添加了 `NotificationEntity` 的 getter/setter

---

## 2. Mock 数据准备

为测试充值和提现接口，创建了以下 Mock 数据文件：

### 2.1 SQL 测试数据
**文件**: `backend/mock-data/seed-test-user.sql`

内容：
- 测试租户: ID=1, 名称="测试租户"
- 测试用户: 用户名=`testuser`, 密码=`123456` (BCrypt加密), 角色=ADMIN
- 用户关联到 tenant_id=1

### 2.2 HTTP 测试请求
**文件**: `backend/mock-data/wallet-test.http`

包含完整的钱包接口测试请求：
- 登录获取 Token
- 获取钱包信息
- 充值测试
- 提现测试
- 冻结余额测试
- 解冻余额测试
- 获取交易记录列表
- 获取单笔交易详情

### 2.3 JWT Token 生成脚本
**文件**: `backend/mock-data/generate-jwt-for-test.py`

用于快速生成测试用的 JWT Token。

---

## 3. 编译错误修复

### 3.1 Entity 类 getter/setter 添加
为以下 Entity 类添加了 getter/setter 方法，以支持 MyBatis-Plus LambdaQueryWrapper：
- `NotificationEntity`
- `ArticleEntity`
- `KeywordEntity`
- `MonitoringRecordEntity`
- `SysUserEntity`
- `MediaOutletEntity` (同时添加了 `tenantId` 和 `description` 字段)

### 3.2 MediaService 修复
- 修复了 `toMediaOutlet()` 方法，使其匹配 `MediaOutlet` record 构造参数
- 移除了 `platformsList` 参数，添加了 `supplierCode` 参数

### 3.3 SupplierService 方法重命名
- 将 `list()` 重命名为 `listActive()`，避免与 MyBatis-Plus `ServiceImpl.list()` 冲突

### 3.4 JwtService 类型修复
- 将 `getSignKey()` 返回类型从 `Key` 改为 `SecretKey`，以匹配 `JwtParserBuilder.verifyWith()` 参数要求

### 3.5 MapperScan 配置修复
**文件**: `backend/src/main/java/com/lingque/geo/config/MybatisPlusConfig.java`

修改：
```java
// 从
@MapperScan("com.lingque.geo.tenant.mapper")
// 改为
@MapperScan("com.lingque.geo.*.mapper")
```

这样确保所有模块的 Mapper 都能被扫描到。

---

## 4. 数据库配置

### 4.1 数据库密码重置
- 新密码: `Lq2024!@#$`
- 已保存到 `backend/.env` 文件

### 4.2 Flyway checksum 修复
- 修复了 V3 迁移脚本的 checksum 和 description 不匹配问题
- 执行了 SQL: `UPDATE flyway_schema_history SET checksum = 1574953409, description = 'create media and core tables' WHERE version = '3';`

---

## 5. 项目启动

### 5.1 后端启动
```powershell
cd d:\code\lingque\lingque\backend
$env:POSTGRES_PASSWORD = 'Lq2024!@#$'
mvn spring-boot:run
```

后端地址: http://localhost:4000/api/v1

### 5.2 前端启动
```powershell
cd d:\code\lingque\lingque\frontend
python serve_no_cache.py
```

前端地址: http://127.0.0.1:4588/workspace/dashboard/

---

## 6. 测试账户

- 用户名: `testuser`
- 密码: `123456`
- 角色: ADMIN
- 所属租户: tenant_id=1

---

## 7. 新增/修改文件清单

### 新增文件
- `backend/mock-data/seed-test-user.sql`
- `backend/mock-data/wallet-test.http`
- `backend/mock-data/generate-jwt-for-test.py`
- `backend/.env`
- `backend/src/main/resources/db/migration/V5__create_notification_table.sql`

### 修改文件
- `backend/src/main/java/com/lingque/geo/config/MybatisPlusConfig.java` (MapperScan 配置)
- `backend/src/main/java/com/lingque/geo/media/entity/MediaOutletEntity.java` (添加字段和 getter/setter)
- `backend/src/main/java/com/lingque/geo/media/MediaService.java` (修复 toMediaOutlet)
- `backend/src/main/java/com/lingque/geo/supplier/SupplierService.java` (list 改为 listActive)
- `backend/src/main/java/com/lingque/geo/supplier/SupplierController.java` (调用 listActive)
- `backend/src/main/java/com/lingque/geo/auth/JwtService.java` (SecretKey 类型)
- 多个 Entity 类 (添加 getter/setter)