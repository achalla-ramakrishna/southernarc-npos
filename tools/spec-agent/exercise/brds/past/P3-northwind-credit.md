# BRD: Northwind Credit – personal loans via API and bulk files (direct onboarding)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Northwind Credit Private Limited (fictional) |
| Business | DO, partnership lending, API and bulk files |
| BRD version | 3.0 |
| Status | Final |
| Date | 20-Aug-2026 |

## 1. Partner profile

Northwind Credit runs a lending app for salaried and self-employed customers. Not RBI-regulated; LSP
through the "Northwind" app. Data stored in India. Contacts: Partnerships Head, Engineering Head,
Grievance Officer. Agreement effective 01-Aug-2026, three years, DLG clause included.

## 2. Business model and product program

| Parameter | Value |
| --- | --- |
| Product | Personal loan |
| Amount | ₹25,000 to ₹3,00,000 |
| Tenure | 6 to 36 months |
| Rate | 15% to 24% a year |
| Processing fee | 2%, GST extra |
| Bounce charge | ₹450 |
| KYC | Partner-completed, CKYC number passed |
| E-sign | Aadhaar e-sign |
| Mandate | e-NACH |
| Disbursement | To the borrower |

KFS in English and Hindi; cooling-off 3 days.

## 3. Co-lending
Not applicable.

## 4. Risk sharing, limits and commercials

Northwind provides a loss guarantee by fixed deposit with lien. Overall limit ₹300 crore. Northwind
earns a sourcing fee of 1%, settled monthly.

## 5. Customer journey (API loans)

Initiate → PAN validation → Bureau check → BRE → Offer → eSign → Mandate → Disbursement.

## 6. Integration

OAuth 2.0. Fields: loan_id, pan, name, dob, mobile, monthly_income, loan_amount, tenure_months,
bank_account, ifsc, ckyc_number. Webhooks for status.

## 7. Bulk files

Northwind will also upload an Excel file of loans every day, about 2,000 loans per file, with the same
columns as the API.

## 8. Consent

Captured in the Northwind app; consent ID sent with each loan.

## 9. KYC and verification

CKYC download by Northern Arc. Penny drop. Dedupe on PAN.

## 10. Credit policy

| # | Rule |
| --- | --- |
| R1 | Bureau score 700 and above |
| R2 | Age 23 to 60 |
| R3 | Monthly income at least ₹20,000 |
| R4 | No days past due in the last 12 months |

## 11. Offer, KFS and documentation

Single offer; KFS in the Northwind app before e-sign; OTP acceptance.

## 12. Disbursement

IMPS to the borrower after penny drop.

## 13. After disbursement

Cooling-off exit as per policy.

## 14. Collections and reconciliation

Collections by e-NACH into Northern Arc's escrow. Northwind collects overdue amounts and remits to
escrow. Reconciliation monthly.

## 15. Communication

SMS and email by Northern Arc after disbursement; failures are retried and do not block the loan.

## 16. Volumes

About 1,500 API loans a day plus the daily file.

## 17. Reporting and grievance

Bureau reporting by Northern Arc. Grievance officer details on the KFS.

## 18. Data protection

Only the fields listed are shared.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 750, age 30, income ₹40,000, no DPD | Approved |
| 2 | Score 650 | Rejected |

Go-live 01-Sep-2026.

## 20. Suspension and offboarding
As per the agreement.
