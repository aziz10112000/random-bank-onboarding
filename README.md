# Random Bank — Digital Onboarding REST API

Backend REST API built with **Java 21** and **Spring Boot 3.3.5** enabling remote customer registration, Dutch (NL) IBAN generation, authentication, and account overview retrieval.

---

## Tech Stack
- **Language:** Java 21
- **Framework:** Spring Boot 3.3.5 (Spring Web, Spring Data JPA, Jakarta Bean Validation, Spring Cache)
- **API Contract & Docs:** Contract-First OpenAPI 3.0.3 (`src/main/resources/openapi.yaml` + `openapi-generator-maven-plugin` + Swagger UI)
- **Database:** H2 In-Memory Database
- **Caching:** Caffeine In-Memory Cache
- **Testing:** JUnit 5 & Spring Boot MockMvc (Unit + Integration Tests)
- **Build Tool:** Maven (with included Maven Wrapper `./mvnw`)

---

## How to Run Locally

### Prerequisites
- **Java 21** installed (`java -version` should output `21.x`).
- No separate Maven or database installation is required; the Maven Wrapper and embedded H2 database are included.

### Steps
1. **Clone the repository:**
   ```bash
   git clone [https://github.com/aziz10112000/random-bank-onboarding.git](https://github.com/aziz10112000/random-bank-onboarding.git)
   cd random-bank-onboarding
   ```

2. **Run unit and integration tests (also generates OpenAPI DTOs & interfaces from `openapi.yaml`):**
   - **macOS / Linux:**
     ```bash
     ./mvnw clean test
     ```
   - **Windows (PowerShell / CMD):**
     ```powershell
     .\mvnw.cmd clean test
     ```

3. **Start the application:**
   - **macOS / Linux:**
     ```bash
     ./mvnw spring-boot:run
     ```
   - **Windows (PowerShell / CMD):**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```

4. **Verify startup:**
   The server runs on **`http://localhost:8080`**.
   - **Interactive API Docs (Swagger UI):** `http://localhost:8080/swagger-ui.html`
   - **Contract-First OpenAPI YAML Spec:** `http://localhost:8080/openapi.yaml` (source: `src/main/resources/openapi.yaml`)
   - **H2 Database Console:** `http://localhost:8080/h2-console`
     - **JDBC URL:** `jdbc:h2:mem:randombankdb`
     - **Username:** `sa`
     - **Password:** *(leave empty)*

---

## Exposed Endpoints

| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/register` | No | Registers an 18+ resident of `NL` or `BE`, generates a unique Dutch (`NL`) IBAN and random default password in a single transaction. |
| `POST` | `/login` | No | Authenticates username + password and returns a Bearer `accessToken`. |
| `GET` | `/overview` | `Bearer <token>` | Returns the authenticated customer's IBAN, account type, balance, and currency. |

---

## Testing the API

### Option 1: Automated JUnit 5 Suite
Run `./mvnw test` (`.\mvnw.cmd test` on Windows) to execute unit tests (`IbanGeneratorServiceTest` verifying ISO 13616 MOD-97 IBAN checksums) and end-to-end MockMvc integration tests (`OnboardingIntegrationTest` covering registration, login, overview, input validation, country restrictions, age checks, and rate limiting).

### Option 2: Using Postman
1. Open Postman, click **Import**, and select **`RandomBank.postman_collection.json`** from the root of this repository.
2. Run requests **`1.1`** → **`1.3`** → **`1.4`** in order. The collection includes automated test scripts that automatically capture the generated `defaultPassword` from `1.1` into `1.3` and the `accessToken` from `1.3` into `1.4`.
3. Folder **`2. Validation & Error Scenarios`** covers duplicate usernames (`409`), disallowed countries (`403`), underage applicants (`400`), missing/invalid fields (`400`), and invalid credentials (`401`).

### Option 3: Manual Copy-Paste Payloads
All sample payloads, headers, and expected HTTP responses (including the `429 Too Many Requests` rate-limit test) are also documented in **`API_TEST_CASES.txt`**.

---

## Key Architectural Decisions

1. **Contract-First OpenAPI 3.0.3 (`openapi.yaml`):**
   - `src/main/resources/openapi.yaml` is the single source of truth. `openapi-generator-maven-plugin` generates `OnboardingApi` and all request/response DTOs with Jakarta Bean Validation rules (`minLength`, `maxLength`, `pattern`) at build time.

2. **Protecting the Legacy Database (Max 2 Requests/Second):**
   - **Sliding-Window Rate Limiter (`RateLimitInterceptor`):** Rejects burst traffic exceeding 2 requests/second with `429 Too Many Requests` before any database connection is acquired.
   - **HikariCP Pool Cap:** `spring.datasource.hikari.maximum-pool-size=2` and `spring.jpa.open-in-view=false` keep database connections strictly bounded and released immediately after transaction completion.
   - **Read Caching (`@Cacheable`):** `/overview` responses are cached in Caffeine for 60 seconds so repeated balance checks do not hit the database.

3. **Single-Transaction ISO 13616 / MOD-97 Dutch IBAN Generation (`IbanGeneratorService`):**
   - Fetches the next sequence value (`account_number_seq`) before persisting,