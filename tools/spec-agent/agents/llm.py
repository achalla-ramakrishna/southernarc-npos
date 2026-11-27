import json, os, re
from dotenv import load_dotenv
from anthropic import Anthropic

load_dotenv()
_client = Anthropic()  # reads ANTHROPIC_API_KEY from the environment
MODEL = os.getenv("MODEL", "claude-sonnet-5-5")


def ask_json(system: str, user: str, max_tokens: int = 4000):
    """Send one request and return the JSON object or list found in the reply."""
    msg = _client.messages.create(
        model=MODEL,
        max_tokens=max_tokens,
        system=system + "\nReply with JSON only. No text before or after it.",
        messages=[{"role": "user", "content": user}],
    )
    text = "".join(b.text for b in msg.content if b.type == "text")
    match = re.search(r"(\{.*\}|\[.*\])", text, re.S)
    if not match:
        raise ValueError(f"No JSON in model reply: {text[:300]}")
    return json.loads(match.group(1))
