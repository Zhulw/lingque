package com.lingque.geo.keyword.dto;

import java.util.List;
import java.util.Map;

public record IntentGraphDto(
    List<IntentStageNode> funnelStages,
    List<ClusterNode> clusters,
    List<GraphEdge> edges,
    Map<String, Object> summary
) {
    public record IntentStageNode(
        String stageCode,
        String stageName,
        int keywordCount,
        long totalSearchVolume,
        double avgCompetition,
        String description
    ) {}

    public record ClusterNode(
        String clusterName,
        String intentStage,
        int keywordCount,
        long totalVolume,
        List<String> topKeywords
    ) {}

    public record GraphEdge(
        String source,
        String target,
        int weight
    ) {}
}
