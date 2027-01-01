# Volunteer Shift Hub

Spring Boot REST API for **Volunteer Shift Hub** (`edu.sst.volunteershifthub`), implementing **Lab 03** (extending Lab 02): two persisted modules (`OrganizerProfile` and `VolunteerShift`) with Jakarta Bean Validation, database-level pagination, custom exceptions, centralized `@RestControllerAdvice` error handling, and PostgreSQL persistence.

## Lab 03 Scope

- **Request validation (`spring-boot-starter-validation`)** on `CreateRequest`, `ReplaceRequest`, and `PatchRequest` DTOs, nested tag elements, path variables, and query parameters.
- **Strict PATCH semantics**: omitted fields remain unchanged, `{}` is a valid no-op, `[]` clears tags, and explicit `null` on required fields (`name`, `email`, `mission`, `causes`, `title`, `description`, `causeTags`, `ownerId`) returns `400 Bad Request`.
- **Database pagination** across all five collection endpoints (`page` default `0`, `>= 0`; `size` default `10`, `1..100`), sorted consistently by generated `id` ascending, including accurate distinct counts for tag searches.
- **Custom exceptions** (`OrganizerProfileNotFoundException`, `VolunteerShiftNotFoundException`, `DuplicateOrganizerProfileEmailException`, `InvalidRequestException`).
- **Centralized error handling** (`GlobalExceptionHandler` with `@RestControllerAdvice`) returning a consistent `ErrorResponse` JSON body (`status`, `message`, `path`, `errors`), preserving framework HTTP errors (`404`, `405`, `406`, `415`), and returning a safe `500` (`"Internal server error"`, `errors: {}`) from `catchAll` while logging the cause server-side.
- **Jackson 3 strict numeric parsing**: `spring.jackson.deserialization.accept-float-as-int=false` rejects non-integer floats such as `1.5` for `ownerId`.

## Tech Stack
- Java 17
- Spring Boot 4.1.2 (Web MVC, Spring Data JPA, Validation, Jackson 3)
- PostgreSQL 16
- Maven Wrapper (`./mvnw`)

## Setup & Database Instructions

### 1. Create PostgreSQL database and user
```sql
CREATE USER vsh_user WITH PASSWORD '<your-local-password>';
CREATE DATABASE volunteershifthub OWNER vsh_user;
```

### 2. Configure environment variables
Default configuration in [application.properties](src/main/resources/application.properties):
- `SPRING_DATASOURCE_URL` (default: `jdbc:postgresql://localhost:5432/volunteershifthub`)
- `SPRING_DATASOURCE_USERNAME` (default: `vsh_user`)
- `SPRING_DATASOURCE_PASSWORD` (default: empty)
- `spring.jpa.hibernate.ddl-auto=update`
- `spring.jackson.deserialization.accept-float-as-int=false`

### 3. Run the application
```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/volunteershifthub
export SPRING_DATASOURCE_USERNAME=vsh_user
export SPRING_DATASOURCE_PASSWORD=<your-local-password>
./mvnw spring-boot:run
```

Or using the gitignored `local` profile (`src/main/resources/application-local.properties`):
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### 4. Run tests
Unit and MockMvc tests (no DB required):
```bash
./mvnw test -Dtest=OrganizerProfileServiceImplTest,VolunteerShiftServiceImplTest,ApiValidationAndErrorHandlingTest
```

Full test suite (includes Spring Boot context startup against PostgreSQL):
```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/volunteershifthub \
SPRING_DATASOURCE_USERNAME=vsh_user \
SPRING_DATASOURCE_PASSWORD=<your-local-password> \
./mvnw test
```

## Validation Rules

| Field | Rule |
|---|---|
| `name` (profile) / `title` (listing) | Required, nonblank, 2 to 100 characters after trimming |
| `email` (profile) | Required, valid email format, at most 254 characters after trimming |
| `mission` (profile) / `description` (listing) | Required, nonblank, 5 to 1000 characters after trimming |
| `causes` (profile) / `causeTags` (listing) | Array required on create/replace, 0 to 10 tags, each nonblank and 1 to 40 characters after trimming |
| `ownerId` (listing) | Required on create/replace, positive integer |
| `id` / `ownerId` path variables | Positive integer |
| `tag` query parameter | Required, nonblank, 1 to 40 characters after trimming |
| `page` / `size` query parameters | `page` default `0` (`>= 0`), `size` default `10` (`1..100`) |

Custom Jakarta Bean Validation constraints in `edu.sst.volunteershifthub.validation`:
- `@TrimmedSize`: validates length after trimming (accepts padded valid values, rejects padded short/long values).
- `@TrimmedEmail`: validates email format and max length after trimming.
- `@ValidOrganizerProfilePatch` / `@ValidVolunteerShiftPatch`: reject explicit `null` for tracked presence fields using `@JsonCreator` on the no-arg constructor and `@JsonSetter(nulls = Nulls.SET)` on each setter (needed in Jackson 3 so explicit `null` invokes the setter while omitted keys do not).

## Pagination Response Shape

Both `OrganizerProfilePageResponse` and `VolunteerShiftPageResponse` return:
```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```
- Sorted consistently by generated `id` ascending.
- Out-of-range pages return `200 OK` with `content: []` and accurate `totalElements`/`totalPages`.
- When there are no matching records, `totalElements` is `0`, `totalPages` is `0`, and both `first` and `last` are `true`.
- Tag searches use explicit `COUNT(DISTINCT ...)` JPQL count queries for accurate totals.

## Error Response & Exception Mapping

All errors return `ErrorResponse`:
```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "name": "must be between 2 and 100 characters after trimming"
  }
}
```

| Exception | Handler Method | HTTP Status |
|---|---|---|
| `OrganizerProfileNotFoundException` | `handleOrganizerProfileNotFound` | `404` |
| `VolunteerShiftNotFoundException` | `handleVolunteerShiftNotFound` | `404` |
| `DuplicateOrganizerProfileEmailException` | `handleDuplicateOrganizerProfileEmail` | `409` |
| `InvalidRequestException` | `handleInvalidRequest` | `400` |
| `MethodArgumentNotValidException` | `handleBodyValidation` | `400` |
| `ConstraintViolationException`, `HandlerMethodValidationException` | `handleParameterValidation` | `400` |
| `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `MissingPathVariableException`, `ServletRequestBindingException` | `handleMalformedRequest` | `400` |
| `HttpRequestMethodNotSupportedException` / `HttpMediaTypeNotSupportedException` / `HttpMediaTypeNotAcceptableException` / `NoResourceFoundException` | framework HTTP handlers | `405` / `415` / `406` / `404` |
| `Exception` | `catchAll` | `500` (`"Internal server error"`, `errors: {}`) |

## API Endpoints

### Organizer Profiles (`/api/profiles`)

| Method | Path | Method Name | Success | Description |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201` | Create organizer profile |
| `GET` | `/api/profiles?page=0&size=10` | `findAll` | `200` | Paginated organizer profiles |
| `GET` | `/api/profiles/{id}` | `findById` | `200` | Get organizer profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` | Replace full editable state |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` | Partial update (rejects explicit `null`) |
| `GET` | `/api/profiles/search?tag=...&page=0&size=10` | `searchByTag` | `200` | Paginated exact case-insensitive tag search |

### Volunteer Shifts (`/api/listings`)

| Method | Path | Method Name | Success | Description |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201` | Create volunteer shift listing |
| `GET` | `/api/listings?page=0&size=10` | `findAll` | `200` | Paginated volunteer shifts |
| `GET` | `/api/listings/{id}` | `findById` | `200` | Get volunteer shift by ID |
| `PUT` | `/api/listings/{id}` | `replace` | `200` | Replace full editable state |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` | Partial update (rejects explicit `null`) |
| `GET` | `/api/listings/search?tag=...&page=0&size=10` | `searchByTag` | `200` | Paginated exact case-insensitive tag search |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `findByOwnerId` | `200` | Paginated shifts for an existing owner (`404` if owner missing) |

## Verification Results

- **Automated tests (`./mvnw package` with PostgreSQL 16)**: **35 tests run, 0 failures, 0 errors, 0 skipped**.
  - `OrganizerProfileServiceImplTest` (15 tests)
  - `VolunteerShiftServiceImplTest` (10 tests)
  - `ApiValidationAndErrorHandlingTest` (9 MockMvc tests covering DTO validation, trimmed bounds, explicit-null PATCH rejection, empty `{}` PATCH no-op, `[]` clearing tags, path/query validation, malformed JSON & float-as-int, domain/framework error codes, and simulated unexpected `Exception` -> safe `500`)
  - `VolunteerShiftHubApplicationTests` (1 full Spring Boot context load against PostgreSQL 16)
- **Live JAR verification against PostgreSQL 16**: **44/44 checks passed** (empty pages, pagination & ordering, out-of-range page, distinct `cleanup` tag search, by-owner existing/empty/`404`, PATCH `{}`/`[]`/explicit-`null`, PUT duplicate email `409` leaving data unchanged, invalid ID/paging/tag params, malformed JSON/float `ownerId`, `404`/`405`/`415`).

## Postman Collection
Import [VolunteerShiftHub_Lab03.postman_collection.json](VolunteerShiftHub_Lab03.postman_collection.json) into Postman (or Newman). It covers valid CRUD, pagination, tag search, owner lookups, PATCH explicit-null/empty/`[]` cases, and `400`/`404`/`405`/`409`/`415` error checks. (The original [VolunteerShiftHub_Lab02.postman_collection.json](VolunteerShiftHub_Lab02.postman_collection.json) is retained for reference.)
