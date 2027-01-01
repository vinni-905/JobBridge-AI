# JobBridge AI

**A full-stack job discovery and application tracking platform designed for freshers and job seekers.**

JobBridge AI brings job discovery, experience eligibility classification, saved opportunities and application tracking together in one dashboard.

Built using Next.js, Spring Boot, Java 21 and MySQL, the platform provides secure authentication, role-based authorization and user-specific data isolation.

**GitHub Repository:** https://github.com/vinni-905/JobBridge-AI

---

## Features

### Job Discovery
- Discover software jobs from multiple configured Greenhouse employer boards.
- Filter opportunities by job title, location and experience requirements.
- Classify experience eligibility as `ELIGIBLE`, `UNCLEAR` or `NOT_ELIGIBLE`.
- Import discovered jobs into MySQL.
- Prevent duplicate job records using unique source URLs.
- Maintain job verification statuses.

### Personal Job Dashboard
- Browse available job listings.
- Save and remove interesting jobs.
- Track application progress.
- Update application statuses and notes.
- Keep saved jobs and applications isolated between user accounts.

### Authentication and Security
- User registration and login.
- BCrypt password hashing.
- JWT-based stateless backend authentication.
- HttpOnly authentication cookie managed through Next.js server routes.
- Role-based authorization with `USER` and `ADMIN` roles.
- Protected administrative operations.
- Per-user access control for saved jobs and applications.
- Login rate limiting by normalized email and client IP.
- Registration rate limiting by client IP.
- HMAC-hashed rate-limit identifiers.
- Generic authentication error responses to reduce account enumeration.
- One-time administrator bootstrap, disabled by default.

### Database Management
- MySQL persistence.
- Spring Data JPA and Hibernate.
- Flyway versioned database migrations.
- Database-level uniqueness constraints.
- Foreign-key relationships for user-owned records.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | Next.js 16, React 19, TypeScript |
| Styling | Tailwind CSS 4 |
| Backend | Java 21, Spring Boot 4 |
| API | Spring Boot REST |
| Authentication | Spring Security, JWT |
| Password Security | BCrypt |
| Database | MySQL |
| ORM | Spring Data JPA, Hibernate |
| Database Migrations | Flyway |
| Job Discovery | Greenhouse Job Board API |
| Build Tools | Maven, npm |
| Version Control | Git, GitHub |

---

## System Architecture

JobBridge AI follows a layered full-stack architecture. The Next.js application handles the user interface and server-side API routes, while Spring Boot manages authentication, business logic, authorization and database operations.

### High-Level Architecture Diagram

```mermaid
flowchart TB

    USER["👤 User / Job Seeker"]

    subgraph FRONTEND["Frontend Layer — Next.js"]
        direction TB
        UI["Dashboard UI<br/>React + TypeScript"]
        AUTHUI["Login / Registration UI"]
        NEXTAPI["Next.js API Routes<br/>Authentication + Proxy"]
        COOKIE["HttpOnly Session Cookie<br/>JWT stored securely"]
    end

    subgraph BACKEND["Backend Layer — Spring Boot"]
        direction TB
        SECURITY["Spring Security<br/>JWT Validation + RBAC"]
        AUTH["Authentication Controller"]
        JOB["Job Controller"]
        PERSONAL["Saved Jobs + Applications Controllers"]
        DISCOVERY["Job Discovery Controllers"]

        SERVICES["Business Services<br/>Auth · Jobs · Discovery · Rate Limiting"]
        REPOSITORIES["Spring Data JPA Repositories"]
    end

    subgraph DATABASE["Database Layer — MySQL"]
        direction TB
        USERS[("Users")]
        JOBS[("Jobs")]
        SAVED[("Saved Jobs")]
        APPLICATIONS[("Applications")]
        LIMITS[("Authentication Rate Limits")]
    end

    subgraph EXTERNAL["External Job Sources"]
        GREENHOUSE["Greenhouse Job Boards<br/>Airbnb · GitLab · Figma · Discord"]
    end

    USER --> UI
    USER --> AUTHUI

    UI --> NEXTAPI
    AUTHUI --> NEXTAPI
    NEXTAPI <--> COOKIE

    NEXTAPI -->|"Server-side API requests<br/>JWT forwarded when authenticated"| SECURITY

    SECURITY --> AUTH
    SECURITY --> JOB
    SECURITY --> PERSONAL
    SECURITY --> DISCOVERY

    AUTH --> SERVICES
    JOB --> SERVICES
    PERSONAL --> SERVICES
    DISCOVERY --> SERVICES

    SERVICES --> REPOSITORIES

    REPOSITORIES --> USERS
    REPOSITORIES --> JOBS
    REPOSITORIES --> SAVED
    REPOSITORIES --> APPLICATIONS
    SERVICES --> LIMITS

    SERVICES <-->|"Fetch and import job listings"| GREENHOUSE
```

### Request and Authentication Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Browser
    participant Next as Next.js API Routes
    participant Backend as Spring Boot API
    participant Security as Spring Security
    participant DB as MySQL

    User->>Browser: Register or Login
    Browser->>Next: Submit credentials
    Next->>Backend: Forward authentication request
    Backend->>DB: Validate or create account
    DB-->>Backend: User record
    Backend-->>Next: JWT + user information
    Next-->>Browser: Set HttpOnly session cookie

    Note over Browser,Next: Subsequent authenticated requests

    User->>Browser: Access dashboard
    Browser->>Next: Same-origin API request
    Next->>Next: Read session cookie
    Next->>Backend: Forward JWT
    Backend->>Security: Validate token and permissions
    Security-->>Backend: Authenticated principal
    Backend->>DB: Execute authorized operation
    DB-->>Backend: Requested data
    Backend-->>Next: API response
    Next-->>Browser: Return response
    Browser-->>User: Display dashboard data
```

### Architecture Responsibilities

| Component | Responsibility |
|---|---|
| Next.js UI | User interface, dashboard and authentication screens |
| Next.js API Routes | Server-side authentication handling, cookie management and backend proxying |
| HttpOnly Cookie | Protects the browser session token from direct JavaScript access |
| Spring Security | JWT validation and request authorization |
| Controllers | REST API endpoints and request handling |
| Services | Authentication, business logic, discovery and rate limiting |
| Repositories | Database access through Spring Data JPA |
| MySQL | Persistent application and user data |
| Greenhouse APIs | External employer job listings |

---

## Project Structure

```text
JobBridge-AI/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/jobbridge/backend/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   │       ├── db/migration/
│   │   │       ├── application.properties
│   │   │       └── application-prod.properties
│   │   └── test/
│   ├── pom.xml
│   └── mvnw.cmd
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── app/
│   │   │   ├── api/
│   │   │   └── components/
│   │   └── lib/
│   ├── package.json
│   └── package-lock.json
│
├── .gitignore
└── README.md
```

---

## Prerequisites

Install:

- Java 21
- Node.js 20.9 or later
- npm
- MySQL 8.0 or later
- Git

---

## Local Setup

### 1. Clone the repository

```bash
git clone https://github.com/vinni-905/JobBridge-AI.git
cd JobBridge-AI
```

### 2. Create the database

Start MySQL and execute:

```sql
CREATE DATABASE jobbridge_ai;
```

The default local configuration uses:

- Host: `localhost`
- Port: `3306`
- Database: `jobbridge_ai`
- Username: `root`

### 3. Configure backend environment variables

The backend requires:

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Base64-encoded JWT signing key, minimum 32 decoded bytes |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origin; defaults to localhost |

In PowerShell, enter the database password securely:

```powershell
$secure = Read-Host "Enter MySQL password" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)

try {
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    $secure.Dispose()
}
```

Generate a local development JWT key:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()

try {
    $rng.GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
}
finally {
    $rng.Dispose()
    [Array]::Clear($bytes, 0, $bytes.Length)
}
```

Keep both environment variables private. Never commit secrets to GitHub.

### 4. Start the backend

Open PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend address:

```text
http://localhost:8082
```

Flyway manages the database schema during application startup.

### 5. Configure the frontend

Create `frontend/.env.local`:

```env
BACKEND_API_BASE_URL=http://localhost:8082
```

This is a server-side backend URL. Do not expose backend credentials or JWT signing keys through public frontend variables.

### 6. Start the frontend

Open another PowerShell terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Open:

```text
http://localhost:3000
```

---

## Authentication and Authorization

The backend issues signed JWT access tokens with a 15-minute lifetime.

The frontend handles authentication through server-side API routes and an HttpOnly cookie.

### Access Levels

| Operation | Permission |
|---|---|
| Register and login | Public |
| Browse jobs | Public |
| Read employer board registry | Public |
| Read personal saved jobs | USER or ADMIN |
| Manage personal applications | USER or ADMIN |
| Create jobs | ADMIN |
| Verify jobs | ADMIN |
| Import registered Greenhouse jobs | ADMIN |

### Login Rate Limits

- Maximum 10 failed attempts per normalized email in a 15-minute window.
- Maximum 100 failed attempts per IP in a 15-minute window.

### Registration Rate Limit

- Maximum 20 registration attempts per IP in a 15-minute window.

Rate-limited requests return HTTP `429 Too Many Requests`.

Rate-limit identifiers are stored as HMAC-SHA256 hashes rather than plaintext email addresses or IP addresses.

---

## Database Migrations

Flyway manages the database schema.

| Migration | Description |
|---|---|
| V1 | Initial application schema |
| V2 | Authentication login rate-limit table |
| V3 | Registration rate-limit identifier support |

Hibernate uses schema validation rather than automatically modifying the schema.

For existing deployments, preserve migration history and take a database backup before schema changes.

---

## Main API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Authenticate |
| GET | `/api/auth/me` | Retrieve current user |
| GET | `/api/jobs` | Browse jobs |
| GET | `/api/jobs/{id}` | Retrieve a job |
| POST | `/api/jobs` | Create a job (ADMIN) |
| PUT | `/api/jobs/{id}/verify` | Verify a job (ADMIN) |
| GET | `/api/saved-jobs` | Retrieve saved jobs |
| POST | `/api/saved-jobs/{jobId}` | Save a job |
| DELETE | `/api/saved-jobs/{jobId}` | Remove a saved job |
| GET | `/api/applications` | Retrieve applications |
| POST | `/api/applications/{jobId}` | Track an application |
| PUT | `/api/applications/{id}` | Update an application |
| DELETE | `/api/applications/{id}` | Delete an application |
| GET | `/api/discovery/greenhouse/boards` | List configured boards |
| GET | `/api/discovery/greenhouse/registered` | Discover registered boards |
| POST | `/api/discovery/greenhouse/registered/import` | Import jobs (ADMIN) |

Protected endpoints require valid authentication and the appropriate role.

---

## Configured Employer Boards

The current default configuration includes:

- Airbnb
- GitLab
- Figma
- Discord

Additional compatible Greenhouse boards can be configured through `jobbridge.greenhouse.boards` or the production `GREENHOUSE_BOARDS` environment variable.

---

## Job Eligibility and Verification

JobBridge AI maintains two separate classifications.

### Experience Eligibility

- `ELIGIBLE`
- `UNCLEAR`
- `NOT_ELIGIBLE`

### Verification Status

- `UNVERIFIED`
- `VERIFIED`
- `EXPIRED`
- `REJECTED`

The eligibility classifier uses rule-based keyword and experience checks. It is not an AI model and cannot guarantee that a position is suitable for a fresher.

Newly imported listings are marked `UNVERIFIED`. Always confirm details on the employer's original careers page before applying.

---

## Testing and Build

### Backend Tests

```powershell
cd backend
.\mvnw.cmd test
```

The latest verified backend regression run completed with 62 tests passing and zero failures or errors.

### Backend Package

```powershell
.\mvnw.cmd package -DskipTests
```

### Frontend Lint

```powershell
cd frontend
npm run lint
```

### Frontend Production Build

```powershell
npm run build
```

---

## Production Configuration

The backend supports a separate `prod` Spring profile.

Production requires:

| Variable | Purpose |
|---|---|
| `DB_URL` | Production MySQL JDBC URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Base64-encoded signing key |
| `CORS_ALLOWED_ORIGINS` | Exact production frontend origin |
| `PORT` | Deployment-assigned application port |
| `GREENHOUSE_BOARDS` | Optional employer board configuration |

The administrator bootstrap is disabled by default. It is intended only for a controlled, one-time administrator setup.

Do not enable administrator bootstrap permanently.

Production deployment is a planned next step; a live production URL is not yet available.

---

## Current Limitations and Future Improvements

- Expand job discovery to additional career-board providers.
- Improve fresher eligibility and job matching.
- Add richer job recommendation features.
- Add dashboard screenshots and a live demonstration.
- Complete production hosting and deployment.
- Configure trusted reverse-proxy client-IP handling.
- Establish production database backup and recovery procedures.
- Add production monitoring and operational alerting.

---

## Security Notes

- Never commit `.env` files, credentials, JWT signing keys, certificates or database backups.
- Use a unique, securely generated JWT key in production.
- Restrict database access to trusted application services.
- Use HTTPS in production.
- Configure CORS with exact trusted origins.
- Keep administrator bootstrap disabled during normal operation.
- Back up the database before production migrations.

---

**Developed as a full-stack software engineering portfolio project.**