# PRD – Northern Arc Spec Agent (Requirements Validation Assistant)

Nov 27, 2026 · Achalla Rama Krishna

Source document: [PRD in Claude Docs](https://claude.ai/artifact/2vMYP78TkKYJ1fyuEBLxke). Related: the prototype and the manual review exercise in [`tools/spec-agent/`](../../tools/spec-agent/).

## 1. Summary and problem

The Spec Agent checks every partner-onboarding BRD against what Northern Arc already runs and knows. It raises the missing answers as tracked questions, and produces one approved, versioned partner spec before any build starts. It serves Northern Arc's two focus businesses: direct onboarding (DO) and convenience finance (CF).

**Problem.** Requirement gaps are found late, during build, testing or production. That makes partner onboarding take 4–5 weeks and lets regressions reach live partners.

**Evidence from discovery (October–November 2026)**

| Finding | Source |
| --- | --- |
| The BRD arrives as a first draft and changes 2–3 days later; Jira carries only a few lines | Vignesh session, 05-10-2026 |
| Developers copy the closest partner's setup and discover differences in testing | Vignesh session |
| Credit rules are hand-coded in a Python file per partner, often duplicated | Vignesh session |
| A partner's data format changed in production and broke validation | Vignesh and Priyanka sessions |
| An SMS failure, and a confirmation-email failure (Juspay), blocked loans whose core checks had passed | Priyanka session, 24-11-2026 |
| An untested feature reached a production build and was rolled back | Priyanka session |
| No single release owner or written go/no-go criteria | Priyanka session |
| Support knowledge does not reach requirements or release decisions | Priyanka session |
| About 30 BRDs have gone through the flow; gating between stages is weak | Whiteboard session, 23-11-2026 |

**Solution in one line.** A set of AI agents, working inside Jira, checks each BRD for completeness, compliance, rule conflicts, API mismatches and known failure cases. The findings become questions with owners, and sign-off produces the spec that later drives configuration and regression tests.

## 2. Goals, non-goals and success metrics

The product succeeds if gaps are caught before build, onboarding lead time falls below 4 weeks, and every approved spec has its owners' sign-off.

**Goals**

1. Catch requirement gaps before build starts, for DO and CF partners.
2. Make the difference between a new partner and existing ones explicit, so teams reuse instead of copy.
3. Turn every gap into a tracked question with an owner, in Jira.
4. Produce one versioned, signed-off partner spec per onboarding.
5. Feed acceptance test cases into the regression suite (the link to release confidence).

**Non-goals (this product does not)**

- Write or deploy code or configuration (that is v2, level C).
- Make credit decisions or replace the risk team's judgement.
- Replace the BRD author; it questions and structures, it does not invent requirements.
- Manage releases or production incidents directly.

**Success metrics** (baselines to be confirmed from Jira during discovery)

| Metric | Baseline | Pilot target | v1 target |
| --- | --- | --- | --- |
| Partner onboarding lead time | 4–5 weeks | — | Under 4 weeks |
| Catch rate on past BRDs (known issues raised up front) | Not measured | 60% | 75% |
| Useful questions (kept by a BA) | Not measured | 70% | 85% |
| Questions raised after build starts, per partner | To measure | −30% | −50% |
| Defects traced to requirements, per partner | To measure | −20% | −40% |
| Time from BRD upload to report | Days (manual) | Under 10 min | Under 5 min |
| Specs approved with all three sign-offs | 0% | 100% of pilot BRDs | 100% |

## 3. Users and personas

| Persona | Who (examples) | Job to be done | Main interface |
| --- | --- | --- | --- |
| Business owner / BRD author | Northern Arc business team | Write a complete BRD and answer questions fast | Jira, review screen |
| Risk analyst | Risk team | Confirm credit rules and their test cases | Review screen (rules tab) |
| Tech lead | Vignesh (DO), Mukesh V (CF) | Confirm feasibility and reuse; decide build is ready | Jira, review screen |
| Developer | nPOS engineers | Find answers without chasing people | Teams/Slack bot (v1), spec |
| QA / tester | Internal QA | Get test cases from the spec | Review screen (test cases), export |
| Delivery / release lead | Jim (CF), Saishankar (DO) | See readiness before committing a release | Jira dashboard |
| Support lead | Priyanka | Feed incident lessons into requirements | Lessons library (admin) |
| Platform admin | Northern Arc engineering | Maintain checklists, partner context, users | Admin screen |

## 4. Scope by release

The MVP proves the agents on past and live BRDs; v1 makes it the standard path for every onboarding; v2 lets the approved spec drive build and test.

| Capability | MVP pilot (6–8 weeks) | v1 (3 months) | v2 (level C, 6 months) |
| --- | --- | --- | --- |
| BRD intake from Jira (.docx, .pdf, .md) | Yes, polling | Yes, webhook | Yes |
| Completeness check (DO and CF checklists) | Yes | Yes | Yes |
| Compliance check (RBI digital lending, DPDP) | Yes | Yes | Yes |
| Difference from closest partner | Yes | Yes, using live nPOS settings | Yes |
| Rules check (conflicts, ranges, risk test cases) | Yes | Yes, plus shared rule library | Yes |
| API contract check | Field level | Full OpenAPI comparison | Contract tests generated |
| Failure-case questions from incident lessons | Yes | Yes, lessons from incident Jira | Yes |
| Acceptance test cases | Yes | Yes, exported to test tool | Added to regression suite |
| Questions as Jira subtasks | Yes | Yes, with due dates and reminders | Yes |
| Review screen with sign-off | Basic | Full, with SSO and audit trail | Yes |
| Versioned partner spec | YAML file | Spec store with diff view | Drives configuration |
| Developer Q&A bot (Teams/Slack) | No | Yes | Yes |
| Bulk upload (DA) template check | No | Yes | Yes |
| Readiness dashboard | No | Yes | Yes |
| Generate partner configuration | No | No | Yes |
| Backtest and accuracy reports | Yes | Yes, every prompt change | Yes |

## 5. User journey

A BRD becomes an approved spec in eight steps; the first four take minutes, the rest depend on how fast owners answer.

1. **Create.** The business owner creates a BRD item in Jira (project `PONB`), labels it `do` or `cf`, attaches the BRD and moves it to **Agent review**.
2. **Review.** Within 5 minutes the agents read the BRD, extract the partner profile, and run every check against the lending context.
3. **Report.** The agents post a summary comment on the item: closest partner, similarity, new stages and rules, number of open questions.
4. **Questions.** Each gap becomes a subtask assigned to its owner: business, risk or tech, by question type. The item moves to **Questions open**.
5. **Answer.** Owners answer in the subtask and update the BRD. Re-attaching the BRD and moving the item back to Agent review re-runs only the changed checks and closes answered questions.
6. **Review screen.** Business, risk and tech review the findings, the extracted rules, the API mapping and the generated test cases on the review screen.
7. **Sign-off.** Each role signs off its part. The item can move to **Ready for build** only when all questions are closed and all three have signed.
8. **Spec saved.** The approved spec is saved as a new version, linked to the Jira item, and its test cases are exported for QA. Developers use the bot (v1) to ask questions answered from the spec.

**Statuses:** Draft → Agent review → Questions open → Ready for sign-off → Ready for build.

## 6. Functional requirements

Requirements are numbered by module. Priority: **M** = must have for the MVP, **S** = should have (v1), **C** = could have (v2).

**6.1 BRD intake (INT)**

| ID | Requirement | Priority |
| --- | --- | --- |
| INT-01 | Detect Jira items in project PONB that move to "Agent review" (polling every 2 min in MVP; webhook in v1) | M |
| INT-02 | Read the latest BRD attachment in .docx, .pdf, .md or .txt, including tables in .docx | M |
| INT-03 | Read the business type from the item label (`do` or `cf`); ask if missing | M |
| INT-04 | Mask personal data (PAN, Aadhaar, mobile, account numbers, names) before sending text to the AI model | M |
| INT-05 | Reject unreadable or empty files with a clear Jira comment | M |
| INT-06 | Accept BRDs linked from SharePoint, not only attached | S |
| INT-07 | Keep a hash of each BRD version; on re-run, show what changed since the last version | S |

**6.2 Partner profile extraction (EXT)**

| ID | Requirement | Priority |
| --- | --- | --- |
| EXT-01 | Extract partner name, business, stages, credit rules (field, operator, value), API fields, KYC and disbursement into a fixed schema | M |
| EXT-02 | Map partner field names to standard names (for example salary → monthly_income); keep unknown names as they are | M |
| EXT-03 | Store a source quote from the BRD for every extracted rule | M |
| EXT-04 | Leave a value empty when the BRD does not state it; never invent values | M |

**6.3 Completeness check (CMP)**

| ID | Requirement | Priority |
| --- | --- | --- |
| CMP-01 | Check the BRD against the DO or CF checklist; mark each item covered, partial or missing, with evidence | M |
| CMP-02 | For partial or missing items, raise one clear question for the item's owner role | M |
| CMP-03 | Admins can add, edit and retire checklist items without code changes | S |
| CMP-04 | Checklist items carry an owner role (business, risk, tech) used to assign questions | S |

**6.4 Compliance check (COM)**

| ID | Requirement | Priority |
| --- | --- | --- |
| COM-01 | Check the BRD against a compliance checklist: KFS, consent, cooling-off, grievance officer, loss-guarantee limits, DPDP data use | M |
| COM-02 | Compliance questions are assigned to the compliance owner and cannot be closed by tech | S |

**6.5 Difference from closest partner (DIF)**

| ID | Requirement | Priority |
| --- | --- | --- |
| DIF-01 | Compare the extracted profile with every live partner of the same business; show the closest and a similarity score | M |
| DIF-02 | List new stages, missing stages, new or changed rules, and new API fields | M |
| DIF-03 | Read live partner settings directly from the nPOS database (read-only) instead of files | S |
| DIF-04 | Suggest reusable rules from the shared rule library | S |

**6.6 Rules check (RUL)** — fixed logic, no AI judgement

| ID | Requirement | Priority |
| --- | --- | --- |
| RUL-01 | Detect rules that cannot all pass for the same field (for example income ≥ 25,000 and ≤ 20,000) | M |
| RUL-02 | Detect duplicate rules | M |
| RUL-03 | Run the risk team's test cases (Excel/CSV) against the extracted rules and flag mismatches | M |
| RUL-04 | Flag fields used in rules that are not in the API fields | S |
| RUL-05 | Detect uncovered ranges for banded rules (for example score bands with a gap) | S |

**6.7 API contract check (API)**

| ID | Requirement | Priority |
| --- | --- | --- |
| API-01 | List required standard fields the partner does not send, and partner fields not in the standard contract | M |
| API-02 | Compare a partner's sample payload or OpenAPI file with the standard contract, including types and formats | S |
| API-03 | Generate contract tests from the agreed mapping | C |

**6.8 Failure cases (FAI)**

| ID | Requirement | Priority |
| --- | --- | --- |
| FAI-01 | Check the BRD against the lessons library (for example SMS or email failure blocking loans) and raise unanswered ones | M |
| FAI-02 | Support lead can add lessons from incidents and RCAs | S |
| FAI-03 | Suggest new lessons automatically from the incident Jira project | C |

**6.9 Test cases (TST)**

| ID | Requirement | Priority |
| --- | --- | --- |
| TST-01 | Generate Given/When/Then cases: happy path, each rule at its boundary, stage failure or timeout, bad input | M |
| TST-02 | Export test cases as CSV or to the team's test management tool | S |
| TST-03 | Add approved cases to the per-partner regression suite | C |

**6.10 Questions and Jira write-back (QUE)**

| ID | Requirement | Priority |
| --- | --- | --- |
| QUE-01 | Post a summary comment on the Jira item | M |
| QUE-02 | Create one subtask per question, tagged with its source (checklist ID, rule, API, lesson) | M |
| QUE-03 | Move the item to "Questions open" when questions exist | M |
| QUE-04 | Assign each subtask to the owner role's named person and set a due date | S |
| QUE-05 | On re-run, close questions that the updated BRD now answers, with evidence | S |
| QUE-06 | Do not create duplicate questions across runs | M |

**6.11 Review screen and sign-off (REV)**

| ID | Requirement | Priority |
| --- | --- | --- |
| REV-01 | Show per BRD: open questions, completeness, compliance, difference, rules, API mapping, failure cases, test cases, extracted profile | M |
| REV-02 | Record sign-off by business owner, risk and tech lead | M |
| REV-03 | Block sign-off while questions are open | M |
| REV-04 | Users log in with Northern Arc single sign-on; sign-off is tied to the logged-in user | S |
| REV-05 | Reviewers can correct an extracted rule or mapping; the correction is logged | S |

**6.12 Partner spec (SPC)**

| ID | Requirement | Priority |
| --- | --- | --- |
| SPC-01 | Save the approved spec as a versioned file linked to the Jira item | M |
| SPC-02 | Show the difference between spec versions | S |
| SPC-03 | Generate nPOS configuration from the approved spec | C |

**6.13 Developer Q&A bot (BOT)** — v1

| ID | Requirement | Priority |
| --- | --- | --- |
| BOT-01 | Answer questions about a partner from its approved spec, with the source section | S |
| BOT-02 | Send questions it cannot answer to the owner as a new subtask, and write the answer back to the spec | S |

**6.14 Administration and context (ADM)**

| ID | Requirement | Priority |
| --- | --- | --- |
| ADM-01 | Manage checklists, lessons, standard fields and partner context as versioned files in the MVP | M |
| ADM-02 | Admin screen to edit these without code changes | S |
| ADM-03 | Role-based access: admin, reviewer, viewer | S |

**6.15 Evaluation and reporting (EVL)**

| ID | Requirement | Priority |
| --- | --- | --- |
| EVL-01 | Run the agents on a fixed set of past BRDs with known issues and produce a scoring sheet | M |
| EVL-02 | Re-run the evaluation automatically after every prompt or checklist change and block changes that lower the catch rate | S |
| EVL-03 | Dashboard: BRDs in each status, open questions by owner, time to ready, catch rate | S |

## 7. Data model

Seven records carry the product; the partner spec is the one other teams depend on.

| Record | Key fields | Stored in |
| --- | --- | --- |
| BRD version | jira_key, file name, hash, uploaded_by, uploaded_at, masked text | Object store |
| Review run | run_id, jira_key, brd_hash, business, started_at, model and prompt versions, status | Database |
| Finding | run_id, agent, item_id, status, evidence quote, severity | Database |
| Question | question_id, jira_subtask_key, source (agent + item), owner_role, assignee, status, answer, closed_by_run | Database + Jira |
| Partner spec | partner, business, version, stages, rules (with source quotes), api_mapping, kyc, disbursement, test_cases, sign-offs | Spec store (Git or database), linked to Jira |
| Sign-off | spec_version, role, user (SSO id), timestamp, comment | Database (append-only) |
| Lending context item | type (checklist, lesson, standard field, partner setup), id, version, owner, effective_from | Git repository (MVP), admin screen (v1) |

**Partner spec shape (abridged)**

```yaml
partner: SampleLend
business: do
version: 3
source_brd: {jira_key: PONB-12, hash: 9f2c...}
stages: [initiate, pan_validation, bureau_check, bre, offer, esign, mandate, disbursement]
rules:
  - {field: bureau_score, operator: ">=", value: 680, source: "Bureau score must be at least 680"}
  - {field: monthly_income, operator: ">=", value: 25000, source: "Monthly income at least 25,000"}
api_mapping:
  full_name: name
  salary: monthly_income
kyc: Partner-completed KYC, CKYC number passed
disbursement: Northern Arc to customer account after penny drop
volumes: {daily: 800, peak_per_minute: 5, request_limit_per_minute: 300}
failure_handling: {sms_failure: continue_and_retry, email_failure: continue_and_retry}
test_cases: [TC-01, TC-02, ...]
signoff:
  business_owner: {user: ..., at: ...}
  risk: {user: ..., at: ...}
  tech_lead: {user: ..., at: ...}
```

## 8. Non-functional requirements

The product handles lending requirements and partner data, so security, privacy and auditability come before speed.

| ID | Area | Requirement |
| --- | --- | --- |
| NFR-01 | Data residency | All data, including AI processing, stays in services approved by Northern Arc and compliant with Indian regulation; preference for India-region hosting |
| NFR-02 | Privacy (DPDP Act) | Personal data is masked before any AI call; BRDs and reports keep no customer data beyond what the BRD needs |
| NFR-03 | AI provider terms | The AI provider does not train on Northern Arc data and does not retain prompts beyond the agreed period |
| NFR-04 | Access | Single sign-on; roles admin, reviewer, viewer; Jira service account limited to project PONB |
| NFR-05 | Secrets | Tokens and keys in a secrets manager; never in code or logs |
| NFR-06 | Audit | Every run, finding, question change, correction and sign-off is logged, append-only, kept for at least 8 years or as Northern Arc's policy requires |
| NFR-07 | Traceability | Every finding links to a BRD quote, checklist item, lesson or rule; every spec field links to its source |
| NFR-08 | Performance | Report in under 10 minutes (MVP) and under 5 minutes (v1) for a BRD of up to 40 pages |
| NFR-09 | Availability | Business hours, 99% (MVP); 99.5% (v1). Failure of the agent service never blocks Jira |
| NFR-10 | Resilience | Failed runs retry 3 times, then post a Jira comment and alert the admin |
| NFR-11 | Determinism | Rule, contract and difference checks are plain code and give the same result for the same input |
| NFR-12 | Versioning | Model name, prompt version and context version are recorded on every run |
| NFR-13 | Cost | AI cost under ₹500 per BRD review on average; monthly budget alert |
| NFR-14 | Usability | A business owner can act on the report without training; every question is one sentence with its reason |
| NFR-15 | Maintainability | Checklists and lessons change without code changes; prompts are in version control |

## 9. Architecture and integrations

People work in Jira, a review screen and (v1) a chat bot. All three talk to one agent service in Northern Arc's cloud, which reads the lending context and writes the approved spec.

**Components**

| Component | Responsibility | MVP technology | v1 technology |
| --- | --- | --- | --- |
| Jira integration | Detect BRDs, write comments, subtasks, transitions | Python poller, Jira REST API v3 | Jira webhook to the agent service |
| Agent service | Run agents, collect questions, save runs | Python; plain orchestration | Python with Claude Agent SDK or LangGraph, run as a container |
| AI model | Extraction, checklist review, failure cases, test cases | Enterprise AI API | Northern Arc's approved provider (for example via their cloud) |
| Fixed-logic tools | Rule conflicts, risk tests, contract and partner comparison | Python modules | Same, plus `oasdiff` for OpenAPI |
| Lending context | Checklists, lessons, standard fields, partner setups, past BRDs | YAML/JSON in Git | Git plus read-only nPOS database views, search index over BRDs and RCAs |
| Review screen | Findings, corrections, sign-off | Streamlit | Web app with SSO (for example React + API) |
| Spec store | Versioned approved specs | YAML in Git | Database with diff view, linked to Jira |
| Chat bot | Developer Q&A from the spec | — | Microsoft Teams or Slack app |
| Observability | Logs, run history, cost, evaluation scores | Log files | Northern Arc's logging stack (Elasticsearch) and dashboards |

**Integrations**

| System | Direction | Purpose | Access needed |
| --- | --- | --- | --- |
| Jira (PONB project) | Read and write | BRD intake, questions, status | Service account limited to PONB |
| Jira (incident project) | Read | Lessons from incidents and RCAs | Read-only |
| SharePoint | Read | Past BRDs, release documents | Read-only on named folders |
| nPOS database | Read | Live partner stages, rules, fields | Read-only views, no customer tables |
| Teams or Slack | Read and write | Developer Q&A (v1) | Bot registration |
| Single sign-on | Read | Login and sign-off identity | App registration |

**Architecture picture**

![Spec agent architecture: Jira, review screen and bot over the agent service, lending context and approved spec](images/northern-arc-spec-agent-architecture.png)

## 10. AI behaviour, guardrails and evaluation

The AI proposes and people decide. Anything that must be exact is checked by plain code.

**What the AI does and does not do**

| AI does | AI does not |
| --- | --- |
| Extract the partner profile from the BRD into a fixed schema | Decide whether a credit rule is right |
| Judge whether a checklist item or lesson is covered, with a quote | Check rule conflicts or run test cases (plain code does) |
| Phrase clear questions for owners | Close questions or sign off |
| Draft acceptance test cases | Change Jira status to Ready for build |
| Answer developer questions from the approved spec (v1) | Answer from anything other than the approved spec and context |

**Guardrails**

1. **Evidence required:** every finding carries a BRD quote or a context reference; findings without evidence are dropped.
2. **Fixed output schema:** every AI reply is validated against its JSON schema; invalid replies are retried once, then logged as failed.
3. **No invention:** prompts instruct the model to leave unknown values empty; extraction is spot-checked against source quotes.
4. **Masking:** personal data is masked before every AI call (NFR-02).
5. **Human gate:** the move to Ready for build needs all questions closed and three human sign-offs.
6. **Versioning:** model, prompt and context versions are recorded on every run (NFR-12).
7. **Change control:** prompt and checklist changes go through review and must not lower the evaluation scores (EVL-02).

**Evaluation**

- A fixed test set of 10–15 past BRDs with known issues (masked), covering DO and CF.
- Scores: catch rate, useful-question rate, false alarms per BRD, extraction accuracy (rules and fields matched against a hand-made answer key).
- Run before the pilot, after every change, and monthly against new BRDs.
- Scoring of "caught" and "useful" is done by someone who did not write the prompts.

## 11. Release plan and team

The MVP pilot runs about 8 weeks from access being granted; v1 follows in about 3 months, v2 in about 6.

| Phase | Weeks | Outcome | Exit gate |
| --- | --- | --- | --- |
| 0. Discovery and access | 1–2 | Jira, SharePoint, incident data access; 10–15 past BRDs collected; checklists drafted with business and risk | Access granted, test set agreed |
| 1. Build MVP agents | 3–5 | Agents, fixed-logic tools, lending context, local runs | Catch rate ≥ 60% on the test set |
| 2. Jira and review screen | 5–6 | Poller, subtasks, review screen, sign-off | End-to-end run on a test project |
| 3. Pilot | 7–8 | Run alongside 2 live onboardings (1 DO, 1 CF) without changing their process | Owners rate ≥ 70% of questions useful |
| 4. Decision | 8 | Pilot results to Chandu; go/no-go for v1 | Signed-off decision |
| v1 | +3 months | Webhook, SSO screen, bot, nPOS settings, dashboard, standard path for all onboardings | Lead time under 4 weeks on new partners |
| v2 | +6 months | Spec drives configuration and regression tests | Agreed with Northern Arc after v1 |

**Team (MVP)**

| Role | Who | Time |
| --- | --- | --- |
| Product owner | Achalla (CodeWalnut) with a Northern Arc counterpart | Part-time |
| AI/backend engineer | CodeWalnut | Full-time |
| Business analyst (checklists, scoring) | Dhaval (CodeWalnut) | Part-time |
| Northern Arc DO lead | Vignesh | 2 hours a week |
| Northern Arc CF lead | Jim / Mukesh V | 2 hours a week |
| Risk team contact | To be named | Test cases and rule review |
| Support lead | Priyanka | Lessons from incidents |
| Sponsor | Chandu | Access, decisions |

## 12. Risks, dependencies, assumptions and open questions

**Risks**

| Risk | Impact | Likelihood | Mitigation |
| --- | --- | --- | --- |
| Access to Jira, SharePoint or data is slow | Pilot slips | High | Start on synthetic and masked samples; escalate through Chandu |
| Too many or vague questions; users ignore them | Low adoption | Medium | Tune checklists with business; useful-question target; cap questions per run |
| AI extracts a rule wrongly | Wrong spec | Medium | Source quote per rule; risk sign-off; fixed-logic tests |
| Customer data reaches the AI provider | Compliance breach | Low | Masking (INT-04), approved provider, no-retention terms |
| BRD formats vary widely | Poor extraction | Medium | Suggest a light BRD template; support tables in .docx |
| Seen as extra work by business | Low adoption | Medium | Works inside Jira; fewer late questions; show time saved |
| Knowledge held by few people (Vignesh, Sai) | Slow context building | High | Capture context in files early; short weekly sessions |

**Dependencies:** read-only access to Jira (PONB and incident projects), SharePoint BRDs, nPOS partner settings; an approved AI provider; named owners for business, risk and tech sign-off.

**Assumptions:** BRDs exist in a readable digital form; Northern Arc uses Jira Cloud; the risk team can supply test cases in Excel; past BRDs can be masked for evaluation.

**Open questions**

- [ ] Jira Cloud or Data Center? Confluence, or only SharePoint?
- [ ] Which AI provider and cloud are approved for this use?
- [ ] Teams or Slack for the bot?
- [ ] Who owns checklists and lessons after handover?
- [ ] Does "DA" bulk upload follow the same BRD process?
- [ ] Should the CF checklist differ for Juspay/Flipkart versus future convenience finance channels?

## 13. Acceptance criteria for the MVP pilot

The pilot is accepted when all of these hold.

- [ ] A BRD attached to a PONB item in Agent review produces a Jira comment and question subtasks within 10 minutes.
- [ ] Personal data in the BRD is masked in every AI call (checked by log review).
- [ ] Rule conflicts and risk test-case mismatches are detected on the sample BRD with no false negatives.
- [ ] Missing required API fields and unknown fields are listed correctly on the sample BRD.
- [ ] Re-running an unchanged BRD creates no duplicate questions.
- [ ] Catch rate is at least 60% on the agreed past-BRD test set, scored by someone other than the prompt author.
- [ ] At least 70% of questions are rated useful by the owners in the two pilot onboardings.
- [ ] The review screen shows all findings and records three sign-offs; Ready for build is blocked while questions are open.
- [ ] The approved spec is saved, versioned and linked to the Jira item.
- [ ] Every run records model, prompt and context versions.

## Glossary

| Term | Meaning |
| --- | --- |
| BRD | Business requirements document for a partner onboarding |
| DO | Direct onboarding: customer routed straight to Northern Arc by a partner app (FatakPay, EarlySalary, Kissht, Kirana) |
| CF | Convenience finance: customer chooses a lender in a shopping or payment journey (Flipkart through Juspay) |
| BRE | Business rules engine: the credit rules a loan must pass |
| DA | Bulk loan files (likely direct assignment), 1,000–10,000 loans per file |
| KFS | Key facts statement shown to the borrower before the loan |
| FLDG / DLG | First-loss / default loss guarantee given by the partner |
| DPDP Act | Digital Personal Data Protection Act, 2023 |
| Lending context | Checklists, lessons, standard fields and partner setups the agents check against |
| Partner spec | The approved, versioned, structured description of a partner's onboarding |
