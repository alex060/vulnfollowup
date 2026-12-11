# Executive summary for the Chief Risk Officer - DRAFT

**VulnFollowUp - tracking technology vulnerabilities and third-party ICT risk**

**The problem.** Under the EU Digital Operational Resilience Act (DORA, Regulation 2022/2554), financial entities must show that they know which technology assets they have, which vulnerabilities affect them, who is fixing each one, and how much they depend on external ICT providers. Many teams still do this with spreadsheets, where a change made by one person can silently overwrite another's.

**What VulnFollowUp does.** It is an internal, defensive web and mobile platform that keeps one shared record of assets, providers and vulnerabilities. Each vulnerability carries a CVSS 3.1 score that the system validates, and moves through a controlled workflow (open, pending remediation, resolved, closed) in which every change keeps its evidence and an audit entry.

**Why it matters for risk.**
- *Prioritisation:* severity is calculated and checked by the system, not typed freely.
- *Accountability:* each change records who made it, when, and with what evidence.
- *Provider risk:* a provider is flagged "at risk" when it is highly critical and one of its assets has a pending critical vulnerability. The indicator is recalculated on every query, so it disappears as soon as the problem is resolved.
- *Data integrity:* bulk imports are all-or-nothing, and two analysts editing the same record cannot overwrite each other (the second receives a clear conflict message).
- *Access control:* viewers can only read; analysts cannot manage providers or run reports; passwords are stored hashed and all traffic uses HTTPS.

**Current status (milestone 60-70 %).** The REST API, security model, import, remediation workflow, concurrency protection, background CSV report and provider module are built and covered by automated tests. The web and Android clients are at skeleton stage and will be completed in the next phase.

**Next steps.** Complete the web dashboard and the Android client, run integrated tests on all three platforms, and package a demonstration for the final delivery.

*(Draft: Alex to review wording; Adri reviews; Pablo defends it orally.)*
