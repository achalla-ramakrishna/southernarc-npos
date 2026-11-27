import json
from agents.llm import ask_json

SYSTEM = """You write acceptance test cases for a Northern Arc partner onboarding.
From the partner profile, write Given/When/Then cases covering: the happy path, each rule at its
boundary (just pass, just fail), each stage failing or timing out, and bad or missing input fields.
Return: {"cases": [{"id": "TC-01", "title": "...", "given": "...", "when": "...", "then": "..."}]}"""


def run(profile: dict) -> dict:
    return ask_json(SYSTEM, json.dumps(profile, indent=2), max_tokens=6000)
