# Manual exercise: human review vs agent review of BRDs

Goal: review six partner-onboarding BRDs by hand, let the agents review the same BRDs, and compare.
We learn which gaps people catch, which the agents catch, how the agents explain each gap, and what
to change in the checklists, lessons and prompts before the pilot with Northern Arc.

All partners and BRDs here are **fictional**. They are modelled on the kinds of gaps and incidents
heard in discovery, not on any real partner's documents.

## What is in the kit

| Path | What it is |
| --- | --- |
| `brd-content-catalogue.md` | What a partner BRD must state, for each of the 84 use cases (UP-01 to UP-13) |
| `brd-template.md` | The 20-section BRD structure built from the catalogue, mapped to checklist items |
| `agents.md` | Each agent's scope, method, and how it explains a gap |
| `brds/past/` | 3 past BRDs (P1–P3) for partners now live. Something went wrong after go-live for each |
| `brds/new/` | 3 new BRDs (N1–N3) waiting for review |
| `brds/manifest.yaml` | Business (DO/CF) and risk test cases for each BRD |
| `risk_cases/` | The risk team's rule test cases for each BRD (CSV) |
| `manual_review/` | One form per BRD for your findings; `EXAMPLE.csv` shows how to fill it |
| `answer_key/` | Facilitator only: known post-go-live issues (past) and seeded gaps (new) |
| `../context/` | What the agents check against: checklists, lessons, standard fields, live partner setups |

| BRD | Business | Partner type |
| --- | --- | --- |
| P1 Orchid Wages | DO | Salary advance app |
| P2 Lumen Pay | CF | Payment aggregator, checkout EMI |
| P3 Northwind Credit | DO | Personal loans, API and bulk files |
| N1 Maple Finserv | DO | Personal loans |
| N2 Bazaar One | CF | Marketplace, checkout EMI |
| N3 Riverbank Kirana | DO | Working capital for kirana stores, bulk files |

## Roles

- **Facilitator** (one person): sets up, runs the agents, holds the answer key, runs the comparison.
- **Reviewers** (2–3 people, for example a BA, a tech lead and a QA): review BRDs by hand. They do
  not open `answer_key/` or the agent reports until they have submitted their forms.

## Step 1: Set up (facilitator, 15 minutes)

```bash
cd tools/spec-agent
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env        # put your AI API key in ANTHROPIC_API_KEY; Jira values are not needed here
```

Only synthetic data is used, so a personal API key is fine for this exercise.

## Step 2: Manual review (reviewers, about 45–60 minutes per BRD)

1. Read `brd-template.md` and skim `agents.md` (10 minutes, once).
2. For each BRD, open the BRD and its risk test cases. Note your start time. Use the catalogue as
   your checklist: a real BRD review covers all twenty sections, not only the credit rules.
3. Write each gap as one row in `manual_review/<id>.csv`:
   - `section`: where in the BRD (or "missing")
   - `finding`: what is wrong, one line
   - `question`: what you would ask the owner
   - `owner`: business, risk, tech or compliance
   - `severity`: high, medium or low
   - `check`: the checklist or check ID if you can tell (GEN-05, DO-01, CF-04, COMP-01, L-02,
     RUL-01, API-01, CON-06, DIF-02, EXT). Optional, but it makes the comparison exact.
4. Note how long each BRD took. Do the past BRDs as if they were new: you do not know what went wrong.

If several reviewers take part, give each a copy of the folder, or add a `reviewer` column and merge
the rows into one file per BRD.

## Step 3: Let the agents review (facilitator, about 5 minutes)

```bash
python run_exercise.py          # all six; or: python run_exercise.py N1-maple-finserv
```

For each BRD this writes `out/<id>.md`: the findings table, then for every finding **how it was
identified** (the check applied, the sections searched, the comparison made) and the BRD evidence,
followed by the extracted partner profile and generated test cases. `out/<id>.json` has the same data.

## Step 4: Compare (facilitator, 5 minutes)

```bash
python compare.py               # every BRD that has an agent report
```

`out/compare_<id>.md` shows:
- **Answer key coverage**: for each known issue or seeded gap, whether the human and the agent caught
  it, and by which finding. A match by check ID is exact; a match by word overlap must be checked by hand.
- **Catch rate**: human vs agent.
- Findings raised only by the agent, and only by the human.

## Step 5: Rate the agent's findings (reviewers, 10 minutes per BRD)

Open `exercise/feedback/<id>.csv` (created by `compare.py`). For each agent finding mark:
`correct (Y/N)`, `useful (Y/N)`, `severity right? (Y/N)`, and a comment. Read the
`how_identified` column: is the reasoning sound, and would you accept it from a colleague?

## Step 6: Debrief (all, 45 minutes)

Fill this table per BRD, then discuss.

| BRD | Human catch rate | Agent catch rate | Agent findings | Correct | Useful | Human minutes | Agent minutes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| P1 | | | | | | | |
| P2 | | | | | | | |
| P3 | | | | | | | |
| N1 | | | | | | | |
| N2 | | | | | | | |
| N3 | | | | | | | |

Questions for the debrief:

1. Which gaps did only people catch? Add them as checklist items or lessons.
2. Which agent findings were wrong or noise? Tighten the checklist wording or the prompt.
3. Was the "how identified" reasoning convincing? Where was it vague?
4. Were severities and owners right?
5. What would change in the BRD template?

Record the changes, re-run `run_exercise.py` and `compare.py`, and check that the catch rate rises
without more wrong findings.
