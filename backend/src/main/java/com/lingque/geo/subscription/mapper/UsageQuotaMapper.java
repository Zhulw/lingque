package com.lingque.geo.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.subscription.entity.UsageQuotaEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface UsageQuotaMapper extends BaseMapper<UsageQuotaEntity> {

    /**
     * 原子性地扣减额度。仅在剩余额度充足时更新。
     *
     * @return 影响行数，1 表示扣减成功，0 表示额度不足或记录不存在
     */
    @Update("UPDATE usage_quota SET used = used + #{amount}, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId} AND resource_type = #{resourceType} " +
            "AND deleted = 0 AND (quota_limit <= 0 OR used + #{amount} <= quota_limit)")
    int atomicConsume(@Param("tenantId") Long tenantId,
                      @Param("resourceType") String resourceType,
                      @Param("amount") long amount);

    /**
     * 原子性地重置已用量，并更新下次重置时间。
     */
    @Update("UPDATE usage_quota SET used = 0, last_reset_at = #{now}, next_reset_at = #{nextResetAt}, updated_at = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int atomicReset(@Param("id") Long id,
                    @Param("now") java.time.OffsetDateTime now,
                    @Param("nextResetAt") java.time.OffsetDateTime nextResetAt);

    /**
     * 原子性地退还额度。used 不会小于 0。
     */
    @Update("UPDATE usage_quota SET used = GREATEST(used - #{amount}, 0), updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId} AND resource_type = #{resourceType} AND deleted = 0")
    int atomicRefund(@Param("tenantId") Long tenantId,
                     @Param("resourceType") String resourceType,
                     @Param("amount") long amount);
}
