import yaml
from agents.llm import ask_json

SYSTEM = """You are the Completeness agent. You review a BRD for a Northern Arc partner onboarding
against a checklist. Work item by item.
For each checklist item:
1. Look for the BRD sections that should cover it (by heading and by content).
2. Decide: covered (everything in must_cover is stated), partial (mentioned but some of must_cover
   is missing or vague) or missing (nothing relevant).
3. Quote the exact BRD text you relied on as evidence ("" if none).
4. Explain how you identified it: which sections you looked at, which part of must_cover is
   present and which is absent. Be specific and short.
5. For partial or missing, write one clear question to the owner.
Never invent BRD content.
Return: {"items": [{"id": "...", "status": "covered|partial|missing", "evidence": "...",
"how_identified": "...", "question": "..."}]}"""


def run(brd_text: str, checklist_name: str) -> dict:
    names = ["common", checklist_name] if checklist_name in ("do", "cf") else [checklist_name]
    checklist = []
    for n in names:
        with open(f"context/checklists/{n}.yaml") as f:
            checklist += yaml.safe_load(f)
    result = ask_json(SYSTEM, f"CHECKLIST:\n{yaml.safe_dump(checklist, sort_keys=False)}\n\nBRD:\n{brd_text}", 12000)
    meta = {c["id"]: c for c in checklist}
    for item in result.get("items", []):
        c = meta.get(item.get("id"), {})
        item["topic"] = c.get("topic", "")
        item["owner"] = c.get("owner", "business")
        item["severity"] = c.get("severity", "medium")
    return result
