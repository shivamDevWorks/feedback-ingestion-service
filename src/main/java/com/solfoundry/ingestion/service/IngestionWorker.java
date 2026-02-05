package com.solfoundry.ingestion.service;

import com.solfoundry.ingestion.domain.FeedbackRecord;
import com.solfoundry.ingestion.messaging.IngestionRequest;
import com.solfoundry.ingestion.repo.FeedbackRecordRepository;
import com.solfoundry.ingestion.repo.SourceInstanceRepository;
import com.solfoundry.ingestion.repo.TenantRepository;
import com.solfoundry.ingestion.sources.AdapterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionWorker {

  private final TenantRepository tenantRepo;
  private final SourceInstanceRepository sourceRepo;
  private final FeedbackRecordRepository feedbackRepo;
  private final AdapterRegistry adapterRegistry;
  private final IdempotencyService idempotency;

  @KafkaListener(topics = "${app.kafka.topic}", containerFactory = "kafkaListenerContainerFactory")
  public void consume(IngestionRequest req) {
    try {
      process(req);
    } catch (Exception e) {
      // In real systems: send to DLQ + alerting + retries.
      log.error("Failed to process ingestion request: {}", req, e);
    }
  }

  @Transactional
  void process(IngestionRequest req) {
    var tenant = tenantRepo.findById(req.tenantId())
        .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + req.tenantId()));

    var source = sourceRepo.findByTenantIdAndId(req.tenantId(), req.sourceInstanceId())
        .orElseThrow(() -> new IllegalArgumentException("Source instance not found: " + req.sourceInstanceId()));

    var adapter = adapterRegistry.get(source.getType());

    if (req.mode() == IngestionRequest.Mode.PUSH) {
      var items = adapter.normalizePush(source, req.payload());
      for (var item : items) {
        persistIfNew(tenant.getId(), source.getId(), source, tenant, item.type(), item.externalId(), item.language(), item.text(), item.occurredAt(), item.metadata(), item.rawPayload());
      }
      return;
    }

    // Pull
    Instant from = Objects.requireNonNullElse(req.fromTime(), Instant.now().minusSeconds(86400));
    Instant to = Objects.requireNonNullElse(req.toTime(), Instant.now());
    String cursor = req.cursor() != null ? req.cursor() : source.getLastCursor();

    var result = adapter.fetchAndNormalize(source, from, to, cursor);
    for (var item : result.items()) {
      persistIfNew(tenant.getId(), source.getId(), source, tenant, item.type(), item.externalId(), item.language(), item.text(), item.occurredAt(), item.metadata(), item.rawPayload());
    }
    source.setLastCursor(result.nextCursor());
    sourceRepo.save(source);
  }

  private void persistIfNew(
      java.util.UUID tenantId,
      java.util.UUID sourceInstanceId,
      com.solfoundry.ingestion.domain.SourceInstance source,
      com.solfoundry.ingestion.domain.Tenant tenant,
      com.solfoundry.ingestion.domain.FeedbackType type,
      String externalId,
      String language,
      String text,
      Instant occurredAt,
      com.fasterxml.jackson.databind.JsonNode metadata,
      com.fasterxml.jackson.databind.JsonNode rawPayload
  ) {
    String key = idempotency.key(tenantId.toString(), sourceInstanceId.toString(), externalId);
    boolean first = idempotency.claim(key);
    if (!first) {
      log.info("Duplicate detected (redis) tenant={}, source={}, externalId={}", tenantId, sourceInstanceId, externalId);
      return;
    }

    var record = FeedbackRecord.builder()
        .tenant(tenant)
        .sourceInstance(source)
        .type(type)
        .externalId(externalId)
        .language(language == null || language.isBlank() ? "und" : language)
        .text(text == null ? "" : text)
        .occurredAt(occurredAt == null ? Instant.now() : occurredAt)
        .metadata(metadata)
        .rawPayload(rawPayload)
        .build();

    try {
      feedbackRepo.save(record);
    } catch (DataIntegrityViolationException e) {
      // DB-level dedup for safety if redis misses (e.g., TTL expired)
      log.info("Duplicate detected (db) tenant={}, source={}, externalId={}", tenantId, sourceInstanceId, externalId);
    }
  }
}
