# 🔗 URL Shortener Service
### Efficient Link Management and Tracking System

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8%2B-blue.svg)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A production-ready URL shortener built with Spring Boot. Supports custom aliases, expiring links, password protection, and full click analytics with geo/device breakdown.

---

## 📋 Table of Contents

- [Features](#-features)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [API Reference](#-api-reference)
- [Configuration](#-configuration)
- [Running Tests](#-running-tests)
- [Production Deployment](#-production-deployment)

---

## ✨ Features

| Feature | Description |
|---|---|
| **URL Shortening** | Generate 7-character Base62 short codes |
| **Custom Aliases** | User-defined slugs (e.g. `/my-brand`) |
| **Expiring Links** | Set a TTL for time-limited campaigns |
| **Password Protection** | BCrypt-secured private links |
| **UTM Parameters** | Auto-append campaign tracking parameters |
| **Click Analytics** | Country, browser, OS, device, referrer breakdown |
| **Daily Trends** | Time-series click data for 30-day charts |
| **Caching** | Caffeine in-memory cache (5-min TTL, 10k entries) |
| **Async Analytics** | Non-blocking click recording |
| **Swagger UI** | Interactive API docs at `/swagger-ui.html` |
| **Scheduled Cleanup** | Hourly expiry job deactivates stale links |

---

## 🛠 Tech Stack

- **Language**: Java 17
- **Framework**: Spring Boot 3.2
- **Persistence**: Spring Data JPA + Hibernate
- **Database**: H2 (dev) / MySQL (prod)
- **Cache**: Caffeine
- **Docs**: SpringDoc OpenAPI 3 (Swagger UI)
- **Security**: BCrypt (password hashing)
- **Build**: Maven
- **Testing**: JUnit 5, Mockito, AssertJ

---

## 📂 Project Structure

```
url-shortener/
├── src/
│   ├── main/
│   │   ├── java/com/urlshortener/
│   │   │   ├── UrlShortenerApplication.java     # Entry point
│   │   │   ├── controller/
│   │   │   │   ├── UrlController.java           # URL CRUD + redirect
│   │   │   │   └── AnalyticsController.java     # Analytics endpoint
│   │   │   ├── service/
│   │   │   │   ├── UrlService.java              # Core business logic
│   │   │   │   └── AnalyticsService.java        # Click recording & reports
│   │   │   ├── repository/
│   │   │   │   ├── UrlRepository.java           # JPA queries for URLs
│   │   │   │   └── ClickAnalyticsRepository.java
│   │   │   ├── model/
│   │   │   │   ├── Url.java                     # URL entity
│   │   │   │   └── ClickAnalytics.java          # Click event entity
│   │   │   ├── dto/
│   │   │   │   ├── UrlDtos.java                 # Request/Response DTOs
│   │   │   │   └── AnalyticsDto.java
│   │   │   ├── config/
│   │   │   │   └── AppConfig.java               # Cache, security, async beans
│   │   │   ├── exception/
│   │   │   │   ├── UrlShortenerExceptions.java  # Custom exceptions
│   │   │   │   └── GlobalExceptionHandler.java  # Unified error responses
│   │   │   └── util/
│   │   │       ├── ShortCodeGenerator.java      # Base62 code generation
│   │   │       └── UrlValidator.java            # URL validation & normalization
│   │   └── resources/
│   │       ├── application.properties           # Dev config (H2)
│   │       └── application-prod.properties      # Prod config (MySQL)
│   └── test/
│       └── java/com/urlshortener/
│           ├── UrlServiceTest.java
│           └── ShortCodeGeneratorTest.java
└── pom.xml
```

---

## 🚀 Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/url-shortener-service.git
cd url-shortener-service
```

### 2. Enable Annotation Processing (IntelliJ IDEA)

Lombok requires annotation processing to be enabled:

```
File → Settings → Build, Execution, Deployment
  → Compiler → Annotation Processors
  → ✅ Enable annotation processing
```

### 3. Run the Application

**Option A — Maven command line:**
```bash
mvn spring-boot:run
```

**Option B — Maven package then run:**
```bash
mvn clean package -DskipTests
java -jar target/url-shortener-service-1.0.0.jar
```

**Option C — IntelliJ IDEA:**
```
Run → UrlShortenerApplication
```

The service starts at **http://localhost:8080**

---

## 📖 API Reference

### Interactive Docs (Swagger UI)
Open: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

### H2 Database Console (dev only)
Open: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)  
JDBC URL: `jdbc:h2:mem:urlshortenerdb`

---

### Shorten a URL

```http
POST /api/v1/urls
Content-Type: application/json

{
  "originalUrl": "https://example.com/very/long/path",
  "customAlias": "my-link",
  "title": "My Campaign Link",
  "expiresAt": "2025-12-31T23:59:59",
  "password": "secret123",
  "userId": "user-001",
  "utmSource": "newsletter",
  "utmMedium": "email",
  "utmCampaign": "summer-2025"
}
```

**Response:**
```json
{
  "success": true,
  "message": "Short URL created successfully",
  "data": {
    "id": 1,
    "originalUrl": "https://example.com/very/long/path",
    "shortCode": "my-link",
    "shortUrl": "http://localhost:8080/my-link",
    "clickCount": 0,
    "active": true,
    "passwordProtected": true,
    "createdAt": "2025-05-12T10:00:00"
  }
}
```

---

### Redirect (302)

```http
GET /{shortCode}
GET /{shortCode}?password=secret123
```

---

### Get URL Info

```http
GET /api/v1/urls/{shortCode}
```

---

### Get Analytics

```http
GET /api/v1/analytics/{shortCode}
```

**Response includes:**
- `totalClicks`, `clicksLast24h`, `clicksLast7d`, `clicksLast30d`
- `clicksByCountry`, `clicksByBrowser`, `clicksByDevice`, `clicksByOs`
- `clicksByReferrer`
- `dailyClicks` — array of `{ date, clicks }` for charting

---

### List User URLs

```http
GET /api/v1/users/{userId}/urls?page=0&size=20&sortBy=createdAt
```

---

### User Statistics

```http
GET /api/v1/users/{userId}/stats
```

---

### Trending URLs

```http
GET /api/v1/urls/trending?limit=10
```

---

### Update URL

```http
PUT /api/v1/urls/{shortCode}
X-User-Id: user-001
Content-Type: application/json

{
  "title": "Updated Title",
  "active": false
}
```

---

### Delete URL

```http
DELETE /api/v1/urls/{shortCode}
X-User-Id: user-001
```

---

## ⚙️ Configuration

| Property | Default | Description |
|---|---|---|
| `app.base-url` | `http://localhost:8080` | Base URL for short links |
| `app.max-retries` | `5` | Short code collision retry limit |
| `server.port` | `8080` | HTTP port |

---

## 🧪 Running Tests

```bash
# All tests
mvn test

# Specific test class
mvn test -Dtest=UrlServiceTest

# Skip tests during build
mvn clean package -DskipTests
```

---

## 🏭 Production Deployment

### Switch to MySQL

1. Create the database:
```sql
CREATE DATABASE urlshortener CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'urlshortener'@'localhost' IDENTIFIED BY 'yourpassword';
GRANT ALL PRIVILEGES ON urlshortener.* TO 'urlshortener'@'localhost';
```

2. Set environment variables:
```bash
export DB_USERNAME=urlshortener
export DB_PASSWORD=yourpassword
```

3. Run with the prod profile:
```bash
java -jar target/url-shortener-service-1.0.0.jar \
  --spring.profiles.active=prod \
  --app.base-url=https://your-domain.com
```

### Docker (Optional)

```dockerfile
FROM eclipse-temurin:17-jre-alpine
COPY target/url-shortener-service-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

```bash
docker build -t url-shortener .
docker run -p 8080:8080 \
  -e DB_USERNAME=urlshortener \
  -e DB_PASSWORD=secret \
  url-shortener --spring.profiles.active=prod
```

---

## 📄 License

MIT License — free to use, modify, and distribute.
