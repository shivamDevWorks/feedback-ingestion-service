package com.solfoundry.ingestion.sources.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solfoundry.ingestion.domain.FeedbackType;
import com.solfoundry.ingestion.domain.SourceInstance;
import com.solfoundry.ingestion.domain.SourceType;
import com.solfoundry.ingestion.sources.FeedbackSourceAdapter;
import com.solfoundry.ingestion.sources.model.PullResult;
import com.solfoundry.ingestion.sources.model.UnifiedFeedback;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Intercom adapter:
 * - In real life: webhook (push) for conversation events OR pull via Intercom API.
 * - For this assignment: implement robust push normalization + a stub pull implementation.
 */
@Component
public class IntercomAdapter implements FeedbackSourceAdapter {

  private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

  @Override
  public SourceType supportedType() {
    return SourceType.INTERCOM;
  }

  @Override
  public List<UnifiedFeedback> normalizePush(SourceInstance sourceInstance, JsonNode payload) {
    // Expected payload (example for interview):
    // {
    //   "conversationId":"123",
    //   "messages":[{"authorType":"USER","authorName":"Ashlin Paul","text":"...","createdAt":"2026-02-01T10:00:00Z"}, ...],
    //   "language":"en"
    // }
    String conversationId = payload.path("conversationId").asText(payload.path("id").asText("unknown"));
    String lang = payload.path("language").asText(language(sourceInstance));

    Instant occurred = parseInstant(payload.path("createdAt").asText(null));
    if (occurred == null) occurred = Instant.now();

    StringBuilder sb = new StringBuilder();
    var messages = payload.path("messages");
    if (messages.isArray()) {
      for (JsonNode m : messages) {
        String who = m.path("authorName").asText(m.path("authorType").asText("UNKNOWN"));
        String text = m.path("text").asText("");
        sb.append(who).append(": ").append(text).append("\n");
        var ts = parseInstant(m.path("createdAt").asText(null));
        if (ts != null && ts.isAfter(occurred)) occurred = ts;
      }
    } else {
      // Fallback: try common keys
      sb.append(payload.path("text").asText(""));
    }

    var metadata = MAPPER.createObjectNode();
    metadata.put("conversationId", conversationId);

    return List.of(UnifiedFeedback.builder()
        .type(FeedbackType.CONVERSATION)
        .externalId(conversationId)
        .language(lang)
        .text(sb.toString().trim())
        .occurredAt(occurred)
        .metadata(metadata)
        .rawPayload(payload)
        .build());
  }

  @Override
  public PullResult fetchAndNormalize(SourceInstance sourceInstance, Instant from, Instant to, String cursor) {
    // Stub: In real life, call Intercom Search Conversations API.
    return PullResult.builder().items(List.of()).nextCursor(cursor).build();
  }

  private static String language(SourceInstance si) {
    if (si.getConfig() != null && si.getConfig().hasNonNull("language")) {
      return si.getConfig().get("language").asText("en");
    }
    return "en";
  }

  private static Instant parseInstant(String s) {
    if (s == null || s.isBlank()) return null;
    try { return Instant.parse(s); } catch (Exception e) { return null; }
  }
}
