package com.lingque.geo.brand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.brand.dto.BrandDtos.BrandCreateRequest;
import com.lingque.geo.brand.dto.BrandDtos.BrandItem;
import com.lingque.geo.brand.dto.BrandDtos.BrandUpdateRequest;
import com.lingque.geo.brand.entity.BrandEntity;
import com.lingque.geo.brand.mapper.BrandMapper;
import com.lingque.geo.common.exception.BizException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 多品牌管理：品牌档案注册、默认品牌、检测按品牌隔离。
 */
@Service
public class BrandService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BrandMapper brandMapper;
    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;

    public BrandService(BrandMapper brandMapper, JdbcTemplate jdbcTemplate, TenantGuard tenantGuard) {
        this.brandMapper = brandMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
    }

    /** 品牌列表（含检测任务数） */
    public List<BrandItem> list() {
        Long tenantId = tenantGuard.requireTenantId();
        List<BrandEntity> brands = brandMapper.selectList(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0)
                .orderByDesc(BrandEntity::getIsDefault)
                .orderByAsc(BrandEntity::getCreatedAt));

        // 每个品牌的检测任务数
        List<Map<String, Object>> counts = jdbcTemplate.queryForList("""
                SELECT brand_id, COUNT(*) AS cnt
                FROM visibility_run
                WHERE tenant_id = ? AND deleted = 0 AND brand_id IS NOT NULL
                GROUP BY brand_id
                """, tenantId);
        Map<Long, Long> countMap = new java.util.HashMap<>();
        for (Map<String, Object> row : counts) {
            Object id = row.get("brand_id");
            if (id != null) {
                countMap.put(((Number) id).longValue(), ((Number) row.get("cnt")).longValue());
            }
        }

        return brands.stream().map(b -> new BrandItem(
                b.getId(), b.getName(), parseAliases(b.getAliasesJson()), b.getDomain(), b.getIndustry(),
                b.getDescription(), Boolean.TRUE.equals(b.getIsDefault()),
                countMap.getOrDefault(b.getId(), 0L),
                b.getCreatedAt() == null ? null : b.getCreatedAt().toLocalDateTime().format(DTF))).toList();
    }

    /** 创建品牌；首个品牌自动设为默认 */
    @Transactional
    public BrandItem create(BrandCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        if (!StringUtils.hasText(request.name())) {
            throw new BizException("品牌名称不能为空");
        }
        Long exists = brandMapper.selectCount(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getName, request.name().trim())
                .eq(BrandEntity::getDeleted, 0));
        if (exists != null && exists > 0) {
            throw new BizException("品牌「" + request.name().trim() + "」已存在");
        }
        long total = brandMapper.selectCount(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0));

        BrandEntity entity = new BrandEntity();
        entity.setTenantId(tenantId);
        entity.setName(request.name().trim());
        entity.setAliasesJson(joinAliases(request.aliases()));
        entity.setDomain(StringUtils.hasText(request.domain()) ? request.domain().trim() : null);
        entity.setIndustry(request.industry());
        entity.setDescription(request.description());
        entity.setIsDefault(total == 0);
        entity.setDeleted(0);
        Timestamp now = Timestamp.from(Instant.now());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        brandMapper.insert(entity);
        return toItem(entity, 0L);
    }

    /** 更新品牌 */
    @Transactional
    public BrandItem update(Long id, BrandUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        BrandEntity entity = load(tenantId, id);
        if (StringUtils.hasText(request.name())) {
            String newName = request.name().trim();
            if (!newName.equals(entity.getName())) {
                Long dup = brandMapper.selectCount(new LambdaQueryWrapper<BrandEntity>()
                        .eq(BrandEntity::getTenantId, tenantId)
                        .eq(BrandEntity::getName, newName)
                        .eq(BrandEntity::getDeleted, 0)
                        .ne(BrandEntity::getId, id));
                if (dup != null && dup > 0) {
                    throw new BizException("品牌「" + newName + "」已存在");
                }
                entity.setName(newName);
            }
        }
        if (request.aliases() != null) entity.setAliasesJson(joinAliases(request.aliases()));
        if (request.domain() != null) entity.setDomain(request.domain().trim());
        if (request.industry() != null) entity.setIndustry(request.industry());
        if (request.description() != null) entity.setDescription(request.description());
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        brandMapper.updateById(entity);
        return toItem(entity, countRuns(tenantId, id));
    }

    /** 删除品牌（默认品牌或最后一个品牌不允许删除） */
    @Transactional
    public void delete(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        BrandEntity entity = load(tenantId, id);
        long total = brandMapper.selectCount(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0));
        if (total <= 1) {
            throw new BizException("至少保留一个品牌，无法删除");
        }
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            throw new BizException("默认品牌不可删除，请先切换默认品牌");
        }
        brandMapper.deleteById(id);
    }

    /** 设置默认品牌 */
    @Transactional
    public BrandItem setDefault(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        BrandEntity target = load(tenantId, id);
        List<BrandEntity> brands = brandMapper.selectList(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0));
        for (BrandEntity brand : brands) {
            boolean isDefault = brand.getId().equals(id);
            if (Boolean.TRUE.equals(brand.getIsDefault()) != isDefault) {
                brand.setIsDefault(isDefault);
                brand.setUpdatedAt(Timestamp.from(Instant.now()));
                brandMapper.updateById(brand);
            }
        }
        target = load(tenantId, id);
        return toItem(target, countRuns(tenantId, id));
    }

    /** 默认品牌 */
    public BrandItem defaultBrand() {
        Long tenantId = tenantGuard.requireTenantId();
        BrandEntity entity = brandMapper.selectOne(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0)
                .eq(BrandEntity::getIsDefault, true)
                .last("LIMIT 1"));
        if (entity == null) {
            List<BrandEntity> brands = brandMapper.selectList(new LambdaQueryWrapper<BrandEntity>()
                    .eq(BrandEntity::getTenantId, tenantId)
                    .eq(BrandEntity::getDeleted, 0)
                    .orderByAsc(BrandEntity::getCreatedAt)
                    .last("LIMIT 1"));
            entity = brands.isEmpty() ? null : brands.getFirst();
        }
        return entity == null ? null : toItem(entity, countRuns(tenantId, entity.getId()));
    }

    private BrandEntity load(Long tenantId, Long id) {
        BrandEntity entity = brandMapper.selectOne(new LambdaQueryWrapper<BrandEntity>()
                .eq(BrandEntity::getId, id)
                .eq(BrandEntity::getTenantId, tenantId)
                .eq(BrandEntity::getDeleted, 0));
        if (entity == null) {
            throw new BizException("品牌不存在或无权访问");
        }
        return entity;
    }

    private long countRuns(Long tenantId, Long brandId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM visibility_run WHERE tenant_id = ? AND deleted = 0 AND brand_id = ?",
                Long.class, tenantId, brandId);
        return count == null ? 0 : count;
    }

    private List<String> parseAliases(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try {
            String cleaned = json.trim();
            if (cleaned.startsWith("[")) {
                return new com.fasterxml.jackson.databind.ObjectMapper().readValue(cleaned,
                        new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
            }
            return List.of(cleaned.split(",")).stream().filter(StringUtils::hasText).map(String::trim).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private String joinAliases(List<String> aliases) {
        if (aliases == null) return null;
        return String.join(",", aliases.stream().filter(StringUtils::hasText).map(String::trim).distinct().toList());
    }

    private BrandItem toItem(BrandEntity entity, long runCount) {
        return new BrandItem(entity.getId(), entity.getName(), parseAliases(entity.getAliasesJson()),
                entity.getDomain(), entity.getIndustry(), entity.getDescription(),
                Boolean.TRUE.equals(entity.getIsDefault()), runCount,
                entity.getCreatedAt() == null ? null : entity.getCreatedAt().toLocalDateTime().format(DTF));
    }
}
