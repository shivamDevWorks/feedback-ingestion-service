package com.solfoundry.ingestion.sources;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.domain.SourceInstance;
import com.solfoundry.ingestion.domain.SourceType;
import com.solfoundry.ingestion.sources.model.PullResult;
import com.solfoundry.ingestion.sources.model.UnifiedFeedback;

import java.time.Instant;
import java.util.List;

public interface FeedbackSourceAdapter {
  SourceType supportedType();

  /**
   * Normalize push payload into one or more unified feedback objects.
   * Some push events can contain batches.
   */
  List<UnifiedFeedback> normalizePush(SourceInstance sourceInstance, JsonNode payload);

  /**
   * Fetch and normalize feedback from external source.
   * Cursor is source-specific, stored in SourceInstance.lastCursor.
   */
  PullResult fetchAndNormalize(SourceInstance sourceInstance, Instant from, Instant to, String cursor);
}
