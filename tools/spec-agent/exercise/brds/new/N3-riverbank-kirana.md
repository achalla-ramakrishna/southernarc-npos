# BRD: Riverbank Kirana Credit – working-capital loans taken onto the book (direct onboarding, bulk)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Riverbank Distribution Technologies Private Limited (fictional) |
| Business | DO, bulk: loans originated and disbursed by Riverbank's NBFC arm, taken onto Northern Arc's book daily |
| BRD version | 2.1 |
| Status | Final |
| Author | Partnerships team, Northern Arc |
| Date | 26-Nov-2026 |
| Change log | v2.1: file format updated; v2.0: changed from API to daily file |

## 1. Partner profile

**1.1 Legal details.** Riverbank Distribution Technologies Private Limited runs a distributor platform
for kirana (grocery) stores. Its group company Riverbank Finance Limited (fictional) is an NBFC that
originates and disburses the loans.

**1.2 Regulatory status.** Riverbank Finance Limited is RBI-registered, NBFC-ICC, CoR number to be
shared. The platform company acts as LSP for Riverbank Finance.

**1.3 Contacts.**

| Role | Contact |
| --- | --- |
| Business owner | CEO, Riverbank Finance |
| Operations contact | Head of Credit Operations, ops@riverbank.example |
| Technical contact | Data Engineering Lead |

**1.4 Due diligence.** Completed 15-Oct-2026. Risk rating: medium. Finding: collections concentrated
in two states.

**1.5 Agreement.** Master assignment agreement effective 01-Nov-2026, one year. Loss guarantee as per
the agreement.

## 2. Business model and product program

**2.1 Scope.** Direct assignment of working-capital loans to kirana store owners. Channel: daily file
over SFTP.

**2.2 Loan parameters.**

| Parameter | Value |
| --- | --- |
| Amount | ₹20,000 to ₹3,00,000 |
| Tenure | 30, 60 or 90 days |
| Repayment | Bullet at maturity |
| Secured | No |

**2.3 Pricing.** Riverbank prices loans at 2% a month flat. Northern Arc buys at par with a yield of
18% a year on its share.

**2.4 Fees and charges.** Riverbank charges the borrower a processing fee of 1% at origination; it is
not shared.

**2.5 Journey.** Riverbank originates and disburses to the distributor on the store owner's behalf for
stock purchases. Northern Arc does not interact with the borrower.

**2.6 Documents.** Store photo, GST certificate where available, owner KYC, held by Riverbank.

**2.7 Templates.** Riverbank's KFS and agreement. Cooling-off as per Riverbank.

## 3. Co-lending arrangement

Not applicable (direct assignment).

## 4. Risk sharing, limits and commercials

**4.1 Loss guarantee.** As per the agreement.

**4.2 Limits.**

| Limit | Value |
| --- | --- |
| Overall | ₹200 crore outstanding |
| Daily purchase cap | ₹25 crore |
| Per borrower | ₹3,00,000 |

**4.3 Commercials.** Servicing fee of 0.5% a year on outstanding principal, paid to Riverbank monthly.

## 5. Journey

| # | Step | Owner |
| --- | --- | --- |
| 1 | Store owner applies through the distributor app | Riverbank |
| 2 | Riverbank underwrites and disburses to the distributor | Riverbank |
| 3 | Daily file of disbursed loans sent to Northern Arc by 10 am | Riverbank |
| 4 | Northern Arc checks each loan against its rules | Northern Arc |
| 5 | Accepted loans are booked; purchase price paid the same day | Northern Arc |

## 6. Integration

SFTP with key-based authentication. Status of each loan is returned in a response file by 6 pm.

## 7. Bulk files

| Item | Value |
| --- | --- |
| Format | Excel (.xlsx); CSV also accepted |
| Frequency | Daily, by 10 am |
| Size | 1,000 to 10,000 rows |
| Columns | loan_id, store_id, owner_name, pan, mobile, loan_amount, tenure_days, disbursed_on, store_vintage_months, gstin |
| Timing | Loans already disbursed by Riverbank |

## 8. Consent

Riverbank takes the borrower's consent to share data with lending partners at onboarding.

## 9. KYC and verification

Store owners are KYC'd by Riverbank. A CKYC number is not available for all owners. GST is verified
for loans above ₹1,00,000.

## 10. Credit policy (purchase criteria)

| # | Rule |
| --- | --- |
| R1 | Bureau score of the store owner at least 680 |
| R2 | Monthly income of the store owner at least ₹30,000 |
| R3 | Store vintage at least 12 months |
| R4 | GST registration mandatory for loans above ₹1,00,000 |
| R5 | Loan not more than 7 days old on the file date |

Risk test cases are attached (risk_cases/N3-riverbank-kirana.csv).

## 11. Offer, KFS and documentation

Handled by Riverbank.

## 12. Disbursement and boarding

Accepted loans are boarded in Northern Arc's LMS with Riverbank's loan ID. The purchase price is paid
to Riverbank Finance's account the same day.

## 13. After disbursement

Handled by Riverbank.

## 14. Collections and reconciliation

Riverbank collects repayments from store owners through the distributor and remits Northern Arc's
share weekly to Northern Arc's current account. Reconciliation monthly.

## 15. Communication

None from Northern Arc.

## 16. Volumes

1,000 to 10,000 loans a day.

## 17. Reporting

Riverbank shares a monthly collections report.

## 18. Data protection

Not covered.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 700, vintage 24 months, ₹50,000 | Accepted |
| 2 | ₹1,50,000 without GSTIN | Rejected |

Go-live 01-Dec-2026.

## 20. Suspension and offboarding

Northern Arc can stop purchases at any time.
