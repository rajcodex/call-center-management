# Live Call Center Dashboard

A Spring Boot application that receives telephony webhook events, processes call and agent activity, calculates call-center statistics, and displays real-time information through a browser dashboard.

## 1. Technology Stack

- **Backend:** Java 17, Spring Boot
- **Database:** MySQL 8
- **Database connectivity:** Spring Data JPA, JDBC
- **Real-time updates:** Server-Sent Events (SSE)
- **Frontend:** HTML, CSS, JavaScript
- **Build tool:** Maven
- **Local database environment:** Docker Compose
- **Simulator:** Node.js

## 2. Prerequisites

Install the following before running the application:

| Software | Version |
|---|---|
| Java JDK | 17 |
| Maven | 3.8+ |
| Docker Desktop | Latest |
| Docker Compose | V2 |
| Node.js | 18+ |

Verify the installations:

```bash
java -version
mvn -version
docker --version
docker compose version
node --version
```

## 3. Project Setup

### Step 1: Clone the repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd <YOUR_PROJECT_DIRECTORY>
```

### Step 2: Configure environment variables

Create a `.env` file in the project root using `.env.example` as a reference.

Example:

```env
MYSQL_DATABASE=call_simulator
MYSQL_USER=call_user
MYSQL_PASSWORD=local_password
MYSQL_ROOT_PASSWORD=local_root_password

DB_HOST=localhost
DB_PORT=3306

WEBHOOK_SECRET=local-development-secret
SERVER_PORT=8080
```

**Important:** These are local development values. Never use production credentials in this file or commit `.env` to GitHub.

Ensure `.env` is listed in `.gitignore`.

### Step 3: Start MySQL

Start the MySQL container:
Run this command at project root.
```bash
docker compose up -d mysql
```

Verify that the container is running:

```bash
docker compose ps
```

The application connects to MySQL using the database configuration defined in `application.yml` or `application.properties`.

Make sure the datasource configuration uses the environment variables configured above.

### Step 4: Start the Spring Boot application

From the project root, run:

```bash
mvn spring-boot:run
```

Alternatively, build and execute the application:

```bash
mvn clean package
java -jar target/*.jar
```

Once started, the application will be available at:

```text
http://localhost:8080
```

Database tables should be initialized according to the application's configured schema initialization strategy.

## 4. Application URLs

Once the application is running:

| Feature | Endpoint |
|---|---|
| Dashboard | http://localhost:8080/ |
| Webhook endpoint | http://localhost:8080/webhooks/calls |
| Statistics API | http://localhost:8080/api/stats?run_id=<RUN_ID> |
| Dashboard snapshot | http://localhost:8080/api/dashboard?run_id=<RUN_ID> |
| Latest simulator run | http://localhost:8080/api/dashboard/latest-run |
| SSE stream | http://localhost:8080/api/stats/stream?run_id=<RUN_ID> |

## 5. Running the Simulator

The simulator is available in the `simulator/` directory.

It requires Node.js 18 or newer. No additional package installation is required.

### List available checks

```bash
node simulator/sim.mjs --list
```

### Run clean checks

```bash
node simulator/sim.mjs --url http://localhost:8080/webhooks/calls --secret
