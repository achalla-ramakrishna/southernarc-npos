# BRD template: partner onboarding (DO or CF)

Use this structure for every partner-onboarding BRD. Each section maps to the checklist items
the agents use (in brackets), so a complete BRD passes the completeness check.

| # | Section | What it must say | Checklist |
| --- | --- | --- | --- |
| 1 | Document control | Partner, business (DO or CF), version, author, date, status (draft or final), what changed since the last version | L-05 |
| 2 | Product and borrower | Product (personal loan, salary advance, checkout EMI, business loan), borrower type (individual or business), ticket size range, tenure range, pricing reference | DO-12 |
| 3 | Customer journey | Every stage from application to disbursement, in order, and who owns each (partner or Northern Arc) | DO-01, CF-01 |
| 4 | Credit rules (BRE) | A table: field, operator, value, applies to (all or a sub-product), owner. One rule per row, no prose rules | DO-02, CF-03 |
| 5 | API and data | Each API used, fields sent with format and whether mandatory, and a sample payload. Agreed process for format changes | DO-03, L-03 |
| 6 | KYC | What KYC is done, by whom, evidence passed to Northern Arc; for CF the live KYC method, vendor and fallback | DO-04, CF-04 |
| 7 | Offer and borrower disclosures | KFS (where shown, how accepted), consents captured, cooling-off period, grievance officer details | COMP-01..04 |
| 8 | Disbursement and repayment | Who disburses, to which account, account validation, repayment method and mandate | DO-05 |
| 9 | Bulk upload (DO only) | Whether used; file format, size, frequency; before or after payout; duplicate handling | DO-06, DO-11 |
| 10 | Refunds, cancellations, partial disbursement (CF only) | Cancellation before and after EMI 1, deduction rules, refund timelines, partial disbursement | CF-06, CF-07 |
| 11 | Volumes, speed and limits | Expected loans per day and at peak (sale days for CF), decision-time target, request limit at go-live | DO-07, CF-02, CF-05, L-06 |
| 12 | Communication and failure handling | Messages sent (SMS, email) and by whom; for each step, what happens if it fails (block, continue, retry) | DO-09, CF-08, L-01, L-02 |
| 13 | Money and risk sharing | Loss guarantee (FLDG/DLG) %, collections and remittance, reconciliation frequency | DO-08, COMP-05 |
| 14 | Data protection | Data collected, purpose, consent, retention | COMP-06 |
| 15 | Test cases | Positive and negative cases, including rejections, timeouts and bad data; risk team's rule test cases attached | DO-10, CF-09 |
| 16 | Release and sign-off | Release criteria, who signs off (business, risk, tech), go-live date | L-04 |
