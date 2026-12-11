# VulnFollowUp

VulnFollowUp helps a team keep track of known security issues. It shows which systems are affected, which issues need attention first, and what has been done to fix them. We built it for our second-year DAM intermodular project at Nebrija FP.

You can try the features below by sending requests to the API with Postman. See the [project guide](docs/GUIA_REALIZACION_VULNFOLLOWUP.md) for the full scope.

## What you can do

- Sign in as an admin, analyst, or viewer. Each role has different permissions.
- Register assets such as servers and web services, and link them to the issues that affect them.
- Filter vulnerabilities by severity, status, or asset. CVSS 3.1 gives each issue a severity score from 0 to 10.
- Import vulnerabilities from a JSON file. If a record is invalid, the whole import is cancelled.
- Assign an issue to someone, set a target date, and add notes or proof of the fix. The history shows who changed the status and when.
- Create a CSV report of pending vulnerabilities. The report runs in the background, so you can keep using the API while it is being made.

## Requirements

- Git to download the project.
- Java JDK 21 to run the API. The project includes the Maven Wrapper.
- PostgreSQL with the `psql` command available.
- Postman or a similar tool to try the API.

We tested these steps with PostgreSQL 18, from setting up the database to downloading the CSV report. We still need to test PostgreSQL 16.

## Set up the database

Clone the project and run the SQL scripts from its root folder. Use a local test database because `schema.sql` drops and recreates the project tables.

```bash
git clone https://github.com/alex060/vulnfollowup.git
cd vulnfollowup
psql -U postgres -c "CREATE DATABASE vulnfollowup_db;"
psql -U postgres -d vulnfollowup_db -v ON_ERROR_STOP=1 -f database/schema.sql
psql -U postgres -d vulnfollowup_db -v ON_ERROR_STOP=1 -f database/seed_data.sql
```

The last command adds the test accounts and sample records.

## Configure and start the API

Use [application.properties.example](backend/src/main/resources/application.properties.example) as the template for `backend/src/main/resources/application.properties`. Set `spring.datasource.username` and `spring.datasource.password` to your PostgreSQL login. The template uses `localhost:5432` and the database `vulnfollowup_db`. Update `spring.datasource.url` if your setup is different. Keep `spring.jpa.hibernate.ddl-auto=validate` to check the tables created by the SQL scripts.

From the project folder, run this on Windows:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, run `./mvnw spring-boot:run` from the `backend` folder.

Open [the health page](http://localhost:8080/api/health) in your browser. The API is running if the response shows `"status": "UP"`.

## Test accounts

These accounts are for local testing with the sample database.

| Username | Password | What the account can do |
| --- | --- | --- |
| `admin` | `Admin123!` | View and update records, and generate CSV reports. |
| `analyst` | `Analyst123!` | View and update assets and vulnerabilities. |
| `viewer` | `Viewer123!` | View assets and vulnerabilities. |

## Try a basic flow

1. In Postman, send a `POST` request to `http://localhost:8080/api/auth/login`. Select **Body → raw → JSON** and send:

   ```json
   {
     "username": "analyst",
     "password": "Analyst123!"
   }
   ```

2. Copy the `token` from the response. For the next requests, select **Bearer Token** in the **Authorization** tab and paste it there.
3. Send `GET http://localhost:8080/api/vulnerabilities` to see the sample records. Add `?estado=ABIERTA` to see only open issues.
4. Pick a record and use `PATCH /api/vulnerabilities/{id}/status` to update its status. Use `GET /api/vulnerabilities/{id}/history` to see the change. The [API guide](docs/api/README.md) shows the required fields for each status.
5. To try reports, sign in as `admin` and use the new token. Send `POST /api/reports`, then check the job using the path in the `Location` response header. When the status is `COMPLETED`, download the file with `GET /api/reports/{id}/download` using the job ID.

All short paths in these steps start at `http://localhost:8080`.

## Repository structure

- `backend/` contains the Spring Boot API and [Postman tests](backend/tests/README.md).
- `database/` contains the PostgreSQL schema, sample data and SQL queries.
- `data/` contains sample files for imports.
- `desktop-client/` and `android-app/` contain the web and Android clients.
- `docs/` contains the project guide, API reference, team notes and module deliverables.

## UI/UX Design & Prototypes

Wireframes of the main Android screens (login, vulnerability list, filters, detail, status change, providers), their navigation flow and the API endpoint behind each screen: [`docs/ui/README.md`](docs/ui/README.md).

* Figma prototype (public, read-only): _[paste the Figma link here]_
* Static backup export: [`docs/ui/wireframes_resumen.png`](docs/ui/wireframes_resumen.png)
