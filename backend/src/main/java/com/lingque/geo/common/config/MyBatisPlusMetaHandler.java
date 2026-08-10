package com.lingque.geo.common.config;

import com.lingque.geo.config.TenantMetaObjectHandler;
import java.time.OffsetDateTime;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

@Component
public class MyBatisPlusMetaHandler extends TenantMetaObjectHandler {

  @Override
  public void insertFill(MetaObject metaObject) {
    super.insertFill(metaObject);
    this.strictInsertFill(metaObject, "createdAt", OffsetDateTime.class, OffsetDateTime.now());
    this.strictInsertFill(metaObject, "updatedAt", OffsetDateTime.class, OffsetDateTime.now());
  }

  @Override
  public void updateFill(MetaObject metaObject) {
    super.updateFill(metaObject);
    this.strictUpdateFill(metaObject, "updatedAt", OffsetDateTime.class, OffsetDateTime.now());
  }
}
