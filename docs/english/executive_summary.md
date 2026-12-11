# VulnFollowUp Executive Summary

VulnFollowUp helps the risk team track known security issues and decide which ones to fix first. It brings together the affected systems, the severity of each issue, and the progress of the fix. Teams can assign an owner, set a target date, and record proof that a fix was tested. The change history shows who updated a record and when. Admins can also download a CSV report of issues that still need work.

## Current position

The demo uses fictional records from the project's test database. It covers **eight vulnerabilities across eight registered assets**. Four issues are open, two are waiting for a fix, one is resolved, and one is closed. Six still need action. Of those six, two are critical and one is high severity. All four open issues lack an assigned owner and a target date.

## Recommended actions

1. **Start with the payment processing issue (VFU-0007).** It has a severity score of **10.0 out of 10** and affects both the payment gateway and the payment API. Ask the Payments Team to confirm progress against the recorded target date of 25 November 2026. Coordinate the fix across both services and test both before marking the issue as resolved.
2. **Assign the critical login issue (VFU-0001).** It could let someone get past the login check and has a severity score of **9.8 out of 10**. It affects the payment API and the main database server. Set an owner and a target date as soon as possible.
3. **Plan the remaining fixes.** Give the high-severity issue with weak encryption settings on the payment gateway an owner and a target date. Check that the Web Team is on track to fix the customer data exposure by its recorded target date of 15 December 2026. Assign owners and dates to the other open items so they can be followed up.

The risk team can use the CSV report in regular reviews to check which issues still need an owner or a date and where work is falling behind. The change history and proof of testing help the team decide when an issue is ready to close.

*Source [VulnFollowUp demo records](../../database/seed_data.sql).*
