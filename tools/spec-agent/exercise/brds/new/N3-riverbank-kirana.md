# BRD: Riverbank Kirana Credit – working capital for kirana stores (direct onboarding, bulk)

Version 2 · Business team · 26-Nov-2026 · Status: final

## 1. Overview
Riverbank is a distributor platform for kirana (grocery) stores. It offers short working-capital
loans to store owners for buying stock. Loans are disbursed by Riverbank to the distributor and sent
to Northern Arc in a daily file to be taken onto Northern Arc's books.

## 2. Product
Working-capital loan, ₹20,000 to ₹3,00,000, tenure 30 to 90 days, bullet repayment.

## 3. Journey
Riverbank originates and disburses. Northern Arc receives a daily Excel file (CSV allowed), checks
each loan against its rules, and books the loans it accepts.

## 4. Credit rules
- Bureau score of the store owner at least 680.
- Monthly income at least ₹30,000.
- Store vintage at least 12 months.
- GST registration mandatory for loans above ₹1,00,000.

## 5. File format
Columns: loan_id, store_id, owner_name, pan, mobile, loan_amount, tenure_days, disbursed_on,
store_vintage_months, gstin. About 1,000 to 10,000 rows per file, one file a day by 10 am.

## 6. KYC
Store owners are KYC'd by Riverbank; CKYC number is not available for all owners.

## 7. Money
Loss guarantee as per the agreement. Riverbank collects repayments and remits weekly.

## 8. Volumes
1,000 to 10,000 loans a day.

## 9. Test cases
1. Score 700, vintage 24 months, amount 50,000 → accepted.
2. Amount 1,50,000 without GSTIN → rejected.
