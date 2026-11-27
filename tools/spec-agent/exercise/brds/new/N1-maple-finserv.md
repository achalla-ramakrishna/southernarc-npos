# BRD: Maple Finserv – instant personal loan, co-lent with Harbour Bank (direct onboarding)

## 0. Document control

| Item | Value |
| --- | --- |
| Partner | Maple Finserv Private Limited (fictional) |
| Business | Direct onboarding (DO), partnership lending with co-lending |
| BRD version | 1.0 (first cut) |
| Status | Draft for internal review |
| Author | Partnerships team, Northern Arc |
| Reviewers | Risk, Technology, Compliance, Operations |
| Date | 24-Nov-2026 |
| Change log | First version |

## 1. Partner profile

**1.1 Legal details.** Maple Finserv Private Limited, a private limited company incorporated in 2021,
CIN U65999KA2021PTC000000, PAN AAACM0000A, GSTIN 29AAACM0000A1Z5. Registered office in Bengaluru.

**1.2 Regulatory status.** Maple is not RBI-regulated. It acts as a lending service provider (LSP)
through its Android and iOS app "Maple Money". Customer data is stored on Maple's cloud servers.

**1.3 Contacts.**

| Role | Contact |
| --- | --- |
| Business owner | Head of Lending Partnerships, partnerships@maplefinserv.example |
| Technical contact | Engineering Manager, tech@maplefinserv.example |
| Escalation | Chief Operating Officer |

**1.4 Due diligence.** Completed by the partnerships team on 10-Nov-2026. Risk rating: medium. Key
finding: information security assessment pending; mitigation agreed for completion before go-live.

**1.5 Agreement.** Partnership agreement effective 01-Dec-2026 for three years, auto-renewing, with a
90-day termination notice. Data-sharing and outsourcing clauses included. DLG clause included.

## 2. Business model and product program

**2.1 Scope.** Business model: partnership lending with co-lending (Section 3). Product: unsecured
personal loan for salaried individuals. Channel: API.

**2.2 Loan parameters.**

| Parameter | Value |
| --- | --- |
| Amount | ₹10,000 to ₹2,00,000 |
| Tenure | 3 to 24 months |
| Repayment frequency | Monthly EMI |
| Secured | No |

**2.3 Pricing.** Interest rate band 14% to 26% a year, fixed. Risk-grade pricing grid:

| Risk band | Bureau score | Rate (% a year) |
| --- | --- | --- |
| A | 780 and above | 14 |
| B | 740 to 779 | 18 |
| C | 720 to 739 | 28 |

Subvention: not applicable.

**2.4 Fees and charges.**

| Charge | Basis | Amount | GST |
| --- | --- | --- | --- |
| Processing fee | % of loan amount | 2.5% | Yes |
| Documentation charge | Flat | ₹499 | Yes |
| Late payment charge | Per missed EMI | ₹500 | Yes |
| Bounce charge | Per bounce | ₹450 | Yes |
| Foreclosure charge | % of principal outstanding | 3% after 6 months | Yes |

The KFS will show: processing fee, late payment charge, bounce charge, foreclosure charge, and the APR.

**2.5 Journey configuration.** KYC: CKYC where available (Section 9). Account Aggregator: not used.
E-sign: Aadhaar e-sign. E-stamp: as per state. Mandate: e-NACH. Disbursement: to the borrower's bank
account. Insurance: none.

**2.6 Documents.** No documents for loans up to ₹1,00,000. Above ₹1,00,000: last three salary slips,
uploaded by the borrower in the Maple app.

**2.7 Templates.** KFS and loan agreement in English and Hindi. Cooling-off period: 1 day.

## 3. Co-lending arrangement

Loans are co-lent by Northern Arc and Harbour Bank (fictional), joint origination in real time.

| Item | Value |
| --- | --- |
| Shares | Northern Arc 95%, Harbour Bank 5% |
| Rates | Northern Arc as per the pricing grid; Harbour Bank 11% on its share |
| Blended rate | Share-weighted |
| Fee sharing | Processing fee 100% to Northern Arc |
| Credit policy | Northern Arc policy applies to the full loan |
| Allocation limit | ₹100 crore total |
| Escrow | Harbour Bank escrow account (details to follow) |
| Apportionment | Pro rata by share |

The KFS will show Northern Arc as the lender and the Northern Arc rate.

## 4. Risk sharing, limits and commercials

**4.1 DLG.** Maple provides a default loss guarantee of 8% of the disbursed portfolio, by bank
guarantee, valid for the term of the agreement. Invocation when a loan is 90 days past due.

**4.2 Exposure limits.**

| Limit | Value |
| --- | --- |
| Overall partner limit | ₹150 crore |
| Daily disbursement cap | ₹5 crore |
| Monthly disbursement cap | ₹4 crore |
| Per borrower | ₹2,00,000 |
| Alerts | 80% and 90% of any limit |

**4.3 Commercials.** Maple earns a sourcing fee of 1% of the disbursed amount, settled monthly.

## 5. Customer journey

| # | Stage | Owner | How |
| --- | --- | --- | --- |
| 1 | Application and consent | Maple | Maple app |
| 2 | Initiate | Northern Arc | Initiate API |
| 3 | PAN validation | Northern Arc | Automatic |
| 4 | Bureau check | Northern Arc | Automatic |
| 5 | BRE | Northern Arc | Automatic |
| 6 | Offer and KFS | Maple shows, Northern Arc generates | Offer API |
| 7 | E-sign | Northern Arc | Aadhaar e-sign link |
| 8 | Disbursement | Northern Arc | IMPS to borrower |
| 9 | Mandate | Maple | e-NACH within 7 days after disbursement |

## 6. Integration

**6.1 Environments.** Sandbox and production. OAuth 2.0 client credentials. Maple's IP addresses will
be shared before UAT.

**6.2 Fields sent on Initiate.**

| Field | Format | Mandatory |
| --- | --- | --- |
| loan_id | String, Maple's application ID | Yes |
| applicant_name | String | Yes |
| pan | 10 characters | Yes |
| dob | DD-MM-YYYY | Yes |
| mobile | 10 digits | Yes |
| salary | Number, net monthly salary | Yes |
| loan_amount | Number | Yes |
| acc_no | String | Yes |
| ifsc | 11 characters | Yes |

A sample payload will be shared later.

**6.3 Status.** Maple will poll the status API every 5 seconds until a final status.

**6.4 Errors.** Standard error codes.

## 7. Bulk files

Not applicable.

## 8. Consent

Maple captures the borrower's consent for the bureau check and data sharing in its app.

## 9. KYC and verification

CKYC search on PAN; if found, the CKYC record is used. Otherwise KYC as per norms. Penny drop on the
disbursement account before disbursement. Dedupe on PAN against existing Northern Arc loans.

## 10. Credit policy

| # | Rule |
| --- | --- |
| R1 | Bureau score must be at least 720 |
| R2 | Thin-file customers with a bureau score below 700 are allowed for loans up to ₹50,000 |
| R3 | Age 21 to 58 years |
| R4 | Net monthly salary ₹25,000 and above |
| R5 | No write-off in the last 24 months |
| R6 | Maximum loan: 8 times net monthly salary |

Cases failing any rule are rejected. Rejection reasons are shared with Maple as free text. Risk test
cases are attached (risk_cases/N1-maple-finserv.csv).

## 11. Offer, KFS and documentation

One offer per application at the maximum eligible amount; the borrower may reduce the amount in the
Maple app. The KFS is shown in the Maple app before e-sign. Acceptance by OTP.

## 12. Disbursement and boarding

Northern Arc disburses by IMPS to the borrower's verified account and boards the loan in the LMS and in
Harbour Bank's core system.

## 13. After disbursement

The borrower can exit within the cooling-off period by repaying principal and interest.

## 14. Collections and reconciliation

Maple collects EMIs through e-NACH into its own nodal account and remits to Northern Arc weekly.
Harbour Bank's share is paid by Northern Arc. Reconciliation monthly.

## 15. Communication

Northern Arc sends an SMS with the loan details. Disbursement proceeds after the SMS delivery
confirmation is received.

## 16. Volumes, speed and limits

About 1,000 loans a day at launch, rising to 3,000 within six months.

## 17. Reporting and grievance

Northern Arc reports to all four bureaus monthly. Maple needs a daily MIS of applications and
disbursements.

## 18. Data protection

As per the agreement.

## 19. Test cases and go-live

| # | Case | Expected |
| --- | --- | --- |
| 1 | Score 760, age 30, salary ₹40,000, ₹1,00,000 | Approved, band B |
| 2 | Score 650, thin file, ₹40,000 | Approved |
| 3 | Score 690, ₹40,000 | Rejected |

UAT in December; go-live targeted for 15-Jan-2027.

## 20. Suspension and offboarding

As per the agreement.
