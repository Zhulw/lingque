package com.lingque.geo.onboarding.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.brand.entity.BrandProfileEntity;
import com.lingque.geo.brand.mapper.BrandProfileMapper;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.visibility.VisibilityRunStatus;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 客户上线向导 2.0。
 *
 * <p>根据企业真实数据动态计算 11 项上线任务的完成情况，覆盖
 * 「基础配置 → 内容 → 监测 → 发布 → 归因 → 团队」完整闭环，
 * 驱动首页展示「上线完成度」与「下一步建议」，目标 30 分钟内体验完整价值。
 */
@Service
public class OnboardingService {

    private final BrandProfileMapper brandProfileMapper;
    private final ArticleMapper articleMapper;
    private final VisibilityRunMapper visibilityRunMapper;
    private final KeywordMapper keywordMapper;
    private final JdbcTemplate jdbcTemplate;

    public OnboardingService(BrandProfileMapper brandProfileMapper,
                             ArticleMapper articleMapper,
                             VisibilityRunMapper visibilityRunMapper,
                             KeywordMapper keywordMapper,
                             JdbcTemplate jdbcTemplate) {
        this.brandProfileMapper = brandProfileMapper;
        this.articleMapper = articleMapper;
        this.visibilityRunMapper = visibilityRunMapper;
        this.keywordMapper = keywordMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public record OnboardingStep(String key, String title, String description, String path, boolean done,
                                 String category) {
    }

    /** 下一步建议：首个未完成任务，驱动首页「接下来做什么」 */
    public record NextAction(String key, String title, String description, String path) {
    }

    public record OnboardingOverview(List<OnboardingStep> steps, int completedCount, int totalCount,
                                     int completionPercentage, boolean completed, NextAction nextAction) {
    }

    public OnboardingOverview getOverview(Long tenantId) {
        List<OnboardingStep> steps = new ArrayList<>();
        // 基础配置
        steps.add(step("brand_profile", "完善企业信息", "补充品牌名称、简介、Logo 等基础信息，让 AI 更准确认识你的品牌。", "/workspace/brand", hasBrandProfile(tenantId), "基础配置"));
        steps.add(step("brand_knowledge", "补充品牌知识库", "录入公司、产品、案例、FAQ 等知识条目，这是被 AI 引用的核心素材。", "/workspace/brand?section=knowledge", knowledgeItemCount(tenantId) >= 3, "基础配置"));
        steps.add(step("ai_provider", "配置 AI 引擎 Key", "接入 DeepSeek/通义等大模型 Key，AI 检测与内容创作将调用你的引擎。", "/workspace/settings?section=ai", hasAiProvider(tenantId), "基础配置"));
        // 内容
        steps.add(step("keywords", "添加关键词与竞品", "从行业模板导入或 AI 扩词，沉淀目标用户会问的问题。", "/workspace/keywords", keywordCount(tenantId) > 0, "内容"));
        steps.add(step("first_article", "生成首篇文章", "基于关键词与知识库，用 AI 创作一篇 GEO 友好的内容。", "/workspace/articles", articleCount(tenantId) > 0, "内容"));
        steps.add(step("first_publish", "发布第一篇内容", "把内容发布到品牌知识站或第三方渠道，构建可被抓取的信源。", "/workspace/publish", hasPublishedArticle(tenantId), "内容"));
        // 监测
        steps.add(step("first_visibility", "完成首次 AI 检测", "向主流 AI 引擎提问，了解品牌当前被提及和推荐的情况。", "/workspace/monitoring", hasCompletedVisibilityRun(tenantId), "监测"));
        steps.add(step("first_recheck", "内容回测验证", "重新向 AI 提问，验证发布的内容是否开始被引用。", "/workspace/records", hasRecheckRun(tenantId), "监测"));
        // 增长
        steps.add(step("referral", "接入官网流量归因", "在官网部署一段代码，统计 AI 带来的访问、线索与成交。", "/workspace/integrations", hasReferralTracking(tenantId), "增长"));
        // 团队
        steps.add(step("team", "邀请团队成员", "邀请同事加入工作空间，任务分配与协作更高效。", "/workspace/members", hasTeamMembers(tenantId), "团队"));
        steps.add(step("ai_employee", "配置 AI 员工", "创建 24 小时在线的 AI 员工，自动接待私信与评论。", "/workspace/private-domain", hasAiEmployee(tenantId), "团队"));

        int completed = (int) steps.stream().filter(OnboardingStep::done).count();
        int percentage = steps.isEmpty() ? 0 : completed * 100 / steps.size();
        NextAction next = steps.stream()
                .filter(s -> !s.done())
                .findFirst()
                .map(s -> new NextAction(s.key(), s.title(), s.description(), s.path()))
                .orElse(null);
        return new OnboardingOverview(steps, completed, steps.size(), percentage, completed == steps.size(), next);
    }

    private OnboardingStep step(String key, String title, String description, String path, boolean done, String category) {
        return new OnboardingStep(key, title, description, path, done, category);
    }

    private boolean hasBrandProfile(Long tenantId) {
        try {
            return brandProfileMapper.selectCount(new LambdaQueryWrapper<BrandProfileEntity>()
                    .eq(BrandProfileEntity::getTenantId, tenantId)
                    .eq(BrandProfileEntity::getDeleted, 0)) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private long knowledgeItemCount(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM brand_knowledge_item WHERE tenant_id = ? AND deleted = 0",
                    Long.class, tenantId);
            return count == null ? 0L : count;
        } catch (Exception e) {
            return 0L;
        }
    }

    /** AI 引擎可用：存在已启用且配置了 Key 的 provider */
    private boolean hasAiProvider(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM visibility_provider_config WHERE tenant_id = ? AND deleted = 0 AND enabled = true"
                            + " AND api_key_status IS NOT NULL AND api_key_status != ''",
                    Long.class, tenantId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private long keywordCount(Long tenantId) {
        try {
            Long count = keywordMapper.selectCount(new LambdaQueryWrapper<KeywordEntity>()
                    .eq(KeywordEntity::getTenantId, tenantId)
                    .eq(KeywordEntity::getDeleted, 0));
            return count == null ? 0L : count;
        } catch (Exception e) {
            return 0L;
        }
    }

    private long articleCount(Long tenantId) {
        try {
            Long count = articleMapper.selectCount(new LambdaQueryWrapper<ArticleEntity>()
                    .eq(ArticleEntity::getTenantId, tenantId)
                    .eq(ArticleEntity::getDeleted, 0));
            return count == null ? 0L : count;
        } catch (Exception e) {
            return 0L;
        }
    }

    private boolean hasCompletedVisibilityRun(Long tenantId) {
        try {
            return visibilityRunMapper.selectCount(new LambdaQueryWrapper<VisibilityRun>()
                    .eq(VisibilityRun::getTenantId, tenantId)
                    .eq(VisibilityRun::getDeleted, 0)
                    .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasPublishedArticle(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article_publish_record WHERE tenant_id = ? AND deleted = 0 AND publish_status IN ('published','success')",
                    Long.class, tenantId);
            if (count != null && count > 0) {
                return true;
            }
            return articleCount(tenantId) > 0 && articleMapper.selectCount(new LambdaQueryWrapper<ArticleEntity>()
                    .eq(ArticleEntity::getTenantId, tenantId)
                    .eq(ArticleEntity::getStatus, "PUBLISHED")
                    .eq(ArticleEntity::getDeleted, 0)) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasRecheckRun(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM article_recheck_run WHERE tenant_id = ? AND deleted = 0",
                    Long.class, tenantId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 官网归因接入：存在归因埋点上报的事件记录 */
    private boolean hasReferralTracking(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_referral_event WHERE tenant_id = ? AND deleted = 0",
                    Long.class, tenantId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 已邀请团队成员：除创建者外的其他活跃成员 */
    private boolean hasTeamMembers(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE tenant_id = ? AND deleted = 0",
                    Long.class, tenantId);
            return count != null && count > 1;
        } catch (Exception e) {
            return false;
        }
    }

    /** 已配置 AI 员工：存在已启用的员工档案 */
    private boolean hasAiEmployee(Long tenantId) {
        try {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_employee_profile WHERE tenant_id = ? AND enabled = true",
                    Long.class, tenantId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
