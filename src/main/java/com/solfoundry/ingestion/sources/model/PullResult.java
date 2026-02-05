package com.solfoundry.ingestion.sources.model;

import lombok.Builder;

import java.util.List;

@Builder
public record PullResult(
    List<UnifiedFeedback> items,
    String nextCursor
) {}
