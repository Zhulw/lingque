package com.lingque.geo.crawler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CrawlerResultMapper extends BaseMapper<CrawlerResultEntity> {

    @Select("""
            SELECT DATE(r.created_at) AS date,
                   COUNT(*) AS mention_count,
                   COUNT(DISTINCT regexp_replace(regexp_replace(r.source_urls, 'https?://', ''), '/.*', '')) AS source_count
            FROM crawler_result r
            WHERE r.tenant_id = #{tenantId}
              AND r.created_at >= NOW() - INTERVAL '#{days} days'
              AND r.source_urls IS NOT NULL
              AND r.source_urls != ''
            GROUP BY DATE(r.created_at)
            ORDER BY date ASC
            """)
    List<Map<String, Object>> querySourceTrend(@Param("tenantId") Long tenantId, @Param("days") int days);
}
