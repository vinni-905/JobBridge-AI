# JobBridge AI

**A job discovery and application tracking platform designed for freshers.**

JobBridge AI helps job seekers discover software opportunities from configured employer career boards, organise promising listings, and track their application progress from one dashboard.

[GitHub Repository](https://github.com/vinni-905/JobBridge-AI)

---

## Overview

JobBridge AI combines a Next.js frontend, Spring Boot REST API, and MySQL database.

The current MVP integrates with public Greenhouse job boards to discover matching software roles, classify experience eligibility, import listings, and prevent duplicate records.

## Features

- **Multi-company job discovery:** Fetch matching jobs from configured Greenhouse employer boards.
- **Role and location filtering:** Filter discovered opportunities using configured job-title and location keywords.
- **Experience eligibility classification:** Classify listings as eligible, unclear, or not eligible using rule-based checks.
- **Job importing:** Import discovered listings into MySQL.
- **Duplicate protection:** Skip listings already present in the database.
- **Job verification status:** Keep imported listings unverified until they are reviewed.
- **Saved jobs:** Save and remove interesting opportunities.
- **Application tracking:** Track application stages and maintain notes.
- **Dashboard:** View available jobs, saved jobs, applications, and employer discovery results.
- **Refresh Jobs:** Trigger discovery and import from the dashboard.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | Next.js, React, TypeScript |
| Styling | Tailwind CSS |
| Backend | Java 21, Spring Boot |
| API | Spring Boot REST APIs |
| Database | MySQL |
| ORM | Spring Data JPA, Hibernate |
| Job Discovery | Greenhouse Job Board API |
| Build Tools | Maven, npm |

## Architecture

```mermaid
flowchart TD
    A[Job Seeker] --> B[Next.js Dashboard]
    B --> C[Spring Boot REST API]
    C --> D[MySQL Database]
    C --> E[Greenhouse Job Boards]
    E --> C
    C --> B
    B --> A
```

## Project Structure

```text
JobBridge-AI/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/jobbridge/backend/
│   │   │   │   ├── controller/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── .mvn/
│   ├── pom.xml
│   └── mvnw.cmd
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   └── app/
│   ├── package.json
│   └── package-lock.json
│
├── .gitignore
└── README.md
```

## Prerequisites

Install the following before running the application:

- Java 21
- Node.js 20.9 or later
- npm
- MySQL Server
- Git

## Local Setup

### 1. Clone the repository

```bash
git clone https://github.com/vinni-905/JobBridge-AI.git
cd JobBridge-AI
```

### 2. Create the MySQL database

Start MySQL and execute:

```sql
CREATE DATABASE jobbridge_ai;
```

The backend currently uses the following local database configuration:

- Database: `jobbridge_ai`
- Host: `localhost`
- Port: `3306`
- Username: `root`

Update `backend/src/main/resources/application.properties` if you use a different MySQL username or database configuration.

### 3. Configure the database password

The backend reads its database password from the `DB_PASSWORD` environment variable.

In Windows PowerShell, enter:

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

Do not commit passwords or other secrets to Git.

### 4. Start the backend

Open PowerShell in the project root:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The backend runs at:

```text
http://localhost:8082
```

### 5. Start the frontend

Open a second PowerShell terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Open the dashboard:

```text
http://localhost:3000
```

## Main API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/jobs` | Retrieve available jobs |
| GET | `/api/jobs/{id}` | Retrieve a job by ID |
| POST | `/api/jobs` | Create a job |
| GET | `/api/saved-jobs` | Retrieve saved jobs |
| POST | `/api/saved-jobs/{jobId}` | Save a job |
| DELETE | `/api/saved-jobs/{jobId}` | Remove a saved job |
| GET | `/api/applications` | Retrieve tracked applications |
| POST | `/api/applications/{jobId}` | Track an application |
| PUT | `/api/applications/{id}` | Update application status and notes |
| DELETE | `/api/applications/{id}` | Remove an application record |
| GET | `/api/discovery/greenhouse/registered` | Discover jobs from registered boards |
| POST | `/api/discovery/greenhouse/registered/import` | Discover and import new jobs |
| PUT | `/api/jobs/{id}/verify` | Update a job verification status |

## Configured Employer Boards

The current application configuration includes:

- Airbnb
- GitLab
- Figma
- Discord

Employer boards are configured through the `jobbridge.greenhouse.boards` property in `application.properties`.

Additional compatible Greenhouse boards can be added through this configuration.

## Job Verification and Eligibility

JobBridge AI maintains two separate concepts:

**Experience eligibility**

- `ELIGIBLE`
- `UNCLEAR`
- `NOT_ELIGIBLE`

**Job verification status**

- `UNVERIFIED`
- `VERIFIED`
- `EXPIRED`
- `REJECTED`

The current eligibility classifier uses rule-based keyword and experience checks. It is not a machine-learning model and does not guarantee that a job is suitable for a fresher.

Newly imported external listings are stored as `UNVERIFIED`. Users should check the original employer listing before applying.

## Testing and Build

### Backend

Run backend tests:

```powershell
cd backend
.\mvnw.cmd test
```

Package the backend:

```powershell
.\mvnw.cmd package -DskipTests
```

### Frontend

Run ESLint:

```powershell
cd frontend
npm run lint
```

Create a production build:

```powershell
npm run build
```

## Current Project Status

JobBridge AI is an actively developed MVP.

The following capabilities are implemented:

- Greenhouse multi-company discovery
- Job importing and duplicate checks
- MySQL persistence
- Job search dashboard
- Saved jobs
- Application tracking
- Manual job verification status
- Dashboard refresh functionality

## Current Limitations and Future Improvements

- Expand job discovery to additional employers and job sources.
- Improve fresher eligibility classification and job matching.
- Add database-level uniqueness protection for concurrent imports.
- Improve filtering and job recommendation logic.
- Add screenshots and project demonstrations.
- Configure production environment variables and API URLs.
- Deploy the frontend, backend, and database.
- Add authentication and user-specific job tracking.

**Note:** The current configuration is intended for local development. Production deployment requires external database configuration, secure environment variables, and appropriate CORS and API URL settings.

---

**Developed as a software development portfolio project.**
