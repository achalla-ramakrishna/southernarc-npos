import csv

OPS = {
    ">=": lambda a, b: a >= b, ">": lambda a, b: a > b,
    "<=": lambda a, b: a <= b, "<": lambda a, b: a < b,
    "==": lambda a, b: a == b, "!=": lambda a, b: a != b,
}


def _num(v):
    try:
        return float(str(v).replace(",", ""))
    except (TypeError, ValueError):
        return v


def check_conflicts(rules: list) -> list:
    """Find rules that can never all pass, and duplicates. Fixed logic, no AI."""
    issues, by_field = [], {}
    for r in rules:
        by_field.setdefault(r["field"], []).append(r)
    for field, rs in by_field.items():
        lows = [(_num(r["value"]), r["operator"]) for r in rs if r["operator"] in (">=", ">")]
        highs = [(_num(r["value"]), r["operator"]) for r in rs if r["operator"] in ("<=", "<")]
        lows = [x for x in lows if isinstance(x[0], float)]
        highs = [x for x in highs if isinstance(x[0], float)]
        if lows and highs:
            lo, hi = max(lows), min(highs)
            if lo[0] > hi[0] or (lo[0] == hi[0] and "=" not in lo[1] + hi[1]):
                issues.append(f"{field}: no value can pass (must be {lo[1]} {lo[0]:g} and {hi[1]} {hi[0]:g})")
        keys = [(r["operator"], str(r["value"])) for r in rs]
        if len(set(keys)) < len(keys):
            issues.append(f"{field}: duplicate rule")
    return issues


def evaluate(rules: list, applicant: dict):
    failed, missing = [], []
    for r in rules:
        if r["field"] not in applicant:
            missing.append(r["field"])
            continue
        if r["operator"] in OPS and not OPS[r["operator"]](applicant[r["field"]], _num(r["value"])):
            failed.append(f'{r["field"]} {r["operator"]} {r["value"]}')
    return ("reject" if failed else "approve"), failed, sorted(set(missing))


def run_tests(rules: list, csv_path: str) -> list:
    """Run the risk team's test cases (CSV) against the rules from the BRD."""
    results = []
    with open(csv_path) as f:
        for row in csv.DictReader(f):
            expected = row.pop("expected").strip().lower()
            case_id = row.pop("case_id")
            applicant = {k: _num(v) for k, v in row.items() if v != ""}
            got, failed, missing = evaluate(rules, applicant)
            results.append({"case": case_id, "expected": expected, "got": got,
                            "pass": got == expected, "failed_rules": failed,
                            "fields_not_in_test": missing})
    return results
