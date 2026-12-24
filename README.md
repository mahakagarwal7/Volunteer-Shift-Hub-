# Volunteer Shift Hub

Spring Boot REST API for **Volunteer Shift Hub** (`edu.sst.volunteershifthub`), implementing **Lab 02**: two persisted modules (`OrganizerProfile` and `VolunteerShift`) with DTO-based CRUD, case-insensitive exact tag search, owner-based lookup, and PostgreSQL persistence.

## Scope

Implemented in Lab 02:
- `OrganizerProfile` module (`/api/profiles`): create, list, get by ID, full replace (`PUT`), partial update (`PATCH`), exact case-insensitive tag search.
- `VolunteerShift` module (`/api/listings`): create, list, get by ID, full replace (`PUT`), partial update (`PATCH`), exact case-insensitive tag search, list by owner.
- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs in `edu.sst.volunteershifthub.dto`.
- JPA entities with `@ManyToOne` ownership relationship and `@ElementCollection` tag tables persisted in PostgreSQL.
- HTTP status codes via `@ResponseStatus` exceptions (`201`, `200`, `400`, `404`, `409`).

Intentionally out of scope for Lab 02 (later labs / final project brief):
- Authentication / JWT and role-based access control
- Pagination
- Global error handler (`@RestControllerAdvice`)
- Event publishing workflow, shift capacity enforcement, volunteer sign-ups, cancellations, and notifications

## Tech Stack
- Java 17
- Spring Boot 4.1.2 (Web MVC, Spring Data JPA)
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

### 3. Run the application
With environment variables:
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
```bash
./mvnw test -Dspring.profiles.active=local
```

## Database Schema
- `organizer_profiles` (`id` PK identity, `name` NOT NULL, `email` NOT NULL UNIQUE, `mission` NOT NULL)
- `organizer_profile_causes` (`organizer_id` FK -> `organizer_profiles.id`, `cause`)
- `volunteer_shifts` (`id` PK identity, `title` NOT NULL, `description` NOT NULL, `owner_id` NOT NULL FK -> `organizer_profiles.id`)
- `volunteer_shift_tags` (`shift_id` FK -> `volunteer_shifts.id`, `tag`)

## DTO & Design Decisions

### Separate DTOs per operation
Entities (`OrganizerProfile`, `VolunteerShift`) remain strictly inside the persistence and service layers. Controllers only accept request DTOs and return response DTOs:

| Module | DTOs | Fields |
|---|---|---|
| `OrganizerProfile` | `OrganizerProfileCreateRequest`, `OrganizerProfileReplaceRequest`, `OrganizerProfilePatchRequest` | `name`, `email`, `mission`, `causes` |
| `OrganizerProfile` | `OrganizerProfileResponse` | `id`, `name`, `email`, `mission`, `causes` |
| `VolunteerShift` | `VolunteerShiftCreateRequest`, `VolunteerShiftReplaceRequest`, `VolunteerShiftPatchRequest` | `title`, `description`, `causeTags`, `ownerId` |
| `VolunteerShift` | `VolunteerShiftResponse` | `id`, `title`, `description`, `causeTags`, `ownerId` |

### `PUT` vs `PATCH` and explicit `null` handling
- **`PUT` (replace):** Supplies the full editable state. Required fields (`name`, `email`, `mission` for profiles; `title`, `description`, `ownerId` for shifts) must be present and valid. `causes` / `causeTags` omitted or `null` becomes an empty list `[]`. The generated `id` is always preserved.
- **`PATCH` (partial update):** Uses standard nullable Java fields (without a tri-state wrapper such as `JsonNullable`). Therefore, **omitted fields and explicit `null` values are treated identically as "leave existing value unchanged"**.
  - Supplying a non-null blank string (e.g., `""` or `"   "`), invalid email, or tag list containing `null`/blank entries returns `400 Bad Request`.
  - Supplying an explicit empty list `[]` for `causes` or `causeTags` clears the stored tags.
  - Supplying a non-null `ownerId` on shift patch verifies the target organizer exists (`404` if missing) and updates ownership; `null` keeps the existing owner.

### Validation, normalization, and status codes
- Text fields are trimmed and checked for non-blank and max length (`255` for `name`/`email`/`title`/tags, `1000` for `mission`/`description`).
- Email format is validated (`400` if invalid) and uniqueness is checked case-insensitively via `findByEmailIgnoreCase` (`409` on conflict, allowing a profile to keep its own email on `PUT`/`PATCH`). `DataIntegrityViolationException` on `saveAndFlush` is also mapped to `409`.
- Tags in `causes` and `causeTags` are trimmed and deduplicated case-insensitively while preserving first-seen casing.
- Tag search (`findDistinctByTag`) uses bound JPQL parameters with `LOWER(...) = LOWER(:tag)` and `SELECT DISTINCT`, matching complete tags case-insensitively and returning each record once.
- Owner lookup (`GET /api/listings/by-owner/{ownerId}`) checks `existsById(ownerId)` first and returns `404` for an unknown owner, or `200 []` for an existing owner with no shifts.
- Status codes are produced with `@ResponseStatus` exceptions (`BadRequestException` -> `400`, `ResourceNotFoundException` -> `404`, `DuplicateResourceException` -> `409`) without adding a global error handler.

## API Endpoints

### Organizer Profiles (`/api/profiles`)

| Method | Path | Method Name | Success | Description |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201` | Create organizer profile |
| `GET` | `/api/profiles` | `findAll` | `200` | List all organizer profiles |
| `GET` | `/api/profiles/{id}` | `findById` | `200` | Get organizer profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` | Replace full editable state |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` | Partially update supplied fields |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200` | Exact case-insensitive tag search |

### Volunteer Shifts (`/api/listings`)

| Method | Path | Method Name | Success | Description |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201` | Create volunteer shift listing |
| `GET` | `/api/listings` | `findAll` | `200` | List all volunteer shifts |
| `GET` | `/api/listings/{id}` | `findById` | `200` | Get volunteer shift by ID |
| `PUT` | `/api/listings/{id}` | `replace` | `200` | Replace full editable state |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` | Partially update supplied fields |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200` | Exact case-insensitive tag search |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200` | List shifts belonging to an owner |

### Sample Walkthrough (`curl`)

Create organizer profile:
```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Organizes riverside cleanups",
    "causes": ["environment"]
  }'
```
Response (`201 Created`):
```json
{
  "id": 1,
  "name": "River Cleanup Collective",
  "email": "river-team@example.test",
  "mission": "Organizes riverside cleanups",
  "causes": ["environment"]
}
```

Create volunteer shift listing:
```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Riverside sorting shift",
    "description": "Saturday 09:00 at the east entrance",
    "causeTags": ["cleanup"],
    "ownerId": 1
  }'
```
Response (`201 Created`):
```json
{
  "id": 1,
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "causeTags": ["cleanup"],
  "ownerId": 1
}
```

Search by tag (mixed case) and list by owner:
```bash
curl "http://localhost:8080/api/profiles/search?tag=EnViRoNmEnT"
curl "http://localhost:8080/api/listings/search?tag=CLEANUP"
curl "http://localhost:8080/api/listings/by-owner/1"
```

## Verification Results

### Automated tests
`./mvnw test -Dspring.profiles.active=local` — **19 tests run, 0 failures, 0 errors, 0 skipped**:
- `OrganizerProfileServiceImplTest` (10 tests): normalization/deduplication, duplicate email `409`, invalid input `400`, missing ID `404`, `PUT` preserves ID & allows same record email, `PUT` rejects conflicting email, `PATCH` preserves null/omitted fields, `PATCH` empty list clears causes, tag search trim & blank rejection.
- `VolunteerShiftServiceImplTest` (8 tests): create & owner linking, missing/unknown owner handling, `PUT` preserves ID & reassigns owner, `PATCH` preserves null/omitted fields, `findByOwnerId` checks owner existence & empty list, tag search trim & blank rejection.
- `VolunteerShiftHubApplicationTests` (1 test): full Spring Boot context & Hibernate JPA startup against PostgreSQL 16.

### Live API & restart persistence checks
Verified against the packaged JAR running on `http://localhost:8080` with PostgreSQL 16 (`--spring.profiles.active=local`):

| Check | Expected | Result |
|---|---|---|
| `POST /api/profiles` (River Cleanup Collective) | `201` | Pass (`id: 1`) |
| `POST /api/profiles` (City Canopy Trust with duplicate-case tags) | `201` | Pass (`id: 2`, tags deduplicated to `["Environment", "trees"]`) |
| `POST /api/listings` (Riverside sorting shift under owner `1`) | `201` | Pass (`id: 1`, `ownerId: 1`) |
| `GET /api/profiles`, `GET /api/profiles/1`, `GET /api/listings`, `GET /api/listings/1` | `200` | Pass (DTO fields returned) |
| `GET /api/profiles/search?tag=EnViRoNmEnT` | `200` | Pass (2 profiles, each returned once) |
| `GET /api/profiles/search?tag=env` (partial tag) | `200 []` | Pass |
| `GET /api/listings/search?tag=CLEANUP` | `200` | Pass (1 shift) |
| `GET /api/listings/search?tag=nomatch` | `200 []` | Pass |
| `GET /api/listings/by-owner/1` (existing with shift) | `200` | Pass (1 shift) |
| `GET /api/listings/by-owner/2` (existing without shifts) | `200 []` | Pass |
| `GET /api/listings/by-owner/9999` (unknown owner) | `404` | Pass |
| `PUT /api/profiles/1` & `PUT /api/listings/1` | `200` | Pass (full state replaced, IDs preserved) |
| `PATCH /api/profiles/1` (`mission` updated, `name: null`, `causes: null`) | `200` | Pass (`name` and `causes` preserved) |
| `PATCH /api/listings/1` (`title` updated, `description: null`, `causeTags: null`, `ownerId: null`) | `200` | Pass (other fields preserved) |
| Duplicate email (mixed case) on `POST`, `PUT`, `PATCH` | `409` | Pass |
| Invalid email, blank name, blank cause tag, blank/missing search `tag`, null `ownerId` | `400` | Pass |
| Missing profile/shift ID and unknown `ownerId` on create/read/update | `404` | Pass |
| Stop server, restart JAR, re-query profiles, listing, by-owner, tag search | `200` | Pass (all records persisted in PostgreSQL) |

## Postman Collection
Import [VolunteerShiftHub_Lab02.postman_collection.json](VolunteerShiftHub_Lab02.postman_collection.json) into Postman (or run with Newman). It includes the full walkthrough, `PUT`/`PATCH` explicit-null checks, tag search cases, owner lookups, and `400`/`404`/`409` error checks.
