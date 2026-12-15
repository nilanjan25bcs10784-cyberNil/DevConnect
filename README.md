# DevConnect API — Group C

Spring Boot REST API for the **Developer** and **Project** modules using DTO contracts at the controller boundary, service-layer entity mapping, and Spring Data JPA + JPQL queries against PostgreSQL.

---

## Setup & Database Instructions

### Prerequisites
- Java 25
- PostgreSQL running locally on port `5432`

### 1. Create the PostgreSQL Database and User
```sql
CREATE USER devconnect_c WITH PASSWORD 'your_password_here';
CREATE DATABASE devconnectc OWNER devconnect_c;
```

### 2. Configure Credentials (Without Committing Passwords)
[application.properties](src/main/resources/application.properties) reads connection settings from environment variables with defaults for URL and username:

- `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnectc`)
- `DB_USERNAME` (default: `devconnect_c`)
- `DB_PASSWORD` (no password committed in the repository)

Set `DB_PASSWORD` in your shell before running:
```powershell
$env:DB_PASSWORD="your_password_here"
.\mvnw.cmd spring-boot:run
```
Alternatively, place local overrides in `src/main/resources/application-local.properties` (git-ignored) and run with `--spring.profiles.active=local`.

### 3. Verify Application Startup
- `GET http://localhost:8080/health`
- `GET http://localhost:8080/api/v1/status`

---

## Endpoints

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer profile | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200`, `404` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill (case-insensitive) | `200` |
| `PUT` | `/api/v1/developers/{id}` | Full update (replace) developer profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update developer profile | `200`, `400`, `404`, `409` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project with owner and optional members | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{projectId}` | Get project by ID | `200`, `404` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by skill or techStack (case-insensitive) | `200` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects owned or joined by a developer | `200`, `404` |
| `PUT` | `/api/v1/projects/{projectId}` | Full update (replace) project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update project | `200`, `400`, `404`, `409` |

---

## Request / Response DTO Contracts

### Developer DTOs
- **`CreateDeveloperRequest` (`POST`) / `UpdateDeveloperRequest` (`PUT`)**:
  - `name` (String, required, non-blank)
  - `phoneNumber` (String, required, unique)
  - `email` (String, required, unique)
  - `bio` (String, required, non-blank)
  - `city` (String, optional)
  - `skills` (List\<String\>, optional — resolved case-insensitively to `Skill` entities)
  - `yearsOfExperience` (Double, optional, `0..60`)
  - `githubUrl` (String, optional)
  - `linkedInUrl` (String, optional)
- **`PatchDeveloperRequest` (`PATCH`)**:
  - Same mutable fields, all optional.
- **`DeveloperResponse`**:
  - `id`, `name`, `phoneNumber`, `email`, `bio`, `city`, `skills`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `createdAt`, `updatedAt`, `ownedProjectIds`, `joinedProjectIds`.

### Project DTOs
- **`CreateProjectRequest` (`POST`) / `UpdateProjectRequest` (`PUT`)**:
  - `projectTitle` (String, required, unique per owner)
  - `projectDescription` (String, required, non-blank)
  - `ownerId` (Long, required — resolved via `DeveloperRepository`)
  - `skills` (List\<String\>, optional)
  - `techStack` (List\<String\>, optional — resolved to `Skill` entities)
  - `gitHubUrl` (String, optional, unique when non-blank)
  - `members` (List of `{ "developerId": Long, "role": "ADMIN" | "MENTOR" | "MEMBER" }`, optional; role defaults to `MEMBER`)
- **`PatchProjectRequest` (`PATCH`)**:
  - Same mutable fields, all optional.
- **`ProjectResponse`**:
  - `projectId`, `projectTitle`, `projectDescription`, `skills`, `techStack`, `owner` (`{ id, name, email }`), `members` (`[{ developerId, developerName, role, joinedAt }]`), `gitHubUrl`, `projectCreatedAt`.

### Full Update (`PUT`) vs. Partial Update (`PATCH`) & Null Semantics
- **`PUT`**: Full replacement of mutable fields. Required fields must be supplied; omitted or `null` optional fields overwrite existing values (clearing optional strings or replacing collections with empty lists). Server-managed fields (`id`, `projectId`, `createdAt`, `updatedAt`, `projectCreatedAt`) are always preserved.
- **`PATCH`**: Partial update. Omitted fields remain unchanged. Explicit `null` values in JSON are also treated as unchanged; use `PUT` to clear optional fields.

---

## Checks Performed & API Collection
- Automated unit and MockMvc controller/service tests cover Developer and Project CRUD, `PUT` vs `PATCH` behavior, skill searches, `projects/developer/{developerId}`, `404`/`409`/`400` responses, and DTO boundary isolation.
- A ready-to-import Postman collection is included at [DevConnect.postman_collection.json](DevConnect.postman_collection.json) covering all endpoints, matching/non-matching skill searches, unknown ID checks, and duplicate conflict cases.

### Live Verification Against PostgreSQL (16 Dec 2026)

Run against a local PostgreSQL 19.0 server (`localhost:5432`, database `devconnectc`, user `devconnect_c`) with the app started by `.\mvnw.cmd spring-boot:run` and `DB_PASSWORD` supplied only through the environment. The database was empty at the start; Hibernate created the tables `developers`, `skills`, `developer_skills`, `projects`, `project_skills`, `project_tech_stack` and `project_members`. Requests were sent over HTTP to `http://localhost:8080` using the same bodies as the Postman collection. All 25 checks returned the expected status.

**Health**

| Request | Expected | Observed | Result |
|---|---|---|---|
| `GET /health` | `200` | `200` | Liveness text returned |
| `GET /api/v1/status` | `200` | `200` | `Status: Running`, `Service: DevConnect`, `Version: 1.0.0` |

**Developer module**

| Request | Expected | Observed | Result |
|---|---|---|---|
| `POST /api/v1/developers` (Alice) | `201` | `201` | Created with `id=1`, server-set `createdAt` |
| `POST /api/v1/developers` (Bob) | `201` | `201` | Created with `id=2` |
| `POST /api/v1/developers` (same email + phone) | `409` | `409` | `{"error":"Developer with the same email or phone number already exists"}` |
| `GET /api/v1/developers` | `200` | `200` | 2 developers |
| `GET /api/v1/developers/1` | `200` | `200` | Only the `DeveloperResponse` fields listed above |
| `GET /api/v1/developers/999999` | `404` | `404` | Empty body |
| `GET /api/v1/developers/search?skill=java` | `200` | `200` | Only developer `1` (case-insensitive match on `Java`) |
| `GET /api/v1/developers/search?skill=Cobol` | `200` | `200` | `[]` |
| `PUT /api/v1/developers/1` | `200` | `200` | Name, bio, city (`Hyderabad`), skills (`Java, Spring Boot, Docker`) replaced; `linkedInUrl` cleared to `null`; `id` kept |
| `PATCH /api/v1/developers/1` with `{"city":"Mumbai"}` | `200` | `200` | `city=Mumbai`; name, email, phone, bio, skills, `yearsOfExperience`, `githubUrl` and `createdAt` unchanged |

**Project module**

| Request | Expected | Observed | Result |
|---|---|---|---|
| `POST /api/v1/projects` (`ownerId=1`, member `2` as `MEMBER`) | `201` | `201` | Created with `projectId=1`, owner summary `id=1`, one member |
| `POST /api/v1/projects` (same title, same owner) | `409` | `409` | `{"error":"Project with the same title already exists for this owner"}` |
| `POST /api/v1/projects` (`ownerId=999999`) | `404` | `404` | `{"error":"Owner developer not found with id: 999999"}` |
| `GET /api/v1/projects` | `200` | `200` | 1 project |
| `GET /api/v1/projects/1` | `200` | `200` | Only the `ProjectResponse` fields; `owner` is `{id, name, email}`, members are `{developerId, developerName, role, joinedAt}` — no nested entity graph |
| `GET /api/v1/projects/999999` | `404` | `404` | Empty body |
| `GET /api/v1/projects/search?skill=postgresql` | `200` | `200` | Project `1` once (matched through `techStack`, no duplicates) |
| `GET /api/v1/projects/search?skill=Haskell` | `200` | `200` | `[]` |
| `GET /api/v1/projects/developer/1` (owner) | `200` | `200` | Project `1` |
| `GET /api/v1/projects/developer/2` (member) | `200` | `200` | Project `1` |
| `GET /api/v1/projects/developer/999999` | `404` | `404` | `{"error":"Developer not found with id: 999999"}` |
| `PUT /api/v1/projects/1` | `200` | `200` | Title `DevConnect API v2`, `techStack` `Java, Spring Boot`, member role changed to `MENTOR`; `projectId` kept |
| `PATCH /api/v1/projects/1` with `{"projectDescription":"Patched description only"}` | `200` | `200` | Description changed; title, owner, skills, `techStack`, `gitHubUrl`, member role and `projectCreatedAt` unchanged |

**Persistence across restart**

The application process was stopped (port `8080` confirmed closed) and started again against the same database. After the restart:

| Request | Observed | Result |
|---|---|---|
| `GET /api/v1/developers/1` | `200` | JSON byte-for-byte identical to the response before the restart (`city=Mumbai`, name `Alice Sharma Updated`) |
| `GET /api/v1/projects/1` | `200` | JSON byte-for-byte identical to the response before the restart (title `DevConnect API v2`, description `Patched description only`, member role `MENTOR`) |
| `GET /api/v1/developers` | `200` | 2 developers |
| `GET /api/v1/projects` | `200` | 1 project |
| `GET /api/v1/projects/developer/2` | `200` | 1 project |
| `GET /api/v1/developers/search?skill=docker` | `200` | 1 developer (skill added by the `PUT` survived) |

### Incomplete Work
None known. Bean Validation annotations, global exception handling, authentication and pagination are out of scope for this lab and are not implemented; `404` responses for a missing developer or project by ID have an empty body.
