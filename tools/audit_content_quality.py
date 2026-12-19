"""Read-only content quality audit for dialogue graphs and practice cases.

Catches the failure modes found in the Dec 2026 review:
  * correct practice options that are systematically the longest answer;
  * pause/exit choices that earn points (so "never decide" can pass a mission or boss);
  * answer phrases copied across many graphs (template drift).

Run: python3 -I tools/audit_content_quality.py   (exit code 1 on failure)
"""
from pathlib import Path
import collections
import json
import sys

R = Path(__file__).resolve().parents[1]
errors = []
notes = []


def load(path):
    return json.loads((R / path).read_text(encoding="utf-8"))


# 1. Practice and NeuroLab: the right answer must not be identifiable by length alone.
LONGEST_CEILING = 0.45  # chance level for 3 options is 0.33; the pre-fix content was 0.91
for rel in ("content/modes/practice_cases.json", "content/modes/neuro_cases.json"):
    steps = correct_longest = 0
    for case in load(rel)["cases"]:
        for index, step in enumerate(case["steps"]):
            options = step.get("options")
            if not options:
                continue
            steps += 1
            best = max(o["points"] for o in options)
            lengths = [len(o["text"]) for o in options]
            longest = [o for o in options if len(o["text"]) == max(lengths)]
            if len(longest) == 1 and longest[0]["points"] == best:
                correct_longest += 1
    share = correct_longest / steps
    notes.append(f"{rel}: correct option is the unique longest in {correct_longest}/{steps} steps ({share:.0%})")
    if share > LONGEST_CEILING:
        errors.append(f"{rel}: length bias {share:.0%} exceeds {LONGEST_CEILING:.0%}")

# 2. Pausing or exiting must never earn credit, and "pause only" must not reach a passing ending.
graphs = {}
for path in sorted((R / "content/dialogues").glob("*.json")):
    graph = json.loads(path.read_text(encoding="utf-8"))
    graphs[graph["id"]] = graph

for gid, graph in graphs.items():
    scoring = graph.get("scoring")
    pause_points = 0
    for node_id, node in graph["nodes"].items():
        for choice in node.get("choices") or []:
            if choice.get("kind") in ("pause", "exit"):
                if choice.get("points", 0) != 0:
                    errors.append(f"{gid}.{node_id}.{choice['id']}: {choice['kind']} earns {choice['points']} points")
                pause_points += choice.get("points", 0)
    if graph.get("type") == "boss" and scoring:
        if pause_points and pause_points / scoring["max_points"] >= 0.5:
            errors.append(f"{gid}: pause-only route reaches the partial threshold")

# 3. Template drift: share of answer options copied verbatim into five or more non-boss graphs.
DRIFT_CEILING = 0.60  # measured 0.59 before this audit existed; lower it as missions are rewritten
spread = collections.defaultdict(set)
instances = collections.Counter()
for gid, graph in graphs.items():
    if graph.get("type") == "boss":
        continue
    for node in graph["nodes"].values():
        for choice in node.get("choices") or []:
            text = choice["text"].strip()
            spread[text].add(gid)
            instances[text] += 1
total = sum(instances.values())
shared = sum(n for text, n in instances.items() if len(spread[text]) >= 5)
drift = shared / total if total else 0
notes.append(f"template drift: {drift:.0%} of answer options repeat verbatim in 5+ graphs (ceiling {DRIFT_CEILING:.0%})")
if drift > DRIFT_CEILING:
    errors.append(f"template drift {drift:.0%} exceeds {DRIFT_CEILING:.0%}")

# 4. A graph that explains its options must explain every one of them (the post-mission review relies on it).
explained = 0
for gid, graph in graphs.items():
    choices = [c for n in graph["nodes"].values() for c in (n.get("choices") or [])]
    if any(c.get("explanation", "").strip() for c in choices):
        explained += 1
        missing = [c["id"] for c in choices if not c.get("explanation", "").strip()]
        if missing:
            errors.append(f"{gid}: options without explanation: {', '.join(missing)}")
notes.append(f"graphs with per-option explanations: {explained} of {len(graphs)}")

print("\n".join(notes))
if errors:
    print("\nFAILED:")
    print("\n".join(" - " + e for e in errors))
    sys.exit(1)
print("content quality audit passed")
