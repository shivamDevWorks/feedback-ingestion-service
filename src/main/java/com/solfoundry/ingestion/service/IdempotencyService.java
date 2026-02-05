package com.solfoundry.ingestion.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

  private final StringRedisTemplate redis;

  @Value("${app.idempotency.redis-prefix}")
  private String prefix;

  @Value("${app.idempotency.ttl-seconds}")
  private long ttlSeconds;

  public String key(String tenantId, String sourceInstanceId, String externalId) {
    return prefix + sha256(tenantId + "|" + sourceInstanceId + "|" + externalId);
  }

  /**
   * Returns true if this is the first time we see the key (i.e., not a duplicate).
   */
  public boolean claim(String key) {
    Boolean ok = redis.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(ttlSeconds));
    return Boolean.TRUE.equals(ok);
  }

  private static String sha256(String input) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
