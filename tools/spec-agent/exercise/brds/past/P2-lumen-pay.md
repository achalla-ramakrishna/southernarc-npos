# BRD: Lumen Pay – checkout EMI (convenience finance)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Lumen Pay Solutions Private Limited (fictional) |
| Business | Convenience finance (CF): shoppers choose among several lenders at checkout |
| BRD version | 1.0 |
| Status | Final |
| Date | 02-Jul-2026 |

## 1. Partner profile

Lumen Pay is a payment aggregator authorised by RBI. At checkout on its merchants' sites, shoppers see
EMI offers from several lenders, including Northern Arc. Lumen Pay acts as LSP for Northern Arc.
Contacts: Lending Partnerships Head, Integration Lead, Grievance Officer. Agreement effective
01-Jul-2026, two years. No DLG.

## 2. Business model and product program

| Parameter | Value |
| --- | --- |
| Product | Checkout EMI (purchase finance) |
| Amount | ₹5,000 to ₹1,00,000 |
| Tenure | 3, 6, 9 or 12 months |
| Rate | 16% to 22% a year; no-cost EMI on selected merchants (subvention) |
| Processing fee | ₹199, GST extra |
| KYC | Live Aadhaar OKYC |
| E-sign | OTP |
| Mandate | UPI AutoPay |
| Disbursement | To the merchant's settlement account |

KFS shown on the offer screen before e-sign. Cooling-off period: 3 days.

## 3. Co-lending
Not applicable.

## 4. Risk sharing, limits and commercials

Overall limit ₹60 crore; daily cap ₹2 crore; monthly cap ₹40 crore. Subvention paid by merchants
through Lumen Pay weekly.

## 5. Customer journey

Initiate → Live KYC (Aadhaar OKYC) → Bureau check → BRE → Offer → eSign → Mandate → Disbursement to
merchant. Lumen Pay polls the status API every 2 seconds.

## 6. Integration

Mutual TLS. Fields: loan_id, order_id, merchant_id, pan, name, dob, mobile, loan_amount,
tenure_months. Webhooks for final statuses.

## 7. Bulk files
Not applicable.

## 8. Consent

Bureau and KYC consent captured on Lumen Pay's checkout page and passed with the Initiate call.

## 9. KYC and verification

Aadhaar OKYC through the KYC vendor. PAN verification. Dedupe on PAN.

## 10. Credit policy

| # | Rule |
| --- | --- |
| R1 | Bureau score 680 or more |
| R2 | Age 21 to 60 |
| R3 | Loan amount up to ₹1,00,000 |

## 11. Offer, KFS and documentation

Offers for every allowed tenure shown together; KFS per offer.

## 12. Disbursement

Settled to the merchant's settlement account the next working day against the order ID.

## 13. After disbursement

If an order is cancelled before disbursement, the application is withdrawn. Cooling-off exit as per
policy.

## 14. Collections and reconciliation

UPI AutoPay into Northern Arc's collection account. Daily reconciliation with Lumen Pay settlement
reports.

## 15. Communication

A confirmation email with the loan agreement is sent to the customer before the loan is booked.

## 16. Volumes

To be confirmed by Lumen Pay.

## 17. Reporting and grievance

Bureau reporting by Northern Arc. Grievances to Northern Arc's grievance officer, shown on the KFS.

## 18. Data protection

Only the fields in Section 6 are shared.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 720, ₹40,000 | Approved |
| 2 | Score 650 | Rejected |

Go-live 01-Aug-2026.

## 20. Suspension and offboarding
As per the agreement.
