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
 * Twitter adapter:
 * Push can come from webhook/crawler.
 * Pull can be implemented using X API (bearer token) or a firehose provider.
 */
@Component
public class TwitterAdapter implements FeedbackSourceAdapter {

  private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

  @Override
  public SourceType supportedType() {
    return SourceType.TWITTER;
  }

  @Override
  public List<UnifiedFeedback> normalizePush(SourceInstance sourceInstance, JsonNode payload) {
    // Expected payload:
    // { "tweetId":"t-1", "text":"...", "createdAt":"...", "user":"...", "country":"IN", "language":"en" }
    String id = payload.path("tweetId").asText(payload.path("id").asText("unknown"));
    String text = payload.path("text").asText("");
    String lang = payload.path("language").asText(language(sourceInstance));
    Instant occurred = parseInstant(payload.path("createdAt").asText(null));
    if (occurred == null) occurred = Instant.now();

    var metadata = MAPPER.createObjectNode();
    metadata.put("user", payload.path("user").asText(null));
    metadata.put("country", payload.path("country").asText(null));
    metadata.put("retweets", payload.path("retweets").asInt(-1));
    metadata.put("likes", payload.path("likes").asInt(-1));

    return List.of(UnifiedFeedback.builder()
        .type(FeedbackType.TWEET)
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
    // Stub (would call X API)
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
