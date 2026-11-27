"""Compare the manual review with the agent review, and both with the answer key.

    python compare.py                    # every BRD that has both reviews
    python compare.py N1-maple-finserv

Inputs:  exercise/manual_review/<id>.csv   (your findings)
         out/<id>.json                       (agent findings, from run_exercise.py)
         exercise/answer_key/*.yaml          (known issues / seeded gaps)
Outputs: out/compare_<id>.md                 (side-by-side comparison)
         exercise/feedback/<id>.csv          (rate each agent finding: correct? useful? comment)
"""
import csv, json, os, re, sys
import yaml

STOP = set("the a an and or of to in for is are be not no with on by from as at it this that which what if do does".split())


def words(t):
    return {w for w in re.findall(r"[a-z0-9]+", (t or "").lower()) if len(w) > 2 and w not in STOP}


def ref_match(check, expected):
    check = (check or "").strip().upper()
    return any(check == e or check.startswith(e + "/") for e in expected)


def load_manual(brd_id):
    path = f"exercise/manual_review/{brd_id}.csv"
    if not os.path.exists(path):
        return []
    rows = [r for r in csv.DictReader(open(path)) if (r.get("finding") or "").strip()]
    return rows


def caught(items, issue_text, expected, text_key):
    """Return (how, item) if any item clearly points at the issue: same check ID, or strong word overlap."""
    for it in items:
        if ref_match(it.get("check"), expected):
            return "check ID", it
    iw = words(issue_text)
    best = max(items, key=lambda it: len(iw & words(it.get(text_key, "") + " " + it.get("question", ""))), default=None)
    if best and len(iw & words(best.get(text_key, "") + " " + best.get("question", ""))) >= 3:
        return "word overlap (check by hand)", best
    return None, None


def compare(brd_id):
    agent = json.load(open(f"out/{brd_id}.json"))["findings"]
    human = load_manual(brd_id)
    keys = {}
    for fname, field in (("past_known_issues.yaml", "issue"), ("new_seeded_gaps.yaml", "gap")):
        for k, v in (yaml.safe_load(open(f"exercise/answer_key/{fname}")) or {}).items():
            keys[k] = [(i["id"], i[field], i["expected_checks"]) for i in v]

    md = [f"# Comparison: {brd_id}", "", f"Human findings: {len(human)} · Agent findings: {len(agent)}", ""]
    if brd_id in keys:
        md += ["## Answer key coverage", "", "| Issue | Human | Agent |", "| --- | --- | --- |"]
        h_hits = a_hits = 0
        for iid, text, exp in keys[brd_id]:
            hh, hi = caught(human, text, exp, "finding")
            ah, ai = caught(agent, text, exp, "finding")
            h_hits += bool(hh); a_hits += bool(ah)
            hcell = f"yes ({hi['id']}, {hh})" if hh else "no"
            acell = f"yes ({ai['aid']} {ai['check']}, {ah})" if ah else "no"
            md.append(f"| {iid}: {text} | {hcell} | {acell} |")
        total = len(keys[brd_id])
        md += ["", f"**Catch rate:** human {h_hits}/{total}, agent {a_hits}/{total}. "
               "Rows matched by word overlap need a manual check.", ""]

    human_refs = {(h.get("check") or "").strip().upper() for h in human if h.get("check")}
    agent_refs = {f["check"].split("/")[0].upper() for f in agent}
    md += ["## Raised by the agent but not by the reviewer (by check ID)", ""]
    md += [f"- {f['aid']} [{f['check']}] {f['finding']} — how identified: {f['how_identified']}"
           for f in agent if f["check"].split("/")[0].upper() not in human_refs] or ["- none"]
    md += ["", "## Raised by the reviewer but not by the agent", ""]
    md += [f"- {h['id']} [{h.get('check') or 'no check ID'}] {h['finding']}"
           for h in human if not h.get("check") or h["check"].strip().upper() not in agent_refs] or ["- none"]
    os.makedirs("out", exist_ok=True)
    open(f"out/compare_{brd_id}.md", "w").write("\n".join(md) + "\n")

    os.makedirs("exercise/feedback", exist_ok=True)
    fb = f"exercise/feedback/{brd_id}.csv"
    if not os.path.exists(fb):
        with open(fb, "w", newline="") as f:
            w = csv.writer(f)
            w.writerow(["agent_id", "agent", "check", "severity", "finding", "how_identified",
                        "correct (Y/N)", "useful (Y/N)", "severity right? (Y/N)", "comment"])
            for a in agent:
                w.writerow([a["aid"], a["agent"], a["check"], a["severity"], a["finding"], a["how_identified"], "", "", "", ""])
    print(f"{brd_id}: out/compare_{brd_id}.md, {fb}")


if __name__ == "__main__":
    targets = sys.argv[1:] or [p[:-5] for p in os.listdir("out") if p.endswith(".json") and not p.startswith("compare_")]
    for t in sorted(targets):
        compare(t)
