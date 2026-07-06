package com.lingque.geo.recheck.dto;

import java.util.List;

public record ArticleRecheckRunRequest(
        String publishRecordId,
        String questionSource,
        String clusterName,
        Integer priorityMax,
        Integer questionLimit,
        List<String> providers,
        List<String> manualQuestions
) {
}
