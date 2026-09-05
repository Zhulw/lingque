package com.lingque.geo.growth.autopilot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lingque.geo.growth.autopilot.dto.AutopilotDtos.AutopilotScanResponse;
import com.lingque.geo.growth.autopilot.entity.AutopilotTaskEntity;
import com.lingque.geo.growth.autopilot.mapper.AutopilotTaskMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.growth.autopilot.service.AutopilotService;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class AutopilotServiceResilienceTest {

    @Test
    void scanContinuesWhenOneCandidateCannotBeInserted() {
        AutopilotTaskMapper taskMapper = mock(AutopilotTaskMapper.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        AutopilotService service = new AutopilotService(
                taskMapper, mock(KeywordMapper.class), jdbcTemplate, mock(TenantGuard.class));

        when(jdbcTemplate.queryForObject(anyString(), any(Class.class), anyLong()))
                .thenAnswer(invocation -> {
                    String sql = invocation.getArgument(0);
                    if (sql.contains("brand_sentiment_record")) return 0L;
                    if (sql.contains("visibility_response r")) return 1L;
                    return 1L;
                });
        when(jdbcTemplate.queryForMap(anyString(), anyLong()))
                .thenReturn(Map.of("visibility_score", new BigDecimal("80")));
        when(jdbcTemplate.queryForList(anyString(), anyLong()))
                .thenReturn(List.of(Map.of("question", "如何选择适合企业的 GEO 服务平台？", "total", 4L, "missing", 3L)));
        when(taskMapper.selectCount(any())).thenReturn(0L);
        doThrow(new RuntimeException("action URL too long"))
                .doReturn(1)
                .when(taskMapper).insert(any(AutopilotTaskEntity.class));

        AutopilotScanResponse result = service.scanAndGenerate(10L, 20L);

        assertThat(result.scanned()).isEqualTo(2);
        assertThat(result.created()).isEqualTo(1);
        assertThat(result.skipped()).isEqualTo(1);
    }

    @Test
    void unavailableGapRuleDoesNotAbortScan() {
        AutopilotTaskMapper taskMapper = mock(AutopilotTaskMapper.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        AutopilotService service = new AutopilotService(
                taskMapper, mock(KeywordMapper.class), jdbcTemplate, mock(TenantGuard.class));

        when(jdbcTemplate.queryForObject(anyString(), any(Class.class), anyLong())).thenReturn(1L);
        when(jdbcTemplate.queryForMap(anyString(), anyLong()))
                .thenReturn(Map.of("visibility_score", new BigDecimal("80")));
        when(jdbcTemplate.queryForList(anyString(), anyLong()))
                .thenThrow(new RuntimeException("rule source unavailable"));
        when(taskMapper.selectCount(any())).thenReturn(0L);
        doReturn(1).when(taskMapper).insert(any(AutopilotTaskEntity.class));

        AutopilotScanResponse result = service.scanAndGenerate(10L, 20L);

        assertThat(result.scanned()).isEqualTo(2);
        assertThat(result.created()).isEqualTo(2);
    }
}
