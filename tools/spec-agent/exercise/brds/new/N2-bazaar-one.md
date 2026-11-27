# BRD: Bazaar One – checkout EMI and instant cash (convenience finance)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Bazaar One Commerce Private Limited (fictional) |
| Business | Convenience finance (CF): Northern Arc is one of several lenders shown at checkout |
| BRD version | 2.0 |
| Status | Final |
| Author | Partnerships team, Northern Arc |
| Date | 25-Nov-2026 |
| Change log | v2: added instant cash product and sale-day limits |

## 1. Partner profile

**1.1 Legal details.** Bazaar One Commerce Private Limited, online marketplace, CIN
U52390MH2018PTC000000, GSTIN 27AABCB0000B1Z2.

**1.2 Regulatory status.** Not RBI-regulated. Bazaar One shows lender offers inside its checkout and
acts as an LSP for Northern Arc. Its app is "Bazaar One Shopping". Data is stored in India.

**1.3 Contacts.**

| Role | Contact |
| --- | --- |
| Business owner | Director, Fintech Partnerships, fintech@bazaarone.example |
| Technical contact | Payments Engineering Lead, payments-eng@bazaarone.example |
| Grievance officer | Grievance Officer, grievance@bazaarone.example |
| Escalation | VP Payments |

**1.4 Due diligence.** Completed 02-Nov-2026. Risk rating: low.

**1.5 Agreement.** Effective 01-Nov-2026, two years, 60-day termination notice. No DLG clause;
merchant-funded subvention terms included.

## 2. Business model and product program

**2.1 Scope.** Two programs on the API channel:

| Program | Product | Purpose |
| --- | --- | --- |
| P1 Checkout EMI | Purchase finance | Pay for a cart at checkout |
| P2 Instant cash | Personal loan | Cash to a Bazaar One wallet for future purchases |

**2.2 Loan parameters.**

| Parameter | P1 Checkout EMI | P2 Instant cash |
| --- | --- | --- |
| Amount | ₹3,000 to ₹75,000 | ₹2,000 to ₹25,000 |
| Tenure | 3, 6 or 9 months | 3 or 6 months |
| Repayment | Monthly EMI | Monthly EMI |
| Secured | No | No |

**2.3 Pricing.** Rate band 0% (no-cost) to 24% a year. No-cost EMI on selected brands, with the
interest funded by the merchant as subvention. P2 Instant cash is also offered as no-cost for the
first month during sale events, funded by Bazaar One.

**2.4 Fees and charges.**

| Charge | Basis | Amount | GST |
| --- | --- | --- | --- |
| Processing fee | Flat | ₹199 | Yes |
| Late payment charge | Per missed EMI | ₹300 | Yes |
| Bounce charge | Per bounce | ₹350 | Yes |

All charges appear on the KFS: processing fee, late payment charge, bounce charge.

**2.5 Journey configuration.** KYC: live Aadhaar OKYC through one vendor. E-sign: OTP. Mandate: UPI
AutoPay. Disbursement: P1 to the merchant's settlement account; P2 to the Bazaar One wallet settlement
account (merchant payout).

**2.6 Documents.** None.

**2.7 Templates.** KFS and agreement in English. Cooling-off period: not specified.

## 3. Co-lending arrangement

Not applicable.

## 4. Risk sharing, limits and commercials

**4.1 DLG.** None.

**4.2 Exposure limits.**

| Limit | Value |
| --- | --- |
| Overall | ₹80 crore |
| Daily disbursement cap | ₹1.5 crore |
| Monthly disbursement cap | ₹30 crore |
| Per borrower | ₹75,000 across both programs |
| Sale-day cap | 10 times the daily cap during sale events |

**4.3 Commercials.** Merchants pay subvention for no-cost EMI. Bazaar One settles subvention to
Northern Arc monthly, net of its marketplace commission. Bazaar One earns no sourcing fee.

## 5. Customer journey (P1 Checkout EMI)

| # | Stage | Owner | How |
| --- | --- | --- | --- |
| 1 | Customer opens EMI options | Bazaar One | Eligibility API |
| 2 | Customer selects Northern Arc | Bazaar One | Initiate API |
| 3 | Live KYC (Aadhaar OKYC) | Northern Arc | Vendor redirect |
| 4 | Bureau and BRE | Northern Arc | Automatic |
| 5 | Offer | Northern Arc | Offer API |
| 6 | E-sign | Northern Arc | OTP |
| 7 | UPI AutoPay mandate | Northern Arc | UPI intent |
| 8 | Disbursement to merchant | Northern Arc | Settlement account, T+1 |
| 9 | Order confirmed | Bazaar One | After Northern Arc confirms disbursement |

The decision must be real-time.

## 6. Integration

**6.1 Environments.** Sandbox and production, mutual TLS. Webhook URL:
https://api.bazaarone.example/lenders/northern-arc/events.

**6.2 Fields sent on Initiate.** loan_id, order_id, merchant_id, pan, name, dob, mobile, loan_amount,
tenure_months, cart_value.

**6.3 Status.** Bazaar One polls the status API every 1 second until the final status, and also
receives webhooks.

**6.4 Eligibility.** The eligibility API returns the maximum EMI amount for the customer's mobile number.
New-to-credit customers are offered up to ₹15,000.

## 7. Bulk files

Not applicable.

## 8. Consent

Bazaar One captures the customer's consent for the bureau check on its checkout page.

## 9. KYC and verification

Live Aadhaar OKYC through the KYC vendor. PAN verification. Dedupe on PAN and mobile.

## 10. Credit policy

| # | Rule | Applies to |
| --- | --- | --- |
| R1 | Bureau score 700 or more | P1, P2 |
| R2 | New-to-credit customers allowed up to ₹15,000 | P1 |
| R3 | Age 21 to 60 | P1, P2 |
| R4 | Loan amount up to ₹75,000 | P1 |
| R5 | Loan amount up to ₹25,000 | P2 |

Risk test cases are attached (risk_cases/N2-bazaar-one.csv).

## 11. Offer, KFS and documentation

Offers for 3, 6 and 9 months are shown together. The KFS is included in the loan agreement PDF sent
after e-sign.

## 12. Disbursement and boarding

P1: amount settled to the merchant's settlement account T+1 against the order ID. P2: amount settled
to the Bazaar One wallet account T+1. Loans boarded in the LMS on disbursement.

## 13. After disbursement

If the order is cancelled before the first EMI, the loan is closed and the full amount is refunded by
the merchant. Orders with split shipments are financed per shipment. Subvention is received monthly.

## 14. Collections and reconciliation

UPI AutoPay collections into Northern Arc's collection account. Daily reconciliation of disbursements
with merchant settlement reports.

## 15. Communication

After e-sign, Northern Arc emails the loan agreement to the customer; the booking is confirmed once
the email is sent. SMS on disbursement.

## 16. Volumes, speed and limits

Expected 3,000 loans a day; up to 10 times on sale days. Decision in real time.

## 17. Reporting and grievance

Daily MIS to Bazaar One. Bureau reporting by Northern Arc. Customer complaints go to Bazaar One
customer care.

## 18. Data protection

Bazaar One shares only the fields in Section 6.2.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 740, P1 ₹20,000 | Approved |
| 2 | Order cancelled before EMI 1 | Loan closed |
| 3 | Score 650, P1 ₹20,000 | Rejected |

Go-live before the year-end sale on 20-Dec-2026.

## 20. Suspension and offboarding

Either party can stop new loans with 7 days' notice; existing loans continue.
