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
@Table(name = "source_instances",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_tenant_source_name", columnNames = {"tenant_id", "name"})
    },
    indexes = {
        @Index(name = "idx_source_tenant", columnList = "tenant_id"),
        @Index(name = "idx_source_type", columnList = "type")
    }
)
public class SourceInstance {
  @Id
  @Column(nullable = false, updatable = false)
  private UUID id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "tenant_id", nullable = false)
  private Tenant tenant;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SourceType type;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private IntegrationMode integrationMode;

  /**
   * Human-friendly name, to allow multiple sources of same type per tenant.
   * Example: "android-prod", "android-beta" for Play Store.
   */
  @Column(nullable = false)
  private String name;

  /**
   * Source-specific configuration, e.g. API key, baseUrl, appId, etc.
   */
  @Convert(converter = JsonStringConverter.class)
  @Column(columnDefinition = "text")
  private JsonNode config;

  /**
   * Cron expression for polling (pull integrations).
   */
  private String pollCron;

  /**
   * Last time we scheduled a poll for this source.
   */
  private Instant lastPolledAt;

  /**
   * Cursor/checkpoint used by pull connectors to do incremental fetch.
   */
  @Column(columnDefinition = "text")
  private String lastCursor;

  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  @Column(nullable = false)
  private Instant updatedAt;

  @PrePersist
  void prePersist() {
    if (id == null) id = UUID.randomUUID();
    var now = Instant.now();
    if (createdAt == null) createdAt = now;
    if (updatedAt == null) updatedAt = now;
  }

  @PreUpdate
  void preUpdate() {
    updatedAt = Instant.now();
  }
}
