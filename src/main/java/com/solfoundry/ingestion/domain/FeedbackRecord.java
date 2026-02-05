package com.solfoundry.ingestion.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.solfoundry.ingestion.common.jpa.JsonStringConverter;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "feedback_records",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_feedback_dedup",
            columnNames = {"tenant_id", "source_instance_id", "external_id"}
        )
    },
    indexes = {
        @Index(name = "idx_feedback_tenant_time", columnList = "tenant_id, occurred_at"),
        @Index(name = "idx_feedback_type", columnList = "type")
    }
)
public class FeedbackRecord {
  @Id
  @Column(nullable = false, updatable = false)
  private UUID id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "tenant_id", nullable = false)
  private Tenant tenant;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "source_instance_id", nullable = false)
  private SourceInstance sourceInstance;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private FeedbackType type;

  /**
   * The external identifier from the source system (e.g., tweet id, review id, post id).
   */
  @Column(name = "external_id", nullable = false)
  private String externalId;

  /**
   * Language code like "en", "hi", etc.
   */
  @Column(nullable = false)
  private String language;

  /**
   * Main user-visible text content.
   */
  @Column(columnDefinition = "text", nullable = false)
  private String text;

  /**
   * Source-specific metadata (e.g., appVersion, country, rating, likes, etc.)
   */
  @Convert(converter = JsonStringConverter.class)
  @Column(columnDefinition = "text")
  private JsonNode metadata;

  /**
   * Raw payload stored for auditing/debugging.
   */
  @Convert(converter = JsonStringConverter.class)
  @Column(columnDefinition = "text")
  private JsonNode rawPayload;

  /**
   * Time the feedback was created/occurred at the source.
   */
  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  /**
   * Time the system ingested/persisted it.
   */
  @Column(name = "ingested_at", nullable = false, updatable = false)
  private Instant ingestedAt;

  @PrePersist
  void prePersist() {
    if (id == null) id = UUID.randomUUID();
    if (ingestedAt == null) ingestedAt = Instant.now();
  }
}
