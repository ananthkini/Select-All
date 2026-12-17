"""Validates the question bank JSON files in app/src/main/assets."""
import json, sys, collections, pathlib

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets"
ok = True
seen = {}
for f in sorted(ASSETS.glob("set*.json")):
    data = json.loads(f.read_text())
    qs = data["questions"]
    dom = collections.Counter(q["d"] for q in qs)
    multi = sum(len(q["a"]) > 1 for q in qs)
    print(f"{f.name}: {len(qs)} questions, domains {dict(dom)}, multi-answer {multi}")
    if len(qs) < 50:
        ok = False; print("  ERROR: fewer than 50 questions")
    for i, q in enumerate(qs, 1):
        errs = []
        if q["d"] not in "CSTB": errs.append("bad domain")
        if len(q["o"]) != len(q["e"]): errs.append("options/explanations mismatch")
        if not q["a"] or any(a >= len(q["o"]) or a < 0 for a in q["a"]): errs.append("bad answer index")
        if len(set(q["a"])) != len(q["a"]): errs.append("duplicate answers")
        if len(q["a"]) > 1 and f"Choose {['','ONE','TWO','THREE'][len(q['a'])]}" not in q["q"]:
            errs.append("multi-answer question missing 'Choose N'")
        if len(set(q["o"])) != len(q["o"]): errs.append("duplicate options")
        key = q["q"].strip().lower()
        if key in seen: errs.append(f"duplicate of {seen[key]}")
        seen[key] = f"{f.name}#{i}"
        if errs:
            ok = False; print(f"  Q{i}: {', '.join(errs)}")
print("OK" if ok else "FAILED")
sys.exit(0 if ok else 1)
