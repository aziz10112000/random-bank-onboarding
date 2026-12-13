# Random Bank — Digital Onboarding REST API

Backend REST API built with **Java 16** and **Spring Boot 2.7.18** enabling remote customer registration, Dutch (NL) IBAN generation, authentication, and account overview retrieval.

---

## Tech Stack
* **Language:** Java 16 (Records, Pattern Matching)
* **Framework:** Spring Boot 2.7.18 (Spring Web, Spring Data JPA, Bean Validation, Spring Cache)
* **Database:** H2 In-Memory Database
* **Caching:** Caffeine In-Memory Cache
* **API Documentation:** OpenAPI 3.0 / Swagger UI (`springdoc-openapi-ui`)
* **Build Tool:** Maven (with included Maven Wrapper `./mvnw`)

---

## How to Run Locally

### Prerequisites
* **Java 16** installed (`java -version` should output `16.x`).
* No separate Maven or database installation is required; the Maven Wrapper and embedded H2 database are included.

### Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/aziz10112000/random-bank-onboarding.git
cd random-bank-onboarding