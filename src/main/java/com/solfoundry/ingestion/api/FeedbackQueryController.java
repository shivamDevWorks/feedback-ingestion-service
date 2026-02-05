package com.solfoundry.ingestion.api;

import com.solfoundry.ingestion.domain.FeedbackType;
import com.solfoundry.ingestion.repo.FeedbackRecordRepository;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/feedback")
public class FeedbackQueryController {

  @Autowired
  private  FeedbackRecordRepository feedbackRepo;

  @GetMapping
  public Page<?> search(
      @RequestParam @NotNull UUID tenantId,
      @RequestParam(required = false) FeedbackType type,
      @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size
  ) {
    var pageable = PageRequest.of(page, Math.min(size, 200));
    if (type == null) {
      return feedbackRepo.findByTenantIdAndOccurredAtBetween(tenantId, from, to, pageable);
    }
    return feedbackRepo.findByTenantIdAndTypeAndOccurredAtBetween(tenantId, type, from, to, pageable);
  }
}
