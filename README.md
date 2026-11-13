# Nodify Edge

A lightweight asset gateway that synchronizes content from Nodify, stores it in a database cache, and serves it to clients (browsers, mobile apps, APIs). It also provides an admin dashboard to manage versions and track access statistics.

---

## Features

- **Version management**: create, edit, publish, and duplicate application versions.
- **Asset synchronization**: fetch content nodes from Nodify and cache them in the database.
- **Asset delivery**: serve cached assets via `/assets/{versionCode}/...` with the correct `Content-Type`.
- **Access tracking**: log every asset request with client type (browser, mobile, bot, API), referer, IP, and size.
- **Statistics dashboard**: totals, last 24h / 7 days, breakdown by client type and version, top assets, top referers, and the last 50 calls.
- **Internationalization**: French and English translations.

---

## Tech Stack

- Java 21+
- Spring Boot 4 (WebFlux + Thymeleaf)
- Spring Data JPA
- PostgreSQL (or H2 for local development)
- Tailwind CSS (via CDN)
- Lombok

---

## Project Structure

```
src/main/java/com/nodify/edge/
├── EdgeApplication.java
├── config/
│   └── NodifyWebClientConfig.java
├── endpoints/
│   ├── AdminStatsEndpoint.java
│   ├── AdminVersionEndpoint.java
│   ├── AssetDeliveryEndpoint.java
│   └── HomeEndpoint.java
├── handlers/
│   ├── AssetAccessTrackingHandler.java
│   └── AssetSyncHandler.java
├── models/
│   ├── AppVersion.java
│   ├── AssetAccessEvent.java
│   ├── AssetAccessLog.java
│   ├── AssetCache.java
│   ├── ContentFile.java
│   ├── ContentNode.java
│   ├── ContentTypeEnum.java
│   └── GlobalStatsDto.java
├── repositories/
│   ├── AppVersionRepository.java
│   ├── AssetAccessLogRepository.java
│   └── AssetCacheRepository.java
└── schudelers/
    └── AssetSyncScheduler.java

src/main/resources/
├── templates/
│   ├── fragments/layout.html
│   ├── stats/dashboard.html
│   └── versions/
│       ├── list.html
│       └── fragments/
│           ├── create-modal.html
│           ├── duplicate-modal.html
│           ├── edit-modal.html
│           ├── header.html
│           └── table.html
├── static/
│   ├── css/admin.css
│   └── js/admin.js
├── messages.properties
├── messages_en.properties
└── application.properties
```

---

## Configuration

Edit `src/main/resources/application.properties`:

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/nodify_edge
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=update

# Nodify source
nodify.url=http://localhost:8080
nodify.auth-token=

# Internationalization
spring.messages.basename=messages
spring.messages.encoding=UTF-8
spring.messages.fallback-to-system-locale=false
spring.web.locale=fr
spring.web.locale-resolver=fixed
```

To use `Accept-Language` instead of a fixed locale, replace the last two lines with:

```properties
spring.web.locale-resolver=accept-header
```

---

## Running the Application

```bash
mvn clean package
mvn spring-boot:run
```

Then open:

- Admin versions: `http://localhost:7080/admin/versions`
- Statistics: `http://localhost:7080/admin/stats`
- Asset delivery: `http://localhost:7080/assets/{versionCode}/{path}`

The port is controlled by `server.port` (default in this project: `7080`).

---

## Admin Dashboard

### Versions page (`/admin/versions`)

- **Create**: opens a modal to set the version code and node codes (CSS, JS, fragments, plugins, medias, icons).
- **Sync**: forces a manual re-sync of all node groups for the version.
- **Publish**: sets the version status to `ACTIVE` (only shown for non-active versions).
- **Edit**: opens a modal to update the version code and node codes, then triggers a re-sync.
- **Duplicate**: opens a modal to create a copy of the version with a new code. The duplication runs via a GET call with query parameters (simple and reliable).

### Statistics page (`/admin/stats`)

- Total requests, total bandwidth, active versions.
- Requests and volume for the last 24 hours and the last 7 days.
- Breakdown by client type (BROWSER, MOBILE, BOT, API, UNKNOWN).
- Breakdown by version.
- Top 10 most requested assets.
- Top 10 referers.
- Last 50 access logs.

Client type is detected from the `User-Agent` header:

| Type | Detection examples |
|---|---|
| BROWSER | `mozilla`, `chrome`, `safari`, `firefox`, `edg` |
| MOBILE | `mobile`, `android`, `iphone`, `ipad`, `webview` |
| BOT | `bot`, `spider`, `crawler`, `curl`, `wget`, `postman` |
| API | `okhttp`, `java/`, `python`, `axios`, `node-fetch`, `restsharp` |
| UNKNOWN | anything else |

---

## How Asset Delivery Works

1. A client requests `/assets/{versionCode}/{relativePath}`.
2. `AssetDeliveryEndpoint` looks up the asset in `asset_caches` by version code and relative path.
3. If found, the binary content is returned with the stored `Content-Type`.
4. An `AssetAccessEvent` is created and passed to `AssetAccessTrackingHandler` (asynchronous), which persists an `AssetAccessLog` row for statistics.

If the asset is not found, a `404` is returned.

---

## Version Statuses

| Status | Meaning |
|---|---|
| `DRAFT` | Version created but not published. |
| `ACTIVE` | Version is published and usable. |
| `DEPRECATED` | Version is no longer used but kept for history. |

New versions are created with `ACTIVE` status from the create modal. Duplicated versions start as `DRAFT` and can be published with the **Publish** button.

---

## Duplication Logic

Duplication copies:

- `versionCode` → new code provided by the user
- status → `DRAFT`
- all node codes (CSS, JS, fragments, plugins, medias, icons)
- `envVars` (deep copy if not null)

It does not copy `lastSyncedAt`, `createdAt`, or `updatedAt` (they are set automatically). After saving the clone, a sync is triggered asynchronously.

Duplication is triggered via a GET request:

```
GET /admin/versions/duplicate-version?code={sourceCode}&newCode={newCode}
```

Both parameters are optional at the controller level (to avoid 400 errors) but the duplication only runs if both are non-blank.

---

## Internationalization

Translations are stored in:

- `messages.properties` (default, French)
- `messages_en.properties` (English)

To add a new language, create `messages_{locale}.properties` and set the resolver accordingly.

---

## Access Logs

Each asset request creates a row in `asset_access_logs`:

| Column | Description |
|---|---|
| `versionCode` | Version that served the asset. |
| `assetPath` | Relative path of the asset. |
| `fileSize` | Size in bytes. |
| `clientType` | BROWSER, MOBILE, BOT, API, UNKNOWN. |
| `referer` | HTTP `Referer` header. |
| `clientIp` | Client IP address. |
| `userAgent` | HTTP `User-Agent` header. |
| `createdAt` | Timestamp of the request. |

Tracking runs asynchronously, so it does not slow down asset delivery.

---

## Notes

- The table `asset_access_logs` is created automatically if `spring.jpa.hibernate.ddl-auto=update`. If you use `validate`, run the DDL manually.
- `@Async` requires `@EnableAsync` on the main application class.
- The Tailwind CSS CDN is used for styling; no build step is needed for the front-end.
- The `AssetSyncScheduler` runs periodic synchronizations in the background.

---

## License

Internal project. All rights reserved.