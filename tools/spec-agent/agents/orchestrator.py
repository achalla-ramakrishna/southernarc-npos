"""Runs every agent on one BRD and turns their output into one list of findings.

Every finding says which agent raised it, which check it applied (checklist item, lesson,
rule check, API check, partner comparison), the evidence it used, and how it identified the gap.
"""
import json, os
from datetime import datetime
from agents import completeness, consistency, difference, rules, contract, failure, testcases
from agents.mask import mask

BUSINESS_NAME = {"do": "direct onboarding", "cf": "convenience finance"}


def review(brd_text: str, business: str, key: str, risk_cases: str = None) -> dict:
    masked, mask_counts = mask(brd_text)
    profile = difference.extract_profile(masked)
    diff = difference.run(profile)
    risk_results = rules.run_tests(profile.get("rules") or [], risk_cases) if risk_cases and os.path.exists(risk_cases) else []
    report = {
        "key": key,
        "business": business,
        "reviewed_at": datetime.now().isoformat(timespec="seconds"),
        "masked": mask_counts,
        "profile": profile,
        "completeness": completeness.run(masked, business),
        "compliance": completeness.run(masked, "compliance"),
        "difference": diff,
        "rule_conflicts": rules.check_conflicts(profile.get("rules") or []),
        "rule_tests": risk_results,
        "risk_cases_file": risk_cases,
        "contract": contract.run(profile),
        "consistency": consistency.run(profile),
        "failure_cases": failure.run(masked),
        "test_cases": testcases.run(profile),
    }
    sev = {"high": 0, "medium": 1, "low": 2}
    report["findings"] = sorted(build_findings(report), key=lambda f: sev.get(f["severity"], 3))
    for n, f in enumerate(report["findings"], 1):
        f["aid"] = f"A{n:02d}"
    report["questions"] = [f'[{f["check"]}] {f["question"]}' for f in report["findings"] if f["question"]]
    os.makedirs("out", exist_ok=True)
    with open(f"out/{key}.json", "w") as f:
        json.dump(report, f, indent=2, ensure_ascii=False)
    with open(f"out/{key}.md", "w") as f:
        f.write(to_markdown(report))
    return report


def _f(agent, check, severity, owner, finding, evidence, how, question):
    return {"agent": agent, "check": check, "severity": severity, "owner": owner, "finding": finding,
            "evidence": evidence, "how_identified": how, "question": question}


def build_findings(r: dict) -> list:
    out = []
    # 1. Extraction agent: ambiguous statements it could not turn into exact rules
    for a in r["profile"].get("ambiguities") or []:
        out.append(_f("Extraction", "EXT", "medium", "business", "Ambiguous statement in the BRD",
                      a.get("text", ""), f'Extraction agent could not turn this into one exact rule or value: {a.get("why", "")}',
                      f'Please restate precisely: "{a.get("text", "")}"'))
    # 2. Completeness and compliance agents
    for section, agent in (("completeness", "Completeness"), ("compliance", "Compliance")):
        for i in r[section].get("items", []):
            if i.get("status") in ("partial", "missing"):
                out.append(_f(agent, i["id"], i.get("severity", "medium"), i.get("owner", "business"),
                              f'{i.get("topic", "")}: {i["status"]}', i.get("evidence", ""),
                              i.get("how_identified", ""), i.get("question", "")))
    # 3. Failure-case agent
    for i in r["failure_cases"].get("items", []):
        if not i.get("answered"):
            out.append(_f("Failure-case", i["id"], i.get("severity", "high"), i.get("owner", "tech"),
                          f'Not answered: {i.get("lesson", "")}', i.get("evidence", ""),
                          i.get("how_identified", ""), i.get("question", "")))
    # 4. Rules agent (plain code)
    for issue in r["rule_conflicts"]:
        out.append(_f("Rules", "RUL-01", "high", "risk", f"Rule conflict: {issue}",
                      "; ".join(x.get("source", "") for x in r["profile"].get("rules") or [] if x["field"] == issue.split(":")[0]),
                      "Rules agent grouped the extracted rules by field and compared the lowest allowed maximum with "
                      "the highest required minimum. No value satisfies both.",
                      f"Conflict in {issue.split(':')[0]}. Which rule is correct, or do they apply to different products?"))
    for t in r["rule_tests"]:
        if not t["pass"]:
            out.append(_f("Rules", f'RUL-03/{t["case"]}', "high", "risk",
                          f'Risk test {t["case"]}: expected {t["expected"]}, BRD rules give {t["got"]}',
                          ", ".join(t["failed_rules"]) or "no rule failed",
                          f'Rules agent ran test case {t["case"]} from {os.path.basename(r["risk_cases_file"])} through the '
                          f'extracted rules. Rules that failed: {", ".join(t["failed_rules"]) or "none"}.',
                          f'Risk team expects {t["expected"]} for case {t["case"]}; the BRD rules give {t["got"]}. Which is right?'))
    # 5. API contract agent (plain code)
    c = r["contract"]
    for fld in c["missing_required"]:
        out.append(_f("API contract", "API-01", "high", "tech", f"Required field '{fld}' not sent", "",
                      "API agent compared the partner's field list with context/contracts/standard_fields.yaml; "
                      f"'{fld}' is required there and absent from the BRD's field list.",
                      f"Will the partner send '{fld}'? If it has another name, what is it?"))
    for fld in c["unknown_fields"]:
        out.append(_f("API contract", "API-01", "medium", "tech", f"Unknown field '{fld}'", "",
                      f"API agent found '{fld}' in the BRD's field list but not in the standard contract, and the "
                      "extraction agent could not map it to a standard name.",
                      f"What does '{fld}' contain, and which standard field does it map to?"))
    for fld in c["rule_fields_not_sent"]:
        out.append(_f("API contract", "RUL-04", "high", "tech", f"Rule uses '{fld}' but the partner does not send it", "",
                      f"API agent compared the fields used in the extracted rules with the partner's field list; '{fld}' is used by a rule "
                      "but is not sent and is not something Northern Arc fetches itself.",
                      f"Where does '{fld}' come from for the rule check?"))
    # 6. Program consistency agent (plain code)
    for c in r.get("consistency", []):
        out.append(_f("Consistency", c["check"], c["severity"], c["owner"], c["finding"], "",
                      f'{c["how_identified"]} Business rule: {c["rule"]}.', c["question"]))
    # 7. Difference agent (plain code)
    d = r["difference"] or {}
    for s in d.get("missing_stages", []):
        out.append(_f("Difference", "DIF-02", "medium", "tech", f"Stage '{s}' missing compared with {d['closest_partner']}", "",
                      f"Difference agent compared the BRD's stages with every live {BUSINESS_NAME.get(r['business'], '')} partner "
                      f"({', '.join(d.get('partners_compared', []))}); the closest, {d['closest_partner']}, has '{s}' and this BRD does not.",
                      f"Is the '{s}' stage intentionally left out for this partner?"))
    for s in d.get("new_stages", []):
        out.append(_f("Difference", "DIF-02", "low", "tech", f"New stage '{s}' (not in {d['closest_partner']})", "",
                      f"Difference agent found '{s}' in this BRD but not in the closest partner {d['closest_partner']}; it may need new build work.",
                      f"Please describe the '{s}' stage: inputs, outputs and failure handling."))
    return out


def to_text(r: dict) -> str:
    d = r["difference"] or {}
    lines = [f"Agent review of {r['key']} ({BUSINESS_NAME.get(r['business'], r['business'])})",
             f"Closest partner: {d.get('closest_partner')} (similarity {d.get('similarity')})",
             f"Findings: {len(r['findings'])} (high {sum(f['severity'] == 'high' for f in r['findings'])})", ""]
    lines += r["questions"]
    return "\n".join(lines)


def to_markdown(r: dict) -> str:
    d = r["difference"] or {}
    fs = r["findings"]
    md = [f"# Agent review: {r['key']}", "",
          f"Business: {BUSINESS_NAME.get(r['business'], r['business'])} · Reviewed: {r['reviewed_at']} · "
          f"Personal data masked before AI calls: {r['masked'] or 'none found'}", "",
          f"Closest live partner: **{d.get('closest_partner')}** (similarity {d.get('similarity')}; compared: {', '.join(d.get('partners_compared', []))})", "",
          f"**{len(fs)} findings** — high {sum(f['severity'] == 'high' for f in fs)}, "
          f"medium {sum(f['severity'] == 'medium' for f in fs)}, low {sum(f['severity'] == 'low' for f in fs)}", "",
          "| # | Severity | Agent | Check | Owner | Finding | Question |", "| --- | --- | --- | --- | --- | --- | --- |"]
    for f in fs:
        md.append(f"| {f['aid']} | {f['severity']} | {f['agent']} | {f['check']} | {f['owner']} | {f['finding']} | {f['question']} |")
    md += ["", "## How each gap was identified", ""]
    for f in fs:
        md += [f"**{f['aid']} · {f['agent']} · {f['check']}** — {f['finding']}", "",
               f"- How identified: {f['how_identified'] or '-'}",
               f"- Evidence: {('“' + f['evidence'] + '”') if f['evidence'] else 'nothing relevant found in the BRD'}", ""]
    md += ["## Extracted partner profile", "", "```json", json.dumps(r["profile"], indent=2, ensure_ascii=False), "```", "",
           "## Generated test cases", ""]
    for c in r["test_cases"].get("cases", []):
        md.append(f"- **{c.get('id')} {c.get('title')}** — Given {c.get('given')}; when {c.get('when')}; then {c.get('then')}")
    return "\n".join(md) + "\n"
