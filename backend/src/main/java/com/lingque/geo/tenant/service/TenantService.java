package com.lingque.geo.tenant.service;

import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.tenant.dto.TenantCreateRequest;
import com.lingque.geo.tenant.dto.TenantResponse;
import com.lingque.geo.tenant.dto.TenantUpdateRequest;

public interface TenantService {

  TenantResponse create(TenantCreateRequest request);

  TenantResponse getById(String id);

  PageResponse<TenantResponse> page(long pageNo, long pageSize, String keyword);

  TenantResponse update(String id, TenantUpdateRequest request);

  void delete(String id);
}
