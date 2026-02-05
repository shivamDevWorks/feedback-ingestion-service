package com.solfoundry.ingestion.repo;

import com.solfoundry.ingestion.domain.FeedbackRecord;
import com.solfoundry.ingestion.domain.FeedbackType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackRecordRepository extends JpaRepository<FeedbackRecord, UUID> {
  Optional<FeedbackRecord> findByTenantIdAndSourceInstanceIdAndExternalId(UUID tenantId, UUID sourceInstanceId, String externalId);

  Page<FeedbackRecord> findByTenantIdAndOccurredAtBetween(UUID tenantId, Instant from, Instant to, Pageable pageable);

  Page<FeedbackRecord> findByTenantIdAndTypeAndOccurredAtBetween(UUID tenantId, FeedbackType type, Instant from, Instant to, Pageable pageable);
}
