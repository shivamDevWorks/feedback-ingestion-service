package com.solfoundry.ingestion.messaging;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/**
 * Normalized ingestion command.
 * For PUSH: payload is present.
 * For PULL: payload may be null; the adapter will fetch using source config and optional time range/cursor.
 */
public record IngestionRequest(
    UUID tenantId,
    UUID sourceInstanceId,
    Mode mode,
    Instant requestedAt,
    Instant fromTime,
    Instant toTime,
    String cursor,
    JsonNode payload
) {
  public enum Mode { PUSH, PULL }
}
