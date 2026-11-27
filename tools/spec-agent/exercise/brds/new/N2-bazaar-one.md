# BRD: Bazaar One – checkout EMI (convenience finance)

Version 1 · Business team · 25-Nov-2026

## 1. Overview
Bazaar One is an online marketplace. At checkout, shoppers choose from EMI offers by several lenders.
Northern Arc is one of them. The decision must be real-time.

## 2. Product
Checkout EMI, ₹3,000 to ₹75,000, tenure 3, 6 or 9 months. No-cost EMI is funded by the merchant.

## 3. Journey
Initiate → Live KYC (Aadhaar OKYC via vendor) → Bureau check → BRE → Offer → eSign → Disbursement to merchant

## 4. Credit rules
- Bureau score 700 or more; new-to-credit customers allowed up to ₹15,000.
- Age 21 to 60.
- Loan amount up to ₹75,000.

## 5. API
Fields: loan_id, order_id, merchant_id, pan, name, dob, mobile, loan_amount, tenure_months, cart_value.

## 6. Disclosures and consent
Bazaar One captures the customer's consent for the bureau check on its checkout page.

## 7. Cancellations and refunds
If the order is cancelled before the first EMI, the loan is closed and the full amount is refunded by
the merchant. Orders with split shipments are financed per shipment.

## 8. Communication
After eSign, an email with the loan agreement is sent; the booking is confirmed once the email is sent.

## 9. Volumes
Expected 3,000 loans a day; up to 10x on sale days.

## 10. Test cases
1. Score 740, amount 20,000 → approved.
2. Order cancelled before EMI 1 → loan closed.
