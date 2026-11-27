# Spec agent (prototype)

A requirements-validation assistant for Northern Arc partner onboarding (DO and convenience finance).
It reviews a BRD against the lending context in `context/` and reports gaps, each with the evidence
and an explanation of how it was identified. See the PRD in
[`docs/notes/northern-arc-agents.md`](../../docs/notes/northern-arc-agents.md).

This is a Python prototype for discovery, separate from the nPOS target-state build (Java/Spring).

- `agents/`: the eight agents and the orchestrator. Agent scopes: [`exercise/agents.md`](exercise/agents.md)
- `context/`: checklists, lessons, standard fields and fictional live-partner setups
- `exercise/`: the manual review exercise. Start with [`exercise/README.md`](exercise/README.md)
- `run_exercise.py`: run the agents on the exercise BRDs
- `compare.py`: compare manual and agent reviews with the answer key

Use synthetic or masked data only.
