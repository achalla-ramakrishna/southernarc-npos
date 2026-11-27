# BRD: Orchid Wages – salary advance (direct onboarding)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Orchid Wages Technologies Private Limited (fictional) |
| Business | Direct onboarding (DO), partnership lending |
| BRD version | 2.0 |
| Status | Final |
| Date | 12-Jun-2026 |
| Change log | v2: added foreclosure charge, updated age rule |

## 1. Partner profile

Orchid Wages runs an earned-wage app used by employees of its corporate clients. Not RBI-regulated;
acts as LSP through the "Orchid Wages" app. Data stored in India. Contacts: Head of Partnerships
(business), CTO (technical), Customer Care Head (grievance). Due diligence completed 20-May-2026, risk
rating low. Agreement effective 01-Jun-2026 for two years with a DLG clause.

## 2. Business model and product program

| Parameter | Value |
| --- | --- |
| Product | Salary advance to salaried individuals |
| Amount | ₹5,000 to ₹1,00,000 |
| Tenure | 1 to 3 months |
| Repayment | Deducted from salary by the employer and paid by Orchid Wages |
| Rate | 18% a year fixed |
| Processing fee | 2%, GST extra |
| Late payment charge | ₹250 |
| KYC | Partner-completed, CKYC number passed |
| E-sign | Aadhaar e-sign |
| Mandate | e-NACH as backup |
| Disbursement | To the borrower's salary account |

KFS in English.

## 3. Co-lending
Not applicable.

## 4. Risk sharing, limits and commercials

DLG: 5% of disbursed amount, cash deposit, invoked at 60 days past due. Overall limit ₹50 crore; daily
cap ₹1 crore; monthly cap ₹20 crore. Orchid Wages earns 0.5% of disbursed amount, settled monthly.

## 5. Customer journey

Initiate → PAN validation → Bureau check → BRE → Offer → eSign → Mandate → Disbursement. Orchid Wages
owns the application screens; Northern Arc owns all stages from Initiate.

## 6. Integration

OAuth 2.0; sandbox and production. Fields: loan_id, pan, name, dob, gender, mobile, monthly_income,
loan_amount, tenure_months, bank_account, ifsc, ckyc_number. Sample payload attached in Jira. Orchid
Wages receives webhooks for every status change.

## 7. Bulk files
Not applicable.

## 8. Consent

Orchid Wages captures bureau and data-sharing consent in its app and sends the consent timestamp with
the Initiate call.

## 9. KYC and verification

CKYC number passed by Orchid Wages; Northern Arc downloads the CKYC record. Penny drop on the salary
account. Dedupe on PAN.

## 10. Credit policy

| # | Rule |
| --- | --- |
| R1 | Bureau score at least 650 |
| R2 | Age 21 to 55 |
| R3 | Monthly income at least ₹15,000 |
| R4 | Advance not more than 50% of monthly income |

Rejections are returned with reason codes. Risk test cases attached.

## 11. Offer, KFS and documentation

Single offer at the requested amount if eligible. E-sign by Aadhaar OTP.

## 12. Disbursement

IMPS to the salary account after penny drop; UTR shared by webhook.

## 13. After disbursement

Foreclosure allowed at no charge.

## 14. Collections and reconciliation

Employer deducts the repayment from salary; Orchid Wages pays Northern Arc's escrow account within 2
working days of payday. Daily reconciliation file from Orchid Wages.

## 15. Communication

Northern Arc sends an SMS with the loan details after sanction, before disbursement.

## 16. Volumes

About 800 loans a day, mostly in the last week of the month.

## 17. Reporting and grievance

Bureau reporting by Northern Arc. Daily MIS to Orchid Wages. Complaints handled by Orchid Wages
customer care.

## 18. Data protection

Orchid Wages shares only the fields in Section 6.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 700, age 30, income ₹30,000, ₹10,000 | Approved |
| 2 | Score 600 | Rejected |
| 3 | Advance ₹20,000 on income ₹30,000 | Rejected |

Go-live 01-Jul-2026.

## 20. Suspension and offboarding
As per the agreement.
