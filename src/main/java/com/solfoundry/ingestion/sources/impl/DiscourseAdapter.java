package com.solfoundry.ingestion.sources.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solfoundry.ingestion.domain.FeedbackType;
import com.solfoundry.ingestion.domain.SourceInstance;
import com.solfoundry.ingestion.domain.SourceType;
import com.solfoundry.ingestion.sources.FeedbackSourceAdapter;
import com.solfoundry.ingestion.sources.model.PullResult;
import com.solfoundry.ingestion.sources.model.UnifiedFeedback;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DiscourseAdapter implements FeedbackSourceAdapter {

  private final WebClient webClient;
  private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

  @Override
  public SourceType supportedType() {
    return SourceType.DISCOURSE;
  }

  @Override
  public List<UnifiedFeedback> normalizePush(SourceInstance sourceInstance, JsonNode payload) {
    // Discourse usually used as pull. But allow push of a single post payload.
    var items = new ArrayList<UnifiedFeedback>();
    var post = payload.path("post_stream").path("posts").isArray() && payload.path("post_stream").path("posts").size() > 0
        ? payload.path("post_stream").path("posts").get(0)
        : payload;
    if (post.isMissingNode() || post.isNull()) return List.of();

    items.add(fromPostJson(post, payload, language(sourceInstance)));
    return items;
  }

  @Override
  public PullResult fetchAndNormalize(SourceInstance sourceInstance, Instant from, Instant to, String cursor) {
    String baseUrl = sourceInstance.getConfig() != null && sourceInstance.getConfig().hasNonNull("baseUrl")
        ? sourceInstance.getConfig().get("baseUrl").asText()
        : "https://meta.discourse.org";

    int page = parsePage(cursor);
    // Discourse search supports: /search.json?page=1&q=after:YYYY-MM-DD before:YYYY-MM-DD
    String q = "after:" + from.toString().substring(0, 10) + " before:" + to.toString().substring(0, 10);

    JsonNode resp = webClient.get()
        .uri(baseUrl + "/search.json?page=" + page + "&q=" + urlEncode(q))
        .retrieve()
        .bodyToMono(JsonNode.class)
        .onErrorResume(ex -> Mono.just(MAPPER.createObjectNode()))
        .block();

    List<UnifiedFeedback> items = new ArrayList<>();
    var posts = resp.path("posts");
    if (posts.isArray()) {
      for (JsonNode p : posts) {
        items.add(fromSearchPostJson(p, resp, language(sourceInstance)));
      }
    }

    String nextCursor = items.isEmpty() ? cursor : "page=" + (page + 1);
    return PullResult.builder().items(items).nextCursor(nextCursor).build();
  }

  private UnifiedFeedback fromSearchPostJson(JsonNode p, JsonNode raw, String lang) {
    String id = p.path("id").asText();
    Instant created = Instant.parse(p.path("created_at").asText("1970-01-01T00:00:00Z"));
    var metadata = MAPPER.createObjectNode();
    metadata.put("username", p.path("username").asText(null));
    metadata.put("name", p.path("name").asText(null));
    metadata.put("likeCount", p.path("like_count").asInt(0));
    metadata.put("topicId", p.path("topic_id").asLong(0));

    return UnifiedFeedback.builder()
        .type(FeedbackType.POST)
        .externalId(id)
        .language(lang)
        .text(p.path("blurb").asText(""))
        .occurredAt(created)
        .metadata(metadata)
        .rawPayload(raw)
        .build();
  }

  private UnifiedFeedback fromPostJson(JsonNode post, JsonNode raw, String lang) {
    String id = post.path("id").asText();
    Instant created = Instant.parse(post.path("created_at").asText("1970-01-01T00:00:00Z"));
    var metadata = MAPPER.createObjectNode();
    metadata.put("username", post.path("username").asText(null));
    metadata.put("topicId", post.path("topic_id").asLong(0));

    String cooked = post.path("cooked").asText("");
    return UnifiedFeedback.builder()
        .type(FeedbackType.POST)
        .externalId(id)
        .language(lang)
        .text(stripHtml(cooked))
        .occurredAt(created)
        .metadata(metadata)
        .rawPayload(raw)
        .build();
  }

  private static String stripHtml(String s) {
    return s == null ? "" : s.replaceAll("<[^>]+>", "").trim();
  }

  private static String urlEncode(String s) {
    return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
  }

  private static int parsePage(String cursor) {
    if (cursor == null || cursor.isBlank()) return 1;
    if (cursor.startsWith("page=")) {
      try { return Integer.parseInt(cursor.substring("page=".length())); } catch (Exception ignored) {}
    }
    return 1;
  }

  private static String language(SourceInstance si) {
    if (si.getConfig() != null && si.getConfig().hasNonNull("language")) {
      return si.getConfig().get("language").asText("en");
    }
    return "en";
  }
}
