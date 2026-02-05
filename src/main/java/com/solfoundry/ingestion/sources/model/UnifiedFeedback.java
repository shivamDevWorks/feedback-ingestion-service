package com.solfoundry.ingestion.sources.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.domain.FeedbackType;
import lombok.Builder;

import java.time.Instant;

@Builder
public record UnifiedFeedback(
    FeedbackType type,
    String externalId,
    String language,
    String text,
    Instant occurredAt,
    JsonNode metadata,
    JsonNode rawPayload
) {}
