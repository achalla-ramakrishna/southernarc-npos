# The agents: scope, method and how they explain a gap

Nine agents review each BRD. Four use the AI model for judgement; five are plain code, so their
results are exact and repeatable. Every finding, from any agent, carries the same fields:

| Field | Meaning |
| --- | --- |
| `aid` | Finding number in the report (A01, A02, ...), sorted by severity |
| `agent` | Which agent raised it |
| `check` | The rule it applied: a checklist item (GEN-05, DO-01, CF-04, COMP-01), a lesson (L-02), or an agent check (RUL-01, API-01, CON-06, DIF-02, EXT) |
| `severity` | high, medium or low (from the checklist item, or fixed per agent check) |
| `owner` | Who must answer: business, risk, tech or compliance |
| `finding` | What is wrong, in one line |
| `evidence` | The exact BRD text used, or empty if nothing relevant was found |
| `how_identified` | How the agent reached the finding: what it looked for, where, and what was missing or conflicting |
| `question` | The question to send to the owner |

Before any AI call, personal data (PAN, Aadhaar, mobile, account numbers, email) is masked.

---

## 1. Extraction agent (AI) — check `EXT`

**Purpose.** Turn the BRD into a structured partner profile the other agents can check.

**In scope.** Partner name, business (DO/CF), stages in order, credit rules as field/operator/value
with a source quote, fields the partner sends (mapped to standard names where the meaning is clearly
the same), KYC and disbursement. Statements that cannot be turned into one exact rule or value.

**Out of scope.** Judging whether a rule is right; filling in values the BRD does not state.

**Method.** One AI call with a fixed output schema and the list of standard stage and field names.

**How it explains a gap.** Each ambiguity carries the exact BRD quote and why it cannot be read one
way (for example "applies only to thin-file customers but the 720 minimum has no exception").

**Example.** `EXT · medium · business` — "Thin-file customers with a bureau score below 700 are
allowed up to ₹50,000" contradicts the 720 minimum; 700–719 is undefined.

## 2. Completeness agent (AI) — checks `GEN-01..29` plus `DO-01..05` or `CF-01..07`

**Purpose.** Check that the BRD answers everything a partner onboarding needs, for its business.

**In scope.** The 29 common items in `context/checklists/common.yaml` (partner profile, product and
pricing, fees, journey, API, webhooks, credentials, KYC, dedupe, account validation, credit rules,
refer and deviations, mandate, disbursement failure, collections, reconciliation, DLG, limits,
commercials, co-lending, reporting, offboarding, release, vendors, expiry), plus `do.yaml` (bulk files,
duplicates, pool criteria, business borrowers, disbursement target) or `cf.yaml` (decision time,
pre-approved limits, sale days, cancellations, partial refunds, subvention, merchant payout). Every item
names the use cases it comes from; see `brd-content-catalogue.md`.

**Out of scope.** Regulatory items (Compliance agent), and whether stated values are correct.

**Method.** For each item: find the relevant BRD sections, compare with `must_cover`, decide
covered / partial / missing.

**How it explains a gap.** Names the sections it checked, which parts of `must_cover` are present
and which are absent, and quotes the evidence.

**Example.** `GEN-04 · high · compliance` — partial. "Section 6 says 'KYC as per norms' but gives no
method, no owner and no evidence passed to Northern Arc."

## 3. Compliance agent (AI) — checks `COMP-01..07`

**Purpose.** Check borrower-protection and data-protection points that must be settled before build.

**In scope.** KFS (where shown, how accepted), explicit consents, cooling-off period, grievance
officer details, loss guarantee within regulatory limits, data collected, purpose and retention
(DPDP Act), LSP and DLA disclosure.

**Out of scope.** Legal opinion. It flags what is missing; compliance decides.

**Method.** Same as the Completeness agent, with `context/checklists/compliance.yaml`.

**How it explains a gap.** As above: sections checked, what is present, what is missing.

## 4. Failure-case agent (AI) — checks `L-01..06`

**Purpose.** Stop known production incidents from repeating, using the lessons library.

**In scope.** Each lesson in `context/lessons.yaml`: non-critical steps (SMS, email) blocking loans,
partner format changes, untested changes in releases, BRDs changing after the first cut, request
limits.

**Out of scope.** Incidents not yet recorded as lessons (add them to the library).

**Method.** For each lesson, look for BRD text that answers its question; answered only if clear.

**How it explains a gap.** What it looked for, where, and what is missing, applied to this partner.

**Example.** `L-02 · high · tech` — "Section 8 says the booking is confirmed once the email is sent.
This repeats the past incident where an email failure blocked booking."

## 5. Rules agent (plain code) — checks `RUL-01`, `RUL-02`, `RUL-03/<case>`

**Purpose.** Find credit rules that cannot work, and differences from the risk team's expectations.

**In scope.** `RUL-01` conflicts: for each field, the highest minimum is above the lowest maximum, so
no value can pass. `RUL-02` duplicates. `RUL-03` every risk test case (CSV in `exercise/risk_cases/`)
run through the extracted rules; a mismatch between expected and computed decision is a finding.

**Out of scope.** Rules the extraction missed (spot-check the profile), and rules on fields with no
numeric values.

**Method.** Deterministic Python: same input, same result.

**How it explains a gap.** States the comparison made ("highest required minimum 720 is above the
lowest allowed maximum 700") or the test case, the rules it failed, and the expected decision.

**Example.** `RUL-03/T3 · high · risk` — risk case T3 (score 710) expected reject; BRD rules give
approve.

## 6. API contract agent (plain code) — checks `API-01`, `RUL-04`

**Purpose.** Make sure the data the partner sends matches the standard contract and the rules.

**In scope.** `API-01` required standard fields the partner does not send, and partner fields not in
the standard contract. `RUL-04` fields used by rules that are neither sent by the partner nor fetched
by Northern Arc (bureau score, DPD, age from date of birth).

**Out of scope.** Types and formats inside a sample payload (v1: full OpenAPI comparison).

**Method.** Set comparison against `context/contracts/standard_fields.yaml`.

**How it explains a gap.** Names the two lists compared and the field present in one but not the other.

## 7. Program consistency agent (plain code) — checks `CON-01..10`

**Purpose.** Catch numbers in the BRD that contradict each other or break the business rules in the
use case specifications. These are the gaps people miss most, because each number looks fine on its own.

**In scope.**

| Check | What it compares | Business rule |
| --- | --- | --- |
| CON-01 | Every pricing-grid rate is inside the rate band | BR-01.02-01 |
| CON-02 | Every fee in the fee table is on the KFS; GST stated | BR-01.02-02 |
| CON-03 | Cooling-off days at least the minimum for the tenure | BR-01.02-03 |
| CON-04 | Merchant payout and subvention only on purchase-finance products | BR-01.02-04 |
| CON-05 | Amount min ≤ max; per-borrower limit ≤ program maximum | UC-01.02, UC-01.04 |
| CON-06 | DLG % within the cap; DLG in an allowed form | BR-01.04-01, -02 |
| CON-07 | Daily ≤ monthly ≤ overall limits | UC-01.04 |
| CON-08 | Temporary limit increases have an end date | BR-01.04-05 |
| CON-09 | Co-lending shares add to 100% and each is at least the minimum retention | BR-01.03-01 |
| CON-10 | Blended rate and each lender's role are on the KFS | BR-01.03-05 |

**Out of scope.** Values the BRD does not state (the Completeness agent asks for those).

**Method.** The Extraction agent pulls the program, DLG, limits and co-lending numbers into the
profile; this agent compares them. Central values (DLG cap, minimum retention, minimum cooling-off) are
in `context/regulatory.yaml` and must be confirmed with Northern Arc compliance.

**How it explains a gap.** Names the two values compared and the business rule.

**Example.** `CON-07 · high · risk` — "Daily cap ₹5 crore is above the monthly cap ₹4 crore.
Checked daily ≤ monthly ≤ overall."

## 8. Difference agent (plain code) — check `DIF-02`

**Purpose.** Show what is really new compared with partners already live, so teams reuse instead of copy.

**In scope.** Similarity with every live partner of the same business (`context/partners/`), the
closest one, stages missing or new, rules new or changed, new fields.

**Out of scope.** Deciding whether a difference is intended; it asks.

**Method.** Set overlap of stages, rules and fields; similarity = shared ÷ all.

**How it explains a gap.** Names the partners compared with their scores, the closest partner, and the
stage present in one and not the other.

**Example.** `DIF-02 · medium · tech` — stage `mandate` is in Orchid Wages (closest, 0.53) but not in
this BRD, although repayment is by e-NACH.

## 9. Test-case agent (AI) — no findings, produces test cases

**Purpose.** Draft acceptance test cases from the profile: happy path, each rule at its boundary,
each stage failing or timing out, bad or missing input. They appear at the end of the report for QA
to review.

---

## What the agents do not do

- Decide whether a credit rule is right (risk does), or close questions and sign off (people do).
- Use anything outside the BRD and the lending context in `context/`.
- See personal data: it is masked first.
