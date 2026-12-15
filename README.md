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
- Note: End-to-end live startup against a local PostgreSQL server requires creating the `devconnectc` database/user locally and setting `DB_PASSWORD`.
