# Feedback Ingestion Service (Java / Spring Boot)

This repo implements a **multi-tenant**, **extensible** ingestion system that can ingest feedback from **heterogeneous sources** (push + pull), **normalize** into a **uniform internal model**, preserve **source-specific metadata**, and provide **idempotent ingestion / de-duplication**.

## ✅ Requirements Coverage (from assignment)

- **Heterogeneous sources supported**
  - Intercom (conversation) – push normalization
  - Google Play Store Reviews – push normalization
  - Twitter/X – push normalization
  - Discourse Forum – pull normalization (real public API), push supported as well
- **Push + Pull integration model**
  - Push: `POST /api/v1/ingest/push/{tenantId}/{sourceInstanceId}`
  - Pull: `POST /api/v1/ingest/pull/{tenantId}/{sourceInstanceId}?from=...&to=...`
  - Scheduled Pull: set `pollCron` on a pull source instance
- **Metadata ingestion**
  - Unified feedback includes common fields + a `metadata` JSON blob for source-specific fields
- **Multi-tenancy**
  - All records are scoped by `tenantId`
  - Multiple source instances (even of same type) can exist per tenant
- **Normalization / transformation**
  - All sources normalize into a single internal record: `FeedbackRecord`
- **Idempotency / de-dup**
  - Redis `SETNX` based idempotency key + DB unique constraint
- **Extensibility**
  - Add a new source by implementing `FeedbackSourceAdapter` and registering as a Spring bean

---

## Architecture (High-level)

1. **API layer** accepts push/pull triggers
2. **Kafka** is used as the ingestion queue for throughput and decoupling
3. **Worker** consumes ingestion requests and calls the right source adapter (Strategy)
4. **Normalizer** maps source payload to `UnifiedFeedback`
5. **Idempotency layer** (Redis + DB) prevents duplicates
6. **Postgres** stores the unified feedback + metadata + raw payload
7. **Scheduler** triggers pull sources based on per-source cron

Key design patterns:
- Strategy: `FeedbackSourceAdapter` per source type
- Registry: `AdapterRegistry`
- Async pipeline: Kafka producer/consumer separation
- Idempotency: Redis-based claim + DB constraint fallback

---

## Run (Docker)

### Prerequisites
- Docker + Docker Compose

### Start
```bash
```

Service will be available at:
- API: `http://localhost:8080`
- Health: `http://localhost:8080/actuator/health`

---

## Quick Start (Create Tenant + Sources + Ingest)

### 1) Create a tenant
```bash
curl -X POST http://localhost:8080/api/v1/tenants \
  -H "Content-Type: application/json" \
  -d '{ "name": "acme" }'
```

Copy the returned `id` as `TENANT_ID`.

### 2) Create a Discourse source (PULL) – uses real public API
```bash
curl -X POST http://localhost:8080/api/v1/tenants/$TENANT_ID/sources \
  -H "Content-Type: application/json" \
  -d '{
    "type": "DISCOURSE",
    "integrationMode": "PULL",
    "name": "meta-discourse",
    "pollCron": "0 */5 * * * *",
    "config": { "baseUrl": "https://meta.discourse.org", "language": "en" }
  }'
```

Copy the returned `id` as `SOURCE_ID`.

### 3) Trigger a pull (time range)
```bash
curl -X POST "http://localhost:8080/api/v1/ingest/pull/$TENANT_ID/$SOURCE_ID?from=2021-01-01T00:00:00Z&to=2021-02-20T00:00:00Z"
```

### 4) Create a Play Store source (PUSH)
```bash
curl -X POST http://localhost:8080/api/v1/tenants/$TENANT_ID/sources \
  -H "Content-Type: application/json" \
  -d '{
    "type": "GOOGLE_PLAY_REVIEW",
    "integrationMode": "PUSH",
    "name": "android-prod",
    "config": { "language": "en" }
  }'
```

### 5) Push a review payload
```bash
curl -X POST http://localhost:8080/api/v1/ingest/push/$TENANT_ID/$SOURCE_ID \
  -H "Content-Type: application/json" \
  -d '{
    "reviewId": "r-1001",
    "rating": 1,
    "appVersion": "2.4.1",
    "text": "To be honest, the app keeps updating and it consumes too much storage.",
    "createdAt": "2026-02-01T10:12:00Z",
    "language": "en"
  }'
```

### 6) Query ingested feedback
```bash
curl "http://localhost:8080/api/v1/feedback?tenantId=$TENANT_ID&from=1970-01-01T00:00:00Z&to=2999-01-01T00:00:00Z"
```

---

## Extending: Add a New Feedback Source

1. Create a new adapter:
- `src/main/java/com/solfoundry/ingestion/sources/impl/MyNewSourceAdapter.java`
- Implement `FeedbackSourceAdapter`

2. Return its `supportedType()`.

3. Spring automatically registers it; `AdapterRegistry` will pick it up.


