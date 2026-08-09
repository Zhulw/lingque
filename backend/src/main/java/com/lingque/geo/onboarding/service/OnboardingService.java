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
 * 新用户 7 步上手引导服务。
 *
 * <p>基于租户真实数据计算每一步是否完成，驱动仪表盘上的任务式引导清单，
 * 帮助新用户快速走完「品牌 → 知识 → 关键词 → 检测 → 内容 → 发布 → 回测」的首次闭环。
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

    public record OnboardingStep(String key, String title, String description, String path, boolean done) {
    }

    public record OnboardingOverview(List<OnboardingStep> steps, int completedCount, int totalCount,
                                     int completionPercentage, boolean completed) {
    }

    public OnboardingOverview getOverview(Long tenantId) {
        List<OnboardingStep> steps = new ArrayList<>();
        steps.add(step("brand_profile", "完善品牌档案", "补充品牌名称、简介、Logo 等基础信息，让 AI 更准确认识你的品牌。", "/workspace/brand", hasBrandProfile(tenantId)));
        steps.add(step("brand_knowledge", "补充品牌知识库", "录入公司、产品、案例、FAQ 等知识条目，这是被 AI 引用的核心素材。", "/workspace/brand?section=knowledge", knowledgeItemCount(tenantId) >= 3));
        steps.add(step("keywords", "挖掘关键词与问题", "从行业模板导入或 AI 扩词，沉淀目标用户会问的问题。", "/workspace/keywords", keywordMapper.selectCount(new LambdaQueryWrapper<KeywordEntity>().eq(KeywordEntity::getTenantId, tenantId).eq(KeywordEntity::getDeleted, 0)) > 0));
        steps.add(step("first_visibility", "运行首次可见度检测", "向主流 AI 引擎提问，了解品牌当前被提及和推荐的情况。", "/workspace/monitoring", hasCompletedVisibilityRun(tenantId)));
        steps.add(step("first_article", "生成首篇文章", "基于关键词与知识库，用 AI 创作一篇 GEO 友好的内容。", "/workspace/articles", articleMapper.selectCount(new LambdaQueryWrapper<ArticleEntity>().eq(ArticleEntity::getTenantId, tenantId).eq(ArticleEntity::getDeleted, 0)) > 0));
        steps.add(step("first_publish", "发布一篇文章", "把内容发布到品牌知识站或第三方渠道，构建可被抓取的信源。", "/workspace/publish", hasPublishedArticle(tenantId)));
        steps.add(step("first_recheck", "内容回测验证", "重新向 AI 提问，验证发布的内容是否开始被引用。", "/workspace/records", hasRecheckRun(tenantId)));

        int completed = (int) steps.stream().filter(OnboardingStep::done).count();
        int percentage = steps.isEmpty() ? 0 : completed * 100 / steps.size();
        return new OnboardingOverview(steps, completed, steps.size(), percentage, completed == steps.size());
    }

    private OnboardingStep step(String key, String title, String description, String path, boolean done) {
        return new OnboardingStep(key, title, description, path, done);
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
            return articleMapper.selectCount(new LambdaQueryWrapper<ArticleEntity>()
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
}
