# Nodify Edge – Versioned Asset Management & Delivery Server

**Nodify Edge is an open-source asset management and asset delivery server built with Java 21 and Spring Boot. It provides centralized, versioned asset hosting, synchronization and caching for web applications, mobile apps, micro-frontends, plugins and distributed application architectures.**

Manage, synchronize and deliver application assets independently from application deployments.

Nodify Edge connects to Nodify through its public HTTP API, synchronizes resources into a local cache and exposes them through versioned HTTP endpoints.

Whether you are building a web application, a mobile app, a micro-frontend architecture, a plugin-based platform or a multi-application ecosystem, Nodify Edge provides a centralized infrastructure for managing and distributing application resources.

[![Java](https://img.shields.io/badge/Java-21-orange)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-blue)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-See%20LICENSE-lightgrey)](LICENSE)

---

## Table of Contents

- [Overview](#overview)
- [Why Nodify Edge?](#why-nodify-edge)
- [Key Features](#key-features)
- [Use Cases](#use-cases)
- [Architecture](#architecture)
- [How It Works](#how-it-works)
- [Technology Stack](#technology-stack)
- [Getting Started](#getting-started)
- [Configuration](#configuration)
- [Version Management](#version-management)
- [Asset Configuration](#asset-configuration)
- [Asset Synchronization](#asset-synchronization)
- [Asset Delivery API](#asset-delivery-api)
- [Integration Examples](#integration-examples)
- [Administration & Monitoring](#administration--monitoring)
- [Data Model](#data-model)
- [Security & Production Considerations](#security--production-considerations)
- [Development](#development)
- [Roadmap](#roadmap)
- [Keywords](#keywords)
- [License](#license)

---

## Overview

Modern applications rely on resources that evolve independently from their application binaries and deployments.

These resources include:

- JavaScript bundles and libraries
- CSS stylesheets and themes
- HTML templates and fragments
- Images, icons and illustrations
- Fonts and typography assets
- Audio and video files
- JSON configuration and application data
- Plugin resources and extensions
- Micro-frontend bundles
- Shared design system resources

Traditionally, these assets are packaged directly into application builds. Even small resource updates can require a new deployment or application release.

**Nodify Edge introduces a dedicated asset management and delivery layer.**

It centralizes application resources, synchronizes them from Nodify, stores them locally and makes them available through versioned HTTP endpoints.

### Core concept

**Manage application assets independently from application releases.**

Applications can retrieve updated resources without rebuilding or redeploying their entire application, provided the updated resources remain compatible with the application version.

### What Nodify Edge provides

| Capability | Description |
|---|---|
| Asset Management | Centralized resource organization |
| Asset Hosting | HTTP hosting for application resources |
| Asset Delivery | Versioned HTTP asset endpoints |
| Asset Synchronization | Synchronization with Nodify |
| Asset Caching | Local database-backed resource cache |
| Version Management | Independent asset version lifecycle |
| Resource Distribution | Delivery to web, mobile and other clients |
| Access Tracking | Resource request monitoring |
| Administration | Web interface for managing versions and statistics |

---

## Why Nodify Edge?

Nodify Edge provides a centralized infrastructure for managing and distributing application resources.

Instead of coupling every resource to an application deployment, developers can manage assets independently through versioned resource collections.

### Main benefits

- **Centralized asset management:** Manage resources from a single platform.
- **Versioned asset delivery:** Keep multiple versions of application resources.
- **Independent deployments:** Update compatible assets without rebuilding applications.
- **Local caching:** Serve synchronized resources from the Edge database.
- **Multi-application support:** Manage resources for different applications and environments.
- **Mobile compatibility:** Deliver remote resources to mobile applications.
- **Micro-frontend support:** Host independently versioned frontend resources.
- **Plugin resource hosting:** Distribute resources for plugin-based platforms.
- **HTTP-based integration:** Consume resources from any HTTP-compatible client.

---

## Key Features

### Asset Management

- Centralized application asset management.
- Flexible resource categories.
- Text and binary resource support.
- Multiple application versions.
- Resource synchronization from Nodify.
- Local database-backed asset storage.

### Asset Delivery

- Versioned HTTP asset URLs.
- Direct resource retrieval.
- MIME type handling.
- Active-version validation.
- Cached resource delivery.

### Version Management

- Create and edit application versions.
- Publish and disable versions.
- Duplicate existing versions.
- Manage Nodify content codes.
- Store environment variables.
- Trigger manual synchronization.

### Application Compatibility

Nodify Edge can distribute resources for:

- Web applications.
- Mobile applications.
- Progressive Web Apps.
- Micro-frontends.
- Plugin-based applications.
- Multi-tenant platforms.
- Internal tools and dashboards.
- Shared design systems.

### Monitoring

- Asset access logs.
- Client type detection.
- Transferred byte statistics.
- Version usage statistics.
- Top requested resources.
- Recent asset requests.

---

## Use Cases

Nodify Edge is designed as a generic application asset management and distribution platform.

### 1. Web Application Asset Management

Centralize resources used by web applications.

Examples:

- JavaScript bundles.
- CSS frameworks.
- Application themes.
- HTML templates.
- Images and icons.
- Fonts.
- Runtime configuration.

Applications can reference their assets using stable, versioned URLs.

### 2. Mobile Application Assets

Provide remote resources to Android and iOS applications.

Examples:

- Runtime configuration.
- JSON data.
- Images and illustrations.
- Fonts.
- HTML content.
- WebView resources.
- Dynamic interface resources.

Mobile applications can retrieve compatible resources independently from their native application releases.

Nodify Edge provides the HTTP delivery layer. Client-side persistence, offline behavior and native application updates remain the responsibility of the mobile application.

### 3. Micro-Frontend Infrastructure

Manage resources for independently developed frontend modules.

Examples:

- Remote JavaScript bundles.
- Shared CSS stylesheets.
- UI components.
- HTML fragments.
- Module configuration.
- Shared design systems.

Different frontend applications can consume different resource versions.

Nodify Edge handles versioned asset hosting and delivery. Runtime composition, module federation and dependency management remain the responsibility of the frontend architecture.

### 4. Plugin & Extension Resource Management

Use Nodify Edge as a resource delivery backend for plugin-based applications.

Examples:

- Plugin JavaScript.
- Plugin CSS.
- Templates.
- Images and icons.
- Configuration files.
- Static plugin resources.

Each plugin can reference its own versioned resources.

Nodify Edge distributes plugin resources but does not execute or sandbox plugins.

### 5. Shared Design Systems

Distribute common resources across multiple applications.

Examples:

- Brand themes.
- Design tokens.
- CSS libraries.
- Typography.
- Icons.
- Shared UI resources.

### 6. Multi-Application Platforms

Use a centralized Edge instance to distribute resources for different applications and environments.

Examples:

- Production applications.
- Development environments.
- Staging environments.
- Internal tools.
- Customer portals.
- Mobile applications.

### 7. Runtime Configuration Distribution

Distribute JSON-based configuration and other structured content.

Applications can retrieve configuration resources independently of their deployments.

---

## Architecture

Nodify Edge acts as an intermediary between Nodify and consuming applications.

```text
                     NODIFY
               Content Management
                        |
                        |
                  Public HTTP API
                        |
                        v
         +-----------------------------+
         |          NODIFY EDGE        |
         |                             |
         |    Version Management       |
         |                             |
         |    Asset Synchronization    |
         |                             |
         |    Local Asset Cache        |
         |                             |
         |    HTTP Asset Delivery      |
         |                             |
         |    Access Statistics        |
         |                             |
         +-----------------------------+
                        |
                        |
                Versioned HTTP API
                        |
          +-------------+-------------+
          |             |             |
          v             v             v
       Website        Mobile       Micro-
                      Application  Frontend
                        |
                        v
                     Plugins
```

### Architectural responsibilities

| Component | Responsibility |
|---|---|
| Nodify | Manage source content and resource definitions |
| Nodify Edge | Synchronize, organize, cache and distribute resources |
| PostgreSQL | Persist versions, cached resources and access logs |
| Web applications | Consume versioned assets |
| Mobile applications | Retrieve remote resources |
| Micro-frontends | Retrieve independently versioned resources |
| Plugin hosts | Retrieve plugin resources |

---

## How It Works

The asset lifecycle consists of five main steps.

### 1. Define an application version

Create an application version in Nodify Edge.

Each version has a unique `versionCode` and can reference a Nodify configuration using `contentCode`.

### 2. Retrieve asset configuration

Nodify Edge retrieves the corresponding configuration from Nodify.

The configuration defines asset categories and their associated Nodify content codes.

### 3. Synchronize resources

Nodify Edge downloads the resources and stores them in its local database cache.

### 4. Deliver assets

Applications retrieve resources through versioned HTTP URLs.

### 5. Track usage

Nodify Edge records resource accesses and exposes statistics through its administration dashboard.

The delivery endpoint serves synchronized resources from the local cache rather than downloading them from Nodify for every client request.

---

## Technology Stack

Nodify Edge is built with modern Java and Spring technologies.

| Technology | Purpose |
|---|---|
| Java 21 | Main programming language |
| Spring Boot 4.1.2 | Application framework |
| Spring WebFlux | HTTP endpoints |
| Spring Data JPA | Database persistence |
| Hibernate | ORM |
| PostgreSQL | Production database |
| H2 | Test database |
| Retrofit 3 | Nodify HTTP integration |
| OkHttp | HTTP client |
| Jackson | JSON processing |
| Thymeleaf | Administration interface |
| Lombok | Java boilerplate reduction |
| Springdoc OpenAPI | API documentation dependency |

Although the HTTP layer uses Spring WebFlux, database operations use blocking Spring Data JPA. The asset delivery endpoint schedules these operations on a bounded-elastic scheduler.

---

## Getting Started

### Requirements

- Java 21+
- Maven
- PostgreSQL
- A running Nodify instance
- Network access between Nodify Edge and Nodify

### 1. Clone the repository

```bash
git clone https://github.com/AZIRARM/nodify-edge.git

cd nodify-edge
```

### 2. Create the database

```sql
CREATE DATABASE nodify_edge;
```

### 3. Configure PostgreSQL

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/nodify_edge
spring.datasource.username=postgres
spring.datasource.password=change-me

spring.jpa.hibernate.ddl-auto=update
```

### 4. Configure Nodify

```properties
nodify.url=http://localhost:9080/
```

The Nodify API is publicly accessible and does not require authentication.

Nodify Edge currently uses these HTTP endpoints:

**Retrieve content payload:**

```http
GET /contents/code/{code}?payloadOnly=true
```

**Retrieve binary files:**

```http
GET /contents/code/{code}/file
```

### 5. Build the project

```bash
mvn clean package
```

### 6. Run the application

```bash
mvn spring-boot:run
```

The documented application port is `7080`.

### 7. Open the administration interface

| Interface | URL |
|---|---|
| Version Management | http://localhost:7080/admin/versions |
| Statistics Dashboard | http://localhost:7080/admin/stats |

The root URL redirects to `/admin/versions`.

---

## Configuration

Nodify Edge uses standard Spring Boot configuration.

### Main properties

| Property | Description | Default |
|---|---|---|
| `server.port` | HTTP server port | Project configuration |
| `spring.datasource.url` | Database connection URL | — |
| `spring.datasource.username` | Database username | — |
| `spring.datasource.password` | Database password | — |
| `spring.jpa.hibernate.ddl-auto` | Hibernate schema management | Project configuration |
| `nodify.url` | Nodify API base URL | `http://localhost:9080/` |

### Environment variables

Example:

```bash
export NODIFY_URL="http://localhost:9080/"

export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/nodify_edge"

export SPRING_DATASOURCE_USERNAME="postgres"

export SPRING_DATASOURCE_PASSWORD="change-me"

export SERVER_PORT="7080"
```

Start the application:

```bash
mvn spring-boot:run
```

---

## Version Management

A version represents a collection of resources that can be delivered independently.

Each version is identified by a unique `versionCode`.

### Version properties

| Property | Description |
|---|---|
| `versionCode` | Unique version identifier |
| `contentCode` | Nodify configuration content code |
| `assetCodes` | Map of asset categories and Nodify content codes |
| `status` | Version publication status |
| `envVars` | JSON environment variables |
| `exposed` | Exposure-related metadata |
| `exposureDomain` | Exposure domain metadata |
| `securityType` | Security configuration metadata |
| `securityConfig` | Additional security metadata |
| `lastSyncedAt` | Last synchronization timestamp |
| `createdAt` | Creation timestamp |
| `updatedAt` | Last update timestamp |

### Version statuses

| Status | Description |
|---|---|
| `DRAFT` | Version is not publicly deliverable |
| `ACTIVE` | Version is available for asset delivery |
| `DISABLED` | Version is temporarily unavailable |

Only versions with `ACTIVE` status can serve assets.

### Version operations

The administration interface supports:

- Creating versions.
- Updating version information.
- Synchronizing assets.
- Publishing versions.
- Disabling versions.
- Duplicating versions.
- Deleting versions.

### Duplicate a version

Version duplication allows you to create a new version based on an existing one.

The duplication workflow copies the asset configuration and relevant environment settings.

The new version starts in `DRAFT` status.

---

## Asset Configuration

Nodify Edge uses a flexible category-based resource configuration.

The configuration is retrieved from Nodify.

### Example configuration

```json
{
  "assetCodes": {
    "css": [
      "APP-GLOBAL-STYLES",
      "APP-THEME"
    ],
    "js": [
      "APP-BOOTSTRAP",
      "APP-SHARED-UTILS"
    ],
    "html": [
      "APP-HEADER",
      "APP-FOOTER"
    ],
    "plugins": [
      "PLUGIN-CHAT-WIDGET"
    ],
    "medias": [
      "APP-LOGO",
      "APP-HERO-IMAGE"
    ],
    "fonts": [
      "APP-PRIMARY-FONT"
    ],
    "data": [
      "APP-RUNTIME-CONFIG"
    ]
  }
}
```

### Asset categories

Categories are flexible and can represent any logical resource group.

| Category | Usage |
|---|---|
| `css` | Stylesheets |
| `js` | JavaScript |
| `html` | HTML templates |
| `plugins` | Plugin resources |
| `medias` | Images and media |
| `fonts` | Font resources |
| `data` | Structured application data |
| `json` | JSON resources |

Each value represents a Nodify content code.

If `contentCode` is configured, Nodify Edge uses it to retrieve the configuration. Otherwise, it falls back to `versionCode`.

If the configuration contains an `assetCodes` object, its contents define the asset mapping. Otherwise, the configuration root is used as the mapping.

### Binary asset categories

The current synchronizer recognizes the following binary category names:

```text
media
medias
image
images
picture
pictures
son
audio
sound
font
fonts
file
files
video
videos
```

These categories use the Nodify file endpoint.

Other categories are retrieved using the payload endpoint.

### Content type handling

Nodify Edge preserves upstream MIME information when available.

It can also infer common types from category names and file extensions.

| Resource | Extension | MIME type |
|---|---|---|
| CSS | `.css` | `text/css` |
| JavaScript | `.js` | `application/javascript` |
| HTML | `.html` | `text/html` |
| JSON | `.json` | `application/json` |
| Text | `.txt` | `text/plain` |

---

## Asset Synchronization

Asset synchronization is handled by `AssetSyncHandler`.

### Initial synchronization

When a version is created:

1. The version is saved.
2. Nodify configuration is retrieved.
3. Asset categories are extracted.
4. Resources are downloaded.
5. Assets are stored in the database.
6. Synchronization timestamps are updated.

### Manual synchronization

Administrators can trigger synchronization from the versions interface.

### Automatic synchronization

Nodify Edge includes a scheduled synchronization process.

Current interval:

```text
30 minutes
```

The scheduler processes stored versions.

### Synchronization behavior

- Existing resources are updated using their version and relative path.
- New resources are inserted into the cache.
- Binary files are downloaded through Nodify's file endpoint.
- Text resources are retrieved through the payload endpoint.
- Synchronization results are logged.
- Individual resource failures do not necessarily stop the entire synchronization process.

Synchronization is currently performed resource by resource and is not an atomic release operation.

---

## Asset Delivery API

Nodify Edge exposes a versioned HTTP endpoint for retrieving application resources.

### URL structure

```text
/assets/{versionCode}/{relativePath}
```

### Example

```text
https://edge.example.com/assets/web-v1/css/APP-GLOBAL-STYLES.css
```

Other examples:

```text
https://edge.example.com/assets/web-v1/js/APP-BOOTSTRAP.js

https://edge.example.com/assets/web-v1/html/APP-HEADER.html

https://edge.example.com/assets/web-v1/medias/APP-LOGO.png

https://edge.example.com/assets/web-v1/fonts/APP-PRIMARY-FONT.woff2
```

The exact filename and extension depend on the resource metadata returned by Nodify.

### HTTP behavior

| Condition | Response |
|---|---|
| Active version and existing asset | `200 OK` |
| Unknown version | `404 Not Found` |
| Draft version | `404 Not Found` |
| Disabled version | `404 Not Found` |
| Missing asset | `404 Not Found` |

The endpoint returns stored resource bytes and the corresponding content type.

### Cache headers

The current implementation uses:

```http
Cache-Control: no-cache
```

This allows clients to revalidate resources rather than blindly relying on a long-lived browser cache.

---

## Integration Examples

Nodify Edge uses standard HTTP URLs, making it compatible with any HTTP-enabled application or client.

### Web Application

Load CSS and JavaScript assets directly from the Edge server.

```html
<link
  rel="stylesheet"
  href="https://edge.example.com/assets/web-v1/css/APP-GLOBAL-STYLES.css"
/>

<script
  defer
  src="https://edge.example.com/assets/web-v1/js/APP-BOOTSTRAP.js"
></script>
```

### JavaScript Application

Retrieve runtime configuration using the Fetch API.

```javascript
const EDGE_URL = "https://edge.example.com";

const APP_VERSION = "web-v1";

async function loadConfiguration() {
  const response = await fetch(
    `${EDGE_URL}/assets/${APP_VERSION}/data/APP-RUNTIME-CONFIG.json`
  );

  if (!response.ok) {
    throw new Error("Unable to load application configuration");
  }

  return response.json();
}
```

### Mobile Application

A mobile application can retrieve resources using the same HTTP endpoint.

```text
https://edge.example.com/assets/mobile-v1/data/APP-RUNTIME-CONFIG.json
```

The mobile client can implement its own download, persistence and offline strategies.

### Android / iOS WebView

A WebView can load remotely hosted HTML, CSS and JavaScript resources.

```html
<script src="https://edge.example.com/assets/mobile-v1/js/APP-BOOTSTRAP.js"></script>

<link
  rel="stylesheet"
  href="https://edge.example.com/assets/mobile-v1/css/APP-THEME.css"
/>
```

### Micro-Frontend

A host application can reference the JavaScript resources associated with a specific frontend version.

```javascript
const REMOTE_APP =
  "https://edge.example.com/assets/catalog-v2/js/catalog.js";
```

The host application remains responsible for loading and integrating the module.

### Plugin Resources

A plugin host can retrieve its resources using the plugin version.

```javascript
const PLUGIN_URL =
  "https://edge.example.com/assets/chat-plugin-v1/js/plugin.js";
```

---

## Administration & Monitoring

Nodify Edge includes a web-based administration interface for managing application versions and monitoring asset usage.

### Version Management

Available at:

```text
/admin/versions
```

Features:

- Create versions.
- Edit versions.
- Synchronize resources.
- Publish versions.
- Disable versions.
- Duplicate versions.
- Delete versions.

### Statistics Dashboard

Available at:

```text
/admin/stats
```

The dashboard provides:

- Total asset requests.
- Total transferred bytes.
- Active version count.
- Last 24-hour traffic.
- Last 7-day traffic.
- Client type distribution.
- Version usage statistics.
- Top requested assets.
- Top referers.
- Recent access logs.

### Asset Access Tracking

Each recorded access can contain:

| Field | Description |
|---|---|
| `versionCode` | Requested version |
| `assetPath` | Requested asset path |
| `fileSize` | Transferred file size |
| `clientType` | Detected client type |
| `referer` | HTTP referer |
| `clientIp` | Client IP |
| `userAgent` | Client User-Agent |
| `createdAt` | Access timestamp |

### Client Detection

The current implementation uses User-Agent heuristics.

| Client type | Detection |
|---|---|
| `BOT` | Bot, crawler or spider |
| `MOBILE` | Mobile, Android or iPhone |
| `BROWSER` | Other non-empty User-Agent |
| `UNKNOWN` | Missing User-Agent |

This is a basic classification mechanism and not a reliable device identification system.

---

## Data Model

Nodify Edge currently relies on three main persistence entities.

### AppVersion

Stores:

- Version identifiers.
- Nodify content codes.
- Asset category mappings.
- Environment variables.
- Publication status.
- Exposure and security metadata.
- Synchronization timestamps.

### AssetCache

Stores synchronized resources.

Fields include:

- Version code.
- Relative asset path.
- Binary resource content.
- MIME type.
- Update timestamp.

### AssetAccessLog

Stores resource access information.

Fields include:

- Version code.
- Requested path.
- File size.
- Client type.
- Referer.
- Client IP.
- User-Agent.
- Timestamp.

PostgreSQL is the intended production database.

---

## Security & Production Considerations

Nodify Edge integrates with Nodify through its public HTTP API.

No authentication token is required for this integration.

### Network Security

For production deployments:

- Use HTTPS.
- Protect the administration interface.
- Restrict database access.
- Use a trusted reverse proxy.
- Apply network-level access controls where appropriate.

### Asset Access

The current delivery endpoint does not implement user-level authentication.

Only the version's `ACTIVE` status is checked before delivering assets.

The version model contains exposure and security-related metadata, but these settings are not currently enforced by the asset delivery endpoint.

### Data Privacy

Access logs can contain:

- IP addresses.
- Referers.
- User-Agent strings.

Define suitable retention and privacy policies.

### Database Storage

Assets are stored directly in the database.

Large media libraries may increase:

- Database size.
- Backup duration.
- Restoration time.
- Storage requirements.

### Synchronization

Synchronization is not atomic.

For production applications requiring strict release consistency, an atomic publication mechanism would be a useful future enhancement.

---

## Development

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

### Tests

```bash
mvn test
```

### Project Structure

```text
src/main/java/com/nodify/edge/
│
├── client/
│   └── NodifyClient.java
│
├── config/
│   └── RetrofitConfig.java
│
├── endpoints/
│   ├── AdminStatsEndpoint.java
│   ├── AdminVersionEndpoint.java
│   ├── AssetDeliveryEndpoint.java
│   └── HomeEndpoint.java
│
├── handlers/
│   └── AssetSyncHandler.java
│
├── models/
│   ├── AppVersion.java
│   ├── AssetAccessEvent.java
│   ├── AssetAccessLog.java
│   └── AssetCache.java
│
├── repositories/
│   ├── AppVersionRepository.java
│   ├── AssetAccessLogRepository.java
│   └── AssetCacheRepository.java
│
└── schudelers/
    └── AssetSyncScheduler.java
```

---

## Roadmap

Potential future improvements:

### Asset Management

- Asset manifests.
- Asset checksums and integrity verification.
- Immutable resource URLs.
- ETag support.
- Configurable cache policies.
- Asset retention policies.

### Version Management

- Atomic synchronization.
- Version rollback.
- Release promotion.
- Environment management.
- Compatibility metadata.

### Infrastructure

- Object storage integration.
- CDN integration.
- Distributed caching.
- Improved synchronization monitoring.
- Configurable synchronization intervals.

### Security

- Optional authentication for private asset delivery.
- Authorization policies.
- Enforcement of exposure domains.
- Signed asset URLs.
- Rate limiting.

### Developer Experience

- JavaScript SDK.
- Mobile SDK.
- CLI tooling.
- Micro-frontend manifests.
- Plugin manifests.
- Resource discovery APIs.

These are potential extensions and are not claims about existing functionality.

---

## Keywords

Nodify Edge is relevant to developers searching for:

- Asset management server
- Asset delivery server
- Versioned asset management
- Web asset management
- Mobile application assets
- Remote asset hosting
- Static asset server
- Static asset hosting
- Asset synchronization
- Asset caching
- Application resource management
- Micro-frontend asset management
- Micro-frontend infrastructure
- Plugin resource management
- Java asset server
- Spring Boot asset management
- Spring Boot asset delivery
- Centralized asset hosting
- Application infrastructure
- Runtime configuration delivery

---

## License

See the [LICENSE](LICENSE) file for licensing information.
