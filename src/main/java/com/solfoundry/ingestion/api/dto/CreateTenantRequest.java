package com.solfoundry.ingestion.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateTenantRequest(
    @NotBlank String name
) {}
