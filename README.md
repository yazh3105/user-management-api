# User Management REST API

A Spring Boot REST API for managing users (full CRUD), built with a layered **MVC architecture**
(Controller → Service → Repository), **JPA/Hibernate** persistence, **Bean Validation**, and
**centralized custom error handling**. Tested with **Postman** and automated JUnit tests.

## Key Objectives

1. Learn HTTP routing and the Spring Boot REST web services framework.
2. Implement MVC architecture: Controllers, Services, Repositories, and JSON processing.
3. Establish JPA/Hibernate database connections, validation, and custom error handling.
4. Build a Spring Boot REST API for user management and CRUD operations, tested with Postman.

## Tech Stack

- Java 17, Spring Boot 3.3.x (Web, Data JPA, Validation)
- Hibernate / JPA
- H2 in-memory database (default) or MySQL (profile `mysql`)
- JUnit 5, Mockito, MockMvc
- Maven

## Project Structure

```
src/main/java/com/example/usermanagement
├── UserManagementApplication.java
├── controller/   UserController            -> HTTP routing, request/response handling
├── service/      UserService, UserServiceImpl -> business rules, transactions
├── repository/   UserRepository            -> Spring Data JPA queries
├── model/        User                      -> JPA entity
├── dto/          UserRequest, UserResponse, PageResponse, ErrorResponse
└── exception/    Custom exceptions + GlobalExceptionHandler
postman/          Postman collection with automated test scripts
```

## Getting Started

**Prerequisites:** JDK 17+ and Maven 3.8+

```bash
git clone <your-repo-url>
cd user-management-api
mvn spring-boot:run
```

The API starts on **http://localhost:8080**. The H2 console is at
`http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:usersdb`, user `sa`, empty password).

### Use MySQL instead

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

The `userdb` database is created automatically if it does not exist.

## API Endpoints

Base path: `/api/v1/users`

| Method | Endpoint | Description | Success |
|--------|----------|-------------|---------|
| POST   | `/api/v1/users`      | Create a user | 201 Created (+ `Location` header) |
| GET    | `/api/v1/users`      | List users (search, paging, sorting) | 200 OK |
| GET    | `/api/v1/users/{id}` | Get one user | 200 OK |
| PUT    | `/api/v1/users/{id}` | Update a user | 200 OK |
| DELETE | `/api/v1/users/{id}` | Delete a user | 204 No Content |

**List query parameters:** `search` (name or email), `page` (default 0), `size` (default 10, max 100),
`sortBy` (`id`, `firstName`, `lastName`, `email`, `createdAt`, `updatedAt`), `direction` (`asc`/`desc`).

### Validation rules

| Field | Rule |
|-------|------|
| `firstName` | required, 2-50 characters |
| `lastName`  | required, up to 50 characters |
| `email`     | required, valid format, up to 100 characters, unique (case-insensitive) |
| `phone`     | optional, 7-20 characters (digits, `+`, `-`, spaces) |

### Example: create a user

```http
POST /api/v1/users
Content-Type: application/json

{
  "firstName": "Asha",
  "lastName": "Kumar",
  "email": "asha.kumar@example.com",
  "phone": "9876543210"
}
```

Response `201 Created`:

```json
{
  "id": 1,
  "firstName": "Asha",
  "lastName": "Kumar",
  "email": "asha.kumar@example.com",
  "phone": "9876543210",
  "createdAt": "2026-12-08T10:15:30.123456",
  "updatedAt": "2026-12-08T10:15:30.123456"
}
```

### Error format

Every error uses the same JSON shape:

```json
{
  "timestamp": "2026-12-08T10:16:02.551",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/users",
  "validationErrors": {
    "email": "Email must be a valid email address",
    "firstName": "First name is required"
  }
}
```

| Status | When |
|--------|------|
| 400 | Validation failure, malformed JSON, bad parameter type, invalid sort field |
| 404 | User id not found |
| 405 / 415 | Unsupported HTTP method / media type |
| 409 | Duplicate email |
| 500 | Unexpected server error (details are logged, never leaked) |

## Testing with Postman

1. Start the API (`mvn spring-boot:run`).
2. In Postman choose **Import** and select `postman/User-Management-API.postman_collection.json`.
3. Open the **User Management API** collection and click **Run**. The 10 requests run in order, and each
   has test scripts (status codes, response fields). The created user's id is stored automatically in the
   `userId` collection variable.

Change the `baseUrl` collection variable if you run the API on another host or port.

## Automated Tests

```bash
mvn test
```

- `UserServiceImplTest` - unit tests with Mockito (business rules)
- `UserControllerIntegrationTest` - full-stack MockMvc tests on H2 (routing, JSON, validation, errors, CRUD flow)

## Design Notes

- **DTOs** keep the API contract separate from the JPA entity.
- **Emails** are trimmed and lower-cased so uniqueness is case-insensitive.
- **Sort fields are whitelisted** to prevent invalid or unintended property access.
- A **database unique constraint** backs up the service-level duplicate check, and the resulting
  `DataIntegrityViolationException` is mapped to 409 to cover race conditions.
- `spring.jpa.open-in-view=false` avoids lazy-loading surprises in the web layer.

## Possible Next Steps

- Add Spring Security (JWT) for authentication
- Add Swagger/OpenAPI docs via springdoc-openapi
- Add Flyway migrations instead of `ddl-auto=update`
- Add a Dockerfile and docker-compose with MySQL

## License

MIT
