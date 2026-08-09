package com.lingque.geo.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.subscription.entity.QuotaWarningRecordEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface QuotaWarningRecordMapper extends BaseMapper<QuotaWarningRecordEntity> {

    /**
     * 额度重置时清理该租户全部预警记录，使下个计费周期可重新预警。
     */
    @Update("UPDATE quota_warning_record SET deleted = 1, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId} AND deleted = 0")
    int clearWarnings(@Param("tenantId") Long tenantId);
}
