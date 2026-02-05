package com.solfoundry.ingestion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.messaging.IngestionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionCommandService {

  private final KafkaTemplate<String, IngestionRequest> kafkaTemplate;

  @Value("${app.kafka.topic}")
  private String topic;

  public void submitPush(UUID tenantId, UUID sourceInstanceId, JsonNode payload) {
    var req = new IngestionRequest(
        tenantId,
        sourceInstanceId,
        IngestionRequest.Mode.PUSH,
        Instant.now(),
        null,
        null,
        null,
        payload
    );
    kafkaTemplate.send(topic, key(tenantId, sourceInstanceId), req);
  }

  public void submitPull(UUID tenantId, UUID sourceInstanceId, Instant from, Instant to, String cursor) {
    var req = new IngestionRequest(
        tenantId,
        sourceInstanceId,
        IngestionRequest.Mode.PULL,
        Instant.now(),
        from,
        to,
        cursor,
        null
    );
    kafkaTemplate.send(topic, key(tenantId, sourceInstanceId), req);
  }

  private static String key(UUID tenantId, UUID sourceInstanceId) {
    return tenantId + ":" + sourceInstanceId;
  }
}
