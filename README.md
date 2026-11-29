# Campus Exam Scheduler

Campus Exam Scheduler is a full-stack application for publishing university examination timetables and managing the data behind them. Administrators maintain departments, subjects, students, exams, absentee-paper eligibility, and seating plans. Students can search schedules by enrollment number, browse published exams, keep a personal schedule in the browser, export it as an iCalendar file, and manage absentee papers after verifying their date of birth.

> **Project status:** active development. The current implementation includes hardened student verification and absentee-assignment controls. Review [Known limitations](#known-limitations) before using it for a production examination cycle.

## Features

### Administration

- One-time, token-protected bootstrap for the first administrator
- Stateless JWT authentication for the administration area
- CRUD management for departments, subjects, students, exams, and administrators
- Student roster import from CSV, XLS, and XLSX with previews, row-level errors, duplicate skipping, and atomic saves
- Administrator DOB backfill from CSV, XLS, or XLSX using enrollment numbers, with preview, unmatched-row blocking, explicit overwrite mode, final confirmation, and audit fields
- Timetable import from XLS, XLSX, text-based PDF, and scanned/image-only PDF via OCR
- Import previews with validation errors, duplicate counts, and room/cohort conflict details
- Separate `REGULAR` and `ABSENTEE` exam types
- Per-student absentee-paper assignments with administrator-controlled locks
- Seating-plan PDF import and public roll-number seat lookup
- CSV exports for the filtered exam timetable and complete seating-plan rosters
- Dashboard summary with live record counts, next-exam visibility, and data-quality warnings for missing dates of birth and upcoming exams without venues
- Administrator password change from the dashboard, with other sessions revoked immediately

### Student experience

- Public schedule search by enrollment number
- Browse and filter published exams by query, semester, date, and exam type
- Save selected exams in the browser and export them as an `.ics` calendar
- Verify enrollment number plus date of birth to manage personal absentee-paper eligibility
- View assigned absentee papers in place of the corresponding regular paper

### Platform and operations

- Flyway-owned schema migrations with Hibernate schema validation
- Bean Validation, consistent JSON error responses, and a 10 MB upload limit
- OpenAPI documentation through Swagger UI
- Docker Compose stack with MySQL, health checks, an nginx-served frontend, and same-origin API proxying
- Backend integration and import tests plus frontend lint and production build checks

## Technology

| Layer | Technologies |
| --- | --- |
| Backend | Java 17, Spring Boot 4.1.0, Spring Security, Spring Data JPA, Bean Validation, Lombok |
| Authentication | JJWT 0.12.7, BCrypt, stateless JWT |
| Database | MySQL 8.0+, Flyway |
| File processing | Apache POI 5.5.1, Apache PDFBox 3.0.8, Tesseract OCR 5+ (optional host dependency) |
| Frontend | React 19.2, Vite 8.2, Material UI 9, React Router 7, Axios 1.19 |
| Quality | JUnit 5, Spring Boot Test, MockMvc, Spring Security Test, oxlint |
| API documentation | Springdoc OpenAPI 2.8.9 / Swagger UI |

## Repository layout

```text
.
|-- backend/
|   |-- src/main/java/com/manthan/campusexamscheduler/
|   |   |-- config/          # security, CORS, OpenAPI
|   |   |-- controller/      # REST controllers
|   |   |-- service/         # business logic, imports, verification
|   |   |-- repository/      # Spring Data repositories
|   |   `-- entity/          # JPA entities
|   |-- src/main/resources/db/migration/   # Flyway V1 through V4
|   |-- src/test/java/...                   # integration and import tests
|   |-- Dockerfile
|   `-- mvnw, mvnw.cmd
|-- frontend/                # React/Vite single-page application
|-- database/
|   |-- migrations/          # Legacy manual SQL snippets; Flyway is authoritative
|   `-- demo-data.sql        # Optional synthetic demo data
|-- postman/ and .postman/   # Optional Postman workspace metadata
|-- .env.example             # Environment-variable reference
`-- README.md
```

## Prerequisites

- JDK 17 or newer
- Node.js 20.19+ or 22.12+ and npm (the Node requirement comes from Vite 8)
- MySQL 8.0 or newer
- Git
- Tesseract OCR 5+ with language data, only if scanned timetable PDFs will be imported
- Docker, only if building or running the backend container

## Local setup

### 1. Clone the repository

```bash
git clone https://github.com/manthansharma6767/campus-exam-scheduler.git
cd campus-exam-scheduler
```

### 2. Create the MySQL database and application user

Run the following as a MySQL administrator. Replace the password placeholder with a strong local password.

```sql
CREATE DATABASE campus_exam_scheduler
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'campus_app'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT ALL PRIVILEGES ON campus_exam_scheduler.* TO 'campus_app'@'localhost';
FLUSH PRIVILEGES;
```

Flyway needs permission to create and alter objects in this schema. Do not reuse production credentials for local development.

### 3. Start the backend

The backend requires an explicit database connection and JWT secret. There are no fallback database credentials or JWT secret in the source configuration. Set the variables in your shell, IDE run configuration, or deployment secret store. For local development, PowerShell is shown first and the equivalent POSIX commands follow.

```powershell
Set-Location backend
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/campus_exam_scheduler?serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME = "campus_app"
$env:SPRING_DATASOURCE_PASSWORD = "replace-with-a-strong-password"
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes"
$env:ADMIN_SETUP_TOKEN = "replace-with-a-random-one-time-token"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://localhost:5174"
.\mvnw.cmd spring-boot:run
```

```bash
cd backend
export SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/campus_exam_scheduler?serverTimezone=UTC"
export SPRING_DATASOURCE_USERNAME="campus_app"
export SPRING_DATASOURCE_PASSWORD="replace-with-a-strong-password"
export JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes"
export ADMIN_SETUP_TOKEN="replace-with-a-random-one-time-token"
export CORS_ALLOWED_ORIGINS="http://localhost:5173,http://localhost:5174"
./mvnw spring-boot:run
```

The API starts at `http://localhost:8080`. On startup, Flyway applies pending migrations and Hibernate validates the resulting schema. Hibernate does not create or update tables.

Keep `JWT_SECRET` and `ADMIN_SETUP_TOKEN` out of source control. Use a cryptographically random value for each; the JWT secret must be at least 32 bytes for the HS256 signing key used by the application.

### 4. Start the frontend

In a second terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open the Vite URL, normally `http://localhost:5173`. If port 5173 is occupied, Vite may use `http://localhost:5174`; the backend's default CORS configuration allows both. The checked-in `.env.example` lists only port 5173, so add 5174 if you copy that file and use the fallback port.

The frontend uses `http://localhost:8080` as its default API base URL. To point it at another backend, create `frontend/.env.local`:

```dotenv
VITE_API_BASE_URL=https://exams.example.edu
```

Do not put database credentials, JWT secrets, or setup tokens in `VITE_*` variables. Vite embeds those values into the public frontend bundle.

## Configuration

Spring does not automatically load the root `.env` file. Docker Compose does. `.env.example` is a reference for the available variables; set values through your shell, IDE, container runtime, or platform secret manager.

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `SPRING_DATASOURCE_URL` | Yes | None | JDBC URL for MySQL, for example `jdbc:mysql://localhost:3306/campus_exam_scheduler?serverTimezone=UTC` |
| `SPRING_DATASOURCE_USERNAME` | Yes | None | MySQL application user |
| `SPRING_DATASOURCE_PASSWORD` | Yes | None | MySQL application password |
| `JWT_SECRET` | Yes | None | Signing secret for administrator access tokens and student verification tokens; use at least 32 random bytes |
| `ADMIN_SETUP_TOKEN` | No | Empty | Enables the one-time first-administrator bootstrap endpoint when non-blank |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173,http://localhost:5174` | Comma-separated exact frontend origins |
| `SPRING_JPA_SHOW_SQL` | No | `false` | Enables Hibernate SQL logging |
| `SWAGGER_ENABLED` | No | `true` | Enables Swagger UI and OpenAPI routes; set to `false` in production |
| `FLYWAY_ENABLED` | No | `true` | Enables Flyway on startup; tests disable it programmatically |
| `TESSERACT_CMD` | No | Auto-detected | Full path to the Tesseract executable for scanned timetable PDFs |
| `VITE_API_BASE_URL` | No | `http://localhost:8080` | Frontend build-time API base URL |
| `TEST_DATASOURCE_URL` | Tests | `SPRING_DATASOURCE_URL` | Test JDBC URL; must target exactly `campus_exam_scheduler` |
| `TEST_DATASOURCE_USERNAME` | Tests | `SPRING_DATASOURCE_USERNAME`, then `root` | Test database user |
| `TEST_DATASOURCE_PASSWORD` | Tests | `SPRING_DATASOURCE_PASSWORD`, then empty | Test database password |

`CORS_ALLOWED_ORIGINS` accepts exact origins only. Add every frontend origin that will call the API, including the `https` production origin and any local development port in use.

## Database and migrations

Flyway is the source of truth for schema changes:

- `V1__baseline_schema.sql` creates the baseline tables for a fresh installation.
- `V2__student_dob_and_absentee_audit.sql` adds `students.date_of_birth` and the `source`, `locked`, `updated_at`, and `updated_by` audit fields on absentee assignments.
- `V3__student_dob_audit.sql` adds `students.dob_updated_at` and `students.dob_updated_by` so DOB backfill changes are attributable.
- `V4__auth_token_revocation_and_rate_limits.sql` adds `administrators.token_version` for immediate JWT revocation and the shared `auth_rate_limits` table used by login and student-verification throttling.

The application uses `spring.jpa.hibernate.ddl-auto=validate`. Do not change it to `update` or `create`; Hibernate should validate Flyway's schema, not modify it.

Spring Boot 4 auto-configures Flyway only when the modular `spring-boot-starter-flyway` dependency is present. Keep it in `backend/pom.xml`; `flyway-core` alone does not run migrations at startup.

For an existing database:

1. Take a verified backup before starting the application.
2. Confirm the current `flyway_schema_history` state if the database has been migrated before.
3. Start the backend and review the Flyway log. An existing schema without Flyway history is baselined at V1 and then receives V2 through V4.

If a legacy schema already contains the V2 through V4 schema objects but has no Flyway history, the corresponding migration will fail. Restore the backup and reconcile the baseline and migration history with a database administrator rather than deleting data or editing an applied migration.

Do not edit a migration that has already been applied. Flyway validates checksums. Add a new migration file instead. The files in `database/migrations/` are legacy manual snippets retained for reference; the authoritative migration path is `backend/src/main/resources/db/migration/`.

`database/demo-data.sql` is optional, inserts synthetic records only, and is not executed automatically. Do not run it against production data.

## First administrator setup

1. Start the backend with `ADMIN_SETUP_TOKEN` set to a random value.
2. Open `http://localhost:5173/admin/setup`.
3. Enter the setup token, administrator name, email, and a password of 8 to 72 characters.
4. Sign in at `/admin/login`.

The bootstrap endpoint is rejected once any administrator exists. After setup, unset `ADMIN_SETUP_TOKEN` and restart the backend as defense in depth. Additional administrators can be created through the authenticated `/api/admins` endpoints; the current frontend does not include a dedicated administrator-management screen.

The signed-in administrator can change their own password from the dashboard. The change requires the current password and a new password of at least 8 characters. Changing the password revokes every older JWT for that administrator immediately; the current browser receives a replacement token so it stays signed in, while other sessions are signed out.

## Import workflows

### Student roster import

Open **Student Management -> Import Students** and upload a CSV, XLS, or XLSX file. The first worksheet is read, and a title or notes may appear above the header row.

| Column | Required | Notes |
| --- | --- | --- |
| Name | Yes | 2 to 100 characters |
| Email | Yes | Valid address, maximum 100 characters |
| Password | Yes | 8 to 72 characters; hashed with BCrypt before saving |
| Roll Number or Enrollment Number | Yes | Enrollment numbers are normalized to uppercase |
| Semester | Yes | Integer from 1 to 8 |
| Department Name or Department ID | Yes | Must match an existing department |
| Date of Birth | No | `YYYY-MM-DD`; required later for student self-service verification |

Common header aliases are accepted, including `Roll No`, `Enrollment`, `Dept`, `DOB`, and `Registration Number`. The preview hides passwords, reports row-level errors, and shows the number of records that will be saved. Duplicate emails and enrollment numbers in the file or database are skipped. If any row has a validation error, the import is rejected without partial writes.

Populate dates of birth for existing students before enabling self-service. A student without a stored date of birth cannot complete enrollment verification, even if all other fields are present.

### Date-of-birth backfill

Open **Student Management -> Backfill DOB** and upload a CSV, XLS, or XLSX file containing only these columns:

| Column | Required | Notes |
| --- | --- | --- |
| Enrollment Number | Yes | Must match an existing student exactly, ignoring case |
| Date of Birth | Yes | `YYYY-MM-DD` or another supported date format; must be in the past |

The preview reports rows that will be filled, existing dates, unmatched enrollment numbers, and row errors. The apply button stays disabled until the whole file is valid:

- **Unmatched enrollment numbers block the entire apply.** Fix typos and re-preview; no dates are changed.
- **Existing dates are preserved by default.** Enable **Overwrite existing dates of birth** only when placeholders or incorrect dates must be replaced. The preview then marks those rows as `Will overwrite existing DOB`.
- **A final confirmation dialog** shows how many rows will change. The backend also requires `confirm=true` on the apply request.
- **Audit fields:** every backfill write records `dob_updated_at` and `dob_updated_by` from the signed-in administrator.
- Invalid rows, duplicate enrollment numbers, and missing dates block all updates. No partial writes occur.

For a demo environment, synthetic dates may be generated to exercise the workflow. Never use synthetic dates in a production examination cycle; obtain official registrar data and take a database backup before applying it.

### Timetable import

Open **Exam Management -> Import timetable** and choose `Regular` or `Absentee` as the exam type. Upload an XLS, XLSX, or PDF file. The first Excel worksheet is read. A row-based timetable requires:

| Column | Required | Example |
| --- | --- | --- |
| Subject Code | Yes | `CS101` |
| Date | Yes | `2026-11-12` |
| Time | Yes | `09:00` or `09:00 - 11:00` |
| Building | No | `Main Building`; defaults to `Not assigned` |
| Room | No | `204`; defaults to `Not assigned` |
| End Time | No | `11:00`; may also be supplied in the Time range |

Text-based PDFs support aligned rows and date-by-course matrices. Image-only PDFs are rendered and read with Tesseract. The backend looks for Tesseract in `TESSERACT_CMD`, then on `PATH`, then at the standard Windows install path. OCR requires the Tesseract engine and appropriate language data, and it works best with clear, high-resolution scans.

The preview reports invalid rows, uncertain OCR fields, duplicate rows, and conflicts before saving. An import with validation errors or unresolved conflicts is rejected without partial writes. Reimporting the same timetable skips exams already identified by subject, date, start time, and exam type.

Conflict checks cover room double-booking and same-department/semester cohort clashes. Parallel section variants of the same paper family are allowed to share a slot. Absentee papers are compared separately from regular papers for student clashes.

The **Exam Management** toolbar can export the currently filtered timetable as CSV. The export follows the search, department, semester, type, and sort controls, so it can be used for a specific cohort instead of the entire list.

### Absentee papers

Create or import exams with the `ABSENTEE` type, then open **Student Management -> Manage absentee papers** for a student. The administrator can assign absentee papers that belong to the student's department and semester, and can lock individual assignments so the student cannot remove them.

The administrator save is authoritative: the submitted list replaces the student's full assignment set, and the submitted lock list controls which rows are protected. The student self-service save preserves every locked row even when it is omitted from the request; only unlocked rows can be added or removed by the student.

After a student verifies their enrollment number and date of birth, the student can open the absentee-paper dialog from their schedule, select available papers, and save. An assigned absentee paper replaces the corresponding regular paper in the student's schedule. Only assigned absentee papers appear.

### Seating plans

Administrators can upload a text-based seating-plan PDF from **Seating Plans**. The parser recognizes room headings and roll numbers in formats such as `A1-16`, and records room, row, column, and section where available. Reimporting a plan with the same title, department, and semester replaces its seat assignments.

Students can open **Seating Lookup**, choose a published plan, and enter a roll number in the same format. Scanned or image-only seating-plan PDFs are not supported.

Each imported plan has an **Export CSV** action that downloads the complete roster: plan, department, semester, roll number, section, room, row, and column. The roster export requires an administrator JWT; the plan list and individual seat lookup remain public.

## Student schedules and calendar export

Students do not need an account to view a schedule:

- Search by enrollment number from the home page.
- Browse and filter exams at `/exams` by query, semester, date, and exam type.
- Save exams to **My Schedule**. The selection is stored in the current browser's local storage, not on the server.
- Export saved exams as `my-exam-schedule.ics` from `/calendar`.

Calendar events use an imported end time when available. For exams without an end time, the export uses the fallback duration selected in **My Schedule**. Event times are interpreted as India Standard Time.

Schedule search is intentionally public by enrollment number. The short-lived verification token is only required to read or change absentee-paper eligibility, not to view the published schedule.

## API overview

All endpoints return JSON unless noted. Multipart endpoints accept a `file` part and are limited to 10 MB.

| Area | Endpoints | Access |
| --- | --- | --- |
| Authentication | `POST /api/auth/login`, `POST /api/auth/register`, `PUT /api/auth/password` | Login and bootstrap are public; bootstrap also requires `X-Admin-Setup-Token`; password change requires an administrator JWT and returns a replacement JWT |
| Administrator CRUD | `/api/admins`, `/api/departments`, `/api/subjects`, `/api/students`, `/api/exams` | Administrator JWT |
| Dashboard summary | `GET /api/dashboard/stats` | Administrator JWT |
| Public exam search | `GET /api/exams/search?query=&semester=&date=&examType=` | Public |
| Public schedule | `GET /api/students/{enrollmentNumber}/schedule` | Public |
| Student verification | `POST /api/students/{enrollmentNumber}/verify` with `{ "dateOfBirth": "YYYY-MM-DD" }` | Public and rate-limited; returns a 10-minute verification token |
| Student absentee eligibility | `GET` and `PUT /api/students/{enrollmentNumber}/absentee-eligibility` | Requires `X-Student-Verification` for the same enrollment number |
| Administrator absentee management | `GET` and `PUT /api/students/{studentId}/absentee-exams` | Administrator JWT |
| Student import | `POST /api/students/import/preview`, `POST /api/students/import` | Administrator JWT; multipart CSV/XLS/XLSX |
| DOB backfill | `POST /api/students/dob-backfill/preview?overwriteExisting=false`, `POST /api/students/dob-backfill?overwriteExisting=false&confirm=true` | Administrator JWT; multipart CSV/XLS/XLSX; unmatched rows block apply; `confirm=true` is required |
| Timetable import | `POST /api/exams/import/preview`, `POST /api/exams/import` | Administrator JWT; multipart XLS/XLSX/PDF; optional `examType` of `REGULAR` or `ABSENTEE` |
| Seating import | `POST /api/seating/plans/import` | Administrator JWT; multipart PDF; optional `title` |
| Seating export | `GET /api/seating/plans/{planId}/export` | Administrator JWT; CSV attachment |
| Public seating | `GET /api/seating/plans`, `GET /api/seating/plans/{planId}/roll/{rollNumber}` | Public |
| Health check | `GET /actuator/health` | Public; returns only the aggregate status |
| API documentation | `/swagger-ui/index.html`, `/v3/api-docs` | Public by default; disabled when `SWAGGER_ENABLED=false` |

Every route not listed above requires a valid administrator JWT in the `Authorization: Bearer <token>` header.

Swagger UI is available while the backend is running at `http://localhost:8080/swagger-ui/index.html`. The current security configuration permits Swagger and OpenAPI routes publicly. In production, disable them with `SWAGGER_ENABLED=false` (the Compose stack does this by default), or restrict them at the reverse proxy.

## Security model

| Control | Current behavior |
| --- | --- |
| Administrator authentication | Stateless JWT access token, valid for 24 hours; checked against the administrator's current token version |
| Password storage | BCrypt; new passwords are 8 to 72 characters |
| Student verification | Enrollment number plus date of birth; scoped verification token valid for 10 minutes |
| Login and verification throttling | 5 failures per 15-minute window per email or enrollment number; returns `429` with `Retry-After` |
| First-administrator bootstrap | Requires `X-Admin-Setup-Token`; constant-time token comparison; rejected once an administrator exists |
| CORS | Exact configured origins; default local origins are `http://localhost:5173` and `http://localhost:5174` |
| Uploads | 10 MB maximum request and file size |
| DOB backfill | Preview required; unmatched rows block apply; overwrite mode and `confirm=true` are explicit; changes record `dob_updated_at` and `dob_updated_by` |
| Schema changes | Flyway migrations; Hibernate `ddl-auto=validate` |

Operational expectations:

- Serve the frontend and API over HTTPS in production.
- Use a unique, random JWT secret and setup token. Store them in a secret manager, not in `.env` files committed to Git.
- Grant the application database user only the privileges it needs on `campus_exam_scheduler`.
- Back up the database before applying migrations or importing production data.
- Do not expose database credentials, JWTs, setup tokens, or student dates of birth in logs or frontend bundle variables.
- The student verification token is deliberately short-lived and scoped to one enrollment number. It is not an administrator token and cannot access administrator routes.

### Known limitations

- **Date-of-birth backfill:** Self-service absentee management only works for students with a stored `date_of_birth`. Use **Student Management -> Backfill DOB** to fill missing dates. Unmatched enrollment numbers block the file, and overwriting an existing date requires the explicit overwrite mode and final confirmation. Backfill writes record the administrator and timestamp.
- **Shared rate-limit table:** Login and student-verification failures are stored in `auth_rate_limits` for 15 minutes, and expired rows are removed hourly. The database user needs write access to this table.
- **Rate-limit granularity:** Limits are keyed by normalized email for login and enrollment number for student verification. They are not currently keyed by client IP, so add gateway or edge limits if you need network-level throttling.
- **Replace-all administrator saves:** Administrator absentee saves replace the complete assignment set. Concurrent edits can overwrite each other, so refresh before saving when multiple administrators may be working on the same student.
- **Tests use the application schema:** The backend test guard requires the `campus_exam_scheduler` schema and disables Flyway. Tests are transactional and roll back their own records, but they are not isolated from existing data. Run them only against a local or disposable database.
- **Docker image does not include OCR:** The checked-in backend image does not install Tesseract. Text-based PDFs work, but scanned timetable PDF import requires a custom image with Tesseract and language data, or running the backend on a host where Tesseract is installed.
- **Public Swagger UI:** Swagger and OpenAPI routes are public by default. Set `SWAGGER_ENABLED=false` in production; the Compose stack does this. Alternatively restrict the routes at the reverse proxy.
- **No student sign-in:** The student experience is a public schedule lookup plus date-of-birth verification for absentee self-service. There is no student password login or server-side student session.

## Testing

### Backend tests

The integration tests target the existing `campus_exam_scheduler` schema and deliberately reject a separate test database. They disable Flyway and Hibernate DDL, use transactions, and roll back the unique records they create. Do not point them at production.

Set explicit test credentials and run:

```powershell
$env:TEST_DATASOURCE_URL = "jdbc:mysql://localhost:3306/campus_exam_scheduler?serverTimezone=UTC"
$env:TEST_DATASOURCE_USERNAME = "campus_app"
$env:TEST_DATASOURCE_PASSWORD = "replace-with-your-local-test-password"

Set-Location backend
.\mvnw.cmd test
```

The test URL must target exactly the `campus_exam_scheduler` database, must not embed credentials, and must not use `createDatabaseIfNotExist`. The suite covers authentication and rate limiting, student verification, absentee lock semantics, DOB backfill repository and endpoint behavior, timetable import, conflict detection, and test-database guardrails. The checked-in GitHub Actions workflow applies the Flyway migrations to a MySQL 8.0 service and runs this suite on every pull request and every push to `main`.

### Frontend checks

```bash
cd frontend
npm run lint
npm run build
```

The production build is written to `frontend/dist/`. To preview it locally, run `npm run preview`.

### Continuous integration

Every pull request to `main` must pass two required checks:

| Check | What it runs |
| --- | --- |
| `backend` | MySQL 8.0 service, Flyway migrations V1–V4, `./mvnw test` |
| `frontend` | `npm ci`, `npm run lint`, `npm run build` |

The workflow is defined in `.github/workflows/ci.yml`. Branch protection on `main` requires a pull request and both checks, so direct pushes, force pushes, and branch deletion are blocked. New pull requests start from `.github/pull_request_template.md`.

## Build and deployment

### Full-stack Docker Compose

`compose.yaml` runs MySQL, the backend, and an nginx-served frontend as one stack. nginx proxies `/api` to the backend, so the browser only talks to one origin and the Compose deployment needs no browser CORS setup.

Prerequisites: Docker Engine with Compose v2 and at least 4 GB of memory available to Docker.

1. Copy `.env.example` to `.env` in the repository root and replace the placeholders. At minimum, set `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, and `ADMIN_SETUP_TOKEN`.
2. Build and start the stack:

   ```powershell
   docker compose up --build -d
   ```

3. Wait for every service to report `healthy`:

   ```powershell
   docker compose ps
   ```

4. Open `http://localhost:8080/admin/setup` and create the first administrator with the `ADMIN_SETUP_TOKEN` from `.env`. After setup, remove that line from `.env` and run `docker compose up -d` to restart the backend without it.
5. Sign in at `http://localhost:8080/admin/login`.

| Service | Container port | Host port | Health check |
| --- | --- | --- | --- |
| `frontend` | 80 | `8080` (`FRONTEND_PORT`) | `GET /healthz` |
| `backend` | 8080 | `8081` (`BACKEND_PORT`) | `GET /actuator/health` |
| `mysql` | 3306 | Not published | `mysqladmin ping` |

Flyway applies V1 through V4 on the first start. Data persists in the Compose project's `mysql-data` volume. Use `docker compose logs -f backend` to follow startup and migration logs.

Common commands:

```powershell
docker compose up --build -d      # rebuild images after code changes
docker compose ps                 # health and port status
docker compose logs -f frontend   # nginx access and proxy logs
docker compose down               # stop containers, keep the database volume
docker compose down -v            # stop containers and delete all database data
```

Production notes:

- Terminate TLS at a reverse proxy or load balancer in front of the frontend container. The Compose stack serves plain HTTP on port 80.
- Keep the backend and MySQL ports private; only the frontend needs to be reachable from clients.
- Store secrets in the deployment platform's secret store rather than a committed file. `docker compose` reads `.env` automatically, so never commit it.
- `SWAGGER_ENABLED` defaults to `false` in the Compose stack. Set it to `true` only in development.
- The backend image does not include Tesseract. Scanned timetable PDF import needs a custom image or a host with Tesseract installed.

### Backend JAR

```powershell
Set-Location backend
.\mvnw.cmd clean package -DskipTests
java -jar target/campus-exam-scheduler-0.0.1-SNAPSHOT.jar
```

Run the tests separately before packaging for a release. Supply all required environment variables to the process that starts the JAR.

### Backend Docker image

The Dockerfile expects the repository root as its build context because it copies `backend/` into the image:

```powershell
docker build -t campus-exam-scheduler-backend -f backend/Dockerfile .
docker run --rm -p 8080:8080 `
  -e SPRING_DATASOURCE_URL="jdbc:mysql://host.docker.internal:3306/campus_exam_scheduler?serverTimezone=UTC" `
  -e SPRING_DATASOURCE_USERNAME="campus_app" `
  -e SPRING_DATASOURCE_PASSWORD="replace-with-your-db-password" `
  -e JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes" `
  -e CORS_ALLOWED_ORIGINS="https://exams.example.edu" `
  campus-exam-scheduler-backend
```

On Docker Desktop, `host.docker.internal` reaches MySQL on the host. On Linux, use the database host's reachable address or a container network. The image is a multi-stage build that runs as a non-root user and exposes `GET /actuator/health` for orchestrator health checks. Use `compose.yaml` for a complete stack. The image does not include Tesseract, so scanned timetable OCR requires a custom image.

### Frontend deployment

Build the frontend with `npm ci && npm run build`, then serve `frontend/dist/` from a static host or reverse proxy. Because the application uses client-side routing, configure the host to fall back to `index.html` for unknown paths. Set `VITE_API_BASE_URL` at build time to the public backend URL, and add that frontend origin to `CORS_ALLOWED_ORIGINS`.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Backend fails at startup with a missing `JWT_SECRET` value | Set `JWT_SECRET` in the backend process environment |
| `Communications link failure` or access denied | Confirm MySQL is running, the database exists, and the URL and credentials are correct |
| `Schema-validation` failure or missing column | Confirm Flyway ran successfully and the database matches the migrations; verify `spring-boot-starter-flyway` is present, and do not switch to `ddl-auto=update` |
| Flyway checksum or validation failure | Do not edit applied migrations; restore from backup or add a new migration after reviewing `flyway_schema_history` |
| Administrator receives `401` | The token may be expired, malformed, or signed with a different `JWT_SECRET`; sign in again |
| Login or verification returns `429` | Wait for the `Retry-After` period; the limiter allows 5 failures per 15 minutes |
| Browser blocks an API request with a CORS error | Add the exact frontend origin, including scheme and port, to `CORS_ALLOWED_ORIGINS` |
| Vite opened on port 5174 and API calls fail | Add `http://localhost:5174` to `CORS_ALLOWED_ORIGINS` |
| A Compose service stays `unhealthy` | Run `docker compose logs <service>`; MySQL must pass its ping check before the backend starts, and the backend needs up to 60 seconds for Flyway and Hibernate |
| `docker compose up` reports a missing variable | Copy `.env.example` to `.env` and set `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, and `ADMIN_SETUP_TOKEN` |
| Port 8080 or 8081 is already in use | Stop the conflicting process or change `FRONTEND_PORT` or `BACKEND_PORT` in `.env` |
| Student verification always fails | Confirm the student has a `date_of_birth` set and the submitted date matches exactly |
| DOB backfill preview reports unmatched enrollment numbers | Fix the enrollment numbers in the file; unmatched rows block the entire apply |
| DOB backfill confirm button is disabled | Preview the file first and resolve every row error or unmatched enrollment number |
| Flyway fails on `dob_updated_at` or `dob_updated_by` | Apply `V3__student_dob_audit.sql` through normal backend startup; do not add the columns manually without reconciling Flyway history |
| Scanned PDF import says OCR is unavailable | Install Tesseract, set `TESSERACT_CMD`, or use a text-based PDF or Excel file |
| Backend tests reject the test database | Use a URL ending in `/campus_exam_scheduler`; separate test schemas are intentionally rejected |

## Contributing

Create a branch from `main` and open a pull request; never commit or push directly to `main`. Before opening a pull request:

1. Run the backend tests with explicit test credentials.
2. Run `npm run lint` and `npm run build` in `frontend/`.
3. Keep schema changes additive and add a new Flyway migration rather than editing an applied one.
4. Do not commit `.env` files, logs, generated build output, setup tokens, JWT secrets, or real student data.

CI runs the same backend and frontend checks automatically. Both required checks must pass before the pull request can be merged.

## License

No open-source license is currently included in this repository. The project is maintained for academic and institutional exam-scheduling use. Contact the maintainer before redistributing or deploying it outside that context.
