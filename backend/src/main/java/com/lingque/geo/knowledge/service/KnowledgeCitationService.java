package com.lingque.geo.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.knowledge.dto.KnowledgeCitationArticleResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class KnowledgeCitationService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public KnowledgeCitationService(JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    /**
     * 将生成记录中引用的品牌知识项与文章建立关联，并对知识项 citation_count 原子 +1（幂等）。
     */
    @Transactional
    public void syncArticleCitations(Long tenantId, Long articleId, Long generationRecordId, List<String> knowledgeItemIds) {
        if (tenantId == null || articleId == null || knowledgeItemIds == null || knowledgeItemIds.isEmpty()) {
            return;
        }

        List<Long> itemIds = new ArrayList<>();
        for (String raw : knowledgeItemIds) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            try {
                itemIds.add(Long.parseLong(raw.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        if (itemIds.isEmpty()) {
            return;
        }

        for (Long itemId : itemIds) {
            Long existing = jdbcTemplate.queryForObject(
                    """
                            SELECT COUNT(1)
                            FROM article_knowledge_usage
                            WHERE tenant_id = ? AND article_id = ? AND knowledge_item_id = ? AND deleted = 0
                            """,
                    Long.class,
                    tenantId,
                    articleId,
                    itemId
            );
            if (existing != null && existing > 0) {
                continue;
            }

            Long usageId = IdWorker.getId();
            jdbcTemplate.update(
                    """
                            INSERT INTO article_knowledge_usage (
                                id, tenant_id, article_id, generation_record_id,
                                knowledge_item_id, knowledge_item_title, knowledge_item_category,
                                usage_type, deleted, created_at, updated_at
                            )
                            SELECT ?, ?, ?, ?, ?, bi.title, bi.category, 'cited', 0, NOW(), NOW()
                            FROM brand_knowledge_item bi
                            WHERE bi.id = ? AND bi.tenant_id = ? AND bi.deleted = 0
                            """,
                    usageId,
                    tenantId,
                    articleId,
                    generationRecordId,
                    itemId,
                    itemId,
                    tenantId
            );

            jdbcTemplate.update(
                    """
                            UPDATE brand_knowledge_item
                            SET citation_count = citation_count + 1,
                                updated_at = NOW()
                            WHERE id = ? AND tenant_id = ? AND deleted = 0
                            """,
                    itemId,
                    tenantId
            );
        }
    }

    public List<KnowledgeCitationArticleResponse> findCitingArticles(String knowledgeItemIdText) {
        Long tenantId = tenantGuard.requireTenantId();
        if (!StringUtils.hasText(knowledgeItemIdText)) {
            throw new BizException("知识项ID不能为空");
        }
        Long knowledgeItemId;
        try {
            knowledgeItemId = Long.parseLong(knowledgeItemIdText.trim());
        } catch (NumberFormatException e) {
            throw new BizException("知识项ID格式不正确");
        }
        return findCitingArticles(tenantId, knowledgeItemId);
    }

    public List<KnowledgeCitationArticleResponse> findCitingArticles(Long tenantId, Long knowledgeItemId) {
        if (tenantId == null || knowledgeItemId == null) {
            return Collections.emptyList();
        }

        return jdbcTemplate.query(
                """
                        SELECT DISTINCT
                            a.id,
                            a.tenant_id,
                            a.title,
                            a.status,
                            a.source_type,
                            a.created_at,
                            a.updated_at
                        FROM article a
                        JOIN article_knowledge_usage u
                            ON u.article_id = a.id
                            AND u.tenant_id = a.tenant_id
                        WHERE a.deleted = 0
                          AND u.deleted = 0
                          AND u.tenant_id = ?
                          AND u.knowledge_item_id = ?
                        ORDER BY a.updated_at DESC
                        """,
                (rs, rowNum) -> new KnowledgeCitationArticleResponse(
                        String.valueOf(rs.getLong("id")),
                        String.valueOf(rs.getLong("tenant_id")),
                        rs.getString("title"),
                        rs.getString("status"),
                        rs.getString("source_type"),
                        rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at")),
                        rs.getObject("updated_at") == null ? null : String.valueOf(rs.getObject("updated_at"))
                ),
                tenantId,
                knowledgeItemId
        );
    }
}
