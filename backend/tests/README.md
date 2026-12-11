# API tests (Postman / Newman)

Files:

| File | Purpose |
| --- | --- |
| `VulnFollowUp.postman_collection.json` | 59 requests in 7 folders, each with automatic assertions (`pm.test`). |
| `VulnFollowUp.local.postman_environment.json` | Environment `VulnFollowUp - Local`: `baseUrl` (`https://localhost:8443`) and the three sample users. |

## Sample users (synthetic data from `database/seed_data.sql`)

| User | Password | Role |
| --- | --- | --- |
| `admin` | `Admin123!` | ADMIN |
| `analyst` | `Analyst123!` | ANALYST |
| `viewer` | `Viewer123!` | VIEWER |

## What is covered

- Login with the 3 roles, wrong password (401), missing/forged token (401).
- Create and list assets; create, filter (`severidad`, `estado`, `assetId`) and read vulnerabilities.
- CVSS validation: incoherent score/severity, score out of range, unsupported CVSS version (all 400).
- Status workflow with optimistic locking (200 / stale version 409 / invalid transition 400) and audit history.
- Transactional JSON import: 20 valid records (201), duplicated batch (409), batch with one invalid record (400) and
  proof that nothing from the failed batch was stored (404 on the valid record of that batch).
- RBAC: VIEWER cannot write (403), ADMIN creates a provider and reads its risk report; ANALYST/VIEWER cannot create or edit providers (403); ANALYST cannot launch reports (403), ADMIN launches an async report (202).

## Run with the Postman app

1. Start PostgreSQL (with `database/schema.sql` + `database/seed_data.sql` loaded) and the backend with HTTPS (see the main README).
2. Postman -> Import -> both `.json` files. Select the environment `VulnFollowUp - Local`.
3. **Settings -> General -> turn OFF "SSL certificate verification"** (the certificate is self-signed), or add
   `backend/certs/vulnfollowup.crt` under Settings -> Certificates -> CA certificates.
4. Right-click the collection -> **Run collection** (keep the folder order).

Each run generates a new `runId`, so it can be repeated without clearing the database.

## Run with Newman (CLI)

```bash
npm install -g newman
cd backend
newman run tests/VulnFollowUp.postman_collection.json \
  -e tests/VulnFollowUp.local.postman_environment.json \
  --insecure
```

`--insecure` is needed only because the local certificate is self-signed.
