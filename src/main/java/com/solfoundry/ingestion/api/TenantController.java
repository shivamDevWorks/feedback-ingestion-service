package com.solfoundry.ingestion.api;

import com.solfoundry.ingestion.api.dto.CreateTenantRequest;
import com.solfoundry.ingestion.domain.Tenant;
import com.solfoundry.ingestion.repo.TenantRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tenants")
public class TenantController {

  @Autowired
  private  TenantRepository tenantRepository;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Tenant create(@Valid @RequestBody CreateTenantRequest req) {
    var t = Tenant.builder().name(req.name()).build();
    return tenantRepository.save(t);
  }

  @GetMapping("/{tenantId}")
  public Tenant get(@PathVariable UUID tenantId) {
    return tenantRepository.findById(tenantId).orElseThrow(() -> new IllegalArgumentException("Tenant not found"));
  }
}
