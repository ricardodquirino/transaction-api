
# 🧾 Payments API

A **Spring Boot** application that provides a simple payment transaction service with **PostgreSQL**, **Flyway**, and **Docker Compose**.

---

## 🧱 Tech Stack

- **Java** 21
- **Spring Boot** 3.3.x
- **Spring Data JPA**
- **PostgreSQL** 16-alpine + **Flyway**
- **Lombok**
- **SpringDoc OpenAPI (Swagger UI)**
- **Docker & Docker Compose**
- **Maven** 3.9

---

## 🐘 Running Only the Database (PostgreSQL)

You can start only the database container without running the full application:

---

🕹️ **Run everything with:**
```bash
docker compose up --build
```

🕹️ **Run Start only the database service:**
```bash

docker compose up -d db
```

This will start a PostgreSQL instance with the following configuration:

| Key | Value    |
|-----|----------|
| Host | localhost |
| Port | 5432     |
| Database | payments |
| User | payments |
| Password | payments |

Once the database is up, you can connect manually using:

```bash
psql -h localhost -U payments -d payments
```

Or point your local application to this instance by updating the `application.yml` file.

---

## 🚀 Running the Application (App + Database)

To build and start both containers (application + database):

```bash
docker compose up --build
```

This will:
- Build the Spring Boot application JAR
- Start PostgreSQL and wait for it to become healthy
- Run the application automatically on port **8082**

---

## 🚦 Health Check (Spring Boot Actuator)

The application exposes a **health check endpoint** through Spring Boot Actuator:

- **Endpoint:** `http://localhost:8082/actuator/health`

A healthy instance should return:

```json
{"status":"UP"}
```

---

## 📘 Swagger (API Documentation)

Once the application is running, open the Swagger UI to explore and test all API endpoints:

👉 [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html)

---

## 🗄️ Database Access

The PostgreSQL container is available at:

```
Host: localhost
Port: 5432
Database: payments
User: payments
Password: payments
```

---

## 🧪 Running Tests

To run all unit and integration tests locally:

```bash
./mvnw test
```

Includes:
- **Unit tests** for the service layer
- **MockMvc tests** for controllers

---

## 🧩 Project Structure

```
src/
 ├── main/java/com/example/payments/
 │    ├── domain/              # Entities
 │    ├── repository/          # Repositories
 │    ├── service/             # Business logic layer
 │    ├── web/                 # Controllers, DTOs, and Exception handling
 │    └── config/              # Swagger / OpenAPI configuration
 ├── resources/
 │    └── db/migration/        # Flyway migrations
 └── test/java/com/example/payments/
      ├── service/             # Unit tests
      └── web/controller/      # Controller tests
```

