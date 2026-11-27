# BRD: Orchid Wages – salary advance (direct onboarding)

Version 2 · Business team · 12-Jun-2026 · Status: final

## Overview
Orchid Wages is an earned-wage app. Its users can request a salary advance. Customers apply in the
Orchid Wages app; Northern Arc decides and disburses. Orchid Wages collects repayment from salary.

## Journey
Initiate → PAN validation → Bureau check → BRE → Offer → eSign → Mandate → Disbursement

## Credit rules
- Bureau score at least 650
- Age between 21 and 55
- Monthly income at least 15,000

## API
Orchid Wages will call the standard initiate API with: loan_id, pan, name, dob, gender, mobile,
monthly_income, loan_amount, tenure_months, bank_account, ifsc, ckyc_number.

## KYC
Customers are KYC'd by Orchid Wages. CKYC number is passed.

## Disbursement
Northern Arc disburses to the customer's account after penny drop.

## Communication
Northern Arc sends an SMS with the loan details after sanction.

## Test cases
1. Score 700, age 30, income 30,000 → approved.
2. Score 600 → rejected.
