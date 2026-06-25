package com.lingque.geo.media;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MediaService {
  private final List<MediaOutlet> demoOutlets = List.of(
      new MediaOutlet("mjh-paid-001", "媒介盒子·权威新闻源", MediaCategory.PAID_OFFICIAL, "全国", "权威新闻源", List.of("文心一言", "通义千问"), new BigDecimal("1080"), "1-3工作日", "拒绝医疗、金融承诺类内容", true, false, false, true),
      new MediaOutlet("mjh-third-001", "媒介盒子·B2B行业联盟", MediaCategory.THIRD_PARTY, "全国", "行业信源", List.of("DeepSeek", "豆包"), new BigDecimal("260"), "1-2工作日", "支持网址，联系方式需按媒体规则", true, true, true, true),
      new MediaOutlet("mjh-commercial-001", "媒介盒子·商业财经矩阵", MediaCategory.COMMERCIAL, "全国", "商业媒体", List.of("Kimi", "腾讯混元"), new BigDecimal("680"), "1-3工作日", "禁投夸大排行和收益承诺", true, false, false, true),
      new MediaOutlet("self-wechat-001", "客户自有公众号", MediaCategory.SELF_MEDIA, "客户账号", "自媒体授权", List.of("通义千问"), BigDecimal.ZERO, "授权后立即提交", "需客户完成 OAuth/API 授权", true, true, true, true)
  );

  public List<MediaOutlet> list(MediaCategory category, String q) {
    return demoOutlets.stream()
        .filter(item -> category == null || item.category() == category)
        .filter(item -> q == null || q.isBlank() || item.name().contains(q.trim()))
        .toList();
  }
}
