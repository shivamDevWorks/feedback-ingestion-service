package com.solfoundry.ingestion.service;

import com.solfoundry.ingestion.domain.IntegrationMode;
import com.solfoundry.ingestion.repo.SourceInstanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class PullScheduler {

  private final SourceInstanceRepository sourceRepo;
  private final IngestionCommandService commands;

  /**
   * Runs every minute and triggers pull sources whose cron matches "now".
   * This keeps the system simple while supporting per-source scheduling.
   */
  @Scheduled(fixedDelayString = "PT60S")
  @Transactional
  public void tick() {
    var now = ZonedDateTime.now(ZoneOffset.UTC); // or ZoneId.systemDefault()
    var sources = sourceRepo.findAll();

    for (var s : sources) {
      if (s.getIntegrationMode() != IntegrationMode.PULL) continue;
      if (s.getPollCron() == null || s.getPollCron().isBlank()) continue;

      try {
        var cron = CronExpression.parse(s.getPollCron());

        var last = (s.getLastPolledAt() == null)
                ? now.minusHours(1)
                : s.getLastPolledAt().atZone(ZoneOffset.UTC); // convert Instant -> ZonedDateTime

        var next = cron.next(last);

        if (next != null && !next.isAfter(now)) {
          Instant from = s.getLastPolledAt() == null ? Instant.now().minus(Duration.ofHours(24)) : s.getLastPolledAt();
          Instant to = Instant.now();

          log.info("Scheduling pull for tenant={}, source={} ({}) from={} to={}",
                  s.getTenant().getId(), s.getId(), s.getName(), from, to);

          commands.submitPull(s.getTenant().getId(), s.getId(), from, to, s.getLastCursor());

          s.setLastPolledAt(to);
          sourceRepo.save(s);
        }
      } catch (Exception e) {
        log.warn("Invalid cron for source {}: {}", s.getId(), s.getPollCron(), e);
      }
    }
  }

}
