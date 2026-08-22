# Changelog

All externally visible API changes follow a compatibility window of at least two
minor releases. New response fields are optional for clients; existing fields are
not removed within that window.

## Unreleased

### Simplification: workspace consolidation (refactor/geo-simplify)

**Positioning:** 灵雀 GEO 是国内首个把「AI 引擎监测 → 优化建议 → 内容生成 →
发布 → 引用归因」做成完整闭环的平台。

**Workspace navigation — from 5 sections / 30+ items to 3 sections / 12 items:**

| Section | Items |
|---|---|
| 工作台 | AI 可见度总览、实时预警、检测任务 |
| AI 可见度 | 多引擎诊断、AI 收录检测、内容回测、AI 引用归因、跨境 GEO |
| 内容与资产 | 关键词与 Prompt 库、竞品差距、优化建议、内容创作、发布中心、品牌事实库、E-E-A-T 证据库 |

**Removed (与 GEO 闭环无关或营销概念过重):**

- 智能获客、私域增长、团队协作、新手学院、增长任务中心、GEO 飞轮闭环、Schema 工具、品牌知识站
- Bot 流量识别、AI 购物搜索追踪、内容健康（功能并入监测）
- 品牌增长中枢、答案机会雷达、灵雀推荐力等营销化命名

**Consolidated:**

- `crawler`、`records`、`recheck-report`、`referral` 四个独立视图并入 `/workspace/monitoring/*`
  作为子工作区，菜单统一在「AI 可见度」分组下
- `customer-success` 改名 `outcome-report`（成果报告），统一为 `/workspace/outcome-report`
- 「品牌事实库」页面新增 E-E-A-T 证据库入口卡，跨页面串联知识资产

### UX upgrades (无新增功能)

- **Dashboard 减负**：从 13 块卡片精简为 4 块核心指标 + 1 个趋势 + 1 个待办 + 1 个最近活动
- **闭环定位 banner**：Dashboard 头部突出 GEO 监测→优化→验证的完整闭环
- **面包屑描述**：每个页面的 topbar 展示「你在看什么 + 为什么要看」，描述从菜单 config 自动生成
- **空状态引导组件**：`EmptyStateWithSteps` 提供 3 步上手指引（替代独立的新手学院页）
- **监测耗时提示**：`useEstimate` + `EstimateNotice` 自动估算任务耗时（"约 2 分钟 · 12 次引擎调用"）

### Backend alignment

- Removed `legacyWorkspaceNavigation` dead-code branch
- `workspaceSection` metadata 收敛到 4 个值：`overview` / `visibility` / `content` / `settings`

### API compatibility

- 路径别名兼容：`/workspace/customer-success`、`/workspace/results`、`/workspace/growth-center`、
  `/workspace/action-center`、`/workspace/acquisition`、`/workspace/private-domain`、
  `/workspace/flywheel`、`/workspace/collaboration`、`/workspace/tutorial`、
  `/workspace/quick-start` 等旧路径仍可访问，但页面已合并或跳转

## Unreleased (prior work)

- Added `version`, `requestId`, and `timestamp` to the standard API response envelope.
- Added provider-level AI circuit breaking and bounded crawler execution.
- Added centralized outbound HTTP timeouts and readiness probes.
- Added structured JSON application logs.
