package com.lingque.geo.media;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.media.dto.MediaOutletCreateRequest;
import com.lingque.geo.media.dto.MediaOutletResponse;
import com.lingque.geo.media.dto.MediaOutletUpdateRequest;
import com.lingque.geo.media.entity.MediaOutletEntity;
import com.lingque.geo.media.mapper.MediaOutletMapper;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class MediaService extends ServiceImpl<MediaOutletMapper, MediaOutletEntity> {

  public List<MediaOutlet> list(MediaCategory category, String q) {
    LambdaQueryWrapper<MediaOutletEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(MediaOutletEntity::getDeleted, 0);
    wrapper.eq(MediaOutletEntity::getIsAvailable, true);

    if (category != null) {
      wrapper.eq(MediaOutletEntity::getCategory, category.name());
    }

    if (StringUtils.hasText(q)) {
      wrapper.and(w -> w
          .like(MediaOutletEntity::getName, q.trim())
          .or()
          .like(MediaOutletEntity::getCode, q.trim())
      );
    }

    wrapper.orderByDesc(MediaOutletEntity::getCreatedAt);

    return list(wrapper).stream()
        .map(this::toMediaOutlet)
        .collect(Collectors.toList());
  }

  public MediaOutletResponse create(MediaOutletCreateRequest request) {
    LambdaQueryWrapper<MediaOutletEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(MediaOutletEntity::getCode, request.code());
    wrapper.eq(MediaOutletEntity::getDeleted, 0);
    if (count(wrapper) > 0) {
      throw new BizException("媒体编码已存在");
    }

    MediaOutletEntity entity = new MediaOutletEntity();
    entity.code = request.code();
    entity.name = request.name();
    entity.category = request.category() != null ? request.category().name() : null;
    entity.region = request.region();
    entity.tags = request.tags() != null ? String.join(",", request.tags()) : null;
    entity.platforms = request.platforms() != null ? String.join(",", request.platforms()) : null;
    entity.price = request.price();
    entity.deliveryTime = request.deliveryTime();
    entity.notes = request.notes();
    entity.isAvailable = request.isAvailable() != null ? request.isAvailable() : true;
    entity.supportsUrl = request.supportsUrl() != null ? request.supportsUrl() : false;
    entity.supportsContact = request.supportsContact() != null ? request.supportsContact() : false;
    entity.supportsImage = request.supportsImage() != null ? request.supportsImage() : false;
    entity.isSelfMedia = request.isSelfMedia() != null ? request.isSelfMedia() : false;
    entity.supplierCode = request.supplierCode();
    entity.deleted = 0;

    save(entity);
    return MediaOutletResponse.from(entity);
  }

  public MediaOutletResponse getById(String id) {
    Long mediaId;
    try {
      mediaId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("媒体ID格式不正确");
    }

    MediaOutletEntity entity = getById(mediaId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("媒体不存在");
    }

    return MediaOutletResponse.from(entity);
  }

  public PageResponse<MediaOutletResponse> page(long pageNo, long pageSize, MediaCategory category, String keyword) {
    LambdaQueryWrapper<MediaOutletEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(MediaOutletEntity::getDeleted, 0);

    if (category != null) {
      wrapper.eq(MediaOutletEntity::getCategory, category.name());
    }

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like(MediaOutletEntity::getName, keyword.trim())
          .or()
          .like(MediaOutletEntity::getCode, keyword.trim())
      );
    }

    wrapper.orderByDesc(MediaOutletEntity::getCreatedAt);

    Page<MediaOutletEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<MediaOutletResponse> records = resultPage.getRecords()
        .stream()
        .map(MediaOutletResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public MediaOutletResponse update(String id, MediaOutletUpdateRequest request) {
    Long mediaId;
    try {
      mediaId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("媒体ID格式不正确");
    }

    MediaOutletEntity entity = getById(mediaId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("媒体不存在");
    }

    if (StringUtils.hasText(request.code())) {
      entity.code = request.code();
    }
    if (StringUtils.hasText(request.name())) {
      entity.name = request.name();
    }
    if (request.category() != null) {
      entity.category = request.category().name();
    }
    if (StringUtils.hasText(request.region())) {
      entity.region = request.region();
    }
    if (request.tags() != null) {
      entity.tags = String.join(",", request.tags());
    }
    if (request.platforms() != null) {
      entity.platforms = String.join(",", request.platforms());
    }
    if (request.price() != null) {
      entity.price = request.price();
    }
    if (StringUtils.hasText(request.deliveryTime())) {
      entity.deliveryTime = request.deliveryTime();
    }
    if (StringUtils.hasText(request.notes())) {
      entity.notes = request.notes();
    }
    if (request.isAvailable() != null) {
      entity.isAvailable = request.isAvailable();
    }
    if (request.supportsUrl() != null) {
      entity.supportsUrl = request.supportsUrl();
    }
    if (request.supportsContact() != null) {
      entity.supportsContact = request.supportsContact();
    }
    if (request.supportsImage() != null) {
      entity.supportsImage = request.supportsImage();
    }
    if (request.isSelfMedia() != null) {
      entity.isSelfMedia = request.isSelfMedia();
    }
    if (StringUtils.hasText(request.supplierCode())) {
      entity.supplierCode = request.supplierCode();
    }

    updateById(entity);
    return MediaOutletResponse.from(entity);
  }

  public void delete(String id) {
    Long mediaId;
    try {
      mediaId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("媒体ID格式不正确");
    }

    MediaOutletEntity entity = getById(mediaId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("媒体不存在");
    }

    entity.deleted = 1;
    updateById(entity);
  }

  private MediaOutlet toMediaOutlet(MediaOutletEntity entity) {
    List<String> tagsList = entity.tags != null ? List.of(entity.tags.split(",")) : List.of();

    return new MediaOutlet(
        entity.code,
        entity.name,
        entity.category != null ? MediaCategory.valueOf(entity.category) : null,
        entity.region,
        entity.supplierCode,
        tagsList,
        entity.price,
        entity.deliveryTime,
        entity.notes,
        entity.isAvailable != null && entity.isAvailable,
        entity.supportsUrl != null && entity.supportsUrl,
        entity.supportsContact != null && entity.supportsContact,
        entity.isSelfMedia != null && entity.isSelfMedia
    );
  }
}
