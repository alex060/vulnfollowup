# Demo video script (3-5 minutes) - DRAFT

| Time | Who | On screen | Say (English) |
|------|-----|-----------|----------------|
| 0:00 | Adri | Title + team | "We are Alex, Adri and Pablo and this is VulnFollowUp, a tool to track vulnerabilities and provider risk for financial entities under DORA." |
| 0:25 | Alex | Architecture slide | "A Spring Boot REST API over HTTPS, a PostgreSQL database, a web client and an Android app." |
| 0:50 | Alex | Postman: login as admin, analyst, viewer | "Three roles. A viewer can read but gets a 403 when trying to write." |
| 1:30 | Pablo | Create a vulnerability, change status, show history | "Each status change stores evidence and an audit event in one transaction." |
| 2:10 | Adri | JSON import: invalid batch, then valid batch of 20 | "If one record fails, nothing is saved. The error says which record failed." |
| 2:50 | Alex | Two requests on the same vulnerability | "Two analysts change the same vulnerability. The first wins; the second gets a 409 conflict and loses nothing silently." |
| 3:30 | Pablo | Provider report | "The provider is at risk because it is highly critical and has a pending critical vulnerability. Resolve it and the flag disappears." |
| 4:10 | Adri | Closing slide | "Next phase: finish the web dashboard and the mobile app." |

> TODO: rehearse, record, and put the file or link in `video_link.md`. Change who says what if you prefer.
