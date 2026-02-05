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
import java.util.List;

/**
 * Play Store review adapter:
 * For this assignment we implement push normalization (webhook / file import).
 * Pull can be implemented using Google Play Developer API with OAuth.
 */
@Component
public class GooglePlayReviewAdapter implements FeedbackSourceAdapter {

  private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

  @Override
  public SourceType supportedType() {
    return SourceType.GOOGLE_PLAY_REVIEW;
  }

  @Override
  public List<UnifiedFeedback> normalizePush(SourceInstance sourceInstance, JsonNode payload) {
    // Expected payload:
    // { "reviewId":"r-1", "rating":1, "text":"...", "appVersion":"1.2.3", "createdAt":"...", "language":"en" }
    String id = payload.path("reviewId").asText(payload.path("id").asText("unknown"));
    String text = payload.path("text").asText(payload.path("content").asText(""));
    String lang = payload.path("language").asText(language(sourceInstance));
    Instant occurred = parseInstant(payload.path("createdAt").asText(null));
    if (occurred == null) occurred = Instant.now();

    var metadata = MAPPER.createObjectNode();
    metadata.put("rating", payload.path("rating").asInt(-1));
    metadata.put("appVersion", payload.path("appVersion").asText(null));
    metadata.put("author", payload.path("author").asText(null));

    return List.of(UnifiedFeedback.builder()
        .type(FeedbackType.REVIEW)
        .externalId(id)
        .language(lang)
        .text(text)
        .occurredAt(occurred)
        .metadata(metadata)
        .rawPayload(payload)
        .build());
  }

  @Override
  public PullResult fetchAndNormalize(SourceInstance sourceInstance, Instant from, Instant to, String cursor) {
    // Stub (would use Google Play Android Publisher API)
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
