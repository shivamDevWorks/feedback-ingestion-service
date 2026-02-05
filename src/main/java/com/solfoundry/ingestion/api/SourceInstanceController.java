package com.solfoundry.ingestion.api;

import com.solfoundry.ingestion.api.dto.CreateSourceInstanceRequest;
import com.solfoundry.ingestion.domain.SourceInstance;
import com.solfoundry.ingestion.repo.SourceInstanceRepository;
import com.solfoundry.ingestion.repo.TenantRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tenants/{tenantId}/sources")
public class SourceInstanceController {

  @Autowired
  private  TenantRepository tenantRepository;

  @Autowired
  private  SourceInstanceRepository sourceRepository;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SourceInstance create(@PathVariable UUID tenantId, @Valid @RequestBody CreateSourceInstanceRequest req) {
    var tenant = tenantRepository.findById(tenantId)
        .orElseThrow(() -> new IllegalArgumentException("Tenant not found"));

    var src = SourceInstance.builder()
        .tenant(tenant)
        .type(req.type())
        .integrationMode(req.integrationMode())
        .name(req.name())
        .config(req.config())
        .pollCron(req.pollCron())
        .build();

    return sourceRepository.save(src);
  }

  @GetMapping
  public List<SourceInstance> list(@PathVariable UUID tenantId) {
    return sourceRepository.findAllByTenantId(tenantId);
  }

  @GetMapping("/{sourceInstanceId}")
  public SourceInstance get(@PathVariable UUID tenantId, @PathVariable UUID sourceInstanceId) {
    return sourceRepository.findByTenantIdAndId(tenantId, sourceInstanceId)
        .orElseThrow(() -> new IllegalArgumentException("Source instance not found"));
  }
}
