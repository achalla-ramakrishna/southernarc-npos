# BRD template: partner onboarding (DO, CF or DA)

Every partner-onboarding BRD follows this structure. Section numbers are fixed so reviewers and agents
can point at them. Each section lists the use cases it feeds (see `brd-content-catalogue.md`) and the
checklist items that check it (`GEN` common, `DO` direct onboarding and DA, `CF` convenience finance, `COMP` compliance, `L` lessons). Write "Not applicable" with a reason rather than deleting a section.

## 0. Document control
Partner, business (DO / CF / DA), BRD version, status (draft / final), author, reviewers, date,
change log from the previous version, sections still open. *(L-05)*

## 1. Partner profile — UC-01.01, UC-12.07
1.1 Legal details: legal name, constitution, CIN/LLPIN, PAN, GSTIN, addresses.
1.2 Regulatory status: RBI-regulated (CoR number, category) or not; LSP role; DLA names and URLs; data
storage location.
1.3 Contacts: business owner, technical contact, grievance redressal officer, nodal officer, escalation.
1.4 Due diligence: risk rating, key findings, mitigations, expiry dates.
1.5 Agreement: effective date, term, renewal, termination notice, data sharing, outsourcing, DLG clause.
*(GEN-08, COMP-04, COMP-07)*

## 2. Business model and product program — UC-01.02
2.1 Business model, product, channel, borrower type (individual / business).
2.2 Loan parameters: amount min–max, allowed tenures, repayment frequency, secured or unsecured.
2.3 Pricing: rate band, risk-grade pricing grid, rate type, subvention.
2.4 Fees and charges table: charge, basis, amount, GST, KFS line.
2.5 Journey configuration: KYC methods, AA, e-sign, e-stamp, mandate, disbursement mode, insurance.
2.6 Documents and stipulations.
2.7 Templates: KFS, agreement, notifications, languages, cooling-off days.
*(GEN-09, GEN-10, GEN-11, COMP-01, COMP-03)*

## 3. Co-lending arrangement (if applicable) — UC-01.03, 05.04, 07.04, 09.02
Co-lender, origination model, shares and minimum retention, rates and blended-rate method, fee sharing,
each lender's credit policy, allocation limits, escrow account, apportionment rule, co-lender codes.
*(GEN-24)*

## 4. Risk sharing, limits and commercials — UC-01.04, 01.06, 09.06, 09.07
4.1 DLG: form, amount or %, covered programs and period, validity, invocation trigger and timeline, top-up.
4.2 Exposure limits: overall, per program, daily, monthly, per borrower, alert thresholds, temporary
increases with end dates.
4.3 Commercials: sourcing fees, commissions, subvention terms, settlement frequency.
*(GEN-21, GEN-22, GEN-23, COMP-05)*

## 5. Customer journey — UC-03.01, 03.04
Every stage from application to disbursement, in order, who owns each (partner or Northern Arc), the
API or screen used, and what happens on failure at that stage. *(GEN-01, GEN-06)*

## 6. Integration — UC-01.05, 03.01, 03.02, 03.06, 03.07, 11.01, 11.02
6.1 Environments, authentication, IP allow-list, certificates.
6.2 API field list: field, format, mandatory, standard name; sample payloads; idempotency key.
6.3 Status: webhook events, signature, sequence, retry and replay; polling rules.
6.4 Eligibility / pre-approved limit call (CF).
6.5 Error codes and application expiry.
6.6 Agreed process for format changes.
*(GEN-03, GEN-12, GEN-13, GEN-29, CF-01, L-03)*

## 7. Bulk files (if applicable) — UC-03.03, UC-10.01–10.06
File type, columns, size, frequency, cut-off, before or after payout, duplicate handling, rejected-row
process, pool criteria (holding period, retention, DPD, concentration), pricing and cash-flow transfer.
*(DO-01, DO-02, DO-03)*

## 8. Consent — UC-03.08
Each consent, who captures it, text version, timestamp, evidence passed to Northern Arc, revocation.
*(COMP-02)*

## 9. KYC and verification — UP-04
PAN, CKYC/OKYC/video KYC (method, owner, evidence, fallback), penny drop, dedupe and negative lists,
AA, business verification. *(GEN-04, GEN-14, GEN-15, GEN-28, DO-04)*

## 10. Credit policy — UP-02, UP-05
10.1 Rules table: ID, field, operator, value, applies to (all / segment), type (knockout / score /
limit), owner.
10.2 Bureau, scorecard, eligible-amount logic.
10.3 Refer and manual underwriting; deviations and approvers.
10.4 Rejection reason codes.
10.5 Risk team test cases (attached CSV).
*(GEN-02, GEN-16)*

## 11. Offer, KFS and documentation — UP-06
Offer calculation, KFS location and language, acceptance method, e-sign, e-stamp, documents,
insurance, sanction letter. *(COMP-01, GEN-11)*

## 12. Disbursement and boarding — UP-07
Mandate type and timing, disbursement target (borrower / merchant), timing, failure handling,
co-lent funding, boarding, confirmation to partner. *(GEN-17, GEN-18, DO-05, CF-07)*

## 13. After disbursement — UP-08
Cooling-off exit; for CF: cancellation and return before and after EMI 1, deductions, partial refunds,
split shipments, subvention receipts. *(COMP-03, CF-04, CF-05, CF-06)*

## 14. Collections and reconciliation — UP-09
Who collects, into which account, remittance timing, apportionment, reconciliation frequency,
exception owner, partner settlement. *(GEN-19, GEN-20, GEN-23)*

## 15. Communication — UC-11.03, 11.04
Messages, sender, templates, and for each: does a failure block the loan? Support contacts and
escalation. *(GEN-06, L-01, L-02)*

## 16. Volumes, speed and limits — UC-13.05
Loans per day, peak per minute, sale-day peaks, decision-time target, availability, request limit at
go-live. *(GEN-05, CF-01, CF-03, L-06)*

## 17. Reporting and grievance — UP-12
Bureau reporting, partner MIS, grievance channel and timelines. *(COMP-04, GEN-25)*

## 18. Data protection — DPDP Act
Data collected, purpose, retention, sharing. *(COMP-06)*

## 19. Test cases and go-live — UC-13.03, BR-01.01-06
Business test cases (positive, negative, failure), UAT plan, closed-user-group pilot, release criteria,
sign-off by business, risk and tech, go-live date. *(GEN-07, GEN-27, L-04)*

## 20. Suspension and offboarding — UC-01.07
Triggers, what stops, what continues. *(GEN-26)*
