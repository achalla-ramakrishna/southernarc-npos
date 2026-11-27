import glob, json
import yaml
from agents.llm import ask_json

EXTRACT = """You are the Extraction agent. Extract the partner setup described in this BRD.
Return: {"partner": str, "business": "do" or "cf",
"stages": [snake_case stage names, in order],
"rules": [{"field": str, "operator": ">=|>|<=|<|==|!=", "value": number or string, "source": "exact BRD quote"}],
"api_fields": [field names the partner sends],
"disbursement": str or null, "kyc": str or null,
"ambiguities": [{"text": "exact BRD quote", "why": "why it can be read more than one way or cannot be turned into a rule"}],
"program": {"product": str or null, "borrower_type": "individual" or "business" or null, "purchase_finance": true or false,
  "amount_min": number or null, "amount_max": number or null, "tenures_months": [numbers], "tenure_days": [numbers],
  "rate_min": number or null, "rate_max": number or null, "pricing_grid": [{"band": str, "rate": number}],
  "fees": [{"name": str, "basis": str, "amount": str, "gst": true or false or null}],
  "kfs_charges": [names of charges the BRD says appear on the KFS],
  "cooling_off_days": number or null, "disbursement_to": "borrower" or "merchant" or "partner" or null,
  "subvention": true or false or null, "mandate": str or null},
 "dlg": {"form": str or null, "percent": number or null, "invocation_dpd": number or null},
 "limits": {"overall": number or null, "daily": number or null, "monthly": number or null, "per_borrower": number or null,
  "temporary_increases": [{"daily": number or null, "start": str or null, "end": str or null}]},
 "co_lending": {"co_lender": str or null, "shares": {"lender name": percent}, "blended_rate_in_kfs": true or false or null}}
All amounts in rupees as plain numbers (1,00,000 -> 100000; 2 crore -> 20000000). Rates in % a year.
Use these standard names where the meaning matches:
STAGES: initiate, pan_validation, live_kyc, bureau_check, bre, offer, esign, mandate, disbursement
FIELDS: {fields}
Map partner field names to standard names only when the meaning is clearly the same
(for example salary -> monthly_income); otherwise keep the partner's name.
Turn "between A and B" into two rules (>= A and <= B). A rule that applies only to some cases
(for example "for salary advance ...") is still listed, and also reported as an ambiguity.
Use only what the BRD says; use null or [] when it is not stated."""


def extract_profile(brd_text: str) -> dict:
    with open("context/contracts/standard_fields.yaml") as f:
        fields = ", ".join(yaml.safe_load(f).keys())
    return ask_json(EXTRACT.replace("{fields}", fields), brd_text, 8000)


def _sets(p: dict):
    rules = {f'{r["field"]} {r["operator"]} {r["value"]}' for r in p.get("rules") or []}
    return set(p.get("stages") or []), rules, set(p.get("api_fields") or [])


def run(profile: dict) -> dict:
    """Find the closest live partner of the same business and list what is new or different. Plain code."""
    best = None
    for path in sorted(glob.glob("context/partners/*.json")):
        with open(path) as f:
            existing = json.load(f)
        if profile.get("business") and existing.get("business") != profile.get("business"):
            continue
        new, old = _sets(profile), _sets(existing)
        union = sum(len(a | b) for a, b in zip(new, old)) or 1
        same = sum(len(a & b) for a, b in zip(new, old))
        score = round(same / union, 2)
        if best is None or score > best["similarity"]:
            best = {
                "closest_partner": existing["partner"],
                "similarity": score,
                "new_stages": sorted(new[0] - old[0]),
                "missing_stages": sorted(old[0] - new[0]),
                "new_or_changed_rules": sorted(new[1] - old[1]),
                "rules_not_in_brd": sorted(old[1] - new[1]),
                "new_api_fields": sorted(new[2] - old[2]),
                "partners_compared": [],
            }
        best["partners_compared"].append(f'{existing["partner"]} ({score})')
    return best or {}
