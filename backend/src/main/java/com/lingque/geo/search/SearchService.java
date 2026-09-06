package com.lingque.geo.search;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.media.entity.MediaOutletEntity;
import com.lingque.geo.media.mapper.MediaOutletMapper;
import com.lingque.geo.search.dto.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SearchService {

    private final ArticleMapper articleMapper;
    private final KeywordMapper keywordMapper;
    private final MediaOutletMapper mediaOutletMapper;
    private final TenantGuard tenantGuard;

    public SearchService(
            ArticleMapper articleMapper,
            KeywordMapper keywordMapper,
            MediaOutletMapper mediaOutletMapper,
            TenantGuard tenantGuard
    ) {
        this.articleMapper = articleMapper;
        this.keywordMapper = keywordMapper;
        this.mediaOutletMapper = mediaOutletMapper;
        this.tenantGuard = tenantGuard;
    }

    /**
     * 全局搜索
     */
    public SearchResponse search(SearchRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        String keyword = request.keyword();
        String type = request.type();
        Integer limit = request.limit();

        List<SearchResultItem> articles = new ArrayList<>();
        List<SearchResultItem> keywords = new ArrayList<>();
        List<SearchResultItem> media = new ArrayList<>();

        // 根据类型搜索
        if (!StringUtils.hasText(type) || "ARTICLE".equals(type)) {
            articles = searchArticles(keyword, tenantId, limit);
        }

        if (!StringUtils.hasText(type) || "KEYWORD".equals(type)) {
            keywords = searchKeywords(keyword, tenantId, limit);
        }

        if (!StringUtils.hasText(type) || "MEDIA".equals(type)) {
            media = searchMedia(keyword, tenantId, limit);
        }

        int total = articles.size() + keywords.size() + media.size();

        return new SearchResponse(keyword, articles, keywords, media, total);
    }

    /**
     * 搜索文章
     */
    private List<SearchResultItem> searchArticles(String keyword, Long tenantId, Integer limit) {
        LambdaQueryWrapper<ArticleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ArticleEntity::getDeleted, 0);

        wrapper.eq(ArticleEntity::getTenantId, tenantId);

        wrapper.and(w -> w
                .like(ArticleEntity::getTitle, keyword)
                .or()
                .like(ArticleEntity::getContent, keyword)
                .or()
                .like(ArticleEntity::getSummary, keyword)
        );

        wrapper.orderByDesc(ArticleEntity::getCreatedAt);
        wrapper.last("LIMIT " + limit);

        List<ArticleEntity> entities = articleMapper.selectList(wrapper);

        return entities.stream()
                .map(article -> new SearchResultItem(
                        "ARTICLE",
                        article.id,
                        article.title,
                        article.summary != null ? article.summary : truncate(article.content, 100),
                        workspaceUrl("/workspace/articles", keyword),
                        article
                ))
                .toList();
    }

    /**
     * 搜索关键词
     */
    private List<SearchResultItem> searchKeywords(String keyword, Long tenantId, Integer limit) {
        LambdaQueryWrapper<KeywordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KeywordEntity::getDeleted, 0);

        wrapper.eq(KeywordEntity::getTenantId, tenantId);

        wrapper.like(KeywordEntity::getWord, keyword);
        wrapper.orderByDesc(KeywordEntity::getCreatedAt);
        wrapper.last("LIMIT " + limit);

        List<KeywordEntity> entities = keywordMapper.selectList(wrapper);

        return entities.stream()
                .map(kw -> new SearchResultItem(
                        "KEYWORD",
                        kw.id,
                        kw.word,
                        kw.category != null ? kw.category : "关键词",
                        workspaceUrl("/workspace/keywords", keyword),
                        kw
                ))
                .toList();
    }

    /**
     * 搜索媒体
     */
    private List<SearchResultItem> searchMedia(String keyword, Long tenantId, Integer limit) {
        LambdaQueryWrapper<MediaOutletEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MediaOutletEntity::getDeleted, 0);

        wrapper.eq(MediaOutletEntity::getTenantId, tenantId);

        wrapper.and(w -> w
                .like(MediaOutletEntity::getName, keyword)
                .or()
                .like(MediaOutletEntity::getDescription, keyword)
        );

        wrapper.orderByDesc(MediaOutletEntity::getCreatedAt);
        wrapper.last("LIMIT " + limit);

        List<MediaOutletEntity> entities = mediaOutletMapper.selectList(wrapper);

        return entities.stream()
                .map(media -> new SearchResultItem(
                        "MEDIA",
                        media.id,
                        media.name,
                        media.description != null ? media.description : "发布渠道",
                        workspaceUrl("/workspace/publish", keyword),
                        media
                ))
                .toList();
    }

    /**
     * 截断文本
     */
    private String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    private String workspaceUrl(String path, String keyword) {
        return path + "?search=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8);
    }
}
