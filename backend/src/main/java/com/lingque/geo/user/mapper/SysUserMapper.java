package com.lingque.geo.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lingque.geo.user.entity.SysUserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUserEntity> {

  @Select("SELECT COUNT(DISTINCT tenant_id) FROM sys_user WHERE deleted = 0 AND tenant_id IS NOT NULL")
  long countDistinctTenants();
}
