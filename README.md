# Random Bank — Digital Onboarding REST API

Backend REST API built with **Java 16** and **Spring Boot 2.7.18** enabling remote customer registration, Dutch (NL) IBAN generation, authentication, and account overview retrieval.

---

## Tech Stack
- **Language:** Java 16 (Records, Pattern Matching)
- **Framework:** Spring Boot 2.7.18 (Spring Web, Spring Data JPA, Bean Validation, Spring Cache)
- **Database:** H2 In-Memory Database
- **Caching:** Caffeine In-Memory Cache
- **API Documentation:** OpenAPI 3.0 / Swagger UI (`springdoc-openapi-ui`)
- **Build Tool:** Maven (with included Maven Wrapper `./mvnw`)

---

## How to Run Locally

### Prerequisites
- **Java 16** installed (`java -version` should output `16.x`).
- No separate Maven or database installation is required; the Maven Wrapper and embedded H2 database are included.

### Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/aziz10112000/random-bank-onboarding.git
   cd random-bank-onboarding
   ```

2. **Start the application:**
   - **macOS / Linux:**
     ```bash
     ./mvnw spring-boot:run
     ```
   - **Windows (PowerShell / CMD):**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```

3. **Verify startup:**
   The server runs on **`http://localhost:8080`**.
   - **Interactive API Docs (Swagger UI):** `http://localhost:8080/swagger-ui.html`
   - **OpenAPI YAML Spec:** `http://localhost:8080/v3/api-docs.yaml`
   - **H2 Database Console:** `http://localhost:8080/h2-console`
     - **JDBC URL:** `jdbc:h2:mem:randombankdb`
     - **Username:** `sa`
     - **Password:** *(leave empty)*

---

## Exposed Endpoints

| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/register` | No | Registers an 18+ resident of `NL` or `BE`, generates a unique Dutch (`NL`) IBAN and random default password. |
| `POST` | `/login` | No | Authenticates username + password and returns a Bearer `accessToken`. |
| `GET` | `/overview` | `Bearer <token>` | Returns the authenticated customer's IBAN, account type, balance, and currency. |

---

## Testing the API

### Option 1: Using Postman (Recommended)
1. Open Postman, click **Import**, and select **`RandomBank.postman_collection.json`** from the root of this repository.
2. Run requests **`1.1`** → **`1.3`** → **`1.4`** in order. The collection includes automated test scripts that automatically capture the generated `defaultPassword` from `1.1` into `1.3` and the `accessToken` from `1.3` into `1.4`.
3. Folder **`2. Validation & Error Scenarios`** covers duplicate usernames (`409`), disallowed countries (`403`), underage applicants (`400`), missing fields (`400`), and invalid credentials (`401`).

### Option 2: Manual Copy-Paste Payloads
All sample payloads, headers, and expected HTTP responses (including the `429 Too Many Requests` rate-limit test) are also documented in **`API_TEST_CASES.txt`**.

---

## Key Architectural Decisions

1. **Protecting the Legacy Database (Max 2 Requests/Second):**
   - **Sliding-Window Rate Limiter (`RateLimitInterceptor`):** Rejects burst traffic exceeding 2 requests/second with `429 Too Many Requests` before any database connection is acquired.
   - **HikariCP Pool Cap:** `spring.datasource.hikari.maximum-pool-size=2` and `spring.jpa.open-in-view=false` ensure database connections are strictly bounded and released immediately after transaction completion.
   - **Read Caching (`@Cacheable`):** `/overview` responses are cached in Caffeine for 60 seconds so repeated balance checks do not hit the database.

2. **ISO 13616 / MOD-97 Dutch IBAN Generation (`IbanGeneratorService`):**
   - Uses a database sequence (`account_number_seq`) for collision-free 10-digit account numbers and computes valid MOD-97 check digits in the format `NLkk RNDB XXXXXXXXXX`.

3. **Extensible Country Whitelist:**
   - Allowed countries are externalized in `application.properties` (`randombank.allowed-countries=NL,BE`). New countries can be onboarded via configuration without modifying Java code.