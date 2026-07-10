# Library Management System

A REST API for managing books, members, and borrow/return workflows, built with
Spring Boot, Spring Data JPA, and MySQL.

## Tech Stack
- Java 26
- Spring Boot 4.1.0 (Web, Data JPA, Validation)
- Microsoft SQL
- Maven
- JUnit + Mockito (unit tests)
- H2 (in-memory DB, used automatically for tests)

## Features
- CRUD for books and members
- Borrow/return workflow with:
  - Availability checks (can't borrow a book with 0 copies left)
  - Per-member borrow limits (default: 3 books at a time)
  - Automatic due-date calculation (14-day loan period)
- Centralized exception handling → clean JSON error responses instead of stack traces
- Bean validation on incoming requests (`@NotBlank`, `@Email`, etc.)

---

## Prerequisites

Install these on your machine before running:

1. **Java 26 or above** — check with `java -version`
2. **Maven** — check with `mvn -version` (or use the included `mvnw` wrapper if you add one)
3. **SQL Server 2025 Express**
   - Download: https://www.microsoft.com/en-in/sql-server/sql-server-downloads
   **SQL Server Management Studio 2022**
   - Download: https://learn.microsoft.com/en-us/ssms/install/install 
4. An IDE (IntelliJ IDEA / Eclipse / VS Code Community Edition is free and works well with Spring Boot)

---

## Setup Steps

### 1. Configure the database connection
Open `src/main/resources/application.properties` and update the username/password
to match your local MySQL setup:
For microsoft SQL you'll first have to create database library_db manually in SSMS.

```properties
spring.datasource.url=jdbc:sqlserver://{ServerName}\\SQLEXPRESS;databaseName=library_db;
spring.datasource.username=root
spring.datasource.password=yourpassword
```

For microsoft SQL you'll first have to create database library_db manually in SSMS.
(`schema.sql` in the project root is included as a
reference if you ever want to inspect or run the schema manually.)

### 2. Build the project
```bash
cd library-management-system
mvn clean install
```
This downloads all dependencies (Spring Boot, MySQL driver, JUnit, etc.) and runs the
test suite.

### 3. Run the application
```bash
mvn spring-boot:run
```
The API will start on **http://localhost:8080**.

### 4. Run just the tests
```bash
mvn test
```
Tests use an in-memory H2 database, so they run without needing MySQL up.

---

## API Reference

### Books
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/books` | Add a new book |
| GET | `/api/books` | List all books |
| GET | `/api/books/{id}` | Get one book |
| GET | `/api/books/search?title=...` or `?author=...` | Search books |
| PUT | `/api/books/{id}` | Update a book |
| DELETE | `/api/books/{id}` | Delete a book |

**Example — add a book:**
```bash
curl -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Clean Code","author":"Robert C. Martin","isbn":"9780132350884","totalCopies":2}'
```

### Members
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/members` | Register a member |
| GET | `/api/members` | List all members |
| GET | `/api/members/{id}` | Get one member |
| DELETE | `/api/members/{id}` | Remove a member |

**Example — register a member:**
```bash
curl -X POST http://localhost:8080/api/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.com"}'
```

### Borrow / Return
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/borrow` | Borrow a book (`{"bookId":1,"memberId":1}`) |
| PUT | `/api/borrow/{recordId}/return` | Return a borrowed book |
| GET | `/api/borrow/member/{memberId}/active` | Member's currently borrowed books |
| GET | `/api/borrow` | All borrow records |

**Example — borrow a book:**
```bash
curl -X POST http://localhost:8080/api/borrow \
  -H "Content-Type: application/json" \
  -d '{"bookId":1,"memberId":1}'
```

If the book has no copies left, or the member is already at their borrow limit,
you'll get a `409 Conflict` with a clear error message instead of a crash.

---

## Project Structure
```
src/main/java/com/library/lms/
├── LmsApplication.java        # entry point
├── entity/                    # Book, Member, BorrowRecord, BookStatus
├── repository/                # Spring Data JPA repositories
├── service/                   # business logic (borrow rules, validation)
├── controller/                # REST endpoints
├── exception/                 # custom exceptions + global handler
└── dto/                       # request/response objects
```

---
