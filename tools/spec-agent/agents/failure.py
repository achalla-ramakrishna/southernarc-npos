import yaml
from agents.llm import ask_json

SYSTEM = """You are the Failure-case agent. You check a BRD against lessons learned from past production
incidents at Northern Arc. For each lesson:
1. Look for any BRD text that answers the lesson's question (failure handling, retries, release
   criteria, limits, data format agreements).
2. answered = true only if the BRD clearly answers it.
3. Quote the evidence ("" if none) and explain how you identified it: what you looked for, where,
   and what is missing.
4. If not answered, write the question to ask, applied to this partner.
Return: {"items": [{"id": "...", "answered": true|false, "evidence": "...", "how_identified": "...", "question": "..."}]}"""


def run(brd_text: str) -> dict:
    with open("context/lessons.yaml") as f:
        lessons = yaml.safe_load(f)
    result = ask_json(SYSTEM, f"LESSONS:\n{yaml.safe_dump(lessons, sort_keys=False)}\n\nBRD:\n{brd_text}", 5000)
    meta = {l["id"]: l for l in lessons}
    for item in result.get("items", []):
        l = meta.get(item.get("id"), {})
        item["lesson"] = l.get("lesson", "")
        item["owner"] = l.get("owner", "tech")
        item["severity"] = l.get("severity", "high")
    return result
