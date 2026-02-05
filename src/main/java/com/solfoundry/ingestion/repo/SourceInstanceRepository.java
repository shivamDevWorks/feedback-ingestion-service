package com.solfoundry.ingestion.repo;

import com.solfoundry.ingestion.domain.SourceInstance;
import com.solfoundry.ingestion.domain.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SourceInstanceRepository extends JpaRepository<SourceInstance, UUID> {
  List<SourceInstance> findAllByTenantId(UUID tenantId);
  List<SourceInstance> findAllByType(SourceType type);
  Optional<SourceInstance> findByTenantIdAndId(UUID tenantId, UUID id);
}
