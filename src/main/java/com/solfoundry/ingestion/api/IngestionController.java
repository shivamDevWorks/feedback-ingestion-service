package com.solfoundry.ingestion.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.repo.SourceInstanceRepository;
import com.solfoundry.ingestion.service.IngestionCommandService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ingest")
public class IngestionController {

  @Autowired
  private  IngestionCommandService commands;

  @Autowired
  private  SourceInstanceRepository sources;

  /**
   * Push ingest endpoint (webhook).
   * This accepts a raw JSON payload and produces an async ingestion command to Kafka.
   */
  @PostMapping("/push/{tenantId}/{sourceInstanceId}")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Map<String, Object> push(
      @PathVariable UUID tenantId,
      @PathVariable UUID sourceInstanceId,
      @RequestBody JsonNode payload
  ) {
    // Validate source exists (fast fail)
    sources.findByTenantIdAndId(tenantId, sourceInstanceId)
        .orElseThrow(() -> new IllegalArgumentException("Source instance not found"));
    commands.submitPush(tenantId, sourceInstanceId, payload);
    return Map.of("status", "accepted");
  }

  /**
   * Pull ingest trigger (manual).
   */
  @PostMapping("/pull/{tenantId}/{sourceInstanceId}")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Map<String, Object> pull(
      @PathVariable UUID tenantId,
      @PathVariable UUID sourceInstanceId,
      @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
  ) {
    var src = sources.findByTenantIdAndId(tenantId, sourceInstanceId)
        .orElseThrow(() -> new IllegalArgumentException("Source instance not found"));
    commands.submitPull(tenantId, sourceInstanceId, from, to, src.getLastCursor());
    return Map.of("status", "accepted", "cursor", src.getLastCursor());
  }
}
