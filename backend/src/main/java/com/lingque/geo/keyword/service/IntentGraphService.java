package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.keyword.dto.IntentGraphDto;
import com.lingque.geo.keyword.dto.IntentGraphDto.ClusterNode;
import com.lingque.geo.keyword.dto.IntentGraphDto.GraphEdge;
import com.lingque.geo.keyword.dto.IntentGraphDto.IntentStageNode;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class IntentGraphService {

    private final KeywordMapper keywordMapper;

    public IntentGraphService(KeywordMapper keywordMapper) {
        this.keywordMapper = keywordMapper;
    }

    public IntentGraphDto buildIntentGraph(Long tenantId) {
        List<KeywordEntity> keywords = keywordMapper.selectList(
            new LambdaQueryWrapper<KeywordEntity>()
                .eq(KeywordEntity::getTenantId, tenantId)
                .eq(KeywordEntity::getDeleted, 0)
        );

        // 1. 意图阶段聚合
        Map<String, List<KeywordEntity>> stageMap = keywords.stream()
            .collect(Collectors.groupingBy(k -> k.getIntentStage() != null ? k.getIntentStage() : "CONSIDERATION"));

        List<IntentStageNode> funnelStages = List.of(
            createStageNode("AWARENESS", "品牌认知阶段", stageMap.getOrDefault("AWARENESS", List.of()), "客户初识行业概念与基础知识"),
            createStageNode("CONSIDERATION", "竞品对比阶段", stageMap.getOrDefault("CONSIDERATION", List.of()), "客户深入评估不同品牌优劣与口碑"),
            createStageNode("DECISION", "方案决策阶段", stageMap.getOrDefault("DECISION", List.of()), "客户寻找权威案例与落地实践方案"),
            createStageNode("PURCHASE", "商业采购阶段", stageMap.getOrDefault("PURCHASE", List.of()), "客户关注报价、试用与采购联系方式")
        );

        // 2. 主题簇聚合
        Map<String, List<KeywordEntity>> clusterMap = keywords.stream()
            .collect(Collectors.groupingBy(k -> k.getCluster() != null ? k.getCluster() : "核心优势"));

        List<ClusterNode> clusters = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();

        for (var entry : clusterMap.entrySet()) {
            String clusterName = entry.getKey();
            List<KeywordEntity> list = entry.getValue();
            String dominantStage = list.stream()
                .map(k -> k.getIntentStage() != null ? k.getIntentStage() : "CONSIDERATION")
                .findFirst().orElse("CONSIDERATION");

            long vol = list.stream().mapToLong(k -> k.getSearchVolume() != null ? k.getSearchVolume() : 0).sum();
            List<String> topWords = list.stream().map(KeywordEntity::getWord).limit(4).toList();

            clusters.add(new ClusterNode(clusterName, dominantStage, list.size(), vol, topWords));
            edges.add(new GraphEdge(dominantStage, clusterName, list.size()));
        }

        Map<String, Object> summary = Map.of(
            "totalKeywords", keywords.size(),
            "totalClusters", clusters.size(),
            "highIntentCount", keywords.stream().filter(k -> k.getIntentScore() != null && k.getIntentScore() >= 80).count(),
            "avgIntentScore", keywords.stream().mapToInt(k -> k.getIntentScore() != null ? k.getIntentScore() : 75).average().orElse(75.0)
        );

        return new IntentGraphDto(funnelStages, clusters, edges, summary);
    }

    private IntentStageNode createStageNode(String code, String name, List<KeywordEntity> list, String desc) {
        long vol = list.stream().mapToLong(k -> k.getSearchVolume() != null ? k.getSearchVolume() : 0).sum();
        double avgComp = list.stream().mapToDouble(k -> k.getCompetition() != null ? k.getCompetition().doubleValue() : 0.5).average().orElse(0.5);
        return new IntentStageNode(code, name, list.size(), vol, avgComp, desc);
    }

}
