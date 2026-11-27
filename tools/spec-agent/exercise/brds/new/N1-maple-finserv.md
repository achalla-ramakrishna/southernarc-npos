# BRD: Maple Finserv – instant personal loan (direct onboarding)

Version 1 (first cut) · Business team · 24-Nov-2026

## 1. Overview
Maple Finserv is a lending app for salaried customers. Customers apply in the Maple app and are routed
to Northern Arc. Northern Arc decides, disburses and services the loan; Maple supports collections.

## 2. Product
Personal loan, ₹10,000 to ₹2,00,000, tenure 3 to 24 months.

## 3. Journey
Initiate → PAN validation → Bureau check → BRE → Offer → eSign → Disbursement

## 4. Credit rules
- Bureau score must be at least 720.
- Thin-file customers with a bureau score below 700 are allowed for loans up to ₹50,000.
- Age 21–58.
- Net monthly salary ₹25,000 and above.
- Customers with any write-off in the last 24 months are not allowed.

## 5. API
Maple will send: loan_id, applicant_name, pan, dob, mobile, salary, loan_amount, acc_no, ifsc.
A sample payload will be shared later.

## 6. KYC
KYC as per norms.

## 7. Disbursement and repayment
Northern Arc disburses to the customer's account. Repayment by e-NACH.

## 8. Money
Maple provides a 5% default loss guarantee. Monthly reconciliation.

## 9. Test cases
1. Score 760, age 30, salary 40,000 → approved.
2. Score 650, loan 40,000 → approved (thin file).
