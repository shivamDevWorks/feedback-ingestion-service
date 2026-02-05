package com.solfoundry.ingestion.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.domain.IntegrationMode;
import com.solfoundry.ingestion.domain.SourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateSourceInstanceRequest(
    @NotNull SourceType type,
    @NotNull IntegrationMode integrationMode,
    @NotBlank String name,
    JsonNode config,
    String pollCron
) {}
