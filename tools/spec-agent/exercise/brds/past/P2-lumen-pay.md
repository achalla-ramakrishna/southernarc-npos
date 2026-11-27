# BRD: Lumen Pay – checkout EMI (convenience finance)

Version 1 · Business team · 02-Jul-2026

## Overview
Lumen Pay is a payment aggregator. At checkout, shoppers see EMI offers from several lenders,
including Northern Arc. If the shopper picks Northern Arc, Lumen Pay calls our APIs.

## Journey
Initiate → Live KYC (Aadhaar OKYC) → Bureau check → BRE → Offer → eSign → Disbursement to merchant

## Credit rules
- Bureau score 680 or more
- Age 21 to 60
- Loan amount up to 1,00,000

## API
Fields: loan_id, order_id, merchant_id, pan, name, dob, mobile, loan_amount, tenure_months

## Speed
Lumen Pay polls the status API every 2 seconds.

## Communication
A confirmation email with the loan agreement is sent to the customer before the loan is booked.

## Disbursement
Amount is settled to the merchant's settlement account the next working day.

## Test cases
1. Score 720, amount 40,000 → approved.
