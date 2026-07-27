package com.lingque.geo.search;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import com.lingque.geo.media.entity.MediaOutletEntity;
import com.lingque.geo.media.mapper.MediaOutletMapper;
import com.lingque.geo.search.dto.SearchRequest;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SearchServiceTenantIsolationTest {

  @BeforeAll
  static void initializeLambdaMetadata() {
    MybatisConfiguration configuration = new MybatisConfiguration();
    TableInfoHelper.initTableInfo(
        new MapperBuilderAssistant(configuration, ArticleMapper.class.getName()),
        ArticleEntity.class
    );
    TableInfoHelper.initTableInfo(
        new MapperBuilderAssistant(configuration, KeywordMapper.class.getName()),
        KeywordEntity.class
    );
    TableInfoHelper.initTableInfo(
        new MapperBuilderAssistant(configuration, MediaOutletMapper.class.getName()),
        MediaOutletEntity.class
    );
  }

  private final ArticleMapper articleMapper = mock(ArticleMapper.class);
  private final KeywordMapper keywordMapper = mock(KeywordMapper.class);
  private final MediaOutletMapper mediaOutletMapper = mock(MediaOutletMapper.class);
  private final SearchService searchService = new SearchService(
      articleMapper,
      keywordMapper,
      mediaOutletMapper,
      new TenantGuard()
  );

  @AfterEach
  void tearDown() {
    UserContext.clear();
  }

  @Test
  void rejectsSearchWhenTenantContextIsMissing() {
    assertThrows(
        BizException.class,
        () -> searchService.search(new SearchRequest("GEO", null, 10))
    );
    verifyNoInteractions(articleMapper, keywordMapper, mediaOutletMapper);
  }

  @Test
  void bindsEverySearchBranchToCurrentTenant() {
    UserContext.setTenantId(42L);

    when(articleMapper.selectList(any())).thenAnswer(invocation -> {
      LambdaQueryWrapper<ArticleEntity> wrapper = invocation.getArgument(0);
      assertTenantBound(wrapper, 42L);
      return List.of();
    });
    when(keywordMapper.selectList(any())).thenAnswer(invocation -> {
      LambdaQueryWrapper<KeywordEntity> wrapper = invocation.getArgument(0);
      assertTenantBound(wrapper, 42L);
      return List.of();
    });
    when(mediaOutletMapper.selectList(any())).thenAnswer(invocation -> {
      LambdaQueryWrapper<MediaOutletEntity> wrapper = invocation.getArgument(0);
      assertTenantBound(wrapper, 42L);
      return List.of();
    });

    searchService.search(new SearchRequest("GEO", null, 10));
  }

  private void assertTenantBound(LambdaQueryWrapper<?> wrapper, Long tenantId) {
    String sqlSegment = wrapper.getSqlSegment();
    assertTrue(
        sqlSegment.contains("tenant_id"),
        "query must contain the tenant_id condition"
    );
    assertTrue(
        wrapper.getParamNameValuePairs().containsValue(tenantId),
        "query must contain the current tenant id"
    );
  }
}
