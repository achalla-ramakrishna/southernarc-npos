import yaml


def run(profile: dict) -> dict:
    """Compare the fields the partner sends with the standard contract. Plain code, no AI."""
    with open("context/contracts/standard_fields.yaml") as f:
        standard = yaml.safe_load(f)
    sent = set(profile.get("api_fields") or [])
    required = {k for k, v in standard.items() if v.get("required")}
    rule_fields = {r["field"] for r in profile.get("rules") or []}
    fetched_by_us = {"bureau_score", "dpd_last_12m", "age"}  # derived or fetched by Northern Arc
    return {
        "missing_required": sorted(required - sent),
        "unknown_fields": sorted(sent - set(standard)),
        "rule_fields_not_sent": sorted(rule_fields - sent - fetched_by_us),
    }
