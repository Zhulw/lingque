package com.lingque.geo.notification.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.notification.entity.NotificationEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NotificationMapper extends BaseMapper<NotificationEntity> {

    List<NotificationEntity> selectByTenantId(@Param("tenantId") Long tenantId, 
                                              @Param("limit") Integer limit, 
                                              @Param("offset") Integer offset);

    int countUnreadByTenantId(@Param("tenantId") Long tenantId);

    @Update("UPDATE notification SET is_read = 1 WHERE tenant_id = #{tenantId} AND id = #{notificationId}")
    void markAsRead(@Param("tenantId") Long tenantId, @Param("notificationId") Long notificationId);

    @Update("UPDATE notification SET is_read = 1 WHERE tenant_id = #{tenantId}")
    void markAllAsRead(@Param("tenantId") Long tenantId);
}