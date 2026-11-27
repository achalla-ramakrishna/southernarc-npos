"""Run the agents on the exercise BRDs.

    python run_exercise.py              # all six BRDs
    python run_exercise.py N1-maple-finserv P1-orchid-wages

Writes out/<id>.json (full report) and out/<id>.md (readable report with how each gap was found).
"""
import sys
import yaml
from agents.extract import brd_to_text
from agents import orchestrator

manifest = yaml.safe_load(open("exercise/brds/manifest.yaml"))
ids = sys.argv[1:] or list(manifest)
for brd_id in ids:
    m = manifest[brd_id]
    print(f"Reviewing {brd_id} ...", flush=True)
    report = orchestrator.review(brd_to_text("exercise/" + m["file"]), m["business"], brd_id,
                                 risk_cases="exercise/" + m["risk_cases"])
    hi = sum(f["severity"] == "high" for f in report["findings"])
    print(f"  {len(report['findings'])} findings ({hi} high) -> out/{brd_id}.md")
