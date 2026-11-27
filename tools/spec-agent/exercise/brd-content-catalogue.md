# What a partner-onboarding BRD must cover, by use case

This catalogue maps the 84 use cases in the SRS (packages UP-01 to UP-13) to what a partner-onboarding
BRD has to state for nPOS to be configured and tested without guesswork. It is the source for the BRD
template (`brd-template.md`) and for the agents' checklists (`../context/checklists/`).

Applies: **DO** = direct onboarding (partner app routes the customer to Northern Arc), **CF** =
convenience finance (customer picks a lender at checkout), **DA** = bulk loans taken onto the book
(direct assignment / pool buyout). "Typical gap" is what goes missing most often.

Business rule IDs (BR-xx.yy-nn) are quoted where the detailed specification exists (UP-01). Other
packages are referenced by use case until their specifications are detailed.

## A. Partner and agreement (UP-01, UP-12)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-01.01 Onboard originator partner | Partner type; legal name, CIN, PAN, GSTIN; RBI-regulated or not (CoR number); whether it is an LSP and the names and URLs of its DLAs; where customer data is stored; business models (partnership lending, co-lending, BC, DA seller); channels (API, file, portal); expected monthly volume | ✓ | ✓ | ✓ | LSP/DLA details and data storage location missing |
| UC-01.01 | Contacts: business owner, technical contact, grievance redressal officer, nodal officer, escalation | ✓ | ✓ | ✓ | Grievance and nodal officer not named |
| UC-01.01 | Due diligence: risk rating, findings, expiry; agreement key terms (term, renewal, termination notice, data sharing, outsourcing, DLG clause) (BR-01.01-02, -05) | ✓ | ✓ | ✓ | Agreement terms assumed, not written |
| UC-01.01 | Go-live checklist items (BR-01.01-06) | ✓ | ✓ | ✓ | No go-live criteria |
| UC-01.07 Suspend or offboard | Triggers for suspension (risk breach, DLG exhaustion, contract end) and what continues (servicing) | ✓ | ✓ | ✓ | Never discussed |
| UC-12.07 Publish lending disclosures | LSP/DLA details to publish on Northern Arc's website | ✓ | ✓ | — | Not in BRD |

## B. Product program (UC-01.02)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-01.02 | Business model, product (personal loan, salary advance, checkout EMI, consumer durable, MSME), channel | ✓ | ✓ | ✓ | Product type ambiguous (individual vs business) |
| UC-01.02 | Amount min/max, allowed tenures, repayment frequency, secured or unsecured | ✓ | ✓ | ✓ | Tenure list vs range unclear |
| UC-01.02 | Interest rate band, risk-grade pricing grid, fixed/floating, subvention allowed (BR-01.02-01; subvention only for purchase finance) | ✓ | ✓ | — | Pricing grid outside band |
| UC-01.02 | Every fee and charge with basis, amount, GST; each must appear in the KFS (BR-01.02-02) | ✓ | ✓ | — | Fee in fee table but not in KFS |
| UC-01.02 | Journey: KYC methods, AA use, e-sign, e-stamp, mandate type, disbursement mode (merchant payout only for purchase finance, BR-01.02-04), insurance | ✓ | ✓ | — | Mandate type missing |
| UC-01.02 | Required documents and stipulations | ✓ | ✓ | ✓ | — |
| UC-01.02 | KFS and agreement templates, languages, notification templates, cooling-off days (≥ regulatory minimum, BR-01.02-03) | ✓ | ✓ | — | Cooling-off below minimum or absent |
| UC-01.02 | Linked credit policy version (BR-01.02-06); program versioning and effective date (BR-01.02-05) | ✓ | ✓ | ✓ | — |

## C. Co-lending (UC-01.03, 05.04, 07.04, 09.02)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-01.03 | Co-lender; origination model (joint real-time, or co-lender review window and what happens to loans not accepted) | if co-lent | if co-lent | — | Review window behaviour missing |
| UC-01.03 | Share per lender and minimum retention (BR-01.03-01); each lender's rate, blended-rate method (disclosed in KFS, BR-01.03-05); fee sharing | ✓ | ✓ | — | Share below minimum retention; blended rate not in KFS |
| UC-01.03 | Each lender's credit policy (both must pass, BR-01.03-02); allocation limits, daily and monthly caps (BR-01.03-06) | ✓ | ✓ | — | Co-lender policy not referenced |
| UC-01.03 | Escrow account; apportionment rule (pro rata or ordered); no pooling in partner/LSP accounts (BR-01.03-03); co-lender product and GL codes | ✓ | ✓ | — | Collections routed via partner account |

## D. DLG, limits and commercials (UC-01.04, 01.06, 09.06, 09.07)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-01.04 | DLG form (cash, FD with lien, BG, BR-01.04-02), amount or % of covered portfolio within the regulatory cap (BR-01.04-01), covered programs and period, validity, invocation trigger (DPD) and timeline, top-up rule | ✓ | ✓ | — | "As per agreement"; % above cap; no invocation trigger |
| UC-01.04 | Exposure limits: overall, per program, daily and monthly caps, per-borrower max, alert thresholds; temporary increases with end date (BR-01.04-05) | ✓ | ✓ | ✓ | Daily cap above monthly; sale-day increase without end date |
| UC-01.06 | Sourcing fees, commissions, subvention terms, settlement frequency | ✓ | ✓ | — | Commissions not stated |
| UC-09.06 | DLG invocation process and evidence | ✓ | ✓ | — | — |

## E. Integration (UC-01.05, 03.01, 03.02, 03.03, 03.06, 03.07, 11.01, 11.02)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-01.05 | Environments (sandbox, production), auth method, IP allow-list, webhook URLs, certificate rotation | ✓ | ✓ | ✓ | Webhook URL and IPs missing |
| UC-03.01 Submit application via API | Every field sent, with format and mandatory flag; idempotency key; error codes; sample payload | ✓ | ✓ | — | No idempotency key; non-standard field names |
| UC-03.02 Eligibility / pre-approved limit | Eligibility call at checkout; response time; how limits are refreshed (UC-05.08) | — | ✓ | — | Response time not agreed |
| UC-03.03 Bulk applications / UC-10.01 pool upload | File format, columns, size, frequency, cut-off time, before or after payout, duplicate handling, rejected-row process | bulk | — | ✓ | Before/after payout unclear; no duplicate rule |
| UC-03.06 Query status | Polling allowed or webhook only; polling frequency | ✓ | ✓ | — | Aggressive polling (every 1–2 s) |
| UC-03.07 Withdraw or expire | Expiry time for idle applications | ✓ | ✓ | — | Not stated |
| UC-11.01 / 11.02 Webhooks | Events sent, signature, sequence numbers, retry and replay | ✓ | ✓ | — | No signature or retry agreement |

## F. Consent and verification (UC-03.08, UP-04)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-03.08 Consent | Consents captured (bureau, KYC, AA, data sharing), by whom, text version, timestamp, how passed to Northern Arc, revocation | ✓ | ✓ | ✓ | Consent captured by partner, no evidence passed |
| UC-04.01 PAN | PAN verification and name/DOB match tolerance | ✓ | ✓ | ✓ | — |
| UC-04.02–04.04 CKYC, OKYC, video KYC | Which method, who performs it, evidence passed, fallback if vendor is down, when video KYC is required | ✓ | ✓ | ✓ | "KYC as per norms"; no fallback |
| UC-04.05 Penny drop | Account validation before disbursement or mandate; name-match rule | ✓ | merchant | — | Not stated |
| UC-04.06 Dedupe and negative lists | Dedupe keys, sanctions/PEP screening, what happens on a match | ✓ | ✓ | ✓ | Not stated |
| UC-04.07 Account Aggregator | Whether income is verified via AA | opt | — | — | — |
| UC-04.08 Business verification | GST/Udyam for MSME and business borrowers | MSME | — | MSME | Business borrower treated as individual |

## G. Credit decision (UP-02, UP-05)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-02.01 Credit policy rules | Each rule as field, operator, value, scope (product or segment), owner; knockouts vs scoring cut-offs; limit rules | ✓ | ✓ | ✓ (buyer criteria) | Prose rules; overlapping or conflicting bands |
| UC-02.02 / 05.06 Deviations | Which rules may be deviated, by how much, approver level | ✓ | ✓ | — | Not stated |
| UC-02.03 Scorecards | Score/model used and cut-off | ✓ | ✓ | — | — |
| UC-02.04 Simulation | Expected approval rate and impact | ✓ | ✓ | — | — |
| UC-05.01 Bureau pull | Which bureau(s), reuse window | ✓ | ✓ | — | — |
| UC-05.03 Automated decision | Approve/reject/refer outcomes, eligible amount logic | ✓ | ✓ | — | Refer path undefined |
| UC-05.05 Manual underwriting | Whether manual review is allowed and its SLA | ✓ | — | — | — |
| UC-05.07 Rejection reasons | Reason codes to partner and borrower notice | ✓ | ✓ | — | — |
| Risk test cases | Positive, negative and boundary cases from the risk team | ✓ | ✓ | ✓ | Missing or inconsistent with rules |

## H. Offer, KFS and documentation (UP-06)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-06.01 Offer and pricing | Offer calculation, multiple offers, EMI rounding, subvention | ✓ | ✓ | — | — |
| UC-06.02 KFS | Where KFS is shown, language, APR and all charges, cooling-off and grievance contacts | ✓ | ✓ | — | KFS location missing in partner journey |
| UC-06.03 Accept offer | Acceptance method (OTP), who captures it | ✓ | ✓ | — | — |
| UC-06.04 / 06.05 E-sign, e-stamp | E-sign method, stamp duty state handling | ✓ | ✓ | — | — |
| UC-06.06 Documents | Documents per product and who verifies | ✓ | — | ✓ | — |
| UC-06.07 Insurance | Optional cover, consent, financed premium and KFS update | opt | opt | — | Financed premium not in KFS |
| UC-06.08 Sanction letter | Sanction letter to borrower and partner | ✓ | ✓ | — | — |

## I. Disbursement and boarding (UP-07)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-07.01 Mandate | e-NACH or UPI AutoPay, before or after disbursement | ✓ | ✓ | — | Mandate stage missing |
| UC-07.02 / 07.03 Disburse | To borrower or merchant (purchase finance only); timing (real time, T+1); UTR capture | ✓ | ✓ | — | Merchant settlement timing missing |
| UC-07.04 Fund co-lent loan | Funding of each share via escrow | co-lent | co-lent | — | — |
| UC-07.05 Failure | Retry, account correction, cancellation, partner notification | ✓ | ✓ | — | Not stated |
| UC-07.06 / 07.07 Board and confirm | LMS boarding, confirmation to partner | ✓ | ✓ | ✓ | — |

## J. After disbursement (UP-08)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-08.01 Cooling-off exit | How the borrower exits, what is charged | ✓ | ✓ | — | Not stated |
| UC-08.02 Order cancellation/return | Cancellation before and after EMI 1, deduction rules, lender share reversal | — | ✓ | — | Only "before EMI 1" covered |
| UC-08.03 Partial refund | Partial refunds as part-prepayment, new schedule | — | ✓ | — | Split shipments unclear |
| UC-08.04 Subvention | Who pays subvention, when, shortfall handling | — | ✓ | — | Not stated |

## K. Collections, reconciliation and pools (UP-09, UP-10)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-09.01 / 09.02 Collections | Who collects, into which account (escrow), remittance timing, apportionment | ✓ | ✓ | ✓ | Partner collects into own account |
| UC-09.03 / 09.04 / 09.05 Reconciliation | Daily reconciliation of disbursements and collections; exception owner | ✓ | ✓ | ✓ | Frequency missing |
| UC-09.07 Settlement | Partner fee settlement period | ✓ | ✓ | — | — |
| UC-10.02 Pool screening | Buyer criteria, holding period, retention, DPD, concentration | — | — | ✓ | Not stated |
| UC-10.03 / 10.04 Due diligence, price | Sampling, pricing, cut-off date | — | — | ✓ | — |
| UC-10.05 / 10.06 Cash flows, performance | Monthly transfer, reports | — | — | ✓ | — |

## L. Communication, reporting, operations (UP-11, UP-12, UP-13)

| Use case | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| UC-11.03 Notify borrower | Messages (SMS, email, WhatsApp), who sends them, templates, **whether a failed message blocks the loan** | ✓ | ✓ | — | Booking waits for email or SMS |
| UC-11.04 Support view | Support contacts and escalation between partner and Northern Arc | ✓ | ✓ | ✓ | — |
| UC-12.01 Bureau reporting | Who reports, frequency | ✓ | ✓ | ✓ | — |
| UC-12.04 Partner MIS | Reports, frequency, format | ✓ | ✓ | ✓ | — |
| UC-12.06 Grievance | Grievance channel, timelines, escalation to grievance officer | ✓ | ✓ | ✓ | Missing |
| UC-13.04 Integration endpoints | Vendors (KYC, bureau, e-sign, SMS), timeouts and fallbacks | ✓ | ✓ | — | No fallback |
| UC-13.05 SLAs | Volumes per day and at peak, decision time, availability, request limits | ✓ | ✓ | ✓ | Peak and request limit missing |
| UC-13.03 Release | Release criteria, UAT and closed-user-group pilot, sign-off | ✓ | ✓ | ✓ | No release criteria |

## M. Data protection (supplementary specification, DPDP Act)

| Area | The BRD must state | DO | CF | DA | Typical gap |
| --- | --- | --- | --- | --- | --- |
| Data | Data collected, purpose, consent, retention, sharing with the partner | ✓ | ✓ | ✓ | Missing |
