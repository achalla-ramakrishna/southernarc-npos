# BRD: Northwind Credit – personal loans with bulk upload (direct onboarding)

Version 3 · Business team · 20-Aug-2026 · Status: final

## Overview
Northwind Credit is a lending app. Personal loans are originated in the Northwind app. Northwind
will also send loans in bulk files.

## Journey (API loans)
Initiate → PAN validation → Bureau check → BRE → Offer → eSign → Mandate → Disbursement

## Credit rules
- Bureau score 700+
- Age 23–60
- Monthly income ≥ 20,000
- No days past due in the last 12 months

## API
loan_id, pan, name, dob, mobile, monthly_income, loan_amount, tenure_months, bank_account, ifsc, ckyc_number

## Bulk upload
Northwind will upload an Excel file of loans every day, about 2,000 loans per file. Same columns as the API.

## Volumes
About 1,500 API loans a day.

## KYC
Done by Northwind; CKYC number passed.

## Money
Northwind provides a loss guarantee. Collections are done by Northwind and remitted to Northern Arc.

## Test cases
1. Score 750, age 30, income 40,000, no DPD → approved.
2. Score 650 → rejected.
