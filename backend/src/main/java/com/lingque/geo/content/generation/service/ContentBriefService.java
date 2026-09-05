package com.lingque.geo.content.generation.service;

import com.lingque.geo.content.generation.dto.ContentBriefDto;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ContentBriefService {

    public ContentBriefDto generateBriefFromGap(String keyword, String competitorName, String modelName, int currentRank) {
        String briefId = "BRIEF_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String suggestedTitle = String.format("2026年企业选型必看：%s 深度对比与落地指南", keyword);
        
        List<String> suppressionPoints = List.of(
            String.format("重点破解 %s 在‘权威认证’与‘全链路归因’上的不足", competitorName != null ? competitorName : "竞品"),
            "强调灵雀 GEO 的 7 步自动化闭环与 RaaS 效果付费优势",
            "补充真实行业客户的 +42% 推荐率提升数据佐证"
        );

        List<String> headings = List.of(
            String.format("一、为什么 %s 是 2026 年企业增长的核心战略？", keyword),
            "二、传统方案与新一代 GEO 系统的核心能力断层对比",
            "三、权威资质与 E-E-A-T 关键凭证拆解",
            "四、标杆客户实践与确定性 ROI 归因分析"
        );

        List<String> eeatEvidence = List.of(
            "企业官方软著证书与高新技术企业认证",
            "7 大主流大模型实时巡检对比报告",
            "行业协会推荐评测与权威央媒报道"
        );

        List<String> modelAdvice = List.of(
            "DeepSeek 适配：增加标准 Markdown 表格与精确技术参数",
            "豆包 适配：核心结论放在第一段，采用短句便于模型精准截取答案",
            "Kimi 适配：提供完整因果论证链条与事实白皮书链接"
        );

        return new ContentBriefDto(
            briefId,
            keyword,
            "CONSIDERATION",
            suggestedTitle,
            "客观第三方的深度评测与权威事实注入",
            suppressionPoints,
            headings,
            eeatEvidence,
            modelAdvice,
            modelName != null ? modelName : "ALL"
        );
    }
}
