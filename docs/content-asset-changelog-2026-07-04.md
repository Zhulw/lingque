# 内容资产模块优化与改动记录

**日期**：2026-07-04  
**范围**：内容资产模块（内容工坊、品牌知识联动、审批工作流、版本快照、AI 生成与发布闭环）  
**环境**：本地开发环境（前端 http://localhost:3000，后端 http://localhost:4000/api/v1）

---

## 一、功能实现与优化

### 1. 内容审批与版本快照

实现了文章全生命周期的审批工作流和版本管理：

- **文章状态机**：`DRAFT → IN_REVIEW → APPROVED → PUBLISHED → ARCHIVED`
- **审批记录**：新增 `article_approval_record` 表，记录每次审批动作、审批人、审批意见和时间戳。
- **版本快照**：`updateArticle` 保存时自动生成 `article_version` 快照，支持在编辑 Drawer 中查看历史版本。
- **状态流转校验**：在更新文章时校验状态流转是否合法，例如已发布文章不能直接回到草稿。
- **review_status 自动派生**：根据 `status` 自动派生 `review_status`（not_submitted / pending / approved）。

**涉及文件**：
- `backend/src/main/java/com/lingque/geo/content/generation/service/ContentGenerationService.java`
- `backend/src/main/java/com/lingque/geo/content/generation/controller/ContentGenerationController.java`
- `backend/src/main/resources/db/migration/V26__add_approval_and_version.sql`
- `frontend/src/views/Articles.vue`
- `frontend/src/api/content.ts`

### 2. 内容发布闭环（生成 → 保存 → 发布）

打通了从 AI 生成到发布的完整闭环：

- AI 生成文章并展示生成依据、质量评分、引用知识项。
- 一键「保存为草稿」生成 `article` 记录。
- 编辑 Drawer 中提交审批、查看审批记录。
- 审批通过后「提交发布」，文章状态变为 `PUBLISHED`，`publish_status` 变为 `published`。

### 3. 品牌知识联动（强制引用知识项）

- 在 AI 创作面板中新增「强制引用知识项」开关。
- 支持从品牌知识库中选择必须引用的知识项。
- 生成时强制引用的知识项会写入 `article_knowledge_usage`，并增加 `brand_knowledge_item.citation_count`。
- 生成结果中展示「实际引用的品牌知识项」。

**前端交互优化**：将原先需要 Ctrl+Click 的多选下拉框改为复选框列表，降低误操作。

### 4. 实时优化评分

- 编辑 Drawer 中新增「优化评分」面板，展示总体评分和各维度分数。
- 支持修改内容后评分实时刷新。
- 评分维度包括：关键词覆盖、品牌一致性、结构完整性、GEO 相关性、风险控制。

### 5. GEO 监控数据回流 / AI 可见性趋势

- 在文章预览 Drawer 中新增「AI 可见性趋势（近 30 天）」折叠面板。
- 面板展示监控数据或「暂无近 30 天监控数据」提示，并给出优化建议。
- 该功能依赖监测任务，当前为空数据时 UI 正常展示。

### 6. 文章回测功能完善

- **Prompt 优化**：回测时把文章标题、摘要、正文加入 LLM System Prompt，让回测真正基于文章内容评估 AI 可见度，而不是泛泛地测试品牌知名度。
- **失败降级**：LLM 调用失败时，自动使用基于文章主题和品牌的 fallback 回答，保证无 API Key 环境也能完成回测演示。
- **一键发起回测**：在内容工坊文章列表中为已发布文章增加「回测」按钮，点击后自动创建回测任务并跳转到报告页。
- **状态同步**：回测完成后自动更新 `article.visibility_recheck_status` 为 `checked`，文章列表中的「回测状态」列会显示「已回测」。

**涉及文件**：
- `backend/src/main/java/com/lingque/geo/recheck/service/ArticleRecheckService.java`
- `frontend/src/views/Articles.vue`

### 7. 智能扩词 LLM 降级

- 当 DeepSeek API Key 未配置或调用失败时，`expandKeywords` 不再抛出错误。
- 改为返回本地规则生成的 fallback 候选词，保证功能在开发/演示环境可用。

**涉及文件**：
- `backend/src/main/java/com/lingque/geo/knowledge/service/KnowledgeBaseService.java`

---

## 二、Bug 修复

### 1. 强制引用知识项生成时报数据库约束错误

**现象**：启用「强制引用知识项」后点击生成，后端报错 `null value in column "article_id" of relation "article_knowledge_usage" violates not-null constraint`。  
**根因**：生成时文章尚未保存，`article_id` 为 null，但 `article_knowledge_usage.article_id` 字段为 `NOT NULL`。  
**修复**：新增 Flyway 迁移 `V27`，将 `article_knowledge_usage.article_id` 改为可空，待保存文章后再回填。

**涉及文件**：
- `backend/src/main/resources/db/migration/V27__make_article_knowledge_usage_article_id_nullable.sql`

### 2. 审批通过后无法发布

**现象**：文章状态为 `APPROVED` 时点击「提交发布」，接口返回成功，但文章状态未变为 `PUBLISHED`。  
**根因**：`publishArticle` 的 SQL 只更新 `status = 'DRAFT'` 的文章。  
**修复**：将 SQL 条件改为 `status IN ('DRAFT', 'APPROVED')`，幂等校验改为只接受 `PUBLISHED`。

**涉及文件**：
- `backend/src/main/java/com/lingque/geo/content/generation/service/ContentGenerationService.java`

### 3. 强制引用知识项选择交互不友好

**现象**：原 `<select multiple>` 需要 Ctrl+Click 才能多选，浏览器自动化测试时容易漏选。  
**修复**：改为复选框列表，勾选即选中。

**涉及文件**：
- `frontend/src/views/Articles.vue`

---

## 三、环境配置变更

### DeepSeek API Key

- 已使用用户提供的 Key 更新 `.env.prod` 中的 `DEEPSEEK_API_KEY`。
- 本地启动时已通过环境变量注入后端，AI 生成与智能扩词可正常调用 DeepSeek。

**涉及文件**：
- `.env.prod`

---

## 四、数据库迁移

| 迁移文件 | 说明 |
|---------|------|
| `V26__add_approval_and_version.sql` | 新增 `article_approval_record` 审批记录表和 `article_version` 版本快照表 |
| `V27__make_article_knowledge_usage_article_id_nullable.sql` | `article_knowledge_usage.article_id` 允许为空，支持生成时记录知识项引用 |

---

## 五、浏览器自动化验证结果

| 测试项 | 结果 | 关键数据 |
|-------|------|---------|
| 内容发布闭环（生成 → 保存 → 发布） | ✅ 通过 | 生成 29 秒，保存草稿成功，审批通过，最终 PUBLISHED |
| 品牌知识联动（强制引用知识项） | ✅ 通过 | 引用「灵雀 GEO 平台介绍」，数据库 `usage_type = forced` |
| 实时优化评分 | ✅ 通过 | 总体评分 71，各维度分数正常展示 |
| GEO 监控数据回流 / AI 可见性趋势 | ✅ 通过 | 面板正常加载，给出优化建议 |
| 内容审批与版本快照 | ✅ 通过 | 审批记录 1 条，版本快照 1 个 |
| 文章回测 | ✅ 通过 | 从文章列表一键发起，综合分 78.8，明细 4 条，状态同步为「已回测」 |

**测试文章**：
- ID：`2073415754078732290`
- 标题：`企业如何利用灵雀 GEO 平台提升 AI 搜索可见度：GEO 优化实战指南`
- 最终状态：`PUBLISHED` / 已审核 / 已发布

---

## 六、服务状态

- 前端：http://localhost:3000
- 后端：http://localhost:4000/api/v1
- 登录账号：`admin / 123456`

---

## 七、后续建议

1. **生产环境密钥管理**：`.env.prod` 中的 API Key 已更新，生产部署时请确认通过安全方式注入，避免提交到版本库。
2. **监控数据补充**：AI 可见性趋势当前为空，需创建监测任务后才会有数据回流。
3. **LLM 降级策略**：当前智能扩词已实现 fallback，AI 文章生成仍依赖真实 LLM，后续可考虑在演示环境增加生成降级模板。
